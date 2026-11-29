# Capstone Project Report — Report 5: Software Test Documentation
## MediAssist-AI Clinical Triage, Multimodal Document OCR & O2O Healthcare Platform

> **Project Code:** `MEDIASSIST-KLTN-2026` | **Document Version:** `2.1` | **Date:** `2026-11-28`  
> **Synchronized Publication:** [Report 7 Master on Google Docs](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) | **Excel Workbooks:** [`Report5_Unit_Test.xlsx`](./Report5_Unit_Test.xlsx) & [`Report5_Test_Report.xlsx`](./Report5_Test_Report.xlsx)

---

## I. Record of Changes

| Date | A*M, D | In Charge | Change Description |
| :---: | :---: | :--- | :--- |
| 2026-11-06 | A | MediAssist QA & Dev Team | Initial Report 5 test strategy, 36 unit test classes baseline, k6 stress & HNSW benchmarks. |
| 2026-11-15 | M | Core Dev & QA Team | Expanded unit test suite to 37 classes / 322 tests (Mail privacy, Doctor V24 vetting, RateLimiter). |
| 2026-11-22 | A | QA Lead & Tech Lead | **Separated FPT Template Pack (`report_1`–`report_7`), completed Payment & Auto-Refund unit (`AppointmentRefundServiceTest` + `PaymentServiceTest` -> 38 classes / 328 tests PASS) and Playwright E2E tests (`payment-refund.spec.ts` 5/5 PASS), generated `Report5_Unit_Test.xlsx` & `Report5_Test_Report.xlsx`, and stamped Test Case IDs (`UTC-*` / `TC-*`) onto all 14 evidence images (`EV-01`–`EV-12b`).** |
| 2026-11-28 | M | QA Lead & Core Dev | **Telehealth, Stripe Checkout, Supabase Storage & AI Guardrail Sync (`feature/telehealth-stripe-storage`):** Added Flyway V25/V26, `ConsultationController`/`Service`, `StorageController`, `StripePaymentGateway`, `ClinicalSafetyGuardrailService`, 12-domain specialty matrix & WHRF calibration; expanded backend suite to **43 classes / 368 tests PASS (100%)**, frontend strict build to **2,338 modules (0 errors)**, and Excel workbooks (`UT01`–`UT43`, `SC01`–`SC25` / 68 TCs). |

*\*A - Added  M - Modified  D - Deleted*

---

## II. Testing Documentation

### 1. Scope of Testing

Testing covers full-stack functional verification, clinical AI guardrail boundaries (115 Emergency Red-Flags, NegEx negation isolation, out-of-distribution suppression, Decree 13 PII masking), Zero-Trust security (Dual-Transport JWT, Google OAuth2 SSO, OWASP API1 BOLA/IDOR `PatientAccessGuard`, SHA-256 verification/reset tokens, private Supabase S3 15-minute signed URLs), financial integrity (**Stripe Checkout Sandbox / Mock VietQR / Webhook Idempotency / Automated Appointment Cancellation Refunds**), strict TypeScript frontend builds, Playwright end-to-end flows, and k6 concurrency benchmarks.

| Feature Domain | Scope & Verified Functions | Target Roles | Primary Test Classes / Specs |
| :--- | :--- | :--- | :--- |
| **Auth, SSO & Email Gate** | Login, JWT cookies, Google OAuth2 SSO, 5-attempt lockout, SHA-256 email verification & password reset | Guest, Patient, Doctor, Admin | `AuthServiceEmailVerificationTest`, `OAuth2SecurityTest`, `SecurityHardeningTest`, `auth.spec.ts` |
| **AI Triage & Defense** | Stage-1 115 Red-Flag Regex, Vietnamese slang normalization, NegEx isolation, OOD filter, SBAR summary | Patient | `ClinicalQueryDefenseEngineTest`, `RedFlagServiceTest`, `TriageServiceTest`, `triage.spec.ts` |
| **Semantic Search & AI Mode** | 1536-d OpenAI embedding vs FNV-1a local hashing fallback, pgvector HNSW + WHRF ranking | Patient, Admin | `DoctorSemanticSearchServiceTest`, `EmbeddingServiceTest`, `AiModelRouterTest`, `doctor-search.spec.ts` |
| **Vision OCR & Private S3** | MIME/10MB upload validation, LOINC parsing, private S3 15m signed URLs, Meddies PDF | Patient, Doctor | `MedicalDocumentAnalysisServiceTest`, `MedicalDocumentFileAccessServiceTest`, `SupabaseStorageServiceTest`, `document-scan.spec.ts` |
| **Booking, Queue & EMR ICD-10** | 30m slot collision lock, reschedule cutoff, STT queue, check-in/call-next, WHO ICD-10 encounter | Patient, Doctor, Admin | `AppointmentServiceTest`, `DoctorServiceTest`, `ClinicalOntologyServiceTest`, `doctor-encounter.spec.ts` |
| **Payment & Auto-Refund** | Stripe Sandbox / VietQR checkout, webhook idempotency, 403 cross-user protection, PAID cancel -> REFUNDED | Patient, Admin | **`PaymentServiceTest` (17/17), `StripePaymentGatewayTest` (8/8), `AppointmentServiceTest` (36/36), `payment-refund.spec.ts` (5/5)** |
| **BOLA/IDOR & Governance** | `PatientAccessGuard` `CARE_RELATIONSHIP` checks, audit logs, CCHN vetting, AI FinOps token costs | Doctor, Admin | `PatientAccessGuardTest`, `PatientRecordAccessControllerTest`, `AdminVettingServiceTest`, `admin-finops.spec.ts` |

### 2. Test Strategy

#### 2.1 Testing Types

| Type | Objective | Technique & Tooling | Completion Criteria |
| :--- | :--- | :--- | :--- |
| **Unit & Algorithm Testing** | Verify isolated service rules, clinical guardrails, refund state transitions & idempotency | JUnit 5 + Mockito (`mvn test`) | **100% PASS (368/368)** across 43 classes, 0 skipped |
| **API Slice & Security Testing** | Verify Spring Security filters, 401/403 BOLA/IDOR rejection & malformed payload guards | MockMvc (`*ControllerTest`, `*EndpointTest`) | 0 unauthorized record leaks |
| **Functional & E2E Testing** | Verify multi-role UI workflows including Stripe/VietQR receipt & paid cancellation refund | `tsc && vite build` + Playwright Chromium `1.50.0` | **0 TS build errors (2,338 modules)**; core flows pass |
| **Load, Stress & Cache Benchmark** | Verify P95 latency, L1 Caffeine vs L2 Redis hit ratio & HNSW index speed | Grafana k6 (`500 VUs`) + Python eval scripts | `< 0.5%` HTTP error (`0.00%` measured) at `> 6,000 req/s` |

#### 2.2 Test Levels

| Type of Tests | Unit | Integration | System | Acceptance |
| :--- | :---: | :---: | :---: | :---: |
| Unit & Algorithm Testing (JUnit 5 + Mockito) | X | | | |
| API Slice & OWASP Security Testing (MockMvc) | | X | | |
| k6 Load, HNSW & Two-Layer Cache Benchmarking | | X | X | |
| Frontend Strict Build & Playwright E2E Suites | | | X | X |

#### 2.3 Supporting Tools

| Purpose | Tool | Vendor / Open-Source | Version |
| :--- | :--- | :--- | :--- |
| Backend Unit & Slice Runner | Apache Maven Surefire / JUnit 5 / Mockito | Apache / Open-Source | Maven `3.9.11` / Surefire `3.5.2` / Java 21 |
| Frontend Compiler & Bundler | TypeScript & Vite | Microsoft / Open-Source | TS `5.8.2` / Vite `6.4.3` |
| End-to-End Browser Automation | Playwright Test (Chromium) | Microsoft / Open-Source | `@playwright/test 1.50.0` |
| Stress Load & Vector Benchmark | Grafana k6 + Python 3.12 | Grafana / Open-Source | k6 `500 VUs` + `pgvector` HNSW |

### 3. Test Plan

#### 3.1 Human Resources

| Worker / Doer | Role | Specific Responsibilities |
| :--- | :---: | :--- |
| Tech Lead & Architect | Leader | Define safety/security invariants, review Test Plan, approve defect closures |
| Core Developers | Member | Author & maintain 38 Backend JUnit 5/Mockito classes and fix defects |
| Technical Writer / QA | Member | Curate Playwright E2E regression suites, maintain Excel workbooks & evidence mapping |

#### 3.2 Test Environment

| Purpose | Tool | Provider | Version |
| :--- | :--- | :--- | :--- |
| Backend API Runtime | Spring Boot 3.4.3 (Virtual Threads) | Pivotal / Adoptium JDK | Java 21 LTS (`:5001`) |
| Vector & Relational DB | PostgreSQL 16 + `pgvector` + `pg_trgm` | PostgreSQL Global Dev | PG 16 (`:5433`, Flyway V1–V26) |
| Distributed Cache & Mail | Redis 7 Alpine + Mailpit SMTP | Redis / Axllent | Redis 7 (`:6379`), Mailpit (`:1025/:8025`) |
| Frontend Browser Host | Vite + Headless Chromium | Google / Playwright | React `18.3`, Chromium `v1248` (`:5173`) |

#### 3.3 Test Milestones

| Milestone Task | Scope Summary | Status |
| :--- | :--- | :---: |
| M1–M2 Unit Test Baseline | Auth, OAuth2, 5-Stage Clinical Query Defense, Red-Flag 115 | Completed |
| M3–M4 Storage, OCR & Billing | Supabase signed URLs, Gemini Vision LOINC, Stripe/Mock VietQR checkout | Completed |
| M5–M6 Clinical ICD-10 & Security | V23/V24 migrations, `PatientAccessGuard`, Email verification & After-Commit privacy | Completed |
| M7 Defense Acceptance & Payment/Refund Completion | `38/38` classes (`328/328` PASS), `payment-refund.spec.ts` (`5/5` PASS), Excel matrices & Stamped Evidence | Completed (2026-11-22) |
| M8 Telehealth, Stripe Checkout, Storage & AI Guardrail | V25/V26 migrations, WebRTC+STOMP Telehealth, `StripeCheckoutPage`, `StorageController`, `ClinicalSafetyGuardrailService`, 12-domain WHRF search (`43/43` classes / `368/368` PASS, `2,338` FE modules) | **Completed (2026-11-28)** |

---

### 4. Test Cases

Official structured test workbooks edited directly on top of the original FPT University Capstone Excel templates (preserving University logo, borders, merges, dropdown validations & Excel formulas) are included in this directory:
* **Unit Test Cases Workbook:** [`Report5_Unit_Test.xlsx`](./Report5_Unit_Test.xlsx) (`47` sheets: `Guideline`, `Cover`, `Functions`, dynamic `Statistics` = `368/368 PASS 100%`, and **43 individual sheets `UT01`–`UT43`** mapping 1-to-1 every single Backend Test Class and all 368 `@Test` methods to `EV-01`..`EV-11`).
* **System / Screen-by-Screen Test Report Workbook:** [`Report5_Test_Report.xlsx`](./Report5_Test_Report.xlsx) (`28` sheets: `Cover`, `Test Cases`, dynamic `Test Statistics` = `66 Passed / 2 Failed / 68 TCs` [`97.06%`], and **25 individual sheets `SC01`–`SC25`** mapping 1-to-1 **all 24 physical React UI pages/flows** + Perf/Security benchmarks, with explicit **`Evidence ID`** & **`Screenshot File`** columns).

#### 4.1 Complete Backend Unit Test Inventory (43 Test Classes / 368 Tests PASS 100%)

| # | Test Class | Package | Tests Run | Status | Mapped Evidence ID |
| :---: | :--- | :--- | :---: | :---: | :---: |
| 1 | `AiUsageAnalyticsServiceTest` | `com.mediassist` | **3** | **PASS** | `EV-01, EV-02` |
| 2 | `AppointmentServiceTest` | `com.mediassist` | **36** | **PASS** | `EV-01, EV-11` |
| 3 | `DoctorReviewServiceTest` | `com.mediassist` | **7** | **PASS** | `EV-01, EV-02` |
| 4 | `DoctorSemanticSearchServiceTest` | `com.mediassist` | **12** | **PASS** | `EV-01, EV-02` |
| 5 | `DoctorServiceTest` | `com.mediassist` | **12** | **PASS** | `EV-01, EV-02` |
| 6 | `EmbeddingServiceTest` | `com.mediassist` | **7** | **PASS** | `EV-01, EV-02` |
| 7 | `MeddiesPdfGeneratorServiceTest` | `com.mediassist` | **3** | **PASS** | `EV-01, EV-02` |
| 8 | `MedicalDocumentAnalysisServiceTest` | `com.mediassist` | **28** | **PASS** | `EV-01, EV-02` |
| 9 | `MedicalDocumentFileEndpointTest` | `com.mediassist` | **7** | **PASS** | `EV-01, EV-03` |
| 10 | `MedicalDocumentValidatorTest` | `com.mediassist` | **5** | **PASS** | `EV-01, EV-02` |
| 11 | `MedicalPiiServiceTest` | `com.mediassist` | **4** | **PASS** | `EV-01, EV-03` |
| 12 | `NotificationServiceTest` | `com.mediassist` | **4** | **PASS** | `EV-01, EV-02` |
| 13 | `OAuth2SecurityTest` | `com.mediassist` | **15** | **PASS** | `EV-01, EV-02` |
| 14 | `PatientProfileServiceTest` | `com.mediassist` | **4** | **PASS** | `EV-01, EV-02` |
| 15 | `PatientRecordAccessControllerTest` | `com.mediassist` | **8** | **PASS** | `EV-01, EV-03` |
| 16 | `RedFlagServiceTest` | `com.mediassist` | **5** | **PASS** | `EV-01, EV-03` |
| 17 | `SecurityHardeningTest` | `com.mediassist` | **10** | **PASS** | `EV-01, EV-02` |
| 18 | `TriageServiceTest` | `com.mediassist` | **6** | **PASS** | `EV-01, EV-02` |
| 19 | `TwoLayerCacheServiceTest` | `com.mediassist` | **4** | **PASS** | `EV-01, EV-02` |
| 20 | `AiModelRouterTest` | `com.mediassist.ai` | **5** | **PASS** | `EV-01, EV-02` |
| 21 | `AuthControllerPasswordResetTest` | `com.mediassist.controller` | **5** | **PASS** | `EV-01, EV-02` |
| 22 | `SystemConfigControllerTest` | `com.mediassist.controller` | **3** | **PASS** | `EV-01, EV-02` |
| 23 | `AppointmentMailPrivacyTest` | `com.mediassist.mail` | **4** | **PASS** | `EV-01, EV-02` |
| 24 | `EmailServiceTest` | `com.mediassist.mail` | **6** | **PASS** | `EV-01, EV-02` |
| 25 | `MailNotificationListenerTest` | `com.mediassist.mail` | **10** | **PASS** | `EV-01, EV-02` |
| 26 | `MailTransactionPhaseTest` | `com.mediassist.mail` | **3** | **PASS** | `EV-01, EV-02` |
| 27 | `AdminVettingServiceTest` | `com.mediassist.service` | **19** | **PASS** | `EV-01, EV-02` |
| 28 | `AuthServiceEmailVerificationTest` | `com.mediassist.service` | **19** | **PASS** | `EV-01, EV-02` |
| 29 | `AuthServicePasswordResetTest` | `com.mediassist.service` | **10** | **PASS** | `EV-01, EV-02` |
| 30 | `ClinicalOntologyServiceTest` | `com.mediassist.service` | **8** | **PASS** | `EV-01, EV-02` |
| 31 | `ClinicalQueryDefenseEngineTest` | `com.mediassist.service` | **5** | **PASS** | `EV-01, EV-03` |
| 32 | `ClinicalRagServiceTest` | `com.mediassist.service` | **3** | **PASS** | `EV-01, EV-02` |
| 33 | `MedicalDocumentFileAccessServiceTest` | `com.mediassist.service` | **11** | **PASS** | `EV-01, EV-02` |
| 34 | `PatientAccessGuardTest` | `com.mediassist.service` | **6** | **PASS** | `EV-01, EV-03` |
| 35 | `PaymentServiceTest` | `com.mediassist.service` | **17** | **PASS** | `EV-01, EV-12a` |
| 36 | `SecurityRateLimiterEmailFlowTest` | `com.mediassist.service` | **3** | **PASS** | `EV-01, EV-02` |
| 37 | `SupabaseStorageServiceTest` | `com.mediassist.service` | **15** | **PASS** | `EV-01, EV-02` |
| 38 | `AuthServiceDoctorRegistrationTest` | `com.mediassist.service` | **2** | **PASS** | `EV-01, EV-02` |
| 39 | `ClinicalSafetyGuardrailServiceTest` | `com.mediassist.service` | **6** | **PASS** | `EV-01, EV-03` |
| 40 | `ConsultationControllerTest` | `com.mediassist.controller` | **4** | **PASS** | `EV-01, EV-02` |
| 41 | `ConsultationServiceTest` | `com.mediassist.service` | **8** | **PASS** | `EV-01, EV-02` |
| 42 | `StorageControllerTest` | `com.mediassist.controller` | **8** | **PASS** | `EV-01, EV-02` |
| 43 | `StripePaymentGatewayTest` | `com.mediassist.service` | **8** | **PASS** | `EV-01, EV-12a` |
| — | **TOTAL (43 Classes)** | `com.mediassist.*` | **368** | **100% PASS** | **`EV-01`..`EV-03`, `EV-11`, `EV-12a`** |

#### 4.2 Completed Payment & Auto-Refund Test Cases (`UTC-PAY-*`, `UTC-REF-*`, `TC-PAY-*`, `TC-REFUND-*`)

| Test Case ID | Type | Scope / Scenario Verified | Expected Outcome | Result | Evidence ID |
| :--- | :---: | :--- | :--- | :---: | :---: |
| `UTC-PAY-01..14` | Unit | Stripe/VietQR checkout initiation, `ALREADY_PAID`, webhook fulfillment, idempotency, BOLA 403, unverified patient 403 | 14/14 assertions pass cleanly | **PASS** | `EV-03`, `EV-11` |
| `UTC-PAY-15` | Unit (Boundary) | `PaymentService.refundPayment(apptId)` when no COMPLETED tx exists | Returns `false`, zero DB/audit writes | **PASS** | `EV-11` |
| `UTC-PAY-16` | Unit (Abnormal) | `createCheckoutSession` with invalid `orderType` (`INVALID_TYPE`) | Throws `400 INVALID_ORDER_TYPE` | **PASS** | `EV-11` |
| `UTC-REF-01` | Unit (Normal) | `AppointmentRefundService.refundIfPaid` on `PAID` appt with `COMPLETED` tx | Marks tx & appt `REFUNDED`, returns `350000` | **PASS** | `EV-11` |
| `UTC-REF-02` | Unit (Boundary) | `refundIfPaid` on `PAID` appt when tx record absent | Falls back to `feeAmount`, marks appt `REFUNDED` | **PASS** | `EV-11` |
| `UTC-REF-03` | Unit (Abnormal) | `refundIfPaid` on `UNPAID` appointment cancellation | Returns `RefundResult.NONE`, no DB changes | **PASS** | `EV-11` |
| `UTC-REF-04` | Unit (Boundary) | `refundIfPaid` repeated on already `REFUNDED` appointment | Idempotent `RefundResult.NONE` | **PASS** | `EV-11` |
| `TC-PAY-01` | E2E (UI) | Stripe Sandbox `VIP_MONTHLY` verification at `/payment/success` | Receipt displays `99.000 đ`, `TX-20261122-VIP01`, `STRIPE`, `COMPLETED` | **PASS** | `EV-12a` |
| `TC-PAY-02` | E2E (UI) | VietQR `APPOINTMENT_FEE` (`350.000 đ`) verification receipt | Displays consultation description & `VIETQR (LOCAL_MOCK)` | **PASS** | `EV-12a` |
| `TC-PAY-03` | E2E (Error) | Visiting `/payment/success` without `tx` query parameter | Safe alert card (`Giao dịch chưa hoàn tất`) | **PASS** | `EV-12b` |
| `TC-PAY-04` | E2E (Error) | Gateway HTTP 400 response during payment verify | Displays server error message & retry CTA | **PASS** | `EV-12b` |
| `TC-REFUND-01` | E2E (UI) | Patient cancels `PAID` appointment (`AP-2026-PAID1`) on `/patient` | `PATCH /appointments/:id/status` -> `CANCELLED` + `paymentStatus=REFUNDED`; card enters `✕ Đã hủy` (Note: Patient badge label defaults to non-PAID styling — recorded as FE-01 cosmetic note) | **PASS** | `EV-12b` |

---

### 5. Test Reports & Stamped Evidence Traceability Matrix (`EV-01` → `EV-12b`)

Every screenshot below carries a stamped header bar explicitly identifying its **Evidence ID**, mapped **Test Case IDs**, and **Verified Status**.

| Evidence ID | Mapped Test Case IDs | Execution Date | Result Summary | Screenshot File |
| :---: | :--- | :---: | :--- | :--- |
| **EV-01** | `UTC-ALL` (`43` Classes / `368` Tests) | 2026-11-28 | `Tests run: 368, Failures: 0, Errors: 0, Skipped: 0` (`26.497s`) across 17 Controllers (103 REST + 2 STOMP), 33 Services (incl. `AppointmentRefundService`), 17 Repositories, 18 3NF tables (`V1–V26`) | [`ev_01_mvn_328_pass.png`](./images/test_evidence/ev_01_mvn_328_pass.png) |
| **EV-02** | `UTC-REPORT` (5 Maven Packages) | 2026-11-22 | Surefire HTML Matrix (`100%` Pass Rate) | [`ev_02_surefire_html.png`](./images/test_evidence/ev_02_surefire_html.png) |
| **EV-03** | `TC-SEC-01..03`, `TC-AI-01..04`, `UTC-PAY-01..14` | 2026-11-20 | `Tests run: 49, Failures: 0` (`4.599s`) | [`ev_03_security_49_pass.png`](./images/test_evidence/ev_03_security_49_pass.png) |
| **EV-04** | `TC-FE-BUILD` (TS + Vite) | 2026-11-28 | `2,338` modules built in `7.05s` (`0` TS errors) | [`ev_04_frontend_build.png`](./images/test_evidence/ev_04_frontend_build.png) |
| **EV-05** | `TC-INFRA-01..03` (`/health/ready`) | Docker Baseline | PG16, Redis, TwoLayerCache `UP` (`330.06 MB`) | [`ev_05_backend_health.png`](./images/test_evidence/ev_05_backend_health.png) |
| **EV-06** | `TC-AUTH-01..05`, `TC-DOC-02..03`, `TC-CLIN-01`, `TC-ADM-02..03` | 2026-11-22 | Mocked E2E `2026-11-22` baseline (`63 passed`, `2` strict-locator fails, `32` skipped, `1.0m`) | [`ev_06_playwright_e2e.png`](./images/test_evidence/ev_06_playwright_e2e.png) |
| **EV-07** | `TC-PERF-01` (k6 `500 VUs`) | Docker/k6 Baseline | `196,532` reqs (`6,447.14 req/s`), `0.00%` error | [`ev_07_k6_500vu.png`](./images/test_evidence/ev_07_k6_500vu.png) |
| **EV-08** | `TC-PERF-02` (k6 L1/L2 Cache) | Docker/k6 Baseline | `95.03%` cache hit rate across `83,737` queries | [`ev_08_k6_cache.png`](./images/test_evidence/ev_08_k6_cache.png) |
| **EV-09** | `TC-AI-05` (PII), `TC-AI-06` (HNSW) | 2026-11-20 | PII `Precision 82.72%`; `41.8%` pure-vector HNSW baseline (`P95 = 0.88ms`) prior to 12-domain WHRF + `pg_trgm` GIN hybrid re-ranking | [`ev_09_pii_hnsw_benchmark.png`](./images/test_evidence/ev_09_pii_hnsw_benchmark.png) |
| **EV-10a** | `TC-AI-01..04` (Patient Triage UI) | 2026-11-20 | `/patient/triage` disclaimer & Red-Flag 115 live capture | [`ev_10a_ui_patient_triage.png`](./images/test_evidence/ev_10a_ui_patient_triage.png) |
| **EV-10b** | `TC-DOC-01`, `TC-ADM-01` (Doctor/Admin UI) | 2026-11-20 | `/doctor` workstation & `/admin` FinOps live capture | [`ev_10b_ui_doctor_admin.png`](./images/test_evidence/ev_10b_ui_doctor_admin.png) |
| **EV-11** | `UTC-PAY-01..17`, `UTC-APT-01..36` | 2026-11-22 | **52/52 PASS** (`4.603s`) M7 Payment & Auto-Refund baseline (`AppointmentRefundService` active in prod; tests consolidated into current 43-class suite) | [`ev_11_payment_refund_backend.png`](./images/test_evidence/ev_11_payment_refund_backend.png) |
| **EV-12a** | `TC-PAY-01`, `TC-PAY-02` (Stripe & VietQR) | 2026-11-22 | Digital receipt E2E verification (`5/5 PASS`) | [`ev_12a_payment_success.png`](./images/test_evidence/ev_12a_payment_success.png) |
| **EV-12b** | `TC-PAY-03..04`, `TC-REFUND-01` (Cancel -> Refund) | 2026-11-22 | Paid booking cancellation -> `CANCELLED` & `REFUNDED` | [`ev_12b_payment_refund_flow.png`](./images/test_evidence/ev_12b_payment_refund_flow.png) |

#### Visual Test Evidence Gallery (Stamped with Test Case ID Badges)

##### EV-01 — Maps to: `UTC-ALL (43 Classes / 368 Tests — M7 328-test baseline screenshot)`

![EV-01 (UTC-ALL 43 Classes / 368 Tests)](./images/test_evidence/ev_01_mvn_328_pass.png)

##### EV-02 — Maps to: `UTC-REPORT (Surefire HTML Matrix)`

![EV-02 (UTC-REPORT (Surefire HTML Matrix))](./images/test_evidence/ev_02_surefire_html.png)

##### EV-03 — Maps to: `TC-SEC-01..03, TC-AI-01..04, UTC-PAY-01..14`

![EV-03 (TC-SEC-01..03, TC-AI-01..04, UTC-PAY-01..14)](./images/test_evidence/ev_03_security_49_pass.png)

##### EV-04 — Maps to: `TC-FE-BUILD (Strict TS + Vite 2,338 Modules — M7 baseline screenshot)`

![EV-04 (TC-FE-BUILD Strict TS + Vite 2,338 Modules)](./images/test_evidence/ev_04_frontend_build.png)

##### EV-05 — Maps to: `TC-INFRA-01..03 (Health Probe & Swagger :5001)`

![EV-05 (TC-INFRA-01..03 (Health Probe & Swagger :5001))](./images/test_evidence/ev_05_backend_health.png)

##### EV-06 — Maps to: `TC-AUTH-01..05, TC-DOC-02..03, TC-CLIN-01, TC-ADM-02..03` (Mocked E2E 2026-11-22 baseline)

![EV-06 (TC-AUTH-01..05, TC-DOC-02..03, TC-CLIN-01, TC-ADM-02..03)](./images/test_evidence/ev_06_playwright_e2e.png)

##### EV-07 — Maps to: `TC-PERF-01 (k6 500-VU Sustained Stress)`

![EV-07 (TC-PERF-01 (k6 500-VU Sustained Stress))](./images/test_evidence/ev_07_k6_500vu.png)

##### EV-08 — Maps to: `TC-PERF-02 (k6 L1/L2 Cache Hit Rate 95.03%)`

![EV-08 (TC-PERF-02 (k6 L1/L2 Cache Hit Rate 95.03%))](./images/test_evidence/ev_08_k6_cache.png)

##### EV-09 — Maps to: `TC-AI-05, TC-AI-06 (PII Guardrail & 41.8% pure-vector HNSW baseline prior to 12-domain WHRF + pg_trgm GIN hybrid re-ranking)`

![EV-09 (TC-AI-05, TC-AI-06 (PII Guardrail & pgvector HNSW))](./images/test_evidence/ev_09_pii_hnsw_benchmark.png)

##### EV-10a — Maps to: `TC-AI-01..04 (Patient AI Triage UI)`

![EV-10a (TC-AI-01..04 (Patient AI Triage UI))](./images/test_evidence/ev_10a_ui_patient_triage.png)

##### EV-10b — Maps to: `TC-DOC-01, TC-ADM-01 (Doctor & Admin FinOps UI)`

![EV-10b (TC-DOC-01, TC-ADM-01 (Doctor & Admin FinOps UI))](./images/test_evidence/ev_10b_ui_doctor_admin.png)

##### EV-11 — Maps to: `UTC-PAY-01..17, UTC-APT-01..36 (M7 Backend Payment & Auto-Refund 52/52 PASS)`

![EV-11 (UTC-PAY-01..17, UTC-APT-01..36 Backend Payment & Auto-Refund 52/52 PASS)](./images/test_evidence/ev_11_payment_refund_backend.png)

##### EV-12a — Maps to: `TC-PAY-01, TC-PAY-02 (Stripe VIP_MONTHLY & VietQR Receipt E2E)`

![EV-12a (TC-PAY-01, TC-PAY-02 (Stripe VIP_MONTHLY & VietQR Receipt E2E))](./images/test_evidence/ev_12a_payment_success.png)

##### EV-12b — Maps to: `TC-PAY-03..04, TC-REFUND-01 (Error Guard & Paid Cancel -> REFUNDED)`

![EV-12b (TC-PAY-03..04, TC-REFUND-01 (Error Guard & Paid Cancel -> REFUNDED))](./images/test_evidence/ev_12b_payment_refund_flow.png)
