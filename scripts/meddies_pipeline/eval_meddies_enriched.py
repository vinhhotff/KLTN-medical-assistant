"""
Enriched Meddies Persona VIE Clinical Utilization & Stress-Test Evaluator.
Evaluates full 8-group schema coverage, pharmacological safety (DDI, herbal interaction,
allergies, pregnancy contraindications), dialect/long-narrative NegEx & Red-Flag 115
stress-test, and adaptive AI / hybrid telehealth segmentation.
"""

import argparse
import collections
import json
import os
import sys
from typing import Any, Dict, List, Optional
import requests

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "../..")))

from scripts.meddies_pipeline.fetch_dataset import (
    HF_DATASET_ROWS_URL,
    iter_persona_cases,
    process_persona_record,
)
from scripts.meddies_pipeline.icd10_specialty_mapper import (
    has_mental_health_signal,
    is_active_pregnancy,
)
from scripts.meddies_pipeline.vector_engine import ClinicalQueryDefenseEnginePython

sys.stdout.reconfigure(encoding="utf-8")

DEFAULT_OUTPUT_JSON = "data/meddies/enriched_clinical_eval.json"

WESTERN_DDI_RULES = [
    ("Warfarin + NSAID/Aspirin (bleeding risk)", ("warfarin",), ("aspirin", "ibuprofen", "naproxen", "diclofenac", "meloxicam", "celecoxib")),
    ("ACEi/ARB + Spironolactone/Potassium (hyperkalemia)", ("lisinopril", "enalapril", "perindopril", "losartan", "valsartan", "amlodipine/valsartan"), ("spironolactone", "kali", "potassium")),
    ("Metformin + Heavy Alcohol (lactic acidosis)", ("metformin",), ()),
    ("Statin + Macrolide (myopathy)", ("atorvastatin", "simvastatin", "rosuvastatin"), ("clarithromycin", "erythromycin", "azithromycin")),
    ("Sulfonylurea/Insulin + Beta-blocker (masked hypoglycemia)", ("gliclazide", "glimepiride", "insulin"), ("bisoprolol", "propranolol", "metoprolol", "atenolol")),
]

TERATOGENIC_PREGNANCY_KEYWORDS = (
    "warfarin", "isotretinoin", "methotrexate", "valproate", "lisinopril",
    "enalapril", "losartan", "atorvastatin", "simvastatin", "ibuprofen", "aspirin",
)

HERBAL_ANTICOAG_KEYWORDS = ("ginkgo", "bạch quả", "đan sâm", "nhân sâm", "tỏi", "tam thất", "nghệ")


def _extract_drug_names(med_list: List[Any]) -> List[str]:
    names: List[str] = []
    for item in med_list or []:
        if isinstance(item, dict):
            name = item.get("drug_name") or item.get("name") or item.get("remedy_name") or ""
            if name:
                names.append(str(name).strip())
        elif isinstance(item, str) and item.strip():
            names.append(item.strip())
    return names


def fetch_stratified_raw_rows(limit: int = 100) -> List[Dict[str, Any]]:
    """Fetches stratified raw rows across 0..149900 from HuggingFace datasets-server REST API."""
    rows: List[Dict[str, Any]] = []
    batch_size = min(20, max(1, limit))
    num_batches = max(1, (limit + batch_size - 1) // batch_size)
    step = max(batch_size, 149000 // max(1, num_batches))
    headers = {"User-Agent": "MediAssist-AI-Meddies-Eval/2.0"}

    for b in range(num_batches):
        need = min(batch_size, limit - len(rows))
        if need <= 0:
            break
        offset = min(149900, b * step)
        params = {
            "dataset": "Meddies/meddies-persona-vie",
            "config": "default",
            "split": "train",
            "offset": offset,
            "limit": need,
        }
        resp = requests.get(HF_DATASET_ROWS_URL, params=params, headers=headers, timeout=20)
        resp.raise_for_status()
        payload = resp.json()
        for item in payload.get("rows", []):
            raw = item.get("row")
            if isinstance(raw, dict):
                rows.append((offset + len(rows), raw))
    return rows


def _non_empty(val: Any) -> bool:
    if val is None:
        return False
    if isinstance(val, (list, dict)):
        return len(val) > 0
    s = str(val).strip().lower()
    return bool(s) and s not in {"none", "null", "n/a", "không có"}


def evaluate_enriched_records(records: List[Dict[str, Any]]) -> Dict[str, Any]:
    total = len(records)
    if total == 0:
        raise ValueError("No records available for evaluation.")

    cov_fields = [
        ("current_medications", lambda r: _non_empty(r.get("current_medications"))),
        ("traditional_medicines", lambda r: _non_empty(r.get("traditional_medicines"))),
        ("allergies", lambda r: _non_empty(r.get("allergies"))),
        ("pregnancy_status", lambda r: _non_empty(r.get("pregnancy_status"))),
        ("bmi_or_blood_type", lambda r: _non_empty(r.get("bmi")) or _non_empty(r.get("blood_type"))),
        ("lifestyle", lambda r: _non_empty(r.get("smoking_status")) or _non_empty(r.get("alcohol_consumption"))),
        ("health_literacy_level", lambda r: _non_empty(r.get("health_literacy_level"))),
        ("dialect", lambda r: _non_empty(r.get("dialect"))),
        ("transportation_access", lambda r: _non_empty(r.get("transportation_access"))),
    ]
    coverage_counts = {name: sum(1 for r in records if fn(r)) for name, fn in cov_fields}
    coverage_pct = {k: round(v * 100.0 / total, 2) for k, v in coverage_counts.items()}

    # Dimension 2: Pharmacological Safety (DDI, Herbal Interaction, Allergies, Pregnancy)
    ddi_signals: List[Dict[str, Any]] = []
    herbal_risk_count = 0
    allergy_flagged_count = 0
    pregnancy_contraindication_count = 0
    polypharmacy_count = 0

    # Dimension 3: Dialect & Long-Narrative NegEx / Red-Flag 115 Stress-Test
    negex_pattern = ClinicalQueryDefenseEnginePython.NEGATION_PATTERN
    narrative_tested = 0
    narrative_negex_hits = 0
    narrative_red_flag_triggers = 0
    dialect_stats: Dict[str, Dict[str, int]] = collections.defaultdict(
        lambda: {"count": 0, "negex_clauses": 0, "red_flags": 0}
    )

    # Dimension 4: Adaptive AI & Hybrid Telehealth Segmentation
    literacy_dist: Dict[str, int] = collections.Counter()
    self_med_dist: Dict[str, int] = collections.Counter()
    consult_mode_dist: Dict[str, int] = collections.Counter()
    specialty_dist: Dict[str, int] = collections.Counter()
    mental_health_count = 0
    obgyn_from_pregnancy = 0

    for rec in records:
        drugs = _extract_drug_names(rec.get("current_medications", []))
        herbals = _extract_drug_names(rec.get("traditional_medicines", []))
        drugs_lower = " | ".join(drugs).lower()
        herbals_lower = " | ".join(herbals).lower()
        alcohol_lower = str(rec.get("alcohol_consumption") or "").lower()

        if len(drugs) >= 3:
            polypharmacy_count += 1

        for rule_name, group_a, group_b in WESTERN_DDI_RULES:
            has_a = any(a in drugs_lower for a in group_a)
            if not has_a:
                continue
            if not group_b:  # Metformin + heavy alcohol check
                if any(k in alcohol_lower for k in ("thường xuyên", "hàng ngày", "nhiều", "heavy", "daily")):
                    ddi_signals.append({"id": rec["id"], "rule": rule_name, "drugs": drugs})
            elif any(b in drugs_lower for b in group_b):
                ddi_signals.append({"id": rec["id"], "rule": rule_name, "drugs": drugs})

        if drugs and herbals:
            herbal_risk_count += 1
        elif herbals and any(h in herbals_lower for h in HERBAL_ANTICOAG_KEYWORDS) and "warfarin" in drugs_lower:
            herbal_risk_count += 1

        allergies = [str(a).strip() for a in rec.get("allergies", []) if str(a).strip() and str(a).strip().lower() not in {"không", "không có", "none"}]
        if allergies:
            allergy_flagged_count += 1

        pregnant = is_active_pregnancy(rec.get("pregnancy_status"))
        if pregnant:
            if rec.get("ground_truth_specialty_slug") == "obstetrics-gynecology":
                obgyn_from_pregnancy += 1
            if any(t in drugs_lower for t in TERATOGENIC_PREGNANCY_KEYWORDS):
                pregnancy_contraindication_count += 1

        # Dialect & Long-Narrative NegEx / Red-Flag stress-test
        narrative = " ".join(
            part for part in [rec.get("history_of_present_illness", ""), rec.get("patient_narrative", ""), rec.get("clinical_query", "")]
            if part
        ).strip()
        dialect = rec.get("dialect") or "Unknown"
        dialect_stats[dialect]["count"] += 1

        if narrative:
            narrative_tested += 1
            neg_matches = negex_pattern.findall(narrative)
            if neg_matches:
                narrative_negex_hits += 1
                dialect_stats[dialect]["negex_clauses"] += 1
            defense = ClinicalQueryDefenseEnginePython.defend_and_cleanse_query(narrative)
            if defense.get("emergency"):
                narrative_red_flag_triggers += 1
                dialect_stats[dialect]["red_flags"] += 1

        # Segmentation
        literacy_dist[rec.get("health_literacy_level") or "Unknown"] += 1
        self_med_dist[rec.get("self_medication_tendency") or "Unknown"] += 1
        consult_mode_dist[rec.get("recommended_consultation_mode") or "IN_PERSON"] += 1
        specialty_dist[rec.get("ground_truth_specialty_slug") or "general-internal-medicine"] += 1

        if has_mental_health_signal(rec.get("chronic_conditions", []), rec.get("mental_health_context")):
            mental_health_count += 1

    return {
        "total_evaluated": total,
        "schema_coverage_counts": coverage_counts,
        "schema_coverage_pct": coverage_pct,
        "pharmacological_safety": {
            "polypharmacy_3plus_drugs": polypharmacy_count,
            "western_ddi_signals_count": len(ddi_signals),
            "western_ddi_samples": ddi_signals[:10],
            "western_herbal_co_usage_count": herbal_risk_count,
            "allergy_flagged_count": allergy_flagged_count,
            "pregnancy_active_obgyn_recovered": obgyn_from_pregnancy,
            "pregnancy_teratogenic_drug_signals": pregnancy_contraindication_count,
        },
        "dialect_narrative_defense": {
            "narratives_evaluated": narrative_tested,
            "narratives_with_negex_clauses": narrative_negex_hits,
            "negex_presence_pct": round(narrative_negex_hits * 100.0 / max(1, narrative_tested), 2),
            "red_flag_115_triggers": narrative_red_flag_triggers,
            "red_flag_trigger_pct": round(narrative_red_flag_triggers * 100.0 / max(1, narrative_tested), 2),
            "top_dialects": dict(
                sorted(dialect_stats.items(), key=lambda kv: kv[1]["count"], reverse=True)[:12]
            ),
        },
        "adaptive_and_telehealth": {
            "health_literacy_distribution": dict(literacy_dist),
            "self_medication_distribution": dict(self_med_dist),
            "mental_health_signal_count": mental_health_count,
            "recommended_consultation_mode": dict(consult_mode_dist),
            "specialty_distribution": dict(specialty_dist),
        },
    }


def main():
    parser = argparse.ArgumentParser(description="Evaluate Full 8-Group Meddies/meddies-persona-vie Utilization")
    parser.add_argument("--limit", type=int, default=100, help="Number of stratified records to evaluate")
    parser.add_argument("--input", type=str, default=None, help="Optional local .jsonl / .json / .parquet file")
    parser.add_argument("--output", type=str, default=DEFAULT_OUTPUT_JSON, help="Output JSON summary path")
    args = parser.parse_args()

    records: List[Dict[str, Any]] = []
    source_used = "HuggingFace datasets-server (Meddies/meddies-persona-vie)"

    if args.input:
        source_used = args.input
        for i, rec in enumerate(iter_persona_cases(args.input)):
            records.append(rec)
            if len(records) >= args.limit:
                break
    else:
        try:
            raw_pairs = fetch_stratified_raw_rows(limit=args.limit)
            records = [process_persona_record(raw, idx) for idx, raw in raw_pairs]
        except Exception as exc:
            fallback_path = "data/meddies/persona_benchmark_vietnamese.json"
            print(f"⚠️ HuggingFace API unavailable ({type(exc).__name__}: {exc}); falling back to {fallback_path}")
            source_used = f"Fallback local ({fallback_path})"
            for rec in iter_persona_cases(fallback_path):
                records.append(rec)
                if len(records) >= args.limit:
                    break

    report = evaluate_enriched_records(records)
    report["source"] = source_used

    os.makedirs(os.path.dirname(args.output), exist_ok=True)
    with open(args.output, "w", encoding="utf-8") as f:
        json.dump(report, f, ensure_ascii=False, indent=2)

    print(f"✅ Evaluated {report['total_evaluated']} records from {source_used}")
    print("📊 8-Group Coverage (%):", report["schema_coverage_pct"])
    print("💊 Pharm Safety:", {k: v for k, v in report["pharmacological_safety"].items() if k != "western_ddi_samples"})
    print("🗣️ Narrative NegEx/115:", {k: v for k, v in report["dialect_narrative_defense"].items() if k != "top_dialects"})
    print("🩺 Telehealth & Mental Health:", {
        "mental_health": report["adaptive_and_telehealth"]["mental_health_signal_count"],
        "consultation_mode": report["adaptive_and_telehealth"]["recommended_consultation_mode"],
    })
    print(f"💾 Report saved to {args.output}")


if __name__ == "__main__":
    main()
