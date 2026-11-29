# Capstone Project Report — Report 6: Release Package & User Guides
## MediAssist-AI Clinical Triage, Multimodal Document OCR & O2O Healthcare Platform

> **Project Code:** `MEDIASSIST-KLTN-2026` | **Document Version:** `2.1` | **Date:** `2026-11-28`  
> **Synchronized Publication:** [Report 7 Master on Google Docs](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit)

---

## I. Record of Changes

| Date | A*M, D | In Charge | Change Description |
| :---: | :---: | :--- | :--- |
| 2026-11-19 | A | MediAssist Team | Initial Release Package & User Manual embedded in Report 7 Chapter VI. |
| 2026-11-22 | M | QA Lead & Tech Lead | **Separated into standalone FPT Report 6 template document**, updated Swagger port (`:5001`), Flyway `V1–V24`, `38` test classes (`328/328`), and linked UI screenshots (`EV-10a`, `EV-10b`, `EV-12a`, `EV-12b`). |
| 2026-11-28 | M | QA Lead & Tech Lead | Synchronized `feature/telehealth-stripe-storage`: Flyway `V1–V26` (`18` tables), `17` Controllers / `103` REST endpoints (+ STOMP WebSocket), `43` test classes (`368/368 PASS`), `2,338` Vite modules, Hybrid Telehealth Video/Chat (`TelehealthRoomModal`), `StripeCheckoutPage`, Supabase multipart storage, `ClinicalSafetyGuardrailService`, 12-domain WHRF search, and `V25` Doctor Vetting. |

---

## II. Deliverable Package

All MediAssist-AI source code, infrastructure manifests, test automation suites, and **7 separated FPT Capstone Reports** are version-controlled cleanly under GitFlow (`develop` integration branch; tagged releases on `master`).

| No | Deliverable Item | Repository Path & Packaging Format |
| :---: | :--- | :--- |
| 1 | **Report 1 – Project Charter & Plan** | [`../report_1/REPORT_1_PROJECT_CHARTER_AND_PLAN.md`](../report_1/REPORT_1_PROJECT_CHARTER_AND_PLAN.md) |
| 2 | **Report 2 – Requirements Analysis & Domain Model** | [`../report_2/REPORT_2_REQUIREMENTS_ANALYSIS_AND_DOMAIN_MODEL.md`](../report_2/REPORT_2_REQUIREMENTS_ANALYSIS_AND_DOMAIN_MODEL.md) |
| 3 | **Report 3 – Software Requirements Specification (SRS)** | [`../report_3/REPORT_3_SRS_SOFTWARE_REQUIREMENTS_SPECIFICATION.md`](../report_3/REPORT_3_SRS_SOFTWARE_REQUIREMENTS_SPECIFICATION.md) |
| 4 | **Report 4 – Software Design Description (SDD) & DB** | [`../report_4/REPORT_4_SDD_SOFTWARE_DESIGN_DOCUMENT.md`](../report_4/REPORT_4_SDD_SOFTWARE_DESIGN_DOCUMENT.md) & [`../report_4/DATABASE_DESIGN.md`](../report_4/DATABASE_DESIGN.md) |
| 5 | **Report 5 – Software Test Documentation + Excels** | [`../report_5/REPORT_5_SOFTWARE_TEST_DOCUMENTATION.md`](../report_5/REPORT_5_SOFTWARE_TEST_DOCUMENTATION.md), `Report5_Unit_Test.xlsx`, `Report5_Test_Report.xlsx` |
| 6 | **Report 6 – Release Package & User Guides** | [`./REPORT_6_RELEASE_PACKAGE_AND_USER_GUIDES.md`](./REPORT_6_RELEASE_PACKAGE_AND_USER_GUIDES.md) *(This Document)* |
| 7 | **Report 7 – Final Capstone Project Report** | [`../report_7/REPORT_7_FINAL_PROJECT_REPORT.md`](../report_7/REPORT_7_FINAL_PROJECT_REPORT.md) & [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) |
| 8 | Complete Backend & Frontend Source Code | `backend/` (Java 21 / Spring Boot 3.4.3 — 17 Controllers, 33 Services, 17 Repositories) & `frontend/` (React 18 / TypeScript / Vite 6) |
| 9 | Database Schema & Migrations (`V1–V26`) | `backend/src/main/resources/db/migration/V1` .. `V26__telehealth_online_and_chat.sql` |
| 10 | Docker Infrastructure & Load Suites | `docker-compose.yml`, `docker-compose.prod.yml`, `tests/k6/` & `scripts/meddies_pipeline/` |

---

## III. Installation Guides

### 1. System Requirements

#### 1.1 Hardware Requirements

| Component | Minimum | Recommended |
| :--- | :--- | :--- |
| **Processor** | 2 vCPU (x86_64 / ARM64) | 4+ Core Modern CPU |
| **Memory (RAM)** | 4 GB | 8 GB – 16 GB |
| **Disk Space** | 10 GB free SSD | 20 GB+ SSD (Docker images + Maven `.m2`) |
| **Network** | Broadband Internet (4 Mbps+) | Low-latency Fiber (Gemini / Supabase / Stripe Sandbox) |

#### 1.2 Software Requirements

| Tool / Runtime | Required Version | Purpose |
| :--- | :--- | :--- |
| Operating System | Windows 11, macOS 13+, or Ubuntu 22.04+ LTS | Host workstation or VPS runtime |
| Java Development Kit | JDK 21 LTS (`JAVA_HOME` configured) | Spring Boot 3.4.3 + Virtual Threads |
| Apache Maven | Maven 3.9+ | Builds backend & runs **368 Surefire unit tests** |
| Node.js & npm | Node.js v20+ LTS & npm 10+ | Builds React 18 SPA & Playwright Chromium |
| Docker Desktop / Engine | Docker 24+ & Docker Compose v2 | Runs `pgvector:pg16`, Redis 7, pgweb, and Mailpit |

### 2. Installation Instructions

#### 2.1 Infrastructure & Database (Docker Compose)
```bash
git clone https://github.com/vinhhotff/KLTN-medical-assistant.git
cd KLTN-medical-assistant
cp .env.example .env
docker compose up -d
```
Exposes PostgreSQL `pgvector` (`localhost:5433`), Redis 7 (`localhost:6379`), pgweb (`http://localhost:8081`), and Mailpit SMTP (`1025` / Web Inbox `http://localhost:8025`).

#### 2.2 Back-end (Spring Boot 3.4.3 / Java 21)
Flyway migrations (`V1` through `V26`) automatically initialize all 18 3NF tables, HNSW/GIN vector indexes, telehealth consultation chat (`consultation_messages`), and clinic seed accounts on boot.
```bash
cd backend
mvn test              # Verifies all 43 test classes (368/368 PASS)
mvn spring-boot:run   # Starts backend API on port 5001 & Swagger UI at http://localhost:5001/swagger-ui.html
```

#### 2.3 Front-end (React 18 / Vite 6)
```bash
cd frontend
npm install
npm run build         # Verifies 2,338 modules with 0 TypeScript strict errors
npm run dev           # Launches React SPA at http://localhost:5173
```

---

## IV. User Manual

### 1. Overview
MediAssist-AI coordinates end-to-end clinical delivery across **4 integrated operational workflows** for Patients, Licensed Doctors, and Clinic Administrators.

### 2. Workflow 1: Patient AI Symptom Triage, Red-Flag Defense & Semantic Doctor Discovery
1. Sign in at `/login` (Email/Password or Google OAuth2 SSO) and verify email via Mailpit/inbox (`/verify-email`) to unlock bookings & payments.
2. Enter Vietnamese symptoms at `/patient/triage`: `ClinicalQueryDefenseEngine` immediately checks 115 emergency Red-Flag keywords (`RedFlagService`) with Unicode word-boundary rules (`Pattern.UNICODE_CHARACTER_CLASS`), isolates NegEx negations, and `ClinicalSafetyGuardrailService` enforces the **zero-prescription guardrail** while producing structured **SBAR guidance** alongside non-diagnostic specialist links.
3. Discover matched physicians at `/patient/doctors` (1536-d `pgvector` HNSW + 12-domain `SpecialtyDomain` matrix + calibrated WHRF ranking with contrastive divergence penalty), book an `IN_PERSON` or `ONLINE` telehealth 30-minute slot (`08:00–17:00`), complete Stripe Checkout Sandbox (`/payment/stripe-checkout`) / Mock VietQR (`/payment/success`), filter appointments & review consultation chat history on `PatientDashboard`, join live WebRTC/STOMP video & chat at `/consultation/:id` (`TelehealthRoomModal`, `ConsultationChatPanel`), or cancel anytime (`PAID` appointments automatically transition to `CANCELLED` + `REFUNDED`).

![Patient AI Symptom Triage Portal](../docs/images/test_evidence/stamped/ev_10a_ui_patient_triage.png)

### 3. Workflow 2: Multimodal Medical Document OCR, LOINC Interpretation & Payment Quota
1. Open `/patient/documents` to upload PDF/PNG/JPEG lab sheets (`<= 10MB`) or download synthetic test samples via **Sample Random PDF** (`MeddiesPdfGeneratorService`), optionally scrubbing CCCD/phone PII via `/api/v1/pii/deidentify`.
2. Inspect parsed LOINC (`3280/QD-BYT`) abnormal indicators and retrieve private S3 originals through temporary 15-minute signed URLs.
3. Purchase extra AI scan quota or **MediPass VIP** via Stripe Checkout Sandbox / Mock VietQR and inspect instant electronic receipts at `/payment/success`.

![Stripe VIP_MONTHLY Digital Receipt E2E](../docs/images/test_evidence/stamped/ev_12a_payment_success.png)

![Paid Appointment Cancel & Auto-Refund Flow](../docs/images/test_evidence/stamped/ev_12b_payment_refund_flow.png)

### 4. Workflow 3: Doctor Clinical Workstation, Hybrid Telehealth & EMR ICD-10 Prescription
1. Review daily KPIs and advance waiting patients at `/doctor` (`DoctorDashboard`) via **Call Next Patient** (`CHECKED_IN` prioritized before `SCHEDULED`), or launch live `ONLINE` video/chat consultations directly inside `TelehealthRoomModal` (Picture-in-Picture WebRTC + STOMP/REST chat + integrated EMR).
2. Inspect attached SBAR triage summaries and lab scans side-by-side at `/doctor/patients` (`PatientAccessGuard` enforces `CARE_RELATIONSHIP` and writes immutable `VIEW_PATIENT_RECORD` audit trails).
3. Record vital signs, select **WHO ICD-10** diagnoses via `< 30ms` autocomplete (`icd_code`, `icd_version`), issue prescriptions with allergy checks, and book follow-up slots.

### 5. Workflow 4: Admin Enterprise Governance, CCHN Vetting, AI FinOps & Audit
1. Monitor system metrics, AI FinOps token spending (`USD`/`VND` by model/feature, including `gemini-3.8-flash`), and toggle Online Neural AI vs Offline Hashing Mode at `/admin`.
2. Verify doctor medical licenses (`CCHN`, `verification_status`, `scope_of_practice`, `license_document_storage_path` via `V25` & `POST /api/v1/storage/doctor/license`) at `/admin/doctors`, manage account lockouts/roles at `/admin/users`, curate specialty taxonomies (`/admin/specialties`), and inspect `audit_logs` (`/admin/audit-logs`).

![Doctor Clinical Workstation & Admin FinOps Observatory](../docs/images/test_evidence/stamped/ev_10b_ui_doctor_admin.png)
