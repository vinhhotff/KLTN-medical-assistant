"""
Enterprise Clinical Vector Embedding Engine (Python).
100% Mathematically Compatible with Java EmbeddingService.java (1536 dimensions).

Architecture:
1. Mathematical Sub-word Character N-gram Feature Hashing Trick (Weinberger et al. ICML):
   - Zero hardcoded static dictionary.
   - 64-bit FNV-1a double hashing with sign projection.
   - N-grams length 2..5 capturing Vietnamese morphological root structures.
   - Strict L2 Unit Normalization (||v|| = 1.0) compatible with pgvector cosine distance (<=>).
2. Remote Neural Embedding API support (OpenAI / OpenRouter text-embedding-3-small).
"""

import ctypes
import math
import os
import re
import unicodedata
from typing import List, Optional
import numpy as np
import requests

EMBEDDING_DIM = 1536
DIACRITICS_REGEX = re.compile(r"[\u0300-\u036f]")


def strip_accents(text: Optional[str]) -> str:
    """Removes Vietnamese tone marks and normalizes characters (exact Java parity)."""
    if not text:
        return ""
    normalized = unicodedata.normalize("NFD", text)
    stripped = DIACRITICS_REGEX.sub("", normalized)
    return stripped.replace("đ", "d").replace("Đ", "D")


def fnv1a64(text: str, seed: int) -> int:
    """Computes 64-bit FNV-1a hash with signed 64-bit integer overflow (exact Java parity)."""
    h = seed & 0xFFFFFFFFFFFFFFFF
    fnv_prime = 0x100000001b3
    for ch in text:
        h = (h ^ ord(ch)) & 0xFFFFFFFFFFFFFFFF
        h = (h * fnv_prime) & 0xFFFFFFFFFFFFFFFF
    return ctypes.c_int64(h).value


class VectorEmbeddingEngine:
    """
    Clinical Embedding Engine producing 1536-dimensional L2-normalized vectors.
    Automatically matches Java EmbeddingService.java: uses remote neural embeddings
    (OpenRouter / OpenAI text-embedding-3-small) when configured, falling back cleanly
    to deterministic FNV-1a Feature Hashing when offline.
    """

    def __init__(self, api_key: Optional[str] = None, base_url: Optional[str] = None, model: str = "openai/text-embedding-3-small"):
        self.api_key = api_key or self._load_api_key_from_env()
        self.base_url = (base_url or "https://openrouter.ai/api/v1").rstrip("/")
        self.model = model
        self._cache: dict[str, np.ndarray] = {}

    @staticmethod
    def _load_api_key_from_env() -> Optional[str]:
        for env_path in ("backend/.env", ".env"):
            if os.path.exists(env_path):
                with open(env_path, "r", encoding="utf-8") as f:
                    for line in f:
                        line = line.strip()
                        if not line or line.startswith("#") or "=" not in line:
                            continue
                        k, v = line.split("=", 1)
                        k = k.strip()
                        v = v.strip().strip('"').strip("'")
                        if k in ("OPENROUTER_API_KEY", "OPENAI_API_KEY") and v:
                            return v
        for key_name in ("OPENROUTER_API_KEY", "OPENAI_API_KEY"):
            val = os.environ.get(key_name)
            if val and val.strip():
                return val.strip()
        return None

    def generate_hashing_embedding(self, text: Optional[str]) -> np.ndarray:
        """
        Unsupervised Sub-word Character N-gram Feature Hashing.
        Produces 1536-d float32 vector with L2 norm = 1.0.
        Exact mathematical replica of Java EmbeddingService.generateUnsupervisedHashingEmbedding.
        """
        vector = np.zeros(EMBEDDING_DIM, dtype=np.float32)
        if not text or not text.strip():
            # Uniform vector fallback if empty
            vector.fill(1.0 / math.sqrt(EMBEDDING_DIM))
            return vector

        normalized = strip_accents(text.lower())
        words = [w for w in re.split(r"[^a-z0-9]+", normalized) if w]

        for word in words:
            # 1. Token-level hash dispersion
            token_hash = fnv1a64(word, 0xcbf29ce484222325)
            token_dim = abs(token_hash) % EMBEDDING_DIM
            token_sign = 1.0 if ((token_hash >> 32) % 2 == 0) else -1.0
            vector[token_dim] += token_sign * 1.5

            # 2. Sub-word character n-grams (lengths 2 to 5) capturing morphology
            word_len = len(word)
            for n in range(2, min(5, word_len) + 1):
                for i in range(word_len - n + 1):
                    ngram = word[i:i + n]
                    h1 = fnv1a64(ngram, 0x811c9dc5 ^ n)
                    h2 = fnv1a64(ngram, 0x1000193 ^ (n * 31))

                    dim = abs(h1) % EMBEDDING_DIM
                    sign = 1.0 if (abs(h2) % 2 == 0) else -1.0
                    weight = 0.5 + (n * 0.15)
                    vector[dim] += sign * weight

        # Strict L2 Normalization (||v|| = 1.0)
        norm = np.linalg.norm(vector)
        if norm > 1e-6:
            vector /= norm
        else:
            vector.fill(1.0 / math.sqrt(EMBEDDING_DIM))

        return vector

    def is_neural_active(self) -> bool:
        return bool(self.api_key)

    def generate_neural_embeddings_batch(self, texts: List[str], chunk_size: int = 64) -> List[np.ndarray]:
        """Batch-generates 1536-d L2-normalized neural embeddings matching Java EmbeddingService."""
        if not self.api_key or not texts:
            return [self.generate_hashing_embedding(t) for t in texts]

        results: List[Optional[np.ndarray]] = [self._cache.get(t) for t in texts]
        missing_indices = [i for i, vec in enumerate(results) if vec is None]

        for start in range(0, len(missing_indices), chunk_size):
            batch_idx = missing_indices[start:start + chunk_size]
            batch_inputs = [
                (texts[i][:2000] if texts[i] and texts[i].strip() else "symptom")
                for i in batch_idx
            ]
            try:
                resp = requests.post(
                    f"{self.base_url}/embeddings",
                    headers={
                        "Authorization": f"Bearer {self.api_key}",
                        "Content-Type": "application/json",
                    },
                    json={"model": self.model, "input": batch_inputs},
                    timeout=30,
                )
                resp.raise_for_status()
                data_rows = resp.json().get("data", [])
                for pos, item in enumerate(data_rows):
                    orig_i = batch_idx[pos]
                    raw_vec = item.get("embedding", [])
                    if len(raw_vec) == EMBEDDING_DIM:
                        arr = np.array(raw_vec, dtype=np.float32)
                        norm = np.linalg.norm(arr)
                        if norm > 1e-6:
                            arr /= norm
                        results[orig_i] = arr
                        self._cache[texts[orig_i]] = arr
            except Exception as exc:
                print(f"   ⚠️ Neural batch embedding fallback ({type(exc).__name__}): {exc}")

        return [
            results[i] if results[i] is not None else self.generate_hashing_embedding(texts[i])
            for i in range(len(texts))
        ]

    def generate_embedding(self, text: Optional[str]) -> np.ndarray:
        """Main embedding generator: matches Java EmbeddingService (neural if key available, else hashing)."""
        if text and text in self._cache:
            return self._cache[text]
        if self.api_key and text and text.strip():
            return self.generate_neural_embeddings_batch([text])[0]
        return self.generate_hashing_embedding(text)

    @staticmethod
    def to_pgvector_sql(vector: np.ndarray) -> str:
        """Converts float numpy array to PostgreSQL pgvector literal: '[0.012345, -0.045678, ...]'."""
        return "[" + ",".join(f"{float(x):.6f}" for x in vector) + "]"


class ClinicalQueryDefenseEnginePython:
    """
    Python Mirror of Java ClinicalQueryDefenseEngine (5-Stage Input Defense).
    Handles Red-Flags, Slang normalization, and Vietnamese NegEx.
    """

    RED_FLAG_PATTERN = re.compile(
        r"(?iu)(?:nôn\s+ra\s+máu|thổ\s+huyết|ho\s+ra\s+máu\s+sét\s+đánh|"
        r"đột\s+quỵ|tai\s+biến|liệt\s+nửa\s+người|méo\s+miệng|méo\s+mặt|nói\s+ngọng\s+đột\s+ngột|"
        r"ngất\s+xỉu|hôn\s+mê|bất\s+tỉnh|mất\s+ý\s+thức|"
        r"khó\s+thở\s+dữ\s+dội|suy\s+hô\s+hấp\s+cấp|tím\s+tái|thở\s+rít\s+thanh\s+quản|"
        r"đau\s+ngực\s+dữ\s+dội|bóp\s+nghẹt\s+(?:lồng\s+)?ngực|nhồi\s+máu\s+cơ\s+tim|"
        r"sốc\s+phản\s+vệ|co\s+giật\s+liên\s+tục|chấn\s+thương\s+sọ\s+não|chảy\s+máu\s+ồ\s+ạt)"
    )

    SLANG_REPLACEMENTS = [
        (r"\b(?:k|ko|khong)\b", "không"),
        (r"\b(?:bs|bsi)\b", "bác sĩ"),
        (r"\b(?:bn|bnhan)\b", "bệnh nhân"),
        (r"\b(?:bv|b\.vien)\b", "bệnh viện"),
        (r"\b(?:pk|p\.kham)\b", "phòng khám"),
        (r"\bchongs?\s+mat\b", "chóng mặt"),
        (r"\bdau\s+da\s+day\b", "đau dạ dày"),
        (r"\bdau\s+bung\s+quan\b", "đau bụng quặn"),
        (r"\bdau\s+bung\b", "đau bụng"),
        (r"\bquan\b", "quặn"),
        (r"\bsot\b", "sốt"),
        (r"\bmet\s+moi\b", "mệt mỏi"),
        (r"\bkho\s+tho\b", "khó thở"),
        (r"\bkho\s+ngu\b", "khó ngủ"),
        (r"\bmat\s+ngu\b", "mất ngủ"),
        (r"\btuc\s+nguc\b", "tức ngực"),
        (r"\bdau\s+nguc\b", "đau ngực"),
        (r"\bdau\s+dau\b", "đau đầu"),
        (r"\bchay\s+mau\b", "chảy máu"),
        (r"\bviem\s+hong\b", "viêm họng"),
        (r"\bbuon\s+non\b", "buồn nôn"),
        (r"\btieu\s+duong\b", "tiểu đường"),
        (r"\bhuyet\s+ap\s+cao\b", "huyết áp cao"),
        (r"\bdau\s+nhuc\s+xuong\s+khop\b", "đau nhức xương khớp"),
        (r"\btim\s+dap\s+nhanh\b", "tim đập nhanh"),
        (r"\bhoi\s+hop\b", "hồi hộp"),
    ]

    NEGATION_PATTERN = re.compile(
        r"(?iu)(?:không\s+bị|khong\s+bị|khong\s+bi|không\s+có|khong\s+có|khong\s+co|chưa\s+từng|chua\s+tung|"
        r"không\s+hề|khong\s+he|không\s+thấy|khong\s+thay|không|khong|chẳng|chang|hết|loại\s+trừ|loai\s+tru|âm\s+tính\s+với)"
    )

    @classmethod
    def normalize_slang(cls, text: str) -> str:
        res = text
        for pat, repl in cls.SLANG_REPLACEMENTS:
            res = re.sub(pat, repl, res, flags=re.IGNORECASE)
        return res

    @classmethod
    def defend_and_cleanse_query(cls, raw_query: str) -> dict:
        if not raw_query:
            return {"optimized_query": "", "emergency": False, "warning": ""}

        emergency_match = cls.RED_FLAG_PATTERN.search(raw_query)
        emergency = bool(emergency_match)
        warning = ""
        if emergency:
            marker = emergency_match.group(0)
            warning = f"Cảnh báo cấp cứu khẩn cấp: '{marker}'. Gọi ngay 115!"

        normalized = cls.normalize_slang(raw_query)

        # Vietnamese NegEx split
        clauses = re.split(r"(?iu)(?:[.,;?!]|\s+(?:nhưng\s+mà|nhưng|tuy\s+nhiên|mặc\s+dù|song)\s+)", normalized)
        affirmed = []
        negated = []
        for c in clauses:
            clean_c = c.strip()
            if not clean_c:
                continue
            if cls.NEGATION_PATTERN.search(clean_c):
                negated.append(clean_c)
            else:
                affirmed.append(clean_c)

        optimized = ". ".join(affirmed) if affirmed else normalized
        return {
            "optimized_query": optimized,
            "emergency": emergency,
            "warning": warning,
            "affirmed": affirmed,
            "negated": negated
        }

