#!/usr/bin/env python3
"""
MediAssist-AI Real PostgreSQL Double-Booking Concurrency Test (T24) &
Real End-to-End Demo Flow Without Mock Verification (T25).

What this script orchestrates:
  1. Frontend VITE_USE_MOCK Verification:
     - Checks frontend/.env, frontend/.env.example, frontend/vite.config.ts.
     - Runs `VITE_USE_MOCK=false npm run build` in frontend/ (0 TS/Vite errors).
  2. Isolated Live Backend + Real PostgreSQL 16 + Redis + MinIO + Mailpit:
     - When `--manage-backend` is passed, creates a clean isolated PostgreSQL DB
       (`mediassist_concurrency_e2e`), flushes Redis DB 2, boots Spring Boot on
       port 8080 (real Flyway V1..V37 migrations + seeded doctors/patients), and
       waits for `/api/v1/health/ready`.
  3. Task T24 — Real k6 Concurrent Double-Booking Test:
     - Logs in two verified patients (`patient7@mediassist.local`, `patient11@mediassist.local`).
     - Fetches an open future slot from `GET /api/v1/doctors/{doctorId}/slots`.
     - Executes `k6 run tests/k6/double_booking_real_test.js` which dispatches 2
       simultaneous `POST /api/v1/appointments` requests for the exact same
       `(doctorId, scheduledStart)` in parallel (`http.batch`).
     - Asserts k6 exit code 0 (`booking_201_created == 1`, `booking_409_slot_conflict == 1`).
     - Queries PostgreSQL directly to prove ONLY 1 non-cancelled row exists for
       that `(doctor_id, scheduled_start)` slot.
  4. Task T25 — Complete Real E2E Demo Flow (NO VITE_USE_MOCK):
     - Step 1: Upload & analyze a real PDF lab report via `POST /api/v1/documents/analyze`.
     - Step 2: Run AI symptom triage via `POST /api/v1/triage/assess`.
     - Step 3: Book an appointment on a separate open slot via `POST /api/v1/appointments`
               linking `medicalDocumentId` & `triageSessionId`.
     - Step 4: Doctor login -> `PATCH /api/v1/appointments/{id}/status` (`IN_PROGRESS`) ->
               `POST /api/v1/appointments/{id}/complete-clinical` with structured
               ICD-10 diagnosis, treatment plan, and consultation notes.
     - Step 5: Direct PostgreSQL verification of the completed `appointments` row
               (status, `icd_code`, `treatment_plan`, `medical_document_id`, `triage_session_id`).
  5. Cleanup (in `finally`):
     - Terminates temporary Spring Boot process and verifies port 8080 is free.
     - Drops temporary DB `mediassist_concurrency_e2e` and flushes Redis DB 2.
"""

import argparse
import datetime
import json
import os
import re
import signal
import subprocess
import sys
import time
import unicodedata
import urllib.error
import urllib.request
import uuid
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")

ROOT_DIR = Path(__file__).resolve().parent.parent
DEFAULT_BASE_URL = "http://localhost:8080"
DEFAULT_TEMP_DB = "mediassist_concurrency_e2e"
DEFAULT_REDIS_DB = "2"
DEFAULT_DOCTOR_ID = "b0000000-0000-0000-0000-000000000010"  # doctor@mediassist.local
DEFAULT_DOCTOR_EMAIL = "doctor@mediassist.local"
DEFAULT_DOCTOR_PASSWORD = "Doctor@SecurePass2026!"
DEFAULT_PATIENT_1_EMAIL = "patient7@mediassist.local"
DEFAULT_PATIENT_2_EMAIL = "patient11@mediassist.local"
DEFAULT_PATIENT_PASSWORD = "Patient@SecurePass2026!"


def run_cmd(
    cmd: List[str],
    cwd: Optional[Path] = None,
    env: Optional[Dict[str, str]] = None,
    check: bool = True,
    timeout: int = 180,
) -> subprocess.CompletedProcess:
    merged_env = os.environ.copy()
    if env:
        merged_env.update(env)
    return subprocess.run(
        cmd,
        cwd=str(cwd or ROOT_DIR),
        env=merged_env,
        text=True,
        capture_output=True,
        check=check,
        timeout=timeout,
    )


def http_json(
    method: str,
    url: str,
    payload: Optional[Dict[str, Any]] = None,
    token: Optional[str] = None,
    timeout: int = 45,
) -> Tuple[int, Dict[str, Any], float]:
    headers = {"Accept": "application/json"}
    data = None
    if payload is not None:
        headers["Content-Type"] = "application/json"
        data = json.dumps(payload).encode("utf-8")
    if token:
        headers["Authorization"] = f"Bearer {token}"

    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    started = time.perf_counter()
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            raw = resp.read().decode("utf-8", errors="replace")
            elapsed_ms = (time.perf_counter() - started) * 1000.0
            return resp.status, (json.loads(raw) if raw else {}), elapsed_ms
    except urllib.error.HTTPError as err:
        elapsed_ms = (time.perf_counter() - started) * 1000.0
        raw = err.read().decode("utf-8", errors="replace")
        try:
            parsed = json.loads(raw) if raw else {}
        except Exception:
            parsed = {"raw": raw}
        return err.code, parsed, elapsed_ms


def http_multipart(
    url: str,
    field_name: str,
    file_name: str,
    file_bytes: bytes,
    content_type: str,
    token: str,
    timeout: int = 90,
) -> Tuple[int, Dict[str, Any], float]:
    boundary = f"----MediAssistE2E{uuid.uuid4().hex}"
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
            return resp.status, (json.loads(raw) if raw else {}), elapsed_ms
    except urllib.error.HTTPError as err:
        elapsed_ms = (time.perf_counter() - started) * 1000.0
        raw = err.read().decode("utf-8", errors="replace")
        try:
            parsed = json.loads(raw) if raw else {}
        except Exception:
            parsed = {"raw": raw}
        return err.code, parsed, elapsed_ms


def build_lab_pdf_bytes(lines: List[str]) -> bytes:
    """Builds a minimal valid PDF 1.4 document with Helvetica text layer (PDFBox compatible)."""
    def pdf_escape(s: str) -> str:
        decomposed = unicodedata.normalize("NFD", s.replace("đ", "d").replace("Đ", "D"))
        clean = "".join(c for c in decomposed if unicodedata.category(c) != "Mn")
        clean = clean.encode("ascii", "replace").decode("ascii")
        return clean.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")

    stream_lines = ["BT", "/F1 10 Tf", "40 800 Td", "14 TL"]
    for idx, line in enumerate(lines):
        escaped = pdf_escape(line)
        stream_lines.append(f"({escaped}) Tj" if idx == 0 else f"T* ({escaped}) Tj")
    stream_lines.append("ET")
    stream_bytes = ("\n".join(stream_lines) + "\n").encode("ascii")

    objects = [
        b"1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
        b"2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
        b"3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
        b"4 0 obj\n<< /Length " + str(len(stream_bytes)).encode("ascii") + b" >>\nstream\n" + stream_bytes + b"endstream\nendobj\n",
        b"5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
    ]
    buf = bytearray(b"%PDF-1.4\n")
    offsets = [0]
    for obj in objects:
        offsets.append(len(buf))
        buf.extend(obj)
    xref_pos = len(buf)
    buf.extend(f"xref\n0 {len(objects) + 1}\n0000000000 65535 f \n".encode("ascii"))
    for off in offsets[1:]:
        buf.extend(f"{off:010d} 00000 n \n".encode("ascii"))
    buf.extend(
        f"trailer\n<< /Size {len(objects) + 1} /Root 1 0 R >>\nstartxref\n{xref_pos}\n%%EOF\n".encode("ascii")
    )
    return bytes(buf)


def psql_query(db_name: str, sql: str) -> str:
    res = run_cmd(
        ["docker", "exec", "mediassist_postgres", "psql", "-U", "postgres", "-d", db_name, "-t", "-A", "-c", sql],
        check=True,
        timeout=30,
    )
    return res.stdout.strip()


def port_pids(port: int) -> List[int]:
    res = run_cmd(["lsof", "-nP", f"-iTCP:{port}", "-sTCP:LISTEN", "-t"], check=False, timeout=10)
    pids = []
    for line in res.stdout.splitlines():
        line = line.strip()
        if line.isdigit():
            pids.append(int(line))
    return pids


def verify_frontend_no_mock(run_build: bool = True) -> Dict[str, Any]:
    env_file = ROOT_DIR / "frontend" / ".env"
    env_example = ROOT_DIR / "frontend" / ".env.example"
    vite_config = ROOT_DIR / "frontend" / "vite.config.ts"

    env_text = env_file.read_text(encoding="utf-8") if env_file.exists() else ""
    env_example_text = env_example.read_text(encoding="utf-8") if env_example.exists() else ""
    vite_text = vite_config.read_text(encoding="utf-8") if vite_config.exists() else ""

    mock_disabled_in_env = "VITE_USE_MOCK=false" in env_text
    mock_absent_in_example = "VITE_USE_MOCK=true" not in env_example_text
    vite_guards_mock = "process.env.VITE_USE_MOCK === 'true'" in vite_text

    result: Dict[str, Any] = {
        "frontend_env_has_vite_use_mock_false": mock_disabled_in_env,
        "frontend_env_example_no_mock_true": mock_absent_in_example,
        "vite_config_gates_mock_strictly": vite_guards_mock,
        "build_executed": run_build,
        "build_passed": False,
        "build_summary": "",
    }
    if not mock_disabled_in_env:
        raise RuntimeError("frontend/.env does not have VITE_USE_MOCK=false")

    if run_build:
        proc = run_cmd(
            ["npm", "run", "build"],
            cwd=ROOT_DIR / "frontend",
            env={"VITE_USE_MOCK": "false"},
            check=True,
            timeout=180,
        )
        lines = [ln.strip() for ln in proc.stdout.splitlines() if ln.strip()]
        result["build_passed"] = proc.returncode == 0
        result["build_summary"] = " | ".join(lines[-3:]) if lines else "npm run build passed"
    return result


def create_temp_db(db_name: str, redis_db: str) -> None:
    run_cmd(
        [
            "docker", "exec", "mediassist_postgres", "psql", "-U", "postgres", "-d", "postgres",
            "-c", f"SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE datname = '{db_name}' AND pid <> pg_backend_pid();",
        ],
        check=False,
    )
    run_cmd(
        ["docker", "exec", "mediassist_postgres", "psql", "-U", "postgres", "-d", "postgres", "-c", f"DROP DATABASE IF EXISTS {db_name};"],
        check=True,
    )
    run_cmd(
        ["docker", "exec", "mediassist_postgres", "psql", "-U", "postgres", "-d", "postgres", "-c", f"CREATE DATABASE {db_name};"],
        check=True,
    )
    run_cmd(["docker", "exec", "mediassist_redis", "redis-cli", "-n", redis_db, "FLUSHDB"], check=True)


def drop_temp_db(db_name: str, redis_db: str) -> None:
    run_cmd(
        [
            "docker", "exec", "mediassist_postgres", "psql", "-U", "postgres", "-d", "postgres",
            "-c", f"SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE datname = '{db_name}' AND pid <> pg_backend_pid();",
        ],
        check=False,
    )
    run_cmd(
        ["docker", "exec", "mediassist_postgres", "psql", "-U", "postgres", "-d", "postgres", "-c", f"DROP DATABASE IF EXISTS {db_name};"],
        check=False,
    )
    run_cmd(["docker", "exec", "mediassist_redis", "redis-cli", "-n", redis_db, "FLUSHDB"], check=False)


def start_backend(port: int, db_name: str, redis_db: str, log_path: Path) -> subprocess.Popen:
    existing = port_pids(port)
    if existing:
        raise RuntimeError(f"Port {port} is already occupied by PID(s): {existing}. Wait for release first.")

    env = os.environ.copy()
    env.update({
        "SPRING_DATASOURCE_URL": f"jdbc:postgresql://localhost:5433/{db_name}",
        "SPRING_DATA_REDIS_DATABASE": redis_db,
        "APP_MAIL_ENABLED": "true",
        "SMTP_HOST": "localhost",
        "SMTP_PORT": "1025",
        "SMTP_AUTH": "false",
        "SMTP_STARTTLS": "false",
        "SMTP_STARTTLS_REQUIRED": "false",
    })
    cmd = [
        "mvn", "-f", "backend/pom.xml", "spring-boot:run",
        f"-Dspring-boot.run.arguments=--server.port={port}",
    ]
    log_file = open(log_path, "w", encoding="utf-8")
    proc = subprocess.Popen(
        cmd,
        cwd=str(ROOT_DIR),
        env=env,
        stdout=log_file,
        stderr=subprocess.STDOUT,
        start_new_session=True,
    )
    proc._mediassist_log_file = log_file  # type: ignore[attr-defined]
    return proc


def stop_backend(proc: Optional[subprocess.Popen], port: int) -> None:
    if proc is not None and proc.poll() is None:
        try:
            os.killpg(os.getpgid(proc.pid), signal.SIGTERM)
        except Exception:
            proc.terminate()
        for _ in range(30):
            if proc.poll() is not None and not port_pids(port):
                break
            time.sleep(0.5)
        if proc.poll() is None:
            try:
                os.killpg(os.getpgid(proc.pid), signal.SIGKILL)
            except Exception:
                proc.kill()
            proc.wait(timeout=10)
    # Double-check nothing remains listening on port
    for pid in port_pids(port):
        try:
            os.kill(pid, signal.SIGTERM)
        except Exception:
            pass
    for _ in range(15):
        if not port_pids(port):
            break
        time.sleep(0.5)
    if proc is not None and hasattr(proc, "_mediassist_log_file"):
        try:
            proc._mediassist_log_file.close()  # type: ignore[attr-defined]
        except Exception:
            pass


def wait_for_ready(base_url: str, timeout_sec: int = 120) -> Dict[str, Any]:
    deadline = time.monotonic() + timeout_sec
    last_err = ""
    while time.monotonic() < deadline:
        try:
            status, body, _ = http_json("GET", f"{base_url}/api/v1/health/ready", timeout=5)
            if status == 200 and body.get("success"):
                return body.get("data", {})
            last_err = f"HTTP {status}: {body}"
        except Exception as exc:
            last_err = str(exc)
        time.sleep(2)
    raise RuntimeError(f"Backend not ready at {base_url}/api/v1/health/ready within {timeout_sec}s ({last_err})")


def login(base_url: str, email: str, password: str) -> Tuple[str, str]:
    status, body, _ = http_json(
        "POST",
        f"{base_url}/api/v1/auth/login",
        payload={"email": email, "password": password},
        timeout=20,
    )
    if status != 200 or not body.get("success") or not body.get("data", {}).get("token"):
        raise RuntimeError(f"Login failed for {email}: HTTP {status} {body}")
    data = body["data"]
    return data["token"], data["user"]["id"]


def find_two_open_slots(base_url: str, doctor_id: str) -> List[str]:
    today = datetime.date.today()
    open_slots: List[str] = []
    for day_offset in range(1, 10):
        target_date = (today + datetime.timedelta(days=day_offset)).isoformat()
        status, body, _ = http_json(
            "GET",
            f"{base_url}/api/v1/doctors/{doctor_id}/slots?date={target_date}",
            timeout=20,
        )
        if status != 200 or not body.get("success"):
            continue
        for slot in body.get("data") or []:
            if slot.get("available") or slot.get("isAvailable"):
                dt_val = slot.get("startDateTime") or slot.get("scheduledStart")
                if dt_val:
                    open_slots.append(dt_val)
                    if len(open_slots) >= 2:
                        return open_slots
    raise RuntimeError(f"Could not find 2 open slots for doctor {doctor_id} in the next 9 days")


def run_k6_double_booking(
    base_url: str,
    token_1: str,
    token_2: str,
    doctor_id: str,
    scheduled_start: str,
    db_name: str,
) -> Dict[str, Any]:
    k6_bin = "/opt/homebrew/bin/k6" if Path("/opt/homebrew/bin/k6").exists() else "k6"
    summary_path = ROOT_DIR / "tests" / "k6" / ".double_booking_summary.json"
    if summary_path.exists():
        summary_path.unlink()

    env = {
        "BASE_URL": base_url,
        "TOKEN_1": token_1,
        "TOKEN_2": token_2,
        "DOCTOR_ID": doctor_id,
        "SCHEDULED_START": scheduled_start,
        "CONSULTATION_TYPE": "IN_PERSON",
    }
    proc = run_cmd(
        [
            k6_bin, "run",
            "--summary-export", str(summary_path),
            "tests/k6/double_booking_real_test.js",
        ],
        env=env,
        check=False,
        timeout=90,
    )
    summary_data = {}
    if summary_path.exists():
        summary_data = json.loads(summary_path.read_text(encoding="utf-8"))
        summary_path.unlink()

    if proc.returncode != 0:
        raise RuntimeError(
            f"k6 double-booking test failed (exit={proc.returncode}):\nSTDOUT:\n{proc.stdout}\nSTDERR:\n{proc.stderr}"
        )

    metrics = summary_data.get("metrics", {})
    created_cnt = int(metrics.get("booking_201_created", {}).get("count", 0))
    conflict_cnt = int(metrics.get("booking_409_slot_conflict", {}).get("count", 0))
    unexpected_cnt = int(metrics.get("booking_unexpected_status", {}).get("count", 0))

    # Direct PostgreSQL proof: exactly 1 non-cancelled row for (doctor_id, scheduled_start)
    sql_ts = scheduled_start.replace("T", " ")
    db_count_raw = psql_query(
        db_name,
        f"SELECT COUNT(*) FROM appointments WHERE doctor_id = '{doctor_id}' AND scheduled_start = ('{sql_ts}'::timestamp AT TIME ZONE 'Asia/Ho_Chi_Minh') AND status != 'CANCELLED';",
    )
    db_row_count = int(db_count_raw)
    db_row_details = psql_query(
        db_name,
        f"SELECT id, appointment_code, patient_id, scheduled_start AT TIME ZONE 'Asia/Ho_Chi_Minh', status FROM appointments WHERE doctor_id = '{doctor_id}' AND scheduled_start = ('{sql_ts}'::timestamp AT TIME ZONE 'Asia/Ho_Chi_Minh');",
    )

    if created_cnt != 1 or conflict_cnt != 1 or unexpected_cnt != 0 or db_row_count != 1:
        raise RuntimeError(
            f"Double-booking invariant violated: created={created_cnt}, conflict={conflict_cnt}, unexpected={unexpected_cnt}, db_row_count={db_row_count}"
        )

    return {
        "k6_exit_code": proc.returncode,
        "doctor_id": doctor_id,
        "scheduled_start": scheduled_start,
        "booking_201_created": created_cnt,
        "booking_409_slot_conflict": conflict_cnt,
        "booking_unexpected_status": unexpected_cnt,
        "postgres_non_cancelled_row_count": db_row_count,
        "postgres_row_detail": db_row_details,
        "k6_stdout": proc.stdout,
    }


def run_real_e2e_flow(
    base_url: str,
    patient_token: str,
    doctor_token: str,
    doctor_id: str,
    scheduled_start: str,
    db_name: str,
) -> Dict[str, Any]:
    # Step 1: Real OCR Document Upload & Analysis
    run_tag = uuid.uuid4().hex[:8]
    pdf_bytes = build_lab_pdf_bytes([
        "BENH VIEN DAI HOC Y DUOC TP.HCM - PHONG XET NGHIEM",
        f"Ma ho so: LAB-E2E-{run_tag}   Ngay xet nghiem: 06/12/2026",
        "Benh nhan: Nguyen Van Binh   Tuoi: 48   Gioi tinh: Nam",
        "Chi dinh: Tam soat dai thao duong va roi loan lipid mau",
        "------------------------------------------------------------",
        "Glucose luc doi (Fasting Glucose):  8.9 mmol/L   (Ref: 3.9 - 6.1) [HIGH]",
        "HbA1c:                              7.8 %        (Ref: 4.0 - 5.6) [HIGH]",
        "Cholesterol toan phan:              6.4 mmol/L   (Ref: < 5.2)     [HIGH]",
        "LDL-Cholesterol:                    4.2 mmol/L   (Ref: < 3.4)     [HIGH]",
        "Creatinine huyet thanh:             88 umol/L    (Ref: 62 - 106)  [NORMAL]",
    ])
    ocr_status, ocr_body, ocr_ms = http_multipart(
        f"{base_url}/api/v1/documents/analyze",
        "file",
        f"lab_e2e_{run_tag}.pdf",
        pdf_bytes,
        "application/pdf",
        token=patient_token,
        timeout=90,
    )
    if ocr_status != 200 or not ocr_body.get("success"):
        raise RuntimeError(f"Step 1 OCR failed: HTTP {ocr_status} {ocr_body}")
    ocr_data = ocr_body["data"]
    medical_doc_id = ocr_data.get("documentId")
    if not medical_doc_id or not ocr_data.get("clinicalSummary"):
        raise RuntimeError(f"Step 1 OCR missing documentId/clinicalSummary: {ocr_data}")

    # Step 2: Real AI Symptom Triage
    triage_status, triage_body, triage_ms = http_json(
        "POST",
        f"{base_url}/api/v1/triage/assess",
        payload={
            "symptoms": "Khat nuoc nhieu, di tieu thuong xuyen ve dem, met moi va te bi chan nhe 2 tuan nay",
            "conversationHistory": [],
        },
        token=patient_token,
        timeout=60,
    )
    if triage_status != 200 or not triage_body.get("success"):
        raise RuntimeError(f"Step 2 Triage failed: HTTP {triage_status} {triage_body}")
    triage_data = triage_body["data"]
    triage_session_id = triage_data.get("sessionId")
    if not triage_session_id or not triage_data.get("primarySpecialtySlug"):
        raise RuntimeError(f"Step 2 Triage missing sessionId/primarySpecialtySlug: {triage_data}")

    # Step 3: Book Appointment linking OCR Document + Triage Session
    book_status, book_body, book_ms = http_json(
        "POST",
        f"{base_url}/api/v1/appointments",
        payload={
            "doctorId": doctor_id,
            "scheduledStart": scheduled_start,
            "consultationType": "IN_PERSON",
            "notes": "E2E real demo flow: dau hieu dai thao duong kem xet nghiem HbA1c 7.8%",
            "medicalDocumentId": medical_doc_id,
            "triageSessionId": triage_session_id,
        },
        token=patient_token,
        timeout=30,
    )
    if book_status != 201 or not book_body.get("success"):
        raise RuntimeError(f"Step 3 Booking failed: HTTP {book_status} {book_body}")
    book_data = book_body["data"]
    appointment_id = book_data["id"]

    # Step 4a: Doctor Starts Encounter (SCHEDULED -> IN_PROGRESS)
    start_status, start_body, start_ms = http_json(
        "PATCH",
        f"{base_url}/api/v1/appointments/{appointment_id}/status",
        payload={"status": "IN_PROGRESS"},
        token=doctor_token,
        timeout=30,
    )
    if start_status != 200 or not start_body.get("success") or start_body["data"].get("status") != "IN_PROGRESS":
        raise RuntimeError(f"Step 4a Start Encounter failed: HTTP {start_status} {start_body}")

    # Step 4b: Doctor Complete Clinical Encounter (Chief Complaint + ICD-10 + Treatment Plan + Notes)
    clinical_status, clinical_body, clinical_ms = http_json(
        "POST",
        f"{base_url}/api/v1/appointments/{appointment_id}/complete-clinical",
        payload={
            "chiefComplaint": "Met moi, khat nuoc nhieu, HbA1c 7.8% va LDL-C 4.2 mmol/L",
            "icd10Code": "E11.9",
            "icdVersion": "ICD-10",
            "icd10Name": "Dai thao duong khong phu thuoc insulin, khong co bien chung",
            "treatmentPlan": "Kiem soat duong huyet va mo mau, che do an it tinh bot, tai kham sau 30 ngay.",
            "consultationNotes": "Da xem ket qua xet nghiem PDF va tom tat SBAR Triage AI.",
            "followUpDate": (datetime.date.today() + datetime.timedelta(days=30)).isoformat(),
        },
        token=doctor_token,
        timeout=30,
    )
    if clinical_status != 200 or not clinical_body.get("success"):
        raise RuntimeError(f"Step 4b Complete Clinical failed: HTTP {clinical_status} {clinical_body}")
    clinical_data = clinical_body["data"]
    if clinical_data.get("status") != "COMPLETED" or (clinical_data.get("icd10Code") or clinical_data.get("icdCode")) != "E11.9":
        raise RuntimeError(f"Step 4b Clinical response unexpected: {clinical_data}")

    # Step 5: Direct PostgreSQL Verification of completed appointment
    appt_row = psql_query(
        db_name,
        f"SELECT appointment_code, status, icd_code, treatment_plan, medical_document_id, triage_session_id FROM appointments WHERE id = '{appointment_id}';",
    )
    if "COMPLETED" not in appt_row or "E11.9" not in appt_row:
        raise RuntimeError(f"Completed appointment DB verification failed: appt_row={appt_row}")

    return {
        "step1_ocr": {
            "http_status": ocr_status,
            "latency_ms": round(ocr_ms, 2),
            "document_id": medical_doc_id,
            "indicators_count": len(ocr_data.get("indicators") or []),
            "recommended_specialty": ocr_data.get("recommendedSpecialtySlug"),
            "model_used": ocr_data.get("modelUsed"),
        },
        "step2_triage": {
            "http_status": triage_status,
            "latency_ms": round(triage_ms, 2),
            "session_id": triage_session_id,
            "primary_specialty": triage_data.get("primarySpecialtySlug"),
            "urgency_level": triage_data.get("urgencyLevel"),
            "matched_doctors_count": len(triage_data.get("matchedDoctors") or []),
            "model_used": triage_data.get("modelUsed"),
        },
        "step3_booking": {
            "http_status": book_status,
            "latency_ms": round(book_ms, 2),
            "appointment_id": appointment_id,
            "appointment_code": book_data.get("appointmentCode"),
            "status": book_data.get("status"),
            "scheduled_start": scheduled_start,
        },
        "step4a_start_encounter": {
            "http_status": start_status,
            "latency_ms": round(start_ms, 2),
            "status": start_body["data"].get("status"),
        },
        "step4b_complete_clinical": {
            "http_status": clinical_status,
            "latency_ms": round(clinical_ms, 2),
            "status": clinical_data.get("status"),
            "icd_code": clinical_data.get("icd10Code") or clinical_data.get("icdCode"),
            "treatment_plan": clinical_data.get("treatmentPlan"),
        },
        "step5_postgres_verification": {
            "appointment_row": appt_row,
        },
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Run T24 k6 real double-booking & T25 real E2E demo flow.")
    parser.add_argument("--base-url", default=DEFAULT_BASE_URL)
    parser.add_argument("--port", type=int, default=8080)
    parser.add_argument("--db-name", default=DEFAULT_TEMP_DB)
    parser.add_argument("--redis-db", default=DEFAULT_REDIS_DB)
    parser.add_argument("--doctor-id", default=DEFAULT_DOCTOR_ID)
    parser.add_argument("--manage-backend", action="store_true", help="Create temp DB, boot Spring Boot on --port, and clean up.")
    parser.add_argument("--skip-frontend-build", action="store_true", help="Skip npm run build check.")
    parser.add_argument("--output", default="", help="Optional JSON report path.")
    args = parser.parse_args()

    proc: Optional[subprocess.Popen] = None
    temp_log = ROOT_DIR / "backend" / ".concurrency_e2e_backend.log"
    report: Dict[str, Any] = {
        "timestamp": datetime.datetime.now(datetime.timezone.utc).isoformat(),
        "base_url": args.base_url,
        "db_name": args.db_name,
    }

    try:
        print("1) Verifying frontend VITE_USE_MOCK=false & production build...")
        report["frontend"] = verify_frontend_no_mock(run_build=not args.skip_frontend_build)
        print(f"   ✅ Frontend VITE_USE_MOCK=false verified | build={report['frontend']['build_summary']}")

        if args.manage_backend:
            print(f"2) Creating clean PostgreSQL DB `{args.db_name}` & starting Spring Boot on port {args.port}...")
            create_temp_db(args.db_name, args.redis_db)
            proc = start_backend(args.port, args.db_name, args.redis_db, temp_log)
            ready_data = wait_for_ready(args.base_url, timeout_sec=150)
            report["health_ready"] = ready_data
            print(f"   ✅ Backend READY: {ready_data}")
        else:
            ready_data = wait_for_ready(args.base_url, timeout_sec=30)
            report["health_ready"] = ready_data

        print("3) Authenticating verified patients & doctor + finding open slots...")
        token_1, _ = login(args.base_url, DEFAULT_PATIENT_1_EMAIL, DEFAULT_PATIENT_PASSWORD)
        token_2, _ = login(args.base_url, DEFAULT_PATIENT_2_EMAIL, DEFAULT_PATIENT_PASSWORD)
        doctor_token, _ = login(args.base_url, DEFAULT_DOCTOR_EMAIL, DEFAULT_DOCTOR_PASSWORD)
        slot_1, slot_2 = find_two_open_slots(args.base_url, args.doctor_id)
        print(f"   ✅ Slot #1 (k6 race): {slot_1} | Slot #2 (E2E): {slot_2}")

        print("4) Running T24: k6 double-booking concurrency test + PostgreSQL row count proof...")
        report["t24_double_booking"] = run_k6_double_booking(
            args.base_url, token_1, token_2, args.doctor_id, slot_1, args.db_name
        )
        print(
            f"   ✅ T24 PASSED: 201={report['t24_double_booking']['booking_201_created']}, "
            f"409={report['t24_double_booking']['booking_409_slot_conflict']}, "
            f"DB rows={report['t24_double_booking']['postgres_non_cancelled_row_count']}"
        )

        print("5) Running T25: Real E2E flow (OCR -> Triage -> Booking -> In-Progress -> Clinical Encounter -> DB)...")
        report["t25_e2e_flow"] = run_real_e2e_flow(
            args.base_url, token_1, doctor_token, args.doctor_id, slot_2, args.db_name
        )
        print(
            f"   ✅ T25 PASSED: OCR={report['t25_e2e_flow']['step1_ocr']['http_status']}, "
            f"Triage={report['t25_e2e_flow']['step2_triage']['http_status']}, "
            f"Book={report['t25_e2e_flow']['step3_booking']['http_status']}, "
            f"StartEncounter={report['t25_e2e_flow']['step4a_start_encounter']['http_status']}, "
            f"CompleteClinical={report['t25_e2e_flow']['step4b_complete_clinical']['http_status']}, "
            f"ICD={report['t25_e2e_flow']['step4b_complete_clinical']['icd_code']}"
        )

        if args.output:
            out_path = Path(args.output)
            out_path.parent.mkdir(parents=True, exist_ok=True)
            out_path.write_text(json.dumps(report, indent=2, ensure_ascii=False), encoding="utf-8")
            print(f"📄 Saved JSON report to {out_path}")

        print("\n=== FULL JSON SUMMARY ===")
        print(json.dumps(report, indent=2, ensure_ascii=False))
        return 0
    finally:
        if args.manage_backend:
            print("🧹 Stopping temporary port 8080 backend and cleaning up temporary DB/Redis...")
            stop_backend(proc, args.port)
            drop_temp_db(args.db_name, args.redis_db)
            if temp_log.exists():
                temp_log.unlink()
            remaining_pids = port_pids(args.port)
            print(f"🧹 Port {args.port} listener PIDs after cleanup: {remaining_pids}")


if __name__ == "__main__":
    sys.exit(main())
