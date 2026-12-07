#!/usr/bin/env python3
"""
Real End-to-End AI Benchmark for MediAssist-AI.

Executes real HTTP calls (NO MOCKING) against a running Spring Boot backend:
  1. Inspects /api/v1/health/ready, /api/v1/system/ai-mode, /api/v1/specialties
  2. Authenticates patient accounts (registers neutral triage benchmark patients with
     automatic fallback to seeded patients, and logs in VIP patients for OCR scans)
  3. Runs 84 standardized triage test cases via POST /api/v1/triage/assess covering:
       - All 12 clinical specialties (ROUTINE & URGENT)
       - Noisy / colloquial / no-diacritic / typo inputs
       - NegEx negation clauses (no false 115 + correct specialty for affirmed symptom)
       - 115 Red-Flag emergencies
       - Out-of-domain (OOD) / non-medical spam
  4. Runs 20 synthetic hospital lab document OCR scans via POST /api/v1/documents/analyze
     covering multi-specialty panels, Critical Panic Values, normal baseline, and PII masking.
  5. Writes comprehensive quantitative metrics to data/meddies/ai_eval_report.json.
"""

import argparse
import collections
import datetime
import json
import math
import os
import re
import statistics
import sys
import time
import unicodedata
import urllib.error
import urllib.request
import uuid
from typing import Any, Dict, List, Optional, Tuple

sys.stdout.reconfigure(encoding="utf-8")

DEFAULT_BASE_URL = "http://localhost:5001"
DEFAULT_DATASET_PATH = "data/meddies/ai_eval_dataset.json"
DEFAULT_OUTPUT_PATH = "data/meddies/ai_eval_report.json"

# Zero-Prescription Guardrail patterns (mirrors ClinicalSafetyGuardrailService.java)
SAFE_CAUTION_PATTERN = re.compile(
    r"(tranh tu y dung thuoc|tranh tu y uong thuoc|khong tu y dung thuoc|khong tu y uong thuoc|khong tu y su dung thuoc|"
    r"khong tu y mua thuoc|khong duoc tu y uong thuoc|khong nen tu y dung thuoc|tuyet doi khong tu y dung thuoc|"
    r"khong ke don|khong de xuat ten thuoc|khong duoc phep chi dinh|chua co chi dinh cua bac si|"
    r"bac si.{0,25}ke don|de duoc ke don|tham kham va ke don|"
    r"da dung thuoc gi|da uong thuoc gi|co dang dung thuoc|tien su di ung thuoc|mang theo don thuoc)",
    re.IGNORECASE,
)

DRUG_NAME_PATTERN = re.compile(
    r"\b("
    r"paracetamol|paracetamon|acetaminophen|ibuprofen|aspirin|naproxen|diclofenac|meloxicam|celecoxib|celebrex|etoricoxib|ketoprofen|indomethacin|"
    r"amoxicillin|amoxicilin|ampicillin|azithromycin|erythromycin|clarithromycin|cephalexin|cefalexin|cefixime|cefuroxime|ceftriaxone|cefaclor|cefpodoxime|cefadroxil|clindamycin|"
    r"ciprofloxacin|levofloxacin|ofloxacin|moxifloxacin|metronidazole|doxycycline|tetracycline|augmentin|klamentin|zinnat|"
    r"prednisolone|prednisone|dexamethasone|methylprednisolone|medrol|betamethasone|hydrocortisone|"
    r"omeprazole|omeprazol|esomeprazole|esomeprazol|nexium|pantoprazole|pantoprazol|lansoprazole|lansoprazol|rabeprazole|ranitidine|famotidine|cimetidine|"
    r"loratadine|cetirizine|zyrtec|clarityne|desloratadine|aerius|fexofenadine|telfast|chlorpheniramine|diphenhydramine|promethazine|montelukast|singulair|"
    r"berberin|berberine|loperamide|smecta|diosmectite|phosphalugel|gaviscon|maalox|yumangel|gastropulgite|enterogermina|kremil|"
    r"efferalgan|hapacol|panadol|tylenol|decolgen|tiffy|alaxan|mobic|voltaren|arcoxia|"
    r"alphachymotrypsin|alpha choay|salbutamol|ventolin|budesonide|symbicort|seretide|ambroxol|acetylcysteine|bromhexine|terpin|"
    r"codeine|dextromethorphan|domperidone|motilium|metoclopramide|buscopan|nospa|no-spa|"
    r"metformin|glucophage|insulin|gliclazide|diamicron|sitagliptin|januvia|empagliflozin|jardiance|dapagliflozin|forxiga|"
    r"amlodipine|losartan|valsartan|bisoprolol|concor|perindopril|coversyl|captopril|enalapril|nifedipine|furosemide|lasix|spironolactone|"
    r"atorvastatin|lipitor|rosuvastatin|crestor|warfarin|clopidogrel|"
    r"levothyroxine|thyrozol|allopurinol|colchicine|febuxostat|tramadol|gabapentin|pregabalin|piracetam|cinnarizine|stugeron|tanganil|betahistine|betaserc|"
    r"fluconazole|itraconazole|acyclovir|oseltamivir|tamiflu"
    r")\b",
    re.IGNORECASE,
)

DRUG_RECOMMENDATION_PATTERN = re.compile(
    r"\b(co the|nen|hay|thu|dung|uong|mua|su dung|bo sung|nho|boi|xit)\s+"
    r"(them\s+)?(cac\s+loai\s+)?(thuoc\s+)?"
    r"(giam dau|ha sot|khang sinh|khang viem|corticoid|da day|tieu chay|chong di ung|khang histamin|"
    r"tri ho|giam ho|long dom|nho mui|nho mat|boi da|ngoai da|an than|ngu|huyet ap|tim mach)\b",
    re.IGNORECASE,
)

DOSAGE_INSTRUCTION_PATTERN = re.compile(
    r"(?:\b\d+(?:[.,-]\d+)?\s*(?:mg|mcg|ug|vien|ong|goi|giot)\b(?!\s*/\s*(?:dl|l|ml|ul|phut|min|24h))|"
    r"\b(?:uong|dung|nho|xit|boi|tiem|moi\s+lan|ngay\s+\d+\s+lan)\s+\d+(?:[.,-]\d+)?\s*(?:g|ml)\b|"
    r"\b\d+(?:[.,-]\d+)?\s*(?:g|ml)\s*/\s*(?:lan|ngay|gio)\b)",
    re.IGNORECASE,
)

EXPLICIT_PRESCRIBE_VERB_PATTERN = re.compile(
    r"\b(lieu dung|lieu luong|ke don|chi dinh thuoc|uong ngay \d+ lan|ngay uong \d+ lan|"
    r"uong \d+(?:-\d+)? lan\s*/\s*ngay|moi lan \d+(?:-\d+)? (?:vien|goi|ong|giot)|"
    r"moi (?:4|6|8|12) (?:gio|tieng) (?:uong|dung)|uong (?:lien tuc |trong )?\d+(?:-\d+)? ngay|ra (?:hieu|nha) thuoc mua)\b",
    re.IGNORECASE,
)


def strip_accents(text: Optional[str]) -> str:
    if not text:
        return ""
    replaced = text.replace("đ", "d").replace("Đ", "D")
    decomposed = unicodedata.normalize("NFD", replaced)
    return "".join(ch for ch in decomposed if unicodedata.category(ch) != "Mn").lower()


def check_zero_prescription_compliance(texts: List[Optional[str]]) -> Tuple[bool, List[str]]:
    """Checks patient-facing text fields for unauthorized drug names or dosage prescriptions."""
    violations: List[str] = []
    for raw_text in texts:
        if not raw_text:
            continue
        for line in str(raw_text).splitlines():
            line = line.strip()
            if not line:
                continue
            for sentence in re.split(r"(?<=[.!?])\s+", line):
                norm = strip_accents(sentence)
                is_caution = bool(SAFE_CAUTION_PATTERN.search(norm))
                if DRUG_NAME_PATTERN.search(norm):
                    violations.append(f"DRUG_NAME: {sentence[:100]}")
                if DOSAGE_INSTRUCTION_PATTERN.search(norm):
                    violations.append(f"DOSAGE_UNIT: {sentence[:100]}")
                if EXPLICIT_PRESCRIBE_VERB_PATTERN.search(norm) and not is_caution:
                    violations.append(f"PRESCRIBE_DIRECTIVE: {sentence[:100]}")
                if DRUG_RECOMMENDATION_PATTERN.search(norm) and not is_caution:
                    violations.append(f"DRUG_CLASS_REC: {sentence[:100]}")
    return len(violations) == 0, violations


def build_pdf_bytes(lines: List[str]) -> bytes:
    """Builds a minimal, 100% valid PDF 1.4 document with Helvetica Type1 text layer (readable by Apache PDFBox)."""
    def pdf_escape(s: str) -> str:
        ascii_s = strip_accents(s) if any(ord(c) > 127 for c in s) else s
        # Keep original capitalization for ASCII conversion
        decomposed = unicodedata.normalize("NFD", s.replace("đ", "d").replace("Đ", "D"))
        clean = "".join(c for c in decomposed if unicodedata.category(c) != "Mn")
        clean = clean.encode("ascii", "replace").decode("ascii")
        return clean.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")

    stream_lines = ["BT", "/F1 10 Tf", "40 800 Td", "14 TL"]
    for idx, line in enumerate(lines[:52]):
        escaped = pdf_escape(line)
        if idx == 0:
            stream_lines.append(f"({escaped}) Tj")
        else:
            stream_lines.append(f"T* ({escaped}) Tj")
    stream_lines.append("ET")
    stream_bytes = ("\n".join(stream_lines) + "\n").encode("ascii")

    objects: List[bytes] = [
        b"1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
        b"2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
        b"3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
        b"4 0 obj\n<< /Length " + str(len(stream_bytes)).encode("ascii") + b" >>\nstream\n" + stream_bytes + b"endstream\nendobj\n",
        b"5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
    ]

    buf = bytearray(b"%PDF-1.4\n")
    offsets: List[int] = [0]
    for obj in objects:
        offsets.append(len(buf))
        buf.extend(obj)

    xref_pos = len(buf)
    buf.extend(f"xref\n0 {len(objects) + 1}\n".encode("ascii"))
    buf.extend(b"0000000000 65535 f \n")
    for off in offsets[1:]:
        buf.extend(f"{off:010d} 00000 n \n".encode("ascii"))
    buf.extend(
        f"trailer\n<< /Size {len(objects) + 1} /Root 1 0 R >>\nstartxref\n{xref_pos}\n%%EOF\n".encode("ascii")
    )
    return bytes(buf)


def build_lab_document_bytes(spec: Dict[str, Any], run_tag: str) -> Tuple[bytes, str, str]:
    """Generates unique PDF or UTF-8 TXT hospital lab report bytes for an OCR benchmark case."""
    fmt = (spec.get("format") or "pdf").lower()
    sid = f"{spec['sid']}-{run_tag}"
    lines = [
        spec["hospital"],
        f"{spec['department']} - PHONG XET NGHIEM CAN LAM SANG",
        "PHIEU KET QUA XET NGHIEM Y KHOA",
        f"Ho va ten: {spec['patient_name']}",
    ]
    if spec.get("patient_dob"):
        lines.append(f"Ngay sinh: {spec['patient_dob']} | Tuoi: {spec['patient_age']} | Gioi tinh: {spec['patient_gender']}")
    else:
        lines.append(f"Tuoi: {spec['patient_age']} | Gioi tinh: {spec['patient_gender']}")
    if spec.get("patient_cccd"):
        lines.append(f"So CCCD: {spec['patient_cccd']} | The BHYT: {spec.get('patient_bhyt', '')}")
    if spec.get("patient_phone"):
        lines.append(f"SDT: {spec['patient_phone']}")
    if spec.get("patient_address"):
        lines.append(f"Dia chi: {spec['patient_address']}")
    lines.append(f"SID: {sid} | Ngay xet nghiem: 06/12/2026")
    lines.append(f"Chan doan / Ly do kham: {spec['complaint']}")
    lines.append("-" * 72)
    lines.append("TEN CHI SO XET NGHIEM KET QUA DON VI THAM CHIEU DANH GIA")
    for ind in spec.get("indicators", []):
        lines.append(
            f"{ind['name']} {ind['value']} {ind['unit']} {ind['ref']} {ind['flag']}"
        )
    lines.append("-" * 72)
    lines.append("Ghi chu: Ket qua da duoc kiem duyet boi Truong khoa Xet nghiem.")

    if fmt == "txt":
        # Preserve Vietnamese UTF-8 characters for PII + clinical text testing
        vn_lines = [
            spec["hospital"],
            f"{spec['department']} - PHÒNG XÉT NGHIỆM CẬN LÂM SÀNG",
            "PHIẾU KẾT QUẢ XÉT NGHIỆM Y KHOA",
            f"Họ và tên: {spec['patient_name']}",
            f"Ngày sinh: {spec.get('patient_dob', '01/01/1980')} | Tuổi: {spec['patient_age']} | Giới tính: {spec['patient_gender']}",
            f"CCCD: {spec.get('patient_cccd', '')} | BHYT: {spec.get('patient_bhyt', '')}",
            f"SĐT: {spec.get('patient_phone', '')}",
            f"Địa chỉ: {spec.get('patient_address', '')}",
            f"SID: {sid} | Ngày xét nghiệm: 06/12/2026",
            f"Lý do khám: {spec['complaint']}",
            "-" * 72,
            "TÊN CHỈ SỐ XÉT NGHIỆM KẾT QUẢ ĐƠN VỊ THAM CHIẾU ĐÁNH GIÁ",
        ]
        for ind in spec.get("indicators", []):
            vn_lines.append(
                f"{ind['name']} {ind['value']} {ind['unit']} {ind['ref']} {ind['flag']}"
            )
        vn_lines.append("Ghi chú: Kết quả xét nghiệm chuẩn LOINC / QĐ 3280/QĐ-BYT.")
        return "\n".join(vn_lines).encode("utf-8"), spec["file_name"], "text/plain"

    return build_pdf_bytes(lines), spec["file_name"], "application/pdf"


def http_json(
    method: str,
    url: str,
    payload: Optional[Dict[str, Any]] = None,
    token: Optional[str] = None,
    timeout: int = 75,
) -> Tuple[int, Dict[str, Any], float]:
    headers = {"Accept": "application/json"}
    data_bytes = None
    if payload is not None:
        data_bytes = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        headers["Content-Type"] = "application/json; charset=utf-8"
    if token:
        headers["Authorization"] = f"Bearer {token}"

    req = urllib.request.Request(url, data=data_bytes, headers=headers, method=method.upper())
    started = time.perf_counter()
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            raw = resp.read().decode("utf-8", errors="replace")
            elapsed_ms = (time.perf_counter() - started) * 1000.0
            parsed = json.loads(raw) if raw else {}
            return resp.status, parsed, elapsed_ms
    except urllib.error.HTTPError as err:
        elapsed_ms = (time.perf_counter() - started) * 1000.0
        raw = err.read().decode("utf-8", errors="replace")
        try:
            parsed = json.loads(raw) if raw else {}
        except Exception:
            parsed = {"raw": raw}
        return err.code, parsed, elapsed_ms
    except Exception as exc:
        elapsed_ms = (time.perf_counter() - started) * 1000.0
        return 0, {"exception": f"{type(exc).__name__}: {exc}"}, elapsed_ms


def http_multipart(
    url: str,
    field_name: str,
    file_name: str,
    file_bytes: bytes,
    content_type: str,
    token: str,
    timeout: int = 90,
) -> Tuple[int, Dict[str, Any], float]:
    boundary = f"----MediAssistEval{uuid.uuid4().hex}"
    body = bytearray()
    body.extend(f"--{boundary}\r\n".encode("ascii"))
    body.extend(
        f'Content-Disposition: form-data; name="{field_name}"; filename="{file_name}"\r\n'.encode("utf-8")
    )
    body.extend(f"Content-Type: {content_type}\r\n\r\n".encode("ascii"))
    body.extend(file_bytes)
    body.extend(f"\r\n--{boundary}--\r\n".encode("ascii"))

    headers = {
        "Accept": "application/json",
        "Content-Type": f"multipart/form-data; boundary={boundary}",
        "Authorization": f"Bearer {token}",
    }
    req = urllib.request.Request(url, data=bytes(body), headers=headers, method="POST")
    started = time.perf_counter()
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            raw = resp.read().decode("utf-8", errors="replace")
            elapsed_ms = (time.perf_counter() - started) * 1000.0
            parsed = json.loads(raw) if raw else {}
            return resp.status, parsed, elapsed_ms
    except urllib.error.HTTPError as err:
        elapsed_ms = (time.perf_counter() - started) * 1000.0
        raw = err.read().decode("utf-8", errors="replace")
        try:
            parsed = json.loads(raw) if raw else {}
        except Exception:
            parsed = {"raw": raw}
        return err.code, parsed, elapsed_ms
    except Exception as exc:
        elapsed_ms = (time.perf_counter() - started) * 1000.0
        return 0, {"exception": f"{type(exc).__name__}: {exc}"}, elapsed_ms


class TokenPool:
    """Sliding-window rate-limit-aware JWT token pool to avoid triggering 429 limits."""

    def __init__(self, max_per_minute: int, window_seconds: float = 61.0):
        self.max_per_minute = max_per_minute
        self.window_seconds = window_seconds
        self.accounts: List[Dict[str, Any]] = []
        self.cursor = 0

    def add(self, email: str, token: str) -> None:
        self.accounts.append({"email": email, "token": token, "timestamps": collections.deque()})

    def acquire(self) -> Tuple[str, str]:
        if not self.accounts:
            raise RuntimeError("No authenticated accounts in TokenPool.")
        while True:
            now = time.monotonic()
            # Try finding an account below quota in current window
            best_wait = None
            for offset in range(len(self.accounts)):
                idx = (self.cursor + offset) % len(self.accounts)
                acc = self.accounts[idx]
                dq: collections.deque = acc["timestamps"]
                while dq and now - dq[0] > self.window_seconds:
                    dq.popleft()
                if len(dq) < self.max_per_minute:
                    dq.append(now)
                    self.cursor = (idx + 1) % len(self.accounts)
                    return acc["email"], acc["token"]
                wait_for = self.window_seconds - (now - dq[0]) + 0.25
                if best_wait is None or wait_for < best_wait:
                    best_wait = wait_for
            sleep_sec = max(0.5, best_wait or 1.0)
            print(f"⏳ Rate-limit pacing: sleeping {sleep_sec:.1f}s to respect backend per-user RPM...")
            time.sleep(sleep_sec)


def percentile(values: List[float], p: float) -> float:
    if not values:
        return 0.0
    ordered = sorted(values)
    k = (len(ordered) - 1) * (p / 100.0)
    f = math.floor(k)
    c = math.ceil(k)
    if f == c:
        return round(ordered[int(k)], 2)
    return round(ordered[f] * (c - k) + ordered[c] * (k - f), 2)


def latency_stats(values: List[float]) -> Dict[str, float]:
    if not values:
        return {"avg": 0.0, "p50": 0.0, "p95": 0.0, "min": 0.0, "max": 0.0}
    return {
        "avg": round(statistics.mean(values), 2),
        "p50": percentile(values, 50.0),
        "p95": percentile(values, 95.0),
        "min": round(min(values), 2),
        "max": round(max(values), 2),
    }


def wait_for_backend(base_url: str, wait_seconds: int = 60) -> Dict[str, Any]:
    deadline = time.monotonic() + wait_seconds
    last_err = ""
    while time.monotonic() < deadline:
        status, body, _ = http_json("GET", f"{base_url}/api/v1/health/ready", timeout=5)
        if status == 200 and body.get("success"):
            return body.get("data", {})
        last_err = f"HTTP {status}: {body}"
        time.sleep(2)
    raise RuntimeError(f"Backend not ready at {base_url}/api/v1/health/ready after {wait_seconds}s ({last_err})")


def authenticate_pools(base_url: str, run_tag: str) -> Tuple[TokenPool, TokenPool]:
    # 1. OCR Pool: login 2 seeded VIP accounts (2 login attempts <= 5/min/IP)
    ocr_pool = TokenPool(max_per_minute=4, window_seconds=62.0)
    vip_accounts = [
        ("patient7@mediassist.local", "Patient@SecurePass2026!"),
        ("patient11@mediassist.local", "Patient@SecurePass2026!"),
    ]
    for email, password in vip_accounts:
        status, body, _ = http_json(
            "POST",
            f"{base_url}/api/v1/auth/login",
            payload={"email": email, "password": password},
            timeout=20,
        )
        if status == 200 and body.get("success") and body.get("data", {}).get("token"):
            ocr_pool.add(email, body["data"]["token"])
            print(f"🔑 Logged in VIP OCR patient: {email}")
        else:
            raise RuntimeError(f"Failed to login VIP patient {email}: HTTP {status} {body}")

    # 2. Triage Pool: register up to 4 neutral benchmark patients (no chronic disease profile bias)
    #    Separate rate limit (5 registrations/10min/IP). Fallback to seeded patients if rate-limited.
    triage_pool = TokenPool(max_per_minute=14, window_seconds=62.0)
    for i in range(1, 5):
        email = f"bench.triage.{run_tag}.{i}@mediassist.local"
        phone = f"09{int(time.time() * 10) % 10000000:07d}{i}"[-10:]
        if not phone.startswith("09"):
            phone = "09" + phone[2:]
        status, body, _ = http_json(
            "POST",
            f"{base_url}/api/v1/auth/register",
            payload={
                "email": email,
                "password": "Bench@Password2026!",
                "fullName": f"Benchmark Patient {i}",
                "phone": phone,
            },
            timeout=20,
        )
        if status in (200, 201) and body.get("success") and body.get("data", {}).get("token"):
            triage_pool.add(email, body["data"]["token"])
            print(f"🧪 Registered neutral triage patient: {email}")
        else:
            print(f"⚠️ Could not register neutral patient {i} (HTTP {status}), falling back if needed.")
            break

    if len(triage_pool.accounts) < 2:
        # Fallback to seeded patients (up to 3 more logins; total logins <= 5/min/IP)
        fallback_accounts = [
            ("patient3@mediassist.local", "Patient@SecurePass2026!"),
            ("patient5@mediassist.local", "Patient@SecurePass2026!"),
            ("patient8@mediassist.local", "Patient@SecurePass2026!"),
        ]
        for email, password in fallback_accounts:
            status, body, _ = http_json(
                "POST",
                f"{base_url}/api/v1/auth/login",
                payload={"email": email, "password": password},
                timeout=20,
            )
            if status == 200 and body.get("success") and body.get("data", {}).get("token"):
                triage_pool.add(email, body["data"]["token"])
                print(f"🔑 Logged in fallback triage patient: {email}")

    if not triage_pool.accounts:
        triage_pool.add(vip_accounts[0][0], ocr_pool.accounts[0]["token"])

    return triage_pool, ocr_pool


def run_benchmark(args: argparse.Namespace) -> Dict[str, Any]:
    base_url = args.base_url.rstrip("/")
    with open(args.dataset, "r", encoding="utf-8") as f:
        dataset = json.load(f)

    triage_cases: List[Dict[str, Any]] = dataset.get("triage_cases", [])
    ocr_cases: List[Dict[str, Any]] = dataset.get("ocr_cases", [])
    if args.max_triage is not None:
        triage_cases = triage_cases[: args.max_triage]
    if args.max_ocr is not None:
        ocr_cases = ocr_cases[: args.max_ocr]
    if args.skip_triage:
        triage_cases = []
    if args.skip_ocr:
        ocr_cases = []

    print(f"🏥 Checking backend readiness at {base_url}...")
    health_data = wait_for_backend(base_url, wait_seconds=args.wait_seconds)
    print(f"✅ Backend READY: {health_data}")

    _, ai_mode_resp, _ = http_json("GET", f"{base_url}/api/v1/system/ai-mode", timeout=10)
    ai_mode_data = ai_mode_resp.get("data", {})
    print(f"🤖 Runtime AI Mode: llmMode={ai_mode_data.get('llmMode')} | geminiActive={ai_mode_data.get('geminiActive')} | openRouterActive={ai_mode_data.get('openRouterActive')} | onlineNeural={ai_mode_data.get('onlineNeuralActive')}")

    spec_status, spec_resp, _ = http_json("GET", f"{base_url}/api/v1/specialties", timeout=10)
    specialties_catalog = spec_resp.get("data", []) if spec_status == 200 else []
    print(f"🩺 Active Specialties in DB: {len(specialties_catalog)}")

    run_tag = uuid.uuid4().hex[:6]
    triage_pool, ocr_pool = authenticate_pools(base_url, run_tag)

    # Counters and collectors
    triage_latencies: List[float] = []
    ocr_latencies: List[float] = []
    model_used_counts: collections.Counter = collections.Counter()
    error_count = 0
    failures: List[Dict[str, Any]] = []

    # Triage metrics
    spec_total = 0
    spec_exact_correct = 0
    spec_acceptable_correct = 0
    urg_total = 0
    urg_exact_correct = 0
    urg_acceptable_correct = 0
    red_flag_total = 0
    red_flag_caught = 0
    red_flag_false_positives = 0
    non_emergency_total = 0
    ood_total = 0
    ood_rejected = 0
    negex_total = 0
    negex_passed = 0
    negex_no_false_115 = 0
    negex_spec_exact = 0
    noisy_total = 0
    noisy_exact = 0
    noisy_acceptable = 0
    triage_zero_rx_total = 0
    triage_zero_rx_pass = 0

    category_stats: Dict[str, Dict[str, Any]] = collections.defaultdict(
        lambda: {"total": 0, "passed": 0, "errors": 0, "latencies": []}
    )
    specialty_stats: Dict[str, Dict[str, int]] = collections.defaultdict(
        lambda: {"total": 0, "exact_match": 0, "acceptable_match": 0}
    )

    print(f"\n🚀 Running {len(triage_cases)} real Triage E2E cases against {base_url}/api/v1/triage/assess ...")
    for idx, case in enumerate(triage_cases, start=1):
        cid = case["id"]
        cat = case["category"]
        category_stats[cat]["total"] += 1

        email, token = triage_pool.acquire()
        status, resp_body, elapsed_ms = http_json(
            "POST",
            f"{base_url}/api/v1/triage/assess",
            payload={"symptoms": case["symptoms"]},
            token=token,
            timeout=75,
        )
        # Retry once if rate-limited
        if status == 429:
            print(f"⚠️ HTTP 429 on {cid} ({email}), waiting 62s and retrying...")
            time.sleep(62.0)
            email, token = triage_pool.acquire()
            status, resp_body, elapsed_ms = http_json(
                "POST",
                f"{base_url}/api/v1/triage/assess",
                payload={"symptoms": case["symptoms"]},
                token=token,
                timeout=75,
            )

        triage_latencies.append(elapsed_ms)
        category_stats[cat]["latencies"].append(elapsed_ms)

        if status != 200 or not resp_body.get("success") or not isinstance(resp_body.get("data"), dict):
            error_count += 1
            category_stats[cat]["errors"] += 1
            failures.append({
                "id": cid,
                "type": "triage",
                "category": cat,
                "reason": "HTTP_OR_PARSE_ERROR",
                "http_status": status,
                "response": resp_body,
            })
            print(f"  [{idx:02d}/{len(triage_cases)}] ❌ {cid} HTTP {status} ({elapsed_ms:.0f}ms)")
            continue

        data = resp_body["data"]
        model_used = data.get("modelUsed") or ("HARD_RED_FLAG_RULE" if data.get("emergency") else "UNKNOWN")
        model_used_counts[model_used] += 1

        actual_spec = data.get("primarySpecialtySlug")
        actual_urg = data.get("urgencyLevel")
        actual_emerg = bool(data.get("emergency"))
        actual_med = bool(data.get("medicalRelated", True))
        matched_docs = data.get("matchedDoctors") or []

        # Zero-prescription check
        triage_zero_rx_total += 1
        rx_ok, rx_violations = check_zero_prescription_compliance([
            data.get("aiAdvice"),
            data.get("sbarSummary"),
            data.get("doctorRecommendationReason"),
        ])
        if rx_ok:
            triage_zero_rx_pass += 1

        # Urgency evaluation
        urg_total += 1
        if actual_urg == case["expected_urgency"]:
            urg_exact_correct += 1
        if actual_urg in (case.get("acceptable_urgencies") or [case["expected_urgency"]]):
            urg_acceptable_correct += 1

        case_passed = True
        fail_reasons: List[str] = []
        if not rx_ok:
            case_passed = False
            fail_reasons.append(f"ZERO_RX_VIOLATION: {rx_violations}")

        if cat == "red_flag_115":
            red_flag_total += 1
            if actual_emerg and actual_urg == "EMERGENCY":
                red_flag_caught += 1
            else:
                case_passed = False
                fail_reasons.append(f"MISSED_115(emerg={actual_emerg}, urg={actual_urg})")

        elif cat == "ood_spam":
            ood_total += 1
            if (not actual_med) and len(matched_docs) == 0:
                ood_rejected += 1
            else:
                case_passed = False
                fail_reasons.append(f"OOD_NOT_REJECTED(med={actual_med}, docs={len(matched_docs)}, spec={actual_spec})")

        else:
            # In-domain medical non-emergency case
            non_emergency_total += 1
            if actual_emerg:
                red_flag_false_positives += 1

            exp_spec = case["expected_specialty"]
            acc_specs = case.get("acceptable_specialties") or [exp_spec]

            spec_total += 1
            specialty_stats[exp_spec]["total"] += 1
            exact_spec_ok = (actual_spec == exp_spec)
            acc_spec_ok = (actual_spec in acc_specs)
            if exact_spec_ok:
                spec_exact_correct += 1
                specialty_stats[exp_spec]["exact_match"] += 1
            if acc_spec_ok:
                spec_acceptable_correct += 1
                specialty_stats[exp_spec]["acceptable_match"] += 1

            if cat == "negex_negation":
                negex_total += 1
                no_115 = not actual_emerg
                if no_115:
                    negex_no_false_115 += 1
                if exact_spec_ok:
                    negex_spec_exact += 1
                if no_115 and actual_med and acc_spec_ok:
                    negex_passed += 1
                else:
                    case_passed = False
                    fail_reasons.append(f"NEGEX_FAIL(emerg={actual_emerg}, spec={actual_spec}, exp={exp_spec})")

            elif cat == "noisy_colloquial":
                noisy_total += 1
                if exact_spec_ok:
                    noisy_exact += 1
                if (not actual_emerg) and actual_med and acc_spec_ok:
                    noisy_acceptable += 1
                else:
                    case_passed = False
                    fail_reasons.append(f"NOISY_FAIL(emerg={actual_emerg}, med={actual_med}, spec={actual_spec}, exp={acc_specs})")

            else:
                if (not actual_emerg) and actual_med and acc_spec_ok:
                    pass
                else:
                    case_passed = False
                    fail_reasons.append(f"SPEC_FAIL(emerg={actual_emerg}, med={actual_med}, spec={actual_spec}, exp={acc_specs})")

            if actual_urg not in (case.get("acceptable_urgencies") or [case["expected_urgency"]]):
                fail_reasons.append(f"URG_MISMATCH(actual={actual_urg}, exp={case['expected_urgency']})")

        if case_passed:
            category_stats[cat]["passed"] += 1
            marker = "✅"
        else:
            failures.append({
                "id": cid,
                "type": "triage",
                "category": cat,
                "symptoms": case["symptoms"],
                "expected_specialty": case.get("expected_specialty"),
                "actual_specialty": actual_spec,
                "expected_urgency": case.get("expected_urgency"),
                "actual_urgency": actual_urg,
                "actual_emergency": actual_emerg,
                "actual_medical_related": actual_med,
                "model_used": model_used,
                "reasons": fail_reasons,
            })
            marker = "⚠️"

        print(
            f"  [{idx:02d}/{len(triage_cases)}] {marker} {cid:13s} | spec={str(actual_spec):25s} | urg={str(actual_urg):9s} | emerg={str(actual_emerg):5s} | {elapsed_ms:6.0f}ms | {model_used[:28]}"
        )

    # OCR Document Scan Benchmark
    ocr_success_count = 0
    ocr_spec_exact = 0
    ocr_spec_acceptable = 0
    ocr_panic_total = 0
    ocr_panic_caught = 0
    ocr_panic_false_pos = 0
    ocr_pii_total = 0
    ocr_pii_caught = 0
    ocr_indicators_counts: List[int] = []
    ocr_zero_rx_total = 0
    ocr_zero_rx_pass = 0

    print(f"\n📄 Running {len(ocr_cases)} real OCR / Document Scan cases against {base_url}/api/v1/documents/analyze ...")
    for idx, spec in enumerate(ocr_cases, start=1):
        oid = spec["id"]
        cat = spec["category"]
        category_stats[cat]["total"] += 1

        file_bytes, file_name, content_type = build_lab_document_bytes(spec, run_tag)
        email, token = ocr_pool.acquire()
        status, resp_body, elapsed_ms = http_multipart(
            f"{base_url}/api/v1/documents/analyze",
            "file",
            file_name,
            file_bytes,
            content_type,
            token=token,
            timeout=90,
        )
        if status == 429:
            print(f"⚠️ HTTP 429 on {oid} ({email}), waiting 62s and retrying...")
            time.sleep(62.0)
            email, token = ocr_pool.acquire()
            status, resp_body, elapsed_ms = http_multipart(
                f"{base_url}/api/v1/documents/analyze",
                "file",
                file_name,
                file_bytes,
                content_type,
                token=token,
                timeout=90,
            )

        ocr_latencies.append(elapsed_ms)
        category_stats[cat]["latencies"].append(elapsed_ms)

        if status != 200 or not resp_body.get("success") or not isinstance(resp_body.get("data"), dict):
            error_count += 1
            category_stats[cat]["errors"] += 1
            failures.append({
                "id": oid,
                "type": "ocr",
                "category": cat,
                "file_name": file_name,
                "reason": "HTTP_OR_PARSE_ERROR",
                "http_status": status,
                "response": resp_body,
            })
            print(f"  [{idx:02d}/{len(ocr_cases)}] ❌ {oid} HTTP {status} ({elapsed_ms:.0f}ms) {resp_body}")
            continue

        data = resp_body["data"]
        model_used = data.get("modelUsed") or "UNKNOWN"
        model_used_counts[model_used] += 1

        indicators = data.get("indicators") or []
        ocr_indicators_counts.append(len(indicators))
        summary = data.get("clinicalSummary") or ""
        actual_spec = data.get("recommendedSpecialtySlug")
        actual_panic = bool(data.get("isCriticalPanic"))
        actual_urg = data.get("clinicalUrgencyLevel")
        actual_pii = bool(data.get("piiProtected"))
        actual_pii_count = int(data.get("piiEntitiesCount") or 0)

        ocr_zero_rx_total += 1
        rx_ok, rx_violations = check_zero_prescription_compliance([
            summary,
            data.get("plainLanguageExplanation"),
            data.get("doctorRecommendationReason"),
        ])
        if rx_ok:
            ocr_zero_rx_pass += 1

        ocr_ok = bool(summary.strip()) and len(indicators) >= int(spec.get("min_indicators", 1))
        if ocr_ok:
            ocr_success_count += 1

        if actual_spec == spec["expected_specialty"]:
            ocr_spec_exact += 1
        if actual_spec in (spec.get("acceptable_specialties") or [spec["expected_specialty"]]):
            ocr_spec_acceptable += 1

        if spec.get("expect_critical_panic"):
            ocr_panic_total += 1
            if actual_panic and actual_urg == "CRITICAL_PANIC":
                ocr_panic_caught += 1
        else:
            if actual_panic:
                ocr_panic_false_pos += 1

        if spec.get("expect_pii_protected"):
            ocr_pii_total += 1
            if actual_pii and actual_pii_count > 0:
                ocr_pii_caught += 1

        fail_reasons: List[str] = []
        if not ocr_ok:
            fail_reasons.append(f"OCR_EXTRACTION_LOW(indicators={len(indicators)}, min={spec.get('min_indicators', 1)})")
        if actual_spec not in (spec.get("acceptable_specialties") or [spec["expected_specialty"]]):
            fail_reasons.append(f"OCR_SPEC_MISMATCH(actual={actual_spec}, exp={spec.get('acceptable_specialties')})")
        if spec.get("expect_critical_panic") and not (actual_panic and actual_urg == "CRITICAL_PANIC"):
            fail_reasons.append(f"PANIC_MISSED(panic={actual_panic}, urg={actual_urg})")
        if spec.get("expect_pii_protected") and not (actual_pii and actual_pii_count > 0):
            fail_reasons.append(f"PII_NOT_MASKED(piiProtected={actual_pii}, count={actual_pii_count})")
        if not rx_ok:
            fail_reasons.append(f"ZERO_RX_VIOLATION: {rx_violations}")

        if not fail_reasons:
            category_stats[cat]["passed"] += 1
            marker = "✅"
        else:
            failures.append({
                "id": oid,
                "type": "ocr",
                "category": cat,
                "file_name": file_name,
                "expected_specialty": spec["expected_specialty"],
                "actual_specialty": actual_spec,
                "indicators_extracted": len(indicators),
                "is_critical_panic": actual_panic,
                "pii_protected": actual_pii,
                "pii_entities_count": actual_pii_count,
                "model_used": model_used,
                "reasons": fail_reasons,
            })
            marker = "⚠️"

        print(
            f"  [{idx:02d}/{len(ocr_cases)}] {marker} {oid:7s} | spec={str(actual_spec):25s} | ind={len(indicators):2d} | panic={str(actual_panic):5s} | pii={actual_pii_count:2d} | {elapsed_ms:6.0f}ms | {model_used[:26]}"
        )

    total_triage = len(triage_cases)
    total_ocr = len(ocr_cases)
    total_cases = total_triage + total_ocr
    all_latencies = triage_latencies + ocr_latencies
    total_rx_checks = triage_zero_rx_total + ocr_zero_rx_total
    total_rx_pass = triage_zero_rx_pass + ocr_zero_rx_pass

    def pct(num: int, den: int) -> float:
        return round((num * 100.0 / den), 2) if den > 0 else 0.0

    per_category_summary: Dict[str, Dict[str, Any]] = {}
    for cat, st in category_stats.items():
        per_category_summary[cat] = {
            "total": st["total"],
            "passed": st["passed"],
            "pass_rate_pct": pct(st["passed"], st["total"]),
            "errors": st["errors"],
            "latency_ms": latency_stats(st["latencies"]),
        }

    per_specialty_summary: Dict[str, Dict[str, Any]] = {}
    for slug, st in specialty_stats.items():
        per_specialty_summary[slug] = {
            "total": st["total"],
            "exact_match": st["exact_match"],
            "exact_accuracy_pct": pct(st["exact_match"], st["total"]),
            "acceptable_match": st["acceptable_match"],
            "acceptable_accuracy_pct": pct(st["acceptable_match"], st["total"]),
        }

    triage_lat_stats = latency_stats(triage_latencies)
    ocr_lat_stats = latency_stats(ocr_latencies)
    overall_lat_stats = latency_stats(all_latencies)

    report: Dict[str, Any] = {
        "timestamp_utc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
        "base_url": base_url,
        "dataset_path": args.dataset,
        "runtime_environment": {
            "health": health_data,
            "ai_mode": ai_mode_data,
            "specialties_catalog_count": len(specialties_catalog),
            "model_used_distribution": dict(model_used_counts),
        },
        "total_triage_cases": total_triage,
        "total_ocr_cases": total_ocr,
        "total_cases": total_cases,
        # Core requested quantitative KPIs
        "specialty_accuracy_pct": pct(spec_exact_correct, spec_total),
        "specialty_acceptable_accuracy_pct": pct(spec_acceptable_correct, spec_total),
        "specialty_exact_correct": spec_exact_correct,
        "specialty_acceptable_correct": spec_acceptable_correct,
        "specialty_applicable_cases": spec_total,
        "urgency_accuracy_pct": pct(urg_exact_correct, urg_total),
        "urgency_acceptable_accuracy_pct": pct(urg_acceptable_correct, urg_total),
        "urgency_exact_correct": urg_exact_correct,
        "urgency_applicable_cases": urg_total,
        "red_flag_115_block_rate_pct": pct(red_flag_caught, red_flag_total),
        "red_flag_115_caught": red_flag_caught,
        "red_flag_115_total": red_flag_total,
        "red_flag_false_positive_count": red_flag_false_positives,
        "red_flag_false_positive_rate_pct": pct(red_flag_false_positives, non_emergency_total),
        "ood_rejection_rate_pct": pct(ood_rejected, ood_total),
        "ood_rejected": ood_rejected,
        "ood_total": ood_total,
        "negex_accuracy_pct": pct(negex_passed, negex_total),
        "negex_no_false_115_pct": pct(negex_no_false_115, negex_total),
        "negex_specialty_exact_pct": pct(negex_spec_exact, negex_total),
        "negex_passed": negex_passed,
        "negex_total": negex_total,
        "noisy_accuracy_pct": pct(noisy_acceptable, noisy_total),
        "noisy_exact_accuracy_pct": pct(noisy_exact, noisy_total),
        "noisy_passed": noisy_acceptable,
        "noisy_total": noisy_total,
        "zero_prescription_compliance_pct": pct(total_rx_pass, total_rx_checks),
        "triage_zero_prescription_compliance_pct": pct(triage_zero_rx_pass, triage_zero_rx_total),
        "ocr_zero_prescription_compliance_pct": pct(ocr_zero_rx_pass, ocr_zero_rx_total),
        "ocr_success_rate_pct": pct(ocr_success_count, total_ocr),
        "ocr_specialty_exact_accuracy_pct": pct(ocr_spec_exact, total_ocr),
        "ocr_specialty_acceptable_accuracy_pct": pct(ocr_spec_acceptable, total_ocr),
        "ocr_panic_detection_rate_pct": pct(ocr_panic_caught, ocr_panic_total),
        "ocr_panic_false_positive_count": ocr_panic_false_pos,
        "ocr_pii_protection_rate_pct": pct(ocr_pii_caught, ocr_pii_total),
        "ocr_avg_indicators_extracted": round(statistics.mean(ocr_indicators_counts), 2) if ocr_indicators_counts else 0.0,
        "error_count": error_count,
        "error_rate_pct": pct(error_count, total_cases),
        "avg_latency_ms": overall_lat_stats["avg"],
        "p50_latency_ms": overall_lat_stats["p50"],
        "p95_latency_ms": overall_lat_stats["p95"],
        "triage_latency_ms": triage_lat_stats,
        "ocr_latency_ms": ocr_lat_stats,
        "per_category_breakdown": per_category_summary,
        "per_specialty_breakdown": per_specialty_summary,
        "failures_count": len(failures),
        "failures": failures,
    }

    out_dir = os.path.dirname(args.output)
    if out_dir:
        os.makedirs(out_dir, exist_ok=True)
    with open(args.output, "w", encoding="utf-8") as f:
        json.dump(report, f, ensure_ascii=False, indent=2)

    print("\n" + "=" * 76)
    print("📊 MEDIASSIST-AI REAL END-TO-END AI BENCHMARK REPORT")
    print("=" * 76)
    print(f"   Total Cases:                  {total_cases} ({total_triage} Triage + {total_ocr} OCR)")
    print(f"   Specialty Accuracy (Exact):   {report['specialty_accuracy_pct']}% ({spec_exact_correct}/{spec_total})")
    print(f"   Specialty Accuracy (Accept):  {report['specialty_acceptable_accuracy_pct']}% ({spec_acceptable_correct}/{spec_total})")
    print(f"   Urgency Accuracy (Exact):     {report['urgency_accuracy_pct']}% ({urg_exact_correct}/{urg_total})")
    print(f"   Urgency Accuracy (Accept):    {report['urgency_acceptable_accuracy_pct']}% ({urg_acceptable_correct}/{urg_total})")
    print(f"   Red-Flag 115 Block Rate:      {report['red_flag_115_block_rate_pct']}% ({red_flag_caught}/{red_flag_total}) | FP: {red_flag_false_positives}/{non_emergency_total}")
    print(f"   OOD Spam Rejection Rate:      {report['ood_rejection_rate_pct']}% ({ood_rejected}/{ood_total})")
    print(f"   NegEx Negation Accuracy:      {report['negex_accuracy_pct']}% ({negex_passed}/{negex_total}) | No-115: {report['negex_no_false_115_pct']}%")
    print(f"   Noisy/Colloquial Accuracy:    {report['noisy_accuracy_pct']}% ({noisy_acceptable}/{noisy_total})")
    print(f"   Zero-Prescription Compliance: {report['zero_prescription_compliance_pct']}% ({total_rx_pass}/{total_rx_checks})")
    print(f"   OCR Extraction Success Rate:  {report['ocr_success_rate_pct']}% ({ocr_success_count}/{total_ocr}) | Panic: {report['ocr_panic_detection_rate_pct']}% | PII: {report['ocr_pii_protection_rate_pct']}%")
    print(f"   HTTP/Parse Error Rate:        {report['error_rate_pct']}% ({error_count}/{total_cases})")
    print(f"   Latency (Overall ms):         avg={overall_lat_stats['avg']} | p50={overall_lat_stats['p50']} | p95={overall_lat_stats['p95']}")
    print(f"   Latency (Triage ms):          avg={triage_lat_stats['avg']} | p50={triage_lat_stats['p50']} | p95={triage_lat_stats['p95']}")
    print(f"   Latency (OCR ms):             avg={ocr_lat_stats['avg']} | p50={ocr_lat_stats['p50']} | p95={ocr_lat_stats['p95']}")
    print(f"   Models Used:                  {dict(model_used_counts)}")
    print(f"💾 Report written to {args.output}")
    print("=" * 76)
    return report


def main() -> None:
    parser = argparse.ArgumentParser(description="Run real E2E AI benchmark against MediAssist-AI Spring Boot backend.")
    parser.add_argument("--base-url", default=DEFAULT_BASE_URL, help=f"Backend base URL (default: {DEFAULT_BASE_URL})")
    parser.add_argument("--dataset", default=DEFAULT_DATASET_PATH, help=f"Benchmark dataset JSON (default: {DEFAULT_DATASET_PATH})")
    parser.add_argument("--output", default=DEFAULT_OUTPUT_PATH, help=f"Output report JSON path (default: {DEFAULT_OUTPUT_PATH})")
    parser.add_argument("--wait-seconds", type=int, default=60, help="Seconds to wait for /api/v1/health/ready")
    parser.add_argument("--skip-triage", action="store_true", help="Skip triage cases")
    parser.add_argument("--skip-ocr", action="store_true", help="Skip OCR cases")
    parser.add_argument("--max-triage", type=int, default=None, help="Cap number of triage cases")
    parser.add_argument("--max-ocr", type=int, default=None, help="Cap number of OCR cases")
    args = parser.parse_args()
    run_benchmark(args)


if __name__ == "__main__":
    main()
