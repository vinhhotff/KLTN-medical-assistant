"""
Meddies Clinical Dataset Extractor & Full Parquet Streamer.
Reads the complete 150,000 Vietnamese patient personas from Hugging Face
'Meddies/meddies-persona-vie' via Parquet (datasets / pyarrow) instead of
paginated REST limits, and also supports Meddies/meddies-pii.
"""

import argparse
import collections
import json
import os
import sys
import time
from typing import Any, Dict, Iterable, Iterator, List, Optional
import requests

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "../..")))

from scripts.meddies_pipeline.icd10_specialty_mapper import resolve_primary_specialty

sys.stdout.reconfigure(encoding="utf-8")

HF_DATASET_PARQUET_API = "https://huggingface.co/api/datasets/Meddies/meddies-persona-vie/parquet"
HF_DATASET_ROWS_URL = "https://datasets-server.huggingface.co/rows"
DEFAULT_FULL_JSONL = "data/meddies/persona_full_150k_vietnamese.jsonl"
DEFAULT_STATS_JSON = "data/meddies/persona_150k_stats.json"
DEFAULT_BENCHMARK_JSON = "data/meddies/persona_benchmark_vietnamese.json"


def _safe_list(val: Any) -> List[Any]:
    if val is None:
        return []
    if isinstance(val, list):
        return val
    try:
        return list(val)
    except TypeError:
        return []


def fetch_pii_batch(offset: int = 0, limit: int = 50) -> List[Dict[str, Any]]:
    """Fetches a batch of Vietnamese hospital documents from Meddies/meddies-pii."""
    params = {
        "dataset": "Meddies/meddies-pii",
        "config": "vietnamese",
        "split": "train",
        "offset": offset,
        "limit": limit,
    }
    headers = {"User-Agent": "MediAssist-AI-PII-Guardrail/1.0"}
    resp = requests.get(HF_DATASET_ROWS_URL, params=params, headers=headers, timeout=25)
    resp.raise_for_status()
    data = resp.json()
    return [item["row"] for item in data.get("rows", [])]


def process_persona_record(raw_row: Dict[str, Any], record_idx: int) -> Dict[str, Any]:
    """Extracts clinical fields and computes ground-truth specialty from ICD-10."""
    demographics = raw_row.get("demographics") or {}
    medical_history = raw_row.get("medical_history") or {}
    llm_fields = raw_row.get("llm_fields") or {}

    age = demographics.get("age")
    gender = demographics.get("gender") or ""
    occupation = demographics.get("occupation") or ""
    location = demographics.get("location") or ""

    chronic_conditions = _safe_list(medical_history.get("chronic_conditions"))
    allergies = _safe_list(medical_history.get("allergies"))
    medications = _safe_list(medical_history.get("current_medications"))

    chief_complaint = str(llm_fields.get("chief_complaint") or "").strip()
    patient_narrative = str(llm_fields.get("patient_narrative") or "").strip()

    raw_symptoms = _safe_list(llm_fields.get("presenting_symptoms"))
    symptom_names: List[str] = []
    for s in raw_symptoms:
        if isinstance(s, dict) and s.get("symptom_name"):
            symptom_names.append(str(s["symptom_name"]).strip())
        elif isinstance(s, str) and s.strip():
            symptom_names.append(s.strip())

    specialty_slug, specialty_name = resolve_primary_specialty(chronic_conditions, age=age)

    clinical_query = chief_complaint
    if symptom_names:
        clinical_query += (". Triệu chứng kèm theo: " if clinical_query else "Triệu chứng: ") + ", ".join(symptom_names)

    return {
        "id": f"meddies-persona-{record_idx:06d}",
        "age": age,
        "gender": gender,
        "occupation": occupation,
        "location": location,
        "chronic_conditions": chronic_conditions,
        "allergies": allergies,
        "current_medications": medications,
        "chief_complaint": chief_complaint,
        "presenting_symptoms": symptom_names,
        "patient_narrative": patient_narrative,
        "clinical_query": clinical_query,
        "ground_truth_specialty_slug": specialty_slug,
        "ground_truth_specialty_name": specialty_name,
    }


def _download_parquet_shards(parquet_dir: str) -> List[str]:
    """Downloads official Hugging Face Parquet shards into parquet_dir with resume-safe .part writes."""
    os.makedirs(parquet_dir, exist_ok=True)
    resp = requests.get(HF_DATASET_PARQUET_API, timeout=30)
    resp.raise_for_status()
    payload = resp.json()
    shard_urls: List[str] = payload.get("default", {}).get("train", [])
    if not shard_urls:
        raise RuntimeError(f"No Parquet shard URLs returned from {HF_DATASET_PARQUET_API}")

    local_paths: List[str] = []
    for idx, url in enumerate(shard_urls):
        shard_path = os.path.join(parquet_dir, f"{idx}.parquet")
        if os.path.exists(shard_path) and os.path.getsize(shard_path) > 1_000_000:
            print(f"   ✅ Using cached Parquet shard: {shard_path} ({os.path.getsize(shard_path) / 1e6:.1f} MB)")
            local_paths.append(shard_path)
            continue

        tmp_path = shard_path + ".part"
        print(f"   ⬇️ Downloading Parquet shard {idx + 1}/{len(shard_urls)}: {url}")
        with requests.get(url, stream=True, timeout=120) as r:
            r.raise_for_status()
            total_bytes = int(r.headers.get("content-length") or 0)
            downloaded = 0
            last_report = 0
            with open(tmp_path, "wb") as f:
                for chunk in r.iter_content(chunk_size=1024 * 1024):
                    if not chunk:
                        continue
                    f.write(chunk)
                    downloaded += len(chunk)
                    if downloaded - last_report >= 25 * 1024 * 1024:
                        pct = (downloaded * 100.0 / total_bytes) if total_bytes else 0.0
                        print(f"      ... {downloaded / 1e6:.1f} MB" + (f" ({pct:.1f}%)" if total_bytes else ""))
                        last_report = downloaded
        os.replace(tmp_path, shard_path)
        print(f"   ✅ Saved Parquet shard {shard_path} ({os.path.getsize(shard_path) / 1e6:.1f} MB)")
        local_paths.append(shard_path)

    return local_paths


def iter_raw_parquet_rows(shard_paths: List[str]) -> Iterator[Dict[str, Any]]:
    """Streams raw dict rows from Parquet files using pyarrow (with datasets fallback)."""
    try:
        import pyarrow.parquet as pq

        for path in shard_paths:
            pf = pq.ParquetFile(path)
            print(f"   📖 Streaming Parquet file {path} ({pf.metadata.num_rows:,} rows, {pf.num_row_groups} row groups)...")
            for batch in pf.iter_batches(batch_size=4096):
                for row in batch.to_pylist():
                    yield row
        return
    except ImportError:
        pass

    from datasets import load_dataset

    ds = load_dataset("parquet", data_files=shard_paths, split="train", streaming=True)
    for row in ds:
        yield dict(row)


def iter_persona_cases(file_path: Optional[str] = None) -> Iterable[Dict[str, Any]]:
    """
    Shared streaming reader across .jsonl, .json, and .parquet persona files.
    Auto-selects the full 150k JSONL dataset if present and file_path is omitted.
    """
    resolved = file_path
    if not resolved:
        resolved = DEFAULT_FULL_JSONL if os.path.exists(DEFAULT_FULL_JSONL) else DEFAULT_BENCHMARK_JSON
    elif not os.path.exists(resolved) and resolved == DEFAULT_BENCHMARK_JSON and os.path.exists(DEFAULT_FULL_JSONL):
        resolved = DEFAULT_FULL_JSONL

    if not os.path.exists(resolved):
        raise FileNotFoundError(f"Persona dataset file not found: {resolved}")

    lower = resolved.lower()
    if lower.endswith(".jsonl"):
        with open(resolved, "r", encoding="utf-8") as f:
            for line in f:
                line = line.strip()
                if line:
                    yield json.loads(line)
    elif lower.endswith(".parquet"):
        for idx, raw_row in enumerate(iter_raw_parquet_rows([resolved]), 1):
            yield process_persona_record(raw_row, idx)
    else:
        with open(resolved, "r", encoding="utf-8") as f:
            cases = json.load(f)
        for c in cases:
            yield c


def download_meddies_data(
    target_samples: Optional[int] = 150_000,
    output_dir: str = "data/meddies",
    include_pii: bool = False,
    benchmark_limit: int = 2400,
) -> Dict[str, Any]:
    """
    Reads up to target_samples (default 150,000 = full dataset) from Hugging Face Parquet
    using pyarrow / datasets, writes full streaming JSONL + stats JSON + stratified benchmark JSON.
    """
    os.makedirs(output_dir, exist_ok=True)
    parquet_dir = os.path.join(output_dir, "parquet")
    full_jsonl_path = os.path.join(output_dir, "persona_full_150k_vietnamese.jsonl")
    stats_path = os.path.join(output_dir, "persona_150k_stats.json")
    benchmark_json_path = os.path.join(output_dir, "persona_benchmark_vietnamese.json")
    pii_output_file = os.path.join(output_dir, "pii_benchmark_vietnamese.json")

    limit_desc = f"{target_samples:,}" if target_samples and target_samples > 0 else "ALL"
    print(f"🏥 Starting FULL Parquet extraction for Meddies/meddies-persona-vie (Target: {limit_desc} cases)...")
    t0 = time.perf_counter()

    shard_paths = _download_parquet_shards(parquet_dir)

    specialty_counts: collections.Counter = collections.Counter()
    icd10_counts: collections.Counter = collections.Counter()
    symptom_by_specialty: Dict[str, collections.Counter] = collections.defaultdict(collections.Counter)
    stratified_buckets: Dict[str, List[Dict[str, Any]]] = collections.defaultdict(list)
    per_spec_cap = max(50, benchmark_limit // 12) if benchmark_limit > 0 else 0

    total_written = 0
    tmp_jsonl = full_jsonl_path + ".part"
    with open(tmp_jsonl, "w", encoding="utf-8") as out_f:
        for raw_row in iter_raw_parquet_rows(shard_paths):
            total_written += 1
            processed = process_persona_record(raw_row, total_written)
            out_f.write(json.dumps(processed, ensure_ascii=False) + "\n")

            slug = processed["ground_truth_specialty_slug"]
            specialty_counts[slug] += 1
            for cond in processed.get("chronic_conditions", []):
                if cond:
                    icd10_counts[str(cond).strip().upper()] += 1
            for sym in processed.get("presenting_symptoms", []):
                if sym:
                    symptom_by_specialty[slug][sym.lower()] += 1

            if per_spec_cap and len(stratified_buckets[slug]) < per_spec_cap:
                stratified_buckets[slug].append(processed)

            if total_written % 25_000 == 0:
                print(f"   ... processed {total_written:,} / {limit_desc} clinical cases ({time.perf_counter() - t0:.1f}s)")

            if target_samples and target_samples > 0 and total_written >= target_samples:
                break

    os.replace(tmp_jsonl, full_jsonl_path)
    elapsed = time.perf_counter() - t0
    print(f"✅ Streamed {total_written:,} cases to {full_jsonl_path} ({os.path.getsize(full_jsonl_path) / 1e6:.1f} MB) in {elapsed:.1f}s")

    # Build Git-friendly summary telemetry across all processed cases
    stats_payload = {
        "source_dataset": "Meddies/meddies-persona-vie",
        "ingestion_method": "Parquet (pyarrow / huggingface datasets)",
        "total_cases": total_written,
        "parquet_shards": [os.path.basename(p) for p in shard_paths],
        "full_jsonl_file": full_jsonl_path.replace("\\", "/"),
        "specialty_distribution": dict(specialty_counts.most_common()),
        "top_50_chronic_icd10": dict(icd10_counts.most_common(50)),
        "top_15_symptoms_by_specialty": {
            slug: dict(cnt.most_common(15))
            for slug, cnt in sorted(symptom_by_specialty.items())
        },
    }
    with open(stats_path, "w", encoding="utf-8") as sf:
        json.dump(stats_payload, sf, ensure_ascii=False, indent=2)
    print(f"📊 Saved full corpus analytics to: {stats_path}")

    # Build stratified sample benchmark JSON (balanced across specialties, Git-safe size)
    if benchmark_limit > 0:
        stratified_cases: List[Dict[str, Any]] = []
        for slug in sorted(stratified_buckets.keys()):
            stratified_cases.extend(stratified_buckets[slug])
        stratified_cases = stratified_cases[:benchmark_limit]
        with open(benchmark_json_path, "w", encoding="utf-8") as bf:
            json.dump(stratified_cases, bf, ensure_ascii=False, indent=2)
        print(f"🧪 Saved {len(stratified_cases):,} stratified benchmark cases to: {benchmark_json_path}")

    if include_pii:
        print("🔒 Fetching Vietnamese hospital documents for PII testing...")
        try:
            pii_docs: List[Dict[str, Any]] = []
            for p_off in (0, 50):
                pii_docs.extend(fetch_pii_batch(offset=p_off, limit=50))
            with open(pii_output_file, "w", encoding="utf-8") as f:
                json.dump(pii_docs, f, ensure_ascii=False, indent=2)
            print(f"✅ Saved {len(pii_docs)} hospital documents to: {pii_output_file}")
        except Exception as e:
            print(f"   ⚠️ Failed to fetch PII records: {e}")

    return {
        "full_jsonl_file": full_jsonl_path,
        "stats_file": stats_path,
        "persona_file": benchmark_json_path,
        "pii_file": pii_output_file,
        "total_personas": total_written,
    }


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Download & Stream Full 150k Meddies Parquet Dataset")
    parser.add_argument("--samples", type=int, default=150_000, help="Target rows (default: 150000; <=0 reads all)")
    parser.add_argument("--output_dir", type=str, default="data/meddies", help="Output directory")
    parser.add_argument("--benchmark-limit", type=int, default=2400, help="Stratified JSON sample size for quick benchmarks")
    parser.add_argument("--include-pii", action="store_true", help="Also refresh PII benchmark JSON")
    args = parser.parse_args()

    download_meddies_data(
        target_samples=args.samples,
        output_dir=args.output_dir,
        include_pii=args.include_pii,
        benchmark_limit=args.benchmark_limit,
    )
