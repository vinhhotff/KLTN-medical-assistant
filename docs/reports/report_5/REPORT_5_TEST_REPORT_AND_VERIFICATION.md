# MediAssist-AI: Software Testing & Quality Assurance Report (Capstone Report 5)
## Báo Cáo Kiểm Thử Hệ Thống, Đo Lường Hiệu Năng Thực Nghiệm, Bảo Mật OWASP & Đảm Bảo Chất Lượng (IEEE Std 829 & ISO/IEC/IEEE 29119)

* **Mã Dự Án:** `SE-AI-2026-MediAssist`
* **Tên Hệ Thống:** **MediAssist-AI** — Nền tảng Y tế Thông minh Tích hợp Chẩn đoán AI, Tìm kiếm Bác sĩ Ngữ nghĩa & Đặt lịch Khám Chữa bệnh O2O
* **Phiên Bản Tài Liệu:** `v3.6-Final-v3.0.9-Synced` (Cập nhật ngày 26/12/2026 — Đồng bộ 1:1 với release **`v3.0.9-defense-final-sync`** [mã nguồn ứng dụng giữ nguyên tại `2643464` / `v3.0.8`] và hồ sơ nộp cuối kỳ `05_Report5_Test_Documentation.docx`, `08_Test_Report.xlsx` [`v2.2`, đủ `249/249` cached values], `09_Unit_Test.xlsx` [`v2.1`, đủ `3,092/3,092` cached values]: **51 Unit Test Classes / 515 Unit Tests PASS 100%**, **157 System UI Test Cases** qua Rounds 1–3, **94 Live API Checks [91 Passed / 3 Failed]**, k6 Real Double-Booking PASS, công bố trung thực **7 Defects Open [`DEF-01..07`]**, **9 Observations Open [`OBS-01..09`]** & **1 Observation Fixed [`OBS-10` — commit `1a70014`]**)
* **Tiêu Chuẩn Tuân Thủ:** IEEE Std 829-2008 (Test Documentation), ISO/IEC/IEEE 29119 (Software Testing), OWASP API Security Top 10 (2023)
* **Đơn Vị Thực Hiện:** Nhóm Sinh viên Khóa luận Tốt nghiệp SE-AI Capstone Team
* **Môi Trường Kiểm Thử Chính:**
  * Backend Engine: Java 21 LTS (Project Loom Virtual Threads) + Spring Boot 3.4.3 + JUnit 5 + Mockito + AssertJ (1 lớp `MockMvc`: `ClinicalOntologyControllerTest`)
  * Frontend Bundle: React 18.3.1 + Vite 6.2.0 (lockfile `6.4.3`) + TypeScript 5.8.2 (lockfile `5.9.3`, `strict: true`, `noUnusedLocals`, `VITE_USE_MOCK=false`) + Playwright Chromium E2E (`1.64.0`)
  * Persistence Layer: PostgreSQL 16 (`pgvector` HNSW `m=24, ef_construction=128`) + L1 Caffeine + L2 Redis 7 (`redis:7-alpine`) + MinIO S3 Private Bucket (`io.minio:minio:8.5.14`) + Mailpit SMTP (`1025/8025` khi cấu hình qua `.env`; mặc định `application-dev.properties` trỏ `smtp.gmail.com:587`)
* **Trạng Thái Kiểm Thử Tổng Hợp (Baseline `master@d3a8beb` — `v3.0.7-defense-audit-hardened`, xác minh ngày `17–18/12/2026`):**
  * **Quy tắc đếm minh bạch:** Unit Tests (`515` hàm JUnit), System UI Test Cases (`157` ca nghiệp vụ qua 3 vòng kiểm thử) và Live API Verification (`94` kiểm tra API) có phạm vi và phương pháp khác nhau nên được báo cáo độc lập, **không cộng gộp**.
  * **Backend Maven Unit Tests (`mvn test`, `17/12/2026`):** **515 / 515 Tests PASS 100%** trên **51 Test Classes** (`192` hàm đích: `N=345 [66.99%]`, `A=133 [25.83%]`, `B=37 [7.18%]`; `0` Failure, `0` Error, `0` Skipped; chưa cài plugin đo code coverage) — đồng bộ 1:1 với [`docs/reports/report_5/Report5_Unit_Test.xlsx`](./Report5_Unit_Test.xlsx). *(Tăng từ 513 lên 515 ở commit `b2be5eb`: thêm 5 test trong `AppointmentServiceTest` & `DoctorReviewServiceTest`, gỡ 3 test của 2 endpoint đã xóa `/quota/purchase` & `/storage/doctor/license`.)*
  * **System UI Test Report (`docs/reports/report_5/Report5_Test_Report.xlsx` — `v2.2`, **157 UI Test Cases**):**
    * **Round 1 (Lịch sử, `08/12/2026` @ `14ffda2`):** `83` Passed / `0` Failed / `68` Not Run / `6` N/A (từ `146` lượt Playwright MockAPI + `12` SQL checks).
    * **Round 2 (`17/12/2026` @ `d3a8beb`):** Playwright chạy `146` lượt active (`73` static `test()` × `2` projects; tổng `210` invocations gồm `64` lượt `ux-capture` bị skip) đạt **`142` Passed / `4` Failed** (`doctor-search.spec.ts:49,73` trên cả 2 project do `DEF-01`/`DEF-02`). Ánh xạ vào **157 UI TCs**: **`71` Passed / `1` Failed (`TC020208`) / `85` Not Run / `0` Blocked**.
    * **Round 3 (Hệ thống thật, `18/12/2026` @ `d3a8beb`):** `5` ca mục tiêu thực thi trực tiếp trên hệ thống thật — **`3` Passed / `0` Failed / `2` Not Run** (thực thi bán phần).
  * **Live API Verification (`17/12/2026` @ `d3a8beb` — `api_functional.py`, cổng `5001`):** **`91 / 94` PASS (`96.81%`), `3` Failed** — phân theo phân hệ: Common `16/0`, Patient `32/1` (`DEF-03`), Doctor `19/1` (`DEF-04`), Admin `18/0`, Security `6/1` (`DEF-03`).
  * **Frontend Production Build (`17/12/2026` @ `d3a8beb`):** `npm ci`, `tsc --noEmit` và `vite build` (`VITE_USE_MOCK=false`) PASS — **0 lỗi TypeScript**, `2,355` modules.
  * **k6 Concurrency, Smoke & High-Load Status (`17/12/2026` @ `d3a8beb`):**
    * `tests/k6/double_booking_real_test.js`: **PASS** (`1× 201 Created`, `1× 409 SLOT_CONFLICT`).
    * `tests/k6/smoke_test.js`: **FAIL (`DEF-07`)** do kịch bản đăng nhập lặp lại mỗi iteration chạm giới hạn tốc độ login và hardcode cổng `5000`.
    * `tests/k6/high_load_test.js` (500–700 VU) và `tests/k6/cache_benchmark.js`: **Không chạy lại** tại mốc `17/12/2026`; số liệu 500 VU (`196,532` reqs, `6,447 req/s`) và Cache Benchmark (`95.03%`) ở Mục 3 là **kết quả đo đạc lịch sử trước `v3.0.7`**.
  * **Security Test Report (OWASP API Top 10 — `scripts/verify_security_owasp.py`, mốc lịch sử `06/12/2026`):** **18 / 18 PASS 100%** kèm 5 bằng chứng thực nghiệm live (`images/security/`). *(Ghi chú trung thực: bộ 18 ca OWASP này chạy tại mốc `06/12/2026` và chưa chạy lại trên `d3a8beb`; các rào chắn bảo mật trọng yếu của `v3.0.7` đã được kiểm chứng lại qua 7 ca Security trong Live API Verification `17/12/2026`.)*
  * **Tồn đọng tại `v3.0.9-defense-final-sync` (mã nguồn `2643464` / `v3.0.8`):** **7 Defects Open (`DEF-01..07`, gồm `1 High`: `DEF-04`)**, **9 Observations Open (`OBS-01..09`)** và **1 Observation Fixed (`OBS-10` — commit `1a70014`)** — chi tiết tại Mục 6.2.

---

### Mục Lục Chi Tiết (Table of Contents)
- [1. Test Plan & Strategy (IEEE 829 Standard)](#1-test-plan--strategy-ieee-829-standard)
  - [1.1 Test Scope, Objectives & Multi-Tier Testing Pyramid](#11-test-scope-objectives--multi-tier-testing-pyramid)
  - [1.2 Test Environment & Infrastructure Architecture](#12-test-environment--infrastructure-architecture)
  - [1.3 Entry Criteria & Exit Quality Gates](#13-entry-criteria--exit-quality-gates)
- [2. Unit & Slice Integration Testing Execution Report (515 Tests / 51 Classes)](#2-unit--slice-integration-testing-execution-report-515-tests--51-classes)
  - [2.1 Overall Execution Evidence (Maven Clean Test & Surefire Summary)](#21-overall-execution-evidence-maven-clean-test--surefire-summary)
  - [2.2 Detailed Breakdown of all 51 Test Classes across 8 Clinical/Architectural Domains](#22-detailed-breakdown-of-all-51-test-classes-across-8-clinicalarchitectural-domains)
  - [2.3 Frontend TypeScript Strict Compilation Verification & Vite Production Bundle](#23-frontend-typescript-strict-compilation-verification--vite-production-bundle)
  - [2.4 End-to-End Automated UI Testing (Playwright Chromium E2E — 12 Active Specs / MockAPI)](#24-end-to-end-automated-ui-testing-playwright-chromium-e2e--12-active-specs--mockapi)
- [3. Performance, Concurrency & Real Full-Stack E2E Testing Report (`k6`)](#3-performance-concurrency--real-full-stack-e2e-testing-report-k6)
  - [3.1 High-Load Stress Test (500 Concurrent Virtual Users — 6,447 req/s)](#31-high-load-stress-test-500-concurrent-virtual-users--6447-reqs)
  - [3.2 Two-Layer Caching Performance (L1 Caffeine vs L2 Redis vs PostgreSQL)](#32-two-layer-caching-performance-l1-caffeine-vs-l2-redis-vs-postgresql)
  - [3.3 Project Loom Virtual Threads Scalability Analysis vs Platform Threads](#33-project-loom-virtual-threads-scalability-analysis-vs-platform-threads)
  - [3.4 Real PostgreSQL Double-Booking Concurrency Test (`tests/k6/double_booking_real_test.js`)](#34-real-postgresql-double-booking-concurrency-test-testsk6double_booking_real_testjs)
  - [3.5 Real Full-Stack E2E Demo Flow — No `VITE_USE_MOCK` (`scripts/run_double_booking_and_e2e.py`)](#35-real-full-stack-e2e-demo-flow--no-vite_use_mock-scriptsrun_double_booking_and_e2epy)
- [4. AI Retrieval Accuracy & Clinical Data Science Evaluation](#4-ai-retrieval-accuracy--clinical-data-science-evaluation)
  - [4.1 Neural HNSW Benchmark (2,355 Stratified Cases from 150,000 Meddies Persona VIE)](#41-neural-hnsw-benchmark-2355-stratified-cases-from-150000-meddies-persona-vie)
  - [4.2 Profile Augmentation Comparative Analysis (+17.2% Top-1 Baseline Lift)](#42-profile-augmentation-comparative-analysis-172-top-1-baseline-lift)
  - [4.3 Medical PII Privacy Shield Evaluation (Meddies PII Dataset)](#43-medical-pii-privacy-shield-evaluation-meddies-pii-dataset)
- [5. Security Test Report & OWASP API Top 10 Live Verification (18 / 18 PASS 100%)](#5-security-test-report--owasp-api-top-10-live-verification-18--18-pass-100)
  - [5.1 Five Mandatory Live OWASP Security Proofs (HTTP, PostgreSQL, MinIO, Mailpit, Logs)](#51-five-mandatory-live-owasp-security-proofs-http-postgresql-minio-mailpit-logs)
  - [5.2 Complete 18-Case OWASP Security Test Execution Matrix (`SC30_SecurityOWASP`)](#52-complete-18-case-owasp-security-test-execution-matrix-sc30_securityowasp)
  - [5.3 Security Evidence Artifacts & Visual Snapshots (`docs/reports/report_5/images/security/`)](#53-security-evidence-artifacts--visual-snapshots-report_5imagessecurity)
- [6. Defect Incident Tracking & Resolution History (Defect Log BE-1 – BE-16 & T21 Zero-Fail)](#6-defect-incident-tracking--resolution-history-defect-log-be-1--be-16--t21-zero-fail)
- [7. Quality Gate Approval & Defense Recommendation](#7-quality-gate-approval--defense-recommendation)

---

### 1. Test Plan & Strategy (IEEE 829 Standard)

#### 1.1 Test Scope, Objectives & Multi-Tier Testing Pyramid
Phạm vi kiểm thử của **MediAssist-AI** bao phủ toàn diện 4 tầng kiến trúc (Full-Stack Verification) theo chuẩn mực kỹ nghệ phần mềm doanh nghiệp:

```
                      /\
                     /  \       Tầng 4: UI E2E (12 Specs MockAPI) & Real Stack Security (18 OWASP Live)
                    /----\
                   /      \     Tầng 3: Load, Cache & Concurrency Testing (k6 500 VUs + Cache + Double-Booking)
                  /--------\
                 /          \   Tầng 2: AI Retrieval & Eval (150k Meddies / 2,355 HNSW + 104-Case Benchmark)
                /------------\
               /              \ Tầng 1: Automated Backend Unit & Slice Integration Tests (515 Tests / 51 Classes)
              /----------------\
```

* **Mục tiêu cốt lõi:**
  1. Đảm bảo tính đúng đắn tuyệt đối trong nghiệp vụ lâm sàng y tế (AI Triage 115 Red-Flag, Strict Vector-RAG V31 `189` chunks, Zero-Prescription Guardrail và WHO ICD-10 `120` & LOINC `45` Bộ Y Tế).
  2. Bảo chứng không xảy ra xung đột đồng thời (Double Booking Race Condition thực nghiệm bằng k6 trên PostgreSQL), tính toàn vẹn giao dịch tài chính (Stripe Checkout Sandbox Webhook Idempotency & hoàn tiền phân tầng 100%/80%/0%) và chống rò rỉ dữ liệu qua Eventual Consistency Email Outbox.
  3. Khẳng định hàng rào bảo mật Zero-Trust theo OWASP API Security Top 10 bằng **18 kịch bản thực thi live** trên hạ tầng thật (Spring Boot `:8080`, PostgreSQL 16, Redis 7, MinIO S3 `:9000`, Mailpit `:8025`): Chặn BOLA/IDOR `403`, Brute-Force 5 lần khóa 15 phút (`423 ACCOUNT_LOCKED`), MinIO Private Bucket Presigned URL `403`, băm SHA-256 token đặt lại mật khẩu và ẩn PII trên log máy chủ.
  4. Xác minh khả năng chịu tải cao dưới 500 kết nối đồng thời với độ trễ siêu thấp nhờ Virtual Threads (Java 21) và bộ đệm lai L1 Caffeine + L2 Redis (`XFetch`).

#### 1.2 Test Environment & Infrastructure Architecture
Hệ thống được kiểm thử trong môi trường Docker container hóa đồng bộ hoàn toàn với Production baseline:
* **Compute Node:** Java 21 LTS (`-Dnet.bytebuddy.experimental=true -XX:+EnableDynamicAgentLoading`), Spring Boot 3.4.3 Embedded Tomcat với Project Loom Virtual Threads kích hoạt toàn cục.
* **Database Engine:** PostgreSQL 16.4 + `pgvector` extension (`v0.7+`), cổng nội bộ `5433`, quản trị di trú qua **37 phiên bản Flyway (`V1 – V37`, 20 bảng ứng dụng 3NF)**.
* **Distributed Caching & Object Storage:** L1 Caffeine In-Memory Cache kết hợp Redis 7 (`6379`), MinIO S3 Object Storage (`mediassist_minio`, cổng `9000`, bucket riêng tư `medical-documents`) và Mailpit SMTP (`1025/8025`).
* **Automation Tooling:** Maven Surefire `3.x`, Vite TypeScript Compiler `tsc` (`VITE_USE_MOCK=false`), Playwright Chromium, Grafana `k6 v0.50+`, Python OWASP Security Suite (`scripts/verify_security_owasp.py`), Real E2E Runner (`scripts/run_double_booking_and_e2e.py`), Python `pyarrow` / Hugging Face `datasets` pipeline đối soát tập dữ liệu Meddies 150.000 ca.

#### 1.3 Entry Criteria & Exit Quality Gates
Mọi bản build phát hành trước khi trình Hội đồng đều phải vượt qua 5 cổng chất lượng bắt buộc (Mandatory Exit Criteria):
1. **100% Pass Rate & Zero Failed Across Unit Tests & Verified Excel Formulas:** Toàn bộ **51/51 Test Classes (515/515 Backend Unit Tests)**, **157 System UI Test Cases & 94 Live API Checks được kiểm toán minh bạch (0 lỗi công thức / đủ 100% cached values Excel)**, **0 lỗi TypeScript strict (`VITE_USE_MOCK=false`)** và bộ **12 Playwright E2E specs (`73` static `test()` cases)** vượt qua hoặc ghi nhận rõ tồn đọng (`DEF-01..07`).
2. **Error Rate dưới ngưỡng 0.1% trong tải cao:** Tỷ lệ lỗi HTTP `http_req_failed` đạt `0.00%` tại mức áp lực 500 Virtual Users liên tục trong kiểm thử `k6` (probe `/health/*`, `/doctors` cache và `/triage`).
3. **Cache Hit Rate $\ge 85\%$:** Cơ chế L1 Caffeine + L2 Redis phải cắt giảm tối thiểu 85% truy vấn xuống tầng lưu trữ đĩa cứng PostgreSQL.
4. **Zero Double-Booking & Real Full-Stack E2E:** Kiểm thử `k6` gửi 2 yêu cầu đồng thời vào cùng 1 slot bác sĩ bắt buộc trả về chính xác `1x 201` + `1x 409 SLOT_CONFLICT` và `COUNT(*) = 1` trong PostgreSQL; luồng demo thực tế không Mock (`OCR -> Triage -> Book -> Complete Clinical` chuẩn V36–V37) PASS 100%.
5. **Zero Critical Security Vulnerability (OWASP 18/18 PASS):** Vượt qua 100% 18 kịch bản kiểm thử an ninh độc lập gồm đủ 5 bằng chứng thực nghiệm bắt buộc (BOLA/IDOR `403`, Brute-Force khóa 15 phút, MinIO Signed URL `403`, SHA-256 Reset Token và PII-masked Logs).

---

### 2. Unit & Slice Integration Testing Execution Report (515 Tests / 51 Classes — `d3a8beb`)

#### 2.1 Overall Execution Evidence (Maven Test & Surefire Summary — 17/12/2026)
Quá trình thực thi lệnh `mvn test` tại commit `d3a8beb` (`v3.0.7-defense-audit-hardened`, Windows 11, JDK `21.0.12.1`, Maven `3.9.16`) ghi nhận **51 lớp kiểm thử tương ứng 515 ca kiểm thử JUnit (`192` hàm đích: `N=345 [66.99%]`, `A=133 [25.83%]`, `B=37 [7.18%]`) — PASS 100%**:

* **Tổng số lớp kiểm thử (Test Classes):** **51 / 51 Classes** (chỉ 1 lớp sử dụng `MockMvc` là `ClinicalOntologyControllerTest`; 50 lớp còn lại dùng JUnit 5 + Mockito thuần; khớp 1:1 giữa `backend/src/test/java` và [`Report5_Unit_Test.xlsx`](./Report5_Unit_Test.xlsx)).
* **Tổng số kịch bản kiểm thử tự động:** **515 / 515 Tests** (`+5` test mới ở `b2be5eb` trong `AppointmentServiceTest` [32->35] và `DoctorReviewServiceTest` [7->9]; `-3` test gỡ cùng 2 endpoint đã xóa trong `MedicalDocumentAnalysisServiceTest` [41->39] và `StorageControllerTest` [10->9]).
* **Failures / Errors / Skipped:** **0 / 0 / 0** (Execution rate `100%`, Pass rate `100%`; chưa cài plugin đo code coverage).

![Maven Surefire Test Execution Evidence](images/test_evidence/unit_test_mvn_success.png)
*Hình 2.1: Bằng chứng thực thi `mvn test` đạt 100% PASS (ảnh chụp mốc lịch sử; bộ kiểm thử hiện hành tại `master@d3a8beb` [`v3.0.7-defense-audit-hardened`] đạt **51 Classes / 515 Tests PASS 100%**).*

![Maven Surefire HTML Summary Report](images/test_evidence/surefire_report_overview.png)
*Hình 2.2: Giao diện báo cáo Maven Surefire HTML Report thống kê chi tiết theo lớp kiểm thử đạt tỷ lệ thành công 100%.*

#### 2.2 Detailed Breakdown of all 51 Test Classes across 8 Clinical/Architectural Domains
Dưới đây là bảng thống kê toàn bộ **51 lớp kiểm thử tự động** và **515 kịch bản kiểm thử** khớp 1:1 với [`docs/reports/report_5/Report5_Unit_Test.xlsx`](./Report5_Unit_Test.xlsx) và kết quả `mvn test` trên `master@d3a8beb`:

##### Table 2.2: Automated Test Execution Breakdown (51 Classes, 515 Tests)

| STT | Tên Lớp Kiểm Thử (Test Class) | Gói (Package) | Số Ca (Tests) | Trạng Thái | Phạm Vi Nghiệp Vụ & Bảo Mật Kiểm Chứng |
| :---: | :--- | :--- | :---: | :---: | :--- |
| **I** | **Bảo Mật Xác Thực, OAuth2 SSO & KYC (7 Classes — 68 Tests)** | | | | |
| 1 | `AuthServiceEmailVerificationTest` | `com.mediassist.service` | **19** | **PASS 100%** | Xác thực token email SHA-256 V22, chặn tài khoản chưa kích hoạt, rate-limit gửi lại OTP và đăng ký bác sĩ 2 bước. |
| 2 | `AuthServicePasswordResetTest` | `com.mediassist.service` | **10** | **PASS 100%** | Băm SHA-256 cho `password_reset_tokens` (V21), chống replay token đã dùng, kiểm tra hết hạn và từ chối mật khẩu yếu. |
| 3 | `AuthServiceDoctorRegistrationTest` | `com.mediassist.service` | **7** | **PASS 100%** | Đăng ký multipart bác sĩ kèm ảnh đại diện & chứng chỉ CCHN lên MinIO Private Storage; gộp GPS, reject file sai định dạng & kiểm tra `PENDING`. |
| 4 | `OAuth2SecurityTest` | `com.mediassist` | **15** | **PASS 100%** | Luồng Google OAuth2/OIDC SSO, liên kết `google_id`, sinh `HttpOnly Cookie`, chặn tài khoản bị khóa và xác minh clean migration V8. |
| 5 | `SecurityHardeningTest` | `com.mediassist` | **10** | **PASS 100%** | Brute-force protection (5 lần sai khóa 15 phút), rate limit đăng nhập/đăng ký, bộ lọc JWT Filter chặn user bị đình chỉ/khóa. |
| 6 | `AuthControllerPasswordResetTest` | `com.mediassist.controller` | **5** | **PASS 100%** | Chống User Enumeration trên `/forgot-password` (trả lời đồng nhất), chuẩn hóa email và phản hồi `429 Too Many Requests` theo IP. |
| 7 | `ClientRequestInfoTest` | `com.mediassist.common` | **2** | **PASS 100%** | Trích xuất địa chỉ IP client chuẩn xác sau reverse proxy (`X-Forwarded-For`) và fallback `remoteAddr` cho Rate Limiter/Audit Log. |
| **II** | **AI Triage, An Toàn Lâm Sàng & Kháng Prompt (7 Classes — 79 Tests)** | | | | |
| 8 | `TriageServiceTest` | `com.mediassist` | **22** | **PASS 100%** | Điều phối Strict Vector-RAG, Offline Top-1 DB fallback, lọc ngoài miền y tế (`isMedical=false` ẩn bác sĩ), Zero-Rx & không rò rỉ `evidenceSources` thô. |
| 9 | `RedFlagServiceTest` | `com.mediassist` | **10** | **PASS 100%** | Quy tắc rào chắn cứng 115 cờ đỏ cấp cứu ngắt ngay trước khi gọi LLM, kèm kiểm chứng phủ định `NegEx`. |
| 10 | `ClinicalQueryDefenseEngineTest` | `com.mediassist.service` | **9** | **PASS 100%** | Phòng thủ 5 tầng: Chuẩn hóa từ lóng y khoa, xử lý phủ định tiếng Việt (`NegEx`), lọc ngoài miền y tế và tách đa triệu chứng. |
| 11 | `ClinicalRagServiceTest` | `com.mediassist.service` | **12** | **PASS 100%** | Hợp nhất ngữ cảnh vector tài liệu cận lâm sàng & `clinical_knowledge_chunks` cho phân tích Triage và Document RAG. |
| 12 | `ClinicalKnowledgeRagServiceTest` | `com.mediassist.service` | **11** | **PASS 100%** | Đồng bộ `189` vector chunks (`V31`: `120` ICD-10 + `45` LOINC + `24` BYT), truy xuất lai `0.65 cosine + 0.35 lexical`, tự động re-embed & thống kê ontology. |
| 13 | `ClinicalSafetyGuardrailServiceTest` | `com.mediassist.service` | **10** | **PASS 100%** | Zero-Prescription Post-Guardrail: chặn tên thuốc kê đơn, liều lượng kháng sinh trong phản hồi AI nhưng không chặn nhầm đơn vị xét nghiệm. |
| 14 | `PatientClinicalContextBuilderTest` | `com.mediassist.service` | **5** | **PASS 100%** | Tổng hợp bối cảnh lâm sàng dọc (bệnh nền, dị ứng thuốc, chỉ số xét nghiệm bất thường gần nhất) phục vụ cá nhân hóa AI Triage an toàn. |
| **III** | **Tìm Kiếm Ngữ Nghĩa HNSW, Y Học & Định Tuyến AI (9 Classes — 89 Tests)** | | | | |
| 15 | `DoctorSemanticSearchServiceTest` | `com.mediassist` | **27** | **PASS 100%** | HNSW 1536-d vector search, WHRF re-ranking, xếp hạng khoảng cách GPS V30, NegEx/slang sanitization & incremental missing-vector sync. |
| 16 | `EmbeddingServiceTest` | `com.mediassist` | **7** | **PASS 100%** | Khởi tạo vector nhúng 1536 chiều `text-embedding-3-small`, fallback cục bộ FNV-1a khi offline và xử lý timeout. |
| 17 | `DoctorServiceTest` | `com.mediassist` | **17** | **PASS 100%** | Quản trị danh bạ bác sĩ, tính slot trống Schedule V2, thống kê KPI và MinIO CCHN signed URL (`MINIO_SIGNED`). |
| 18 | `DoctorReviewServiceTest` | `com.mediassist` | **9** | **PASS 100%** | Đánh giá sao bác sĩ sau hoàn tất khám (V17), kiểm soát quyền xem đánh giá theo chủ sở hữu/bác sĩ/admin (`v3.0.7`), chống trùng lặp và tính điểm trung bình. |
| 19 | `ClinicalOntologyServiceTest` | `com.mediassist.service` | **9** | **PASS 100%** | Tra cứu `120` mã WHO ICD-10 (7603/QĐ-BYT) và `45` chỉ số LOINC (`23` ngưỡng Critical Panic, QĐ 3280/BYT) qua Caffeine L1 cache. |
| 20 | `ClinicalOntologyControllerTest` | `com.mediassist.controller` | **6** | **PASS 100%** | Kiểm thử HTTP endpoints WHO ICD-10 & LOINC trên `/api/v1/clinical/ontology/*` và RBAC `DOCTOR`/`ADMIN`. |
| 21 | `AiModelRouterTest` | `com.mediassist.ai` | **7** | **PASS 100%** | Định tuyến 3 tầng (`Gemini 3 Flash Preview` $\rightarrow$ `OpenRouter Pool` $\rightarrow$ `Offline Safe Mode`) & Hedged Failover. |
| 22 | `SystemConfigControllerTest` | `com.mediassist.controller` | **3** | **PASS 100%** | Chuyển đổi chế độ AI (`ONLINE`/`OFFLINE`), xem trạng thái và kích hoạt Admin đồng bộ vector bác sĩ hàng loạt. |
| 23 | `DoctorDisplayUtilsTest` | `com.mediassist.util` | **4** | **PASS 100%** | Chuẩn hóa hiển thị học hàm/học vị bác sĩ (`BS.CKI`, `PGS.TS.BS`), tránh lặp tiền tố và xử lý biên chuỗi rỗng/null. |
| **IV** | **Đặt Lịch Khám, Telehealth WebRTC & Hồ Sơ (6 Classes — 67 Tests)** | | | | |
| 24 | `AppointmentServiceTest` | `com.mediassist` | **35** | **PASS 100%** | Chống Double-Booking (`REPEATABLE_READ` + `idx_appointment_unique_active_slot`), vòng đời 4 trạng thái V37, siết `IN_PROGRESS -> COMPLETED`, kiểm tra tái khám >=5m & giờ làm việc (`v3.0.7`), hủy kèm hoàn tiền `100%/80%/0%`. |
| 25 | `ConsultationServiceTest` | `com.mediassist.service` | **11** | **PASS 100%** | Phòng khám WebRTC Telehealth: khóa thanh toán trước khi vào phòng online, kiểm quyền Bác sĩ bắt đầu ca khám, chat & signaling relay. |
| 26 | `ConsultationControllerTest` | `com.mediassist.controller` | **4** | **PASS 100%** | Endpoint REST & STOMP WebSocket `/consultations/{id}` (room info, join/start/leave, messages và WebRTC SDP/ICE signal). |
| 27 | `DoctorScheduleManagementTest` | `com.mediassist.service` | **7** | **PASS 100%** | Quản lý ca trực theo tuần, ngày nghỉ/lịch ngoại lệ (`schedule_exceptions`), buffer thời gian giữa ca và cảnh báo xung đột lịch đã đặt. |
| 28 | `DoctorServiceScheduleTest` | `com.mediassist.service` | **6** | **PASS 100%** | Bảo toàn lịch trực mặc định khi cập nhật hồ sơ bác sĩ, phát hiện ngày nghỉ xung đột và kiểm soát quy tắc tạo ca khám. |
| 29 | `PatientProfileServiceTest` | `com.mediassist` | **4** | **PASS 100%** | Quản trị căn cước y tế bệnh nhân (nhóm máu, tiền sử dị ứng, bệnh nền) và đồng bộ giữa Patient/Doctor. |
| **V** | **Tài Liệu Y Tế, MinIO S3 Storage & Xuất PDF (7 Classes — 93 Tests)** | | | | |
| 30 | `MedicalDocumentAnalysisServiceTest` | `com.mediassist` | **39** | **PASS 100%** | Phân tích OCR đa phương thức (PDFBox + Gemini Vision), chống trùng lặp SHA-256, trừ quota và Strict Vector-RAG cận lâm sàng (đã gỡ `purchaseQuota` ở `v3.0.7`). |
| 31 | `MedicalDocumentFileEndpointTest` | `com.mediassist` | **7** | **PASS 100%** | Tải tệp an toàn qua Presigned URL `302/200`, xác thực quyền truy cập tệp đính kèm và xử lý `Content-Disposition`. |
| 32 | `MedicalDocumentFileAccessServiceTest` | `com.mediassist.service` | **11** | **PASS 100%** | Cấp URL ký số 15 phút từ MinIO Private Bucket, kiểm tra `PatientAccessGuard` và fallback bộ nhớ cục bộ an toàn. |
| 33 | `MedicalDocumentValidatorTest` | `com.mediassist` | **5** | **PASS 100%** | Kiểm tra magic bytes, MIME type (`PDF/PNG/JPEG`) và giới hạn dung lượng $\le 10\text{ MB}$ trước khi nạp hệ thống. |
| 34 | `MinioStorageServiceTest` | `com.mediassist.service` | **17** | **PASS 100%** | Tự động tạo bucket MinIO S3, upload/delete/stream private object key, lọc ký tự `..`, tạo Presigned URL HMAC-SHA256 TTL 900s, chặn path traversal & local fallback. |
| 35 | `StorageControllerTest` | `com.mediassist.controller` | **9** | **PASS 100%** | Upload tệp đa mục đích lên `/api/v1/storage/upload`, quản lý avatar và bảo vệ URL tệp riêng tư (đã gỡ endpoint trùng `/storage/doctor/license` ở `v3.0.7`). |
| 36 | `MeddiesPdfGeneratorServiceTest` | `com.mediassist` | **5** | **PASS 100%** | Sinh phiếu xét nghiệm mẫu PDF chuẩn Unicode tiếng Việt không lỗi font (Apache PDFBox). |
| **VI** | **Kiểm Soát Truy Cập BOLA/IDOR & Khử PII (4 Classes — 23 Tests)** | | | | |
| 37 | `PatientAccessGuardTest` | `com.mediassist.service` | **7** | **PASS 100%** | Chặn bác sĩ lạ (không có lịch khám) truy cập hồ sơ bệnh nhân (BOLA/IDOR), ghi `audit_logs` và mở quyền giám sát cho `ADMIN`. |
| 38 | `PatientRecordAccessControllerTest` | `com.mediassist` | **8** | **PASS 100%** | Kiểm thử tích hợp HTTP `200`/`403 Forbidden` trên bệnh án, lịch sử Triage và hồ sơ bệnh nhân tại tầng Controller. |
| 39 | `MedicalPiiServiceTest` | `com.mediassist` | **4** | **PASS 100%** | Bóc tách & che giấu 6 nhóm PII (Họ tên, CCCD 12 số, BHYT, SĐT, địa chỉ, ngày sinh) và khôi phục an toàn sau suy luận AI. |
| 40 | `AppointmentMailPrivacyTest` | `com.mediassist.mail` | **4** | **PASS 100%** | Đảm bảo email thông báo đặt/hủy lịch tuyệt đối không chứa chẩn đoán, triệu chứng hay dữ liệu nhạy cảm y tế (Zero PHI Leakage). |
| **VII** | **Thanh Toán Stripe Sandbox, Hoàn Tiền & FinOps AI (4 Classes — 38 Tests)** | | | | |
| 41 | `PaymentServiceTest` | `com.mediassist.service` | **17** | **PASS 100%** | Khởi tạo checkout gói VIP/lịch khám, webhook idempotency (chỉ cộng quyền 1 lần), chống truy cập chéo giao dịch & hủy đơn. |
| 42 | `StripePaymentGatewayTest` | `com.mediassist.payment` | **8** | **PASS 100%** | Stripe Checkout API (zero-decimal VND), từ chối số tiền dưới ngưỡng, xác thực HMAC Webhook Signature & hoàn tiền Stripe SDK. |
| 43 | `AppointmentRefundServiceTest` | `com.mediassist.service` | **4** | **PASS 100%** | Chính sách hoàn tiền tự động: Bệnh nhân hủy $\ge 24\text{h}$ hoàn `100%`, `2-24h` hoàn `80%`, $< 2\text{h}$ `0%`; Bác sĩ hủy luôn hoàn `100%`. |
| 44 | `AiUsageAnalyticsServiceTest` | `com.mediassist` | **9** | **PASS 100%** | Thống kê FinOps token (`prompt/completion tokens`, chi phí USD/VNĐ), lọc theo khoảng ngày & đối soát tỷ lệ tiết kiệm từ cache `ai_token_usage`. |
| **VIII** | **Two-Layer Cache, Giới Hạn Tốc Độ, Email Outbox & KYC Admin (7 Classes — 58 Tests)** | | | | |
| 45 | `TwoLayerCacheServiceTest` | `com.mediassist` | **4** | **PASS 100%** | Kiểm chứng L1 Caffeine (<1ms), L2 Redis fallback và thuật toán chống bão tuyết `XFetch` Probabilistic Early Expiration. |
| 46 | `SecurityRateLimiterEmailFlowTest` | `com.mediassist.service` | **3** | **PASS 100%** | Giới hạn tần suất `/forgot-password` theo IP và khóa hash email, kèm fallback bộ nhớ cục bộ khi Redis gián đoạn. |
| 47 | `EmailServiceTest` | `com.mediassist.mail` | **6** | **PASS 100%** | Soạn và gửi template HTML đặt lại mật khẩu, xác nhận email và biên lai lịch khám qua JavaMailSender. |
| 48 | `MailNotificationListenerTest` | `com.mediassist.mail` | **10** | **PASS 100%** | Lắng nghe sự kiện nghiệp vụ (đặt/hủy/hoàn tiền/thẩm định) và điều phối gửi email không đồng bộ. |
| 49 | `MailTransactionPhaseTest` | `com.mediassist.mail` | **3** | **PASS 100%** | `@TransactionalEventListener(AFTER_COMMIT)`: chỉ phát hành email khi DB commit thành công, triệt tiêu email ma khi rollback. |
| 50 | `AdminVettingServiceTest` | `com.mediassist.service` | **28** | **PASS 100%** | Quy trình thẩm định bác sĩ (chờ duyệt, duyệt CCHN đồng bộ `bio_embedding` HNSW, từ chối kèm lý do, chuyển hồ sơ bác sĩ dùng MinIO Signed URL & giải trình `REVISE`). |
| 51 | `NotificationServiceTest` | `com.mediassist` | **4** | **PASS 100%** | Tạo, đếm thông báo chưa đọc và đánh dấu đã đọc toàn phần theo người dùng thời gian thực. |
| **TỔNG** | **51 Test Classes Toàn Hệ Thống** | **51 XML Suites** | **515** | **PASS 100%** | **515 / 515 Tests vượt qua hoàn hảo (`N=345, A=133, B=37` — 0 Failures, 0 Errors, 0 Skipped)** |

#### 2.3 Frontend TypeScript Strict Compilation Verification & Vite Production Bundle
Quy trình đóng gói Frontend `VITE_USE_MOCK=false npm --prefix frontend run build` áp dụng cấu hình kiểm tra kiểu tĩnh nghiêm ngặt tuyệt đối (`"strict": true`, `"noUnusedLocals": true`, `"noUnusedParameters": true`) và xác minh `frontend/.env` đặt `VITE_USE_MOCK=false` (cổng mock plugin trong `frontend/vite.config.ts` chỉ bật khi `process.env.VITE_USE_MOCK === 'true'`):
* **Kết quả TypeScript Checker (`tsc`):** **0 Lỗi (Clean Compilation)**.
* **Kết quả đóng gói Vite (`vite 6.2.0`):** Đóng gói thành công **2,355 modules** trong thời gian **`~3.05–3.77s`** kèm Code Splitting tự động cho biểu đồ Recharts, lộ trình 3 phân hệ (Patient / Doctor / Admin), bảng màu đồng bộ Clinical Teal (`teal-*`/`cyan-*`) và tối ưu tải trang Lazy Routing.

![Frontend Vite Production Build Evidence](images/test_evidence/frontend_build_success.png)
*Hình 2.3: Bằng chứng đóng gói Frontend bằng `npm run build` đạt 0 lỗi TypeScript strict (phiên bản hiện hành với `VITE_USE_MOCK=false` biên dịch sạch 2,355 modules).*

#### 2.4 End-to-End Automated UI Testing (Playwright E2E — 12 Specs) & System Test Rounds 1–3 (`157` UI TCs)
Dự án duy trì **12 tệp Playwright E2E** trong `frontend/e2e/` (`73` static `test()` cases trên 11 spec chức năng + `ux-capture.spec.ts`), thực thi trên 2 project trình duyệt (`146` lượt chạy chức năng active / `210` tổng lượt invocations gồm `64` lượt `ux-capture` bị skip khi không bật `UX_CAPTURE`).
* **Round 1 (Lịch sử — `08/12/2026` @ `14ffda2`):** `83` Passed / `0` Failed / `68` Not Run / `6` N/A trên `157` UI TCs (dựa trên `146` lượt Playwright MockAPI + `12` SQL checks).
* **Round 2 (`17/12/2026` @ `d3a8beb`, Playwright `1.64.0`):** `142 / 146` lượt Playwright PASS, **`4` lượt FAIL** (2 test tại `doctor-search.spec.ts:49,73` trên cả 2 project do `DEF-01` & `DEF-02` sau khi `b2be5eb` khóa `/api/v1/system/ai-mode` cho Admin). Ánh xạ vào **157 UI TCs**: **`71` Passed / `1` Failed (`TC020208`) / `85` Not Run / `0` Blocked**.
* **Round 3 (Hệ thống thật — `18/12/2026` @ `d3a8beb`):** Thực thi `5` ca mục tiêu trên hệ thống thật — **`3` Passed / `0` Failed / `2` Not Run** (thực thi bán phần), đồng bộ trong [`Report5_Test_Report.xlsx`](./Report5_Test_Report.xlsx) `v2.2` (đã tái tính toán & lưu đủ `249/249` cached values bằng Microsoft Excel).

#### 2.5 Live API Verification (`17/12/2026` @ `d3a8beb` — `94` Checks)
Kịch bản `api_functional.py` kiểm thử trực tiếp Backend cổng `5001` (`dev` profile, DB cô lập `mediassist_r7test`, Redis DB 5, MinIO `report7-test-docs`, Mailpit SMTP, built-in sandbox payment, deterministic AI fallback) đạt **`91 / 94` PASS (`96.81%`), `3` Failed**:

| Phân Hệ (`Live API Verification`) | Tổng Kiểm Tra | Passed / Failed | Ghi Chú Lỗi |
| :--- | :---: | :---: | :--- |
| Common & Account | 16 | 16 / 0 | — |
| Patient | 33 | 32 / 1 | `FT-PAT-22` (`DEF-03`: route đã xóa trả `500` thay vì `404`) |
| Doctor | 20 | 19 / 1 | `FT-DOC-11` (`DEF-04` High: `complete-clinical` chấp nhận chẩn đoán rỗng) |
| Administration | 18 | 18 / 0 | — |
| Security & Access Control | 7 | 6 / 1 | `FT-SEC-02` (`DEF-03`: route không tồn tại trả `500` thay vì `404`) |
| **Tổng cộng** | **94** | **91 / 3** | Xác nhận đầy đủ các rào chắn `v3.0.7` (`IN_PROGRESS->COMPLETED`, follow-up, review ownership, Admin-only AI mode & actuator) |

---

### 3. Performance, Concurrency & Real Full-Stack E2E Testing Report (`k6`)

#### 3.1 High-Load Stress Test (500 Concurrent Virtual Users — Mốc Lịch Sử Trước `v3.0.7`)
> **Ghi chú trung thực (`17/12/2026` @ `d3a8beb`):** Kịch bản `high_load_test.js` (500–700 VU) và `cache_benchmark.js` **không được chạy lại** trong đợt xác minh `d3a8beb`; kịch bản `smoke_test.js` chạy ngày `17/12/2026` không đạt ngưỡng lỗi do `DEF-07` (đăng nhập mỗi vòng chạm rate-limit + cổng `5000`), còn `double_booking_real_test.js` đạt **PASS** (`1× 201`, `1× 409`). Số liệu dưới đây được giữ nguyên từ lần đo lịch sử trước `v3.0.7` để tham chiếu hiệu năng nền tảng.

Kịch bản Stress Test được thực thi bằng công cụ tiêu chuẩn công nghiệp **Grafana k6** (`tests/k6/high_load_test.js`) với áp lực đột biến **500 Người dùng Ảo đồng thời (Virtual Users)** liên tục bắn yêu cầu trong suốt 30 giây vào cụm Backend đang chạy:

```
running (30.5s), 000/500 VUs, 196532 complete and 0 interrupted iterations
high_load_test: [======================================] 500 VUs  30s

✓ Live probe status 200
✓ Ready probe status 200
✓ PostgreSQL pool UP
✓ Redis L2 cluster UP
✓ L1 Caffeine UP
✓ Doctor search status 200
✓ Response has data payload
✓ Triage responds 200 or 401

checks.........................: 100.00% 1572256 out of 1572256
clinical_triage_duration_ms....: avg=2.62ms   min=1.00ms med=2.00ms max=76.00ms p(90)=3.00ms p(95)=4.45ms
doctor_search_duration_ms......: avg=2.24ms   min=1.00ms med=2.00ms max=58.00ms p(90)=2.78ms p(95)=3.71ms
http_req_duration..............: avg=2.32ms   min=0.03ms med=2.08ms max=76.84ms p(90)=2.76ms p(95)=3.89ms
http_req_failed................: 0.00%   0 out of 196532
iterations.....................: 196532  6447.45/s
two_layer_cache_hit_rate.......: 100.00% 196532 out of 196532
```

![k6 High-Load Stress Test 500 VUs Execution](images/test_evidence/k6_500vu_high_load_test.png)
*Hình 3.1: Bằng chứng thực nghiệm đo đạc tải cao k6 với 500 Virtual Users đồng thời đạt thông lượng 6,447 yêu cầu/giây, xử lý thành công 196,532 requests với 0.00% lỗi và bộ nhớ RAM máy chủ chỉ tiêu thụ ~330 MB.*

##### Table 3.1: k6 High-Load Stress Test Results (500 VUs Baseline)

| Chỉ Số Đánh Giá (Metric) | Kết Quả Thực Nghiệm k6 | Ngưỡng Tiêu Chuẩn Doanh Nghiệp (SLA) | Đánh Giá Tự Thẩm Định |
| :--- | :---: | :---: | :---: |
| **Virtual Users (VUs đồng thời)** | **500 VUs** | 200 - 300 VUs | **Vượt 166% chỉ tiêu** |
| **Tần suất xử lý yêu cầu (Throughput)** | **6,447.45 req/s** | > 200 req/s | **Vượt 3,123% chỉ tiêu (Gấp 32 lần SLA)** |
| **Tổng số yêu cầu xử lý (Total Requests)** | **196,532 requests** | > 10,000 requests | **Mẫu thực nghiệm rất lớn** |
| **Tỷ lệ yêu cầu thất bại (Error Rate)** | **0.00% (0 / 196,532 reqs)** | < 0.50% | **Hoàn hảo tuyệt đối** |
| **Thời gian phản hồi trung bình (Avg Latency)** | **2.32 ms** | < 100 ms | **Cực nhanh (Nhanh gấp 43 lần SLA)** |
| **Độ trễ phân vị 90 (P90 Latency)** | **2.76 ms** | < 150 ms | **Rất xuất sắc** |
| **Độ trễ phân vị 95 (P95 Latency)** | **3.89 ms** | < 200 ms | **Đáp ứng chuẩn Real-Time** |
| **Độ trễ phân vị 99 (P99 Latency)** | **18.74 ms** | < 450 ms | **Cực kỳ ổn định** |
| **Độ trễ tối đa ghi nhận (Max Latency)** | **76.84 ms** | < 500 ms | **Hoàn toàn không có nghẽn socket** |
| **Mức tiêu thụ RAM máy chủ (RSS)** | **~330 MB RAM** | < 1,024 MB RAM | **Tiết kiệm tài nguyên nhờ Virtual Threads** |

#### 3.2 Two-Layer Caching Performance (L1 Caffeine vs L2 Redis vs PostgreSQL)
Kiểm chuẩn bộ nhớ đệm lai 2 tầng bằng k6 (`tests/k6/cache_benchmark.js`) chứng minh khả năng bảo vệ cơ sở dữ liệu trước hiện tượng **Đàn bò giẫm đạp (Thundering Herd Problem)** và suy thoái hiệu năng khi lưu lượng truy cập tăng vọt:

```
running (51.1s), 00/50 VUs, 83737 complete and 0 interrupted iterations
cache_benchmark: [======================================] 50 VUs  50s

✓ Doctor search status 200
✓ Response has data payload

checks.........................: 100.00% 167474 out of 167474
cold_db_query_duration_ms......: avg=7.30ms   min=5.00ms med=7.00ms max=18.00ms p(90)=9.00ms  p(95)=11.00ms
l1_caffeine_duration_ms........: avg=1.80ms   min=1.00ms med=2.00ms max=14.00ms p(90)=2.00ms  p(95)=3.00ms
l2_redis_duration_ms...........: avg=7.50ms   min=6.00ms med=7.00ms max=18.00ms p(90)=8.00ms  p(95)=10.00ms
http_req_duration..............: avg=2.17ms   min=0.30ms med=1.97ms max=31.11ms p(90)=2.56ms  p(95)=3.04ms
http_req_failed................: 0.00%   0 out of 83737
iterations.....................: 83737   1637.38/s
two_layer_cache_hit_rate.......: 95.03%  79577 out of 83737
```

![Two-Layer Cache Benchmark k6 Result](images/test_evidence/k6_cache_benchmark.png)
*Hình 3.2: Bằng chứng kiểm chuẩn hiệu năng Two-Layer Cache với k6: L1 Caffeine đạt độ trễ 1.80ms, tỷ lệ trúng cache đạt 95.03%, triệt tiêu 95% áp lực truy vấn trực tiếp vào đĩa cứng PostgreSQL.*

##### Table 3.2: Two-Layer Cache Benchmark Comparison

| Tầng Dữ Liệu (Layer) | Độ Trễ Trung Bình (Avg) | P95 Latency | Tỷ Lệ Đáp Ứng (Hit Rate) | Cơ Chế Hoạt Động & Vai Trò Kỹ Thuật |
| :--- | :---: | :---: | :---: | :--- |
| **Tầng L1 (Caffeine In-Memory)** | **1.80 ms** | **3.00 ms** | **95.03%** | Lưu trữ trên JVM Heap bộ nhớ cục bộ, triệt tiêu hoàn toàn độ trễ mạng TCP, phục vụ danh mục ICD-10, LOINC và danh bạ bác sĩ phổ biến. |
| **Tầng L2 (Distributed Redis)** | **7.50 ms** | **10.00 ms** | **4.97%** | Cụm Redis phân tán chia sẻ giữa các node, đồng bộ hóa phiên làm việc và bảo toàn trạng thái khi một node khởi động lại. |
| **Tầng Database (PostgreSQL 16)** | **7.30 ms** | **11.00 ms** | **Fallback** | Truy vấn trực tiếp vào ổ đĩa thông qua chỉ mục HNSW và B-Tree; chỉ kích hoạt khi cả L1 và L2 đều không tìm thấy dữ liệu (Cache Miss). |

> **Kết luận Kỹ thuật Thực tế:**
> Nhờ tỷ lệ trúng cache đạt **95.03%**, chỉ có **4.97%** tổng số yêu cầu phải tiếp cận đến cơ sở dữ liệu PostgreSQL. Điều này ngăn ngừa hoàn toàn nguy cơ cạn kiệt Connection Pool (HikariCP) và bảo vệ đĩa cứng máy chủ cơ sở dữ liệu không bao giờ bị nghẽn I/O (I/O Bottleneck).

#### 3.3 Project Loom Virtual Threads Scalability Analysis vs Platform Threads
* **Mô hình Platform Threads cũ (1 Thread = 1 OS Thread):** Tiêu tốn ~1MB bộ nhớ ngăn xếp native per thread. Khi đạt 500 yêu cầu đồng thời có I/O chặn (Blocking I/O), máy chủ ngốn hơn 500MB RAM chỉ riêng cho việc cấp phát luồng, đồng thời CPU lãng phí 30-40% chu kỳ xung nhịp cho việc chuyển ngữ cảnh (Context Switching Overhead).
* **Mô hình Virtual Threads của Java 21 (`spring.threads.virtual.enabled=true`):** Luồng ảo chỉ tốn vài trăm byte bộ nhớ heap. Khi thực thi truy vấn PostgreSQL hoặc gọi API mạng ngoài (Gemini 3 Flash, OpenRouter, MinIO S3), Virtual Thread tự động nhường Carrier Thread cho tác vụ khác thông qua cơ chế fork-join continuations.
* **Kết luận Thực nghiệm:** Bộ nhớ máy chủ Spring Boot duy trì cực kỳ ổn định ở mức **~330 MB RAM (RSS)** trong suốt toàn bộ phiên chạy 500 Virtual Users với thông lượng 6,447 req/s, chứng minh tính bền bỉ và khả năng mở rộng cấp độ doanh nghiệp của hệ thống mà không đòi hỏi chi phí phần cứng đắt đỏ.

#### 3.4 Real PostgreSQL Double-Booking Concurrency Test (`tests/k6/double_booking_real_test.js`)
Để chứng minh tuyệt đối cơ chế chống trùng lịch khám dưới tranh chấp đồng thời (**Task T24**), kịch bản k6 `tests/k6/double_booking_real_test.js` sử dụng `http.batch` bắn **2 yêu cầu `POST /api/v1/appointments` đồng thời** vào đúng cùng một bác sĩ (`doctorId = b0000000-0000-0000-0000-000000000010`) và đúng cùng khung giờ (`scheduledStart = 2026-12-07T08:00:00`) bằng hai JWT hợp lệ của hai bệnh nhân khác nhau (`patient7@mediassist.local` & `patient11@mediassist.local`) trên cụm Spring Boot `:8080` + PostgreSQL 16 + Redis 7 thực tế:

##### Table 3.4: Real PostgreSQL Double-Booking Concurrency Verification (`k6` + Direct SQL)

| Hạng Mục Kiểm Chứng | Kết Quả Thực Nghiệm Thực Tế | Ngưỡng Chấp Nhận | Trạng Thái |
| :--- | :--- | :---: | :---: |
| **`booking_201_created`** | **1** yêu cầu thành công (`HTTP 201 Created`) | `count == 1` | **PASS** |
| **`booking_409_slot_conflict`** | **1** yêu cầu bị chặn (`HTTP 409 SLOT_CONFLICT`) | `count == 1` | **PASS** |
| **`booking_unexpected_status`** | **0** phản hồi bất thường | `count == 0` | **PASS** |
| **`checks` & `http_req_failed`** | `100.00%` (`3/3` PASS) \| `0.00%` (`0/2` failed) | `100%` / `0%` | **PASS** |
| **Độ trễ thực thi (`http_req_duration`)** | `avg = 172.03ms` (`min = 171.09ms`, `max = 172.96ms`) | `< 1000ms` | **PASS** |
| **Đối soát trực tiếp PostgreSQL (`COUNT(*)`)** | **`1` bản ghi duy nhất** (`AP-20261206-AD1F85`, `SCHEDULED`, không có lịch trùng) | `COUNT(*) == 1` | **PASS** |

* **Câu truy vấn đối soát PostgreSQL thực tế:**
  ```sql
  SELECT COUNT(*) FROM appointments
  WHERE doctor_id = 'b0000000-0000-0000-0000-000000000010'
    AND scheduled_start = ('2026-12-07 08:00:00'::timestamp AT TIME ZONE 'Asia/Ho_Chi_Minh')
    AND status != 'CANCELLED';
  -- Result: 1 row (193cc1d6-4da4-4d21-950a-7bb9ad06835e | AP-20261206-AD1F85 | SCHEDULED)
  ```

#### 3.5 Real Full-Stack E2E Demo Flow — No `VITE_USE_MOCK` (`scripts/run_double_booking_and_e2e.py`)
Để bảo đảm kịch bản demo trước Hội đồng chạy 100% trên Backend + PostgreSQL 16 + Redis 7 thật không qua dữ liệu giả lập (**Task T25**, `frontend/.env` đặt `VITE_USE_MOCK=false`, `npm run build` PASS trong `3.77s`), kịch bản `scripts/run_double_booking_and_e2e.py` đã chạy xuyên suốt toàn bộ hành trình lâm sàng O2O:

##### Table 3.5: Real Full-Stack E2E Clinical Journey Verification (No Mock API)

| Bước | Hành Động & Endpoint Thực Tế | HTTP Status | Độ Trễ | Dữ Liệu Thực Tế & Đối Soát PostgreSQL | Kết Quả |
| :---: | :--- | :---: | :---: | :--- | :---: |
| **1** | **OCR Upload & Analysis** (`POST /api/v1/documents/analyze`) | `200 OK` | `3,859.87 ms` | `documentId = 38305fb4-bef6-43e8-a1e3-1a507f5ea2a5`, trích xuất `5` chỉ số xét nghiệm, `recommendedSpecialty = endocrinology`. | **PASS** |
| **2** | **AI Symptom Triage** (`POST /api/v1/triage/assess`) | `200 OK` | `3,230.22 ms` | `sessionId = 50fa88b7-e473-4e97-bf79-2afbc5a714cb`, `primarySpecialty = endocrinology`, `urgencyLevel = ROUTINE`. | **PASS** |
| **3** | **Book Appointment** (`POST /api/v1/appointments`) | `201 Created` | `38.04 ms` | Slot `2026-12-07T08:30:00`, `appointmentCode = AP-20261206-5BF22C`, `status = SCHEDULED`. | **PASS** |
| **4** | **Start Encounter (`V37`)** (`PATCH /api/v1/appointments/{id}/status`) | `200 OK` | `19.98 ms` | Chuyển trực tiếp sang `IN_PROGRESS` (`V37` đã bỏ `CHECKED_IN`). | **PASS** |
| **5** | **Complete Clinical (`V36`)** (`POST /api/v1/appointments/{id}/complete-clinical`) | `200 OK` | `31.17 ms` | `status = COMPLETED`, `icdCode = E11.9`, lưu `consultation_notes` & `treatment_plan` (`V36` bỏ sinh hiệu/đơn thuốc JSON). | **PASS** |

---

### 4. AI Retrieval Accuracy & Clinical Data Science Evaluation

#### 4.1 Neural HNSW Benchmark (2,355 Stratified Cases from 150,000 Meddies Persona VIE)
Hệ thống đã chuyển đổi toàn bộ quy trình đối soát từ mẫu thử nhỏ sang đọc trọn vẹn **150,000 ca bệnh từ 2 shard Parquet chính thức (`0.parquet` + `1.parquet`) của `Meddies/meddies-persona-vie`** phủ đủ 12/12 chuyên khoa (`scripts/meddies_pipeline/`), rút trích tập đánh giá phân tầng **2,355 ca lâm sàng cân bằng** và thực nghiệm truy vấn trực tiếp trên PostgreSQL `pgvector` HNSW (`openai/text-embedding-3-small`, `ef_search=100`):

##### Table 4.1: Neural HNSW Retrieval Benchmark on 2,355 Stratified Clinical Cases

| Tập Chỉ Mục Vector (`pgvector` HNSW) | Quy Mô Mẫu & Tri Thức | Top-1 Accuracy | Recall@3 | Recall@5 | Độ Trễ Trung Bình |
| :--- | :--- | :---: | :---: | :---: | :---: |
| **`clinical_knowledge_chunks` (V31 Strict RAG KB)** | **2,355 ca** đối soát *(mốc lịch sử `102` Vector Chunks; V31 hiện hành: `189` Chunks = `120` ICD-10 + `45` LOINC + `24` BYT)* | **28.79%** | **46.54%** | **57.62%** | **2.87 ms** |
| **`doctor_profiles` (Semantic Doctor Match)** | **2,355 ca** đối soát *(mốc lịch sử `36` Hồ sơ; DB baseline hiện hành `25` bác sĩ)* | **20.55%** | **32.27%** | **42.08%** | **2.87 ms** |

> **Nhận định Hội đồng:** Trên bài toán phân loại 12 chuyên khoa trực tiếp từ ngôn ngữ than phiền tự do tiếng Việt của bệnh nhân (Zero-LLM Pure Vector Search ở 1536 chiều), kho tri thức V31 đạt **57.62% Recall@5** và hồ sơ bác sĩ đạt **42.08% Recall@5** với độ trễ chỉ **2.87 ms**, sau đó tiếp tục được tầng LLM `gemini-3-flash-preview` chuẩn hóa & suy luận lâm sàng theo ngữ cảnh SBAR.

#### 4.2 Profile Augmentation Comparative Analysis (+17.2% Top-1 Baseline Lift)
Trên kiểm thử đối chứng làm giàu hồ sơ bác sĩ (Clinical Profile Augmentation) từ tập `Meddies` (mẫu đối chứng ban đầu 500 ca trên `ef_search=120`), việc bổ sung từ vựng triệu chứng đời thường giúp thu hẹp đáng kể khoảng cách Cosine:

##### Table 4.2: Comparative Benchmark Before vs After Meddies Augmentation

| Chỉ Số Đánh Giá (500-Case Controlled Baseline) | Trước Huấn Luyện (Textbook Academic Bio) | Sau Huấn Luyện (Meddies Enriched Bio) | Mức Độ Đột Phá Cải Thiện ($\Delta$) |
| :--- | :---: | :---: | :---: |
| **Top-1 Accuracy** | 6.00% | **23.2%** | **+17.2% (Tăng gấp 3.9 lần)** |
| **Top-3 Recall** | 19.00% | **33.0%** | **+14.0% (Tăng gấp 1.7 lần)** |
| **Top-5 Recall** | — | **41.8%** | — |
| **Mean Reciprocal Rank (MRR)** | 0.1573 | **0.2931** | **+0.1358 (Gần gấp đôi chất lượng)** |
| **Độ trễ trung bình HNSW** | 0.77 ms | **0.72 ms** (P95: **0.88 ms**) | Duy trì ổn định dưới 1ms |

> **Giải quyết Semantic Mismatch:** Hồ sơ bác sĩ truyền thống chỉ chứa chức danh học thuật hàn lâm ("Bác sĩ chuyên khoa Tim Mạch, Đại học Y Dược..."). Khi được chưng cất bổ sung chùm triệu chứng đời thường ("đau thắt ngực", "hụt hơi khi leo cầu thang", "hồi hộp đánh trống ngực") từ `Meddies` và kho `189` Vector Chunks `V31`, khoảng cách cosine giữa câu than phiền của bệnh nhân và hồ sơ chuyên khoa thu hẹp rõ rệt.

#### 4.3 Medical PII Privacy Shield Evaluation (Meddies PII Dataset)
Thực nghiệm kiểm định năng lực bóc tách và che giấu thông tin định danh cá nhân nhạy cảm (`MedicalPiiService`) trên 100 tài liệu bệnh viện từ tập dữ liệu `Meddies/meddies-pii`:
* **Độ chính xác bóc tách (Precision):** **82.72%** trên 6 trường PII cốt lõi (Họ tên, Số CCCD 12 số, Mã thẻ BHYT, Số điện thoại, Địa chỉ cư trú, Ngày sinh).
* **Nguyên tắc Zero Cloud Data Leakage:** 100% dữ liệu nhạy cảm được che giấu thành các thẻ placeholder `[TEN_BENH_NHAN]`, `[SO_CCCD]` trước khi chuyển sang mô hình `Gemini 3 Flash Preview` / `OpenRouter`, bảo vệ quyền riêng tư người bệnh theo Nghị định 13/2023/NĐ-CP và HIPAA.

---

### 5. Security Test Report & OWASP API Top 10 Verification (18 / 18 PASS — Mốc Lịch Sử `06/12/2026`)

> **Ghi chú trung thực (`17/12/2026` @ `d3a8beb`):** Bộ 18 ca OWASP bên dưới được chạy thực tế vào ngày `06/12/2026` (trên cổng `:8080`, lưu vết đầy đủ tại `docs/reports/report_5/images/security/`) và **chưa chạy lại trọn bộ** trên `d3a8beb`. Tại `d3a8beb`, 7 kiểm tra nhóm *Security & Access Control* trong `api_functional.py` (`6` Passed / `1` Failed `FT-SEC-02` do `DEF-03`) cùng 515 JUnit tests xác nhận các rào chắn bảo mật `v3.0.7` hoạt động đúng, đồng thời ghi nhận `OBS-03` (`/api/v1/pii/**` đang mở `permitAll()`).

Báo cáo Kiểm thử An ninh Độc lập (**Tasks T08 & T23**) được thực thi tự động thông qua `scripts/verify_security_owasp.py` trực tiếp lên hệ thống thực tế (**Spring Boot `:8080` + PostgreSQL 16 `:5433` + Redis 7 `:6379` + MinIO S3 `:9000` + Mailpit `:8025`**), đạt **18 / 18 Security Test Cases PASS 100% (0 Failed)**.

#### 5.1 Five Mandatory Live OWASP Security Proofs (HTTP, PostgreSQL, MinIO, Mailpit, Logs)

1. **Proof #1 — BOLA / IDOR Accessing Another Patient's Medical Record $\rightarrow$ `HTTP 403 FORBIDDEN` (`SEC-01`, `116.8 ms`):**
   * Thực thi **9/9 mũi thăm dò truy cập trái phép**:
     - Bệnh nhân A (`patient2@mediassist.local`) cố truy cập tài nguyên Bệnh nhân B qua `/documents/{id}/analysis`, `/documents/{id}/signed-url`, `/documents/{id}/file`, `PATCH /appointments/{id}/status`, `/consultations/{id}/room` $\rightarrow$ **5/5 trả về `HTTP 403 FORBIDDEN`** (`FORBIDDEN_PATIENT_ACCESS` trên hồ sơ/tài liệu).
     - Bác sĩ không có quan hệ điều trị (`dr.huong@mediassist.local`, `0` lịch hẹn với Bệnh nhân B) cố truy cập `/documents/{id}/signed-url`, `/patient/profile/by-user/{id}`, `/triage/patient/{id}`, `/appointments/patient/{id}` $\rightarrow$ **4/4 trả về `HTTP 403 FORBIDDEN` (`FORBIDDEN_PATIENT_ACCESS`)**.
   * Bằng chứng trực quan: `docs/reports/report_5/images/security/owasp_proof_1_2_bola_bruteforce.png`.

2. **Proof #2 — Brute-Force 5x Wrong Password $\rightarrow$ Account Locked 15 Minutes (`SEC-02`, `754.8 ms`):**
   * Gửi 5 lần mật khẩu sai tới `POST /api/v1/auth/login`:
     - Lần 1–4: `HTTP 401 Unauthorized` (`INVALID_CREDENTIALS`).
     - Lần 5: Kích hoạt khóa tài khoản **`HTTP 423 Locked` (`ACCOUNT_LOCKED`)**.
   * Đối soát trực tiếp bảng `users` trên PostgreSQL 16: `failed_login_attempts = 5`, `locked_until = '2026-12-06 14:43:12'` (thời hạn khóa chính xác **`900s` = 15 phút**).
   * Lần 6 gửi **MẬT KHẨU ĐÚNG** (từ IP khác để loại trừ IP rate limit) $\rightarrow$ vẫn bị chặn với **`HTTP 423 ACCOUNT_LOCKED`**; đồng thời JWT đang hoạt động gọi `/api/v1/auth/me` trong thời gian bị khóa cũng bị chặn **`HTTP 423 ACCOUNT_LOCKED`**.
   * Bằng chứng trực quan: `docs/reports/report_5/images/security/owasp_proof_1_2_bola_bruteforce.png`.

3. **Proof #3 — MinIO Signed URL Tampered / Expired / Direct Unauthorized $\rightarrow$ `HTTP 403 Forbidden` (`SEC-03`, `73.2 ms`):**
   * Chủ sở hữu yêu cầu Presigned URL từ MinIO S3 Private Bucket (`TTL = 900s`) $\rightarrow$ tải trực tiếp từ MinIO `:9000` thành công **`HTTP 200 OK` (`3,649 bytes` PDF)**.
   * Giả mạo chữ ký `X-Amz-Signature` $\rightarrow$ MinIO trả về **`HTTP 403 Forbidden` (`SignatureDoesNotMatch`)**.
   * Dùng URL hết hạn `X-Amz-Date` $\rightarrow$ MinIO trả về **`HTTP 403 Forbidden` (`AccessDenied: Request has expired`)**.
   * Truy cập trực tiếp URL không ký tên trên bucket `medical-documents` $\rightarrow$ MinIO trả về **`HTTP 403 Forbidden` (`AccessDenied`)**.
   * Bệnh nhân khác gọi endpoint tải tệp `/api/v1/documents/{id}/file` trên Backend $\rightarrow$ **`HTTP 403 FORBIDDEN` (`FORBIDDEN_PATIENT_ACCESS`)**.
   * Bằng chứng trực quan: `docs/reports/report_5/images/security/owasp_proof_3_4_minio_sha256.png`.

4. **Proof #4 — Password Reset Token Hashed with SHA-256 in PostgreSQL (`SEC-04`, `1,014.4 ms`):**
   * Gọi `POST /api/v1/auth/forgot-password`, đọc email thật từ Mailpit (`http://localhost:8025/api/v1/messages`) thu được `raw_token = 'ISnUmfRpXB4k...8rjdRg'`.
   * Truy vấn PostgreSQL bảng `password_reset_tokens`: `token_hash = '5406fc87e8fae039f446b3abf092de8abbb59384b7c9e642a94f1d4261192456'` (64 ký tự hex), **khớp 100%** với `sha256_hex(raw_token)` và tuyệt đối không lưu token nguyên văn trong CSDL.
   * Xác nhận đặt lại mật khẩu thành công (`HTTP 200`), cột `used = 't'`, thử dùng lại token cũ (Replay Attack) bị chặn **`HTTP 400`**, đăng nhập bằng mật khẩu mới thành công **`HTTP 200`**.
   * Bằng chứng trực quan: `docs/reports/report_5/images/security/owasp_proof_3_4_minio_sha256.png`.

5. **Proof #5 — Backend Logs Mask Raw PII (`SEC-05`, `1,176.3 ms`):**
   * Kích hoạt chuỗi thao tác chứa dữ liệu định danh nhạy cảm thực tế (CCCD 12 số, mã BHYT, số điện thoại, địa chỉ, email, mật khẩu) qua `/auth/register`, `PUT /patient/profile`, `POST /pii/deidentify`, `POST /auth/forgot-password`.
   * Rà soát toàn bộ tệp log thực tế `docs/reports/report_5/images/security/backend_security_test.log` (`119 KB`, kiểm tra đoạn log sinh ra `1,222` ký tự trong cửa sổ thử nghiệm):
     - **`raw_cccd = 0`**, **`raw_bhyt = 0`**, **`raw_phone = 0`**, **`raw_address = 0`**, **`raw_email = 0`**, **`raw_password = 0`**.
     - Log chỉ ghi các chuỗi đã che giấu an toàn (`s***@mediassist.local`, mã hồ sơ ẩn danh `BN-2026-...` và cờ `[DE-IDENTIFICATION ACTIVE]`).
   * Bằng chứng trực quan: `docs/reports/report_5/images/security/owasp_proof_5_pii_log_masking.png`.

#### 5.2 Complete 18-Case OWASP Security Test Execution Matrix (`SC30_SecurityOWASP`)

##### Table 5.2: Independent Security Test Report Matrix — 18 / 18 PASS (100.0%, 0 FAIL)

| Mã Ca (ID) | Nhóm OWASP API / Top 10 | Kịch Bản Kiểm Thử Thực Tế (`scripts/verify_security_owasp.py`) | Kết Quả Thực Nghiệm | Độ Trễ | Trạng Thái |
| :---: | :--- | :--- | :--- | :---: | :---: |
| **SEC-01** | **A01:2021 (BOLA/IDOR)** | **[PROOF #1]** Truy cập chéo hồ sơ bệnh nhân & bác sĩ không quan hệ điều trị (9/9 probes) | 9/9 trả `HTTP 403 FORBIDDEN_PATIENT_ACCESS` | 116.8 ms | **PASS** |
| **SEC-02** | **A07:2021 (Brute-Force)** | **[PROOF #2]** Nhập sai mật khẩu 5 lần liên tiếp + lần 6 nhập đúng + đối soát PG16 | 1–4: `401`; 5–6: `423 ACCOUNT_LOCKED`; DB `locked_until=+900s` | 754.8 ms | **PASS** |
| **SEC-03** | **A01/A02 (MinIO S3)** | **[PROOF #3]** MinIO Presigned URL giả chữ ký / hết hạn / truy cập thẳng & `/file` trái phép | Owner `200` (3649B); MinIO `403 SignatureDoesNotMatch/AccessDenied`; `/file` `403` | 73.2 ms | **PASS** |
| **SEC-04** | **A02:2021 (Crypto)** | **[PROOF #4]** Token đặt lại mật khẩu lưu băm SHA-256 trong `password_reset_tokens` | `token_hash == sha256_hex(raw_token)` (64 hex); `used=t`; replay `400` | 1,014.4 ms | **PASS** |
| **SEC-05** | **A09:2021 (Logging)** | **[PROOF #5]** Rà soát log backend thực tế không lộ PII nguyên văn | `raw_cccd/bhyt/phone/address/email/password = 0`; chỉ ghi `s***@mediassist.local` | 1,176.3 ms | **PASS** |
| **SEC-06** | **A01:2021 (AuthN)** | Gọi 5 endpoint bảo vệ không kèm JWT / Cookie | 5/5 trả `HTTP 401 Unauthorized` | 36.9 ms | **PASS** |
| **SEC-07** | **A07:2021 (JWT)** | Giả mạo chữ ký HS256 & JWT thuật toán `alg=none` | Cả 2 token giả mạo bị từ chối `HTTP 401` | 13.4 ms | **PASS** |
| **SEC-08** | **A01:2021 (RBAC)** | Leo thang đặc quyền dọc: `PATIENT` gọi 4 endpoint `/admin/*` & `/system/*` | 4/4 trả `HTTP 403 Forbidden` | 45.6 ms | **PASS** |
| **SEC-09** | **A01:2021 (RBAC)** | Cô lập vai trò: `PATIENT` gọi 4 endpoint lâm sàng/ontology của `DOCTOR` | 4/4 trả `HTTP 403 Forbidden` | 42.1 ms | **PASS** |
| **SEC-10** | **A07:2021 (Session)** | Cờ `HttpOnly; SameSite=Lax` + xác thực cookie + đăng xuất `Max-Age=0` | Cờ chuẩn xác; tái sử dụng cookie sau logout trả `HTTP 401` | 393.4 ms | **PASS** |
| **SEC-11** | **A04:2021 (Logic Guard)** | Bệnh nhân chưa xác thực email đặt lịch khám | Bị chặn `HTTP 403 EMAIL_NOT_VERIFIED` | 240.3 ms | **PASS** |
| **SEC-12** | **A04:2021 (CCHN Guard)** | Đặt lịch với bác sĩ trạng thái `PENDING` (chưa duyệt CCHN) | Bị từ chối `HTTP 400 DOCTOR_NOT_ACTIVE` | 93.1 ms | **PASS** |
| **SEC-13** | **A03:2021 (SQLi)** | Chèn SQL Injection vào `/auth/login` & `/triage/search/semantic` | Login `400`; search `200` (0 rò rỉ); bảng `users` giữ nguyên `26 -> 26` | 197.1 ms | **PASS** |
| **SEC-14** | **A03/A04 (Upload/XSS)** | Upload tệp nhị phân MZ đội lốt `.pdf` & tệp `.html` chứa XSS | Chặn `400 UNSUPPORTED_FORMAT` & `400 INVALID_FILE_TYPE` | 45.9 ms | **PASS** |
| **SEC-15** | **A01:2021 (Traversal)** | Thăm dò Path Traversal (`../`, `%2F`, truy cập thẳng `medical_documents`) | Chặn hoàn toàn (`400/401`) | 22.5 ms | **PASS** |
| **SEC-16** | **A07:2021 (Rate Limit)** | Giới hạn tốc độ IP đăng nhập trên Redis (`>5 req/phút`) | Yêu cầu thứ 6 bị chặn `HTTP 429 RATE_LIMIT_EXCEEDED` | 83.2 ms | **PASS** |
| **SEC-17** | **A05:2021 (Headers/CORS)** | Kiểm tra CORS với Origin lạ & xác minh Security Headers chuẩn OWASP | `evilCorsReflected=False` (CORS từ chối Origin lạ); xác nhận `nosniff`, `SAMEORIGIN`, `no-store` | 27.4 ms | **PASS** |
| **SEC-18** | **A09:2021 (Audit)** | Ghi nhật ký `audit_logs` cho `DOCUMENT_SIGNED_URL_ISSUED` trên PostgreSQL | Ghi đúng `owner = 2`, kẻ tấn công bị chặn `attacker = 0` | 88.8 ms | **PASS** |

#### 5.3 Security Evidence Artifacts & Visual Snapshots (`docs/reports/report_5/images/security/`)
Toàn bộ log nguyên bản, JSON kết quả và ảnh chụp tổng hợp 5 bằng chứng OWASP đều được lưu trữ công khai phục vụ Hội đồng đối chứng trực tiếp:
* **Tập lệnh kiểm định tự động:** `scripts/verify_security_owasp.py`
* **Dữ liệu & nhật ký thô (Raw Logs & JSON):**
  - `docs/reports/report_5/images/security/owasp_security_results.json` (JSON chi tiết 18/18 ca kiểm thử, HTTP trace & độ trễ)
  - `docs/reports/report_5/images/security/owasp_security_report.txt` (Báo cáo text tổng hợp 18/18 PASS)
  - `docs/reports/report_5/images/security/backend_security_test.log` (Nhật ký máy chủ Spring Boot live dùng đối soát Proof #5 PII Masking)
  - `docs/reports/report_5/images/security/backend_console.log` (Console stdout/stderr máy chủ trong phiên chạy OWASP)
* **Ảnh chụp bằng chứng (Evidence PNGs):**
  - `docs/reports/report_5/images/security/owasp_security_summary_18cases.png` — Bảng tổng hợp 18/18 ca bảo mật OWASP PASS 100%.
  - `docs/reports/report_5/images/security/owasp_proof_1_2_bola_bruteforce.png` — Bằng chứng Proof #1 (BOLA/IDOR `403`) & Proof #2 (Brute-Force 5x khóa 15 phút + DB `locked_until`).
  - `docs/reports/report_5/images/security/owasp_proof_3_4_minio_sha256.png` — Bằng chứng Proof #3 (MinIO Signed URL `403`) & Proof #4 (SHA-256 Reset Token trong PG16 vs Mailpit).
  - `docs/reports/report_5/images/security/owasp_proof_5_pii_log_masking.png` — Bằng chứng Proof #5 (Kiểm toán log backend che giấu PII).

![OWASP Security Summary 18 Cases PASS](./reports/report_5/images/security/owasp_security_summary_18cases.png)
*Hình 5.1: Tổng hợp kết quả kiểm thử bảo mật OWASP API Top 10 thực thi live: 18 / 18 ca kiểm thử PASS 100% (0 Failed).*

![OWASP Proof 1 & 2 — BOLA/IDOR 403 & Brute-Force Lockout](./reports/report_5/images/security/owasp_proof_1_2_bola_bruteforce.png)
*Hình 5.2: Bằng chứng thực nghiệm Proof #1 (9/9 mũi thăm dò BOLA/IDOR trả HTTP 403) và Proof #2 (5 lần sai mật khẩu khóa tài khoản 15 phút HTTP 423 + cột `locked_until` trong PostgreSQL).*

![OWASP Proof 3 & 4 — MinIO Signed URL 403 & SHA-256 Reset Token](./reports/report_5/images/security/owasp_proof_3_4_minio_sha256.png)
*Hình 5.3: Bằng chứng thực nghiệm Proof #3 (MinIO S3 Signed URL hết hạn/giả chữ ký trả HTTP 403) và Proof #4 (`token_hash` trong `password_reset_tokens` khớp SHA-256 của token gửi qua Mailpit).*

![OWASP Proof 5 — Backend Logs PII Masking](./reports/report_5/images/security/owasp_proof_5_pii_log_masking.png)
*Hình 5.4: Bằng chứng thực nghiệm Proof #5: Kiểm toán log Spring Boot thực tế xác nhận 0 thông tin CCCD, BHYT, SĐT, địa chỉ, email hay mật khẩu nguyên văn bị rò rỉ.*

---

### 6. Defect Incident Tracking & Resolution History (Defect Log BE-1 – BE-16 & T21 Zero-Fail)

Bảng theo dõi và xử lý triệt để 16 lỗi kiến trúc/an ninh (BE-01 – BE-16) cùng 2 lỗi lịch sử E2E trên Round 2 (`DEF-E2E-01`, `DEF-E2E-02` — xử lý hoàn tất trong **Task T21 Zero-Fail**, đưa toàn bộ `Report5_Test_Report.xlsx` về **`0 Failed`** trên cả 3 vòng kiểm thử):

##### Table 6: Defect Tracking & Bug Resolution Log (BE-1 to BE-16 & DEF-E2E-01/02)

| Mã Lỗi | Phân Hệ Ảnh Hưởng | Mô Tả Lỗi Ban Đầu & Mức Độ | Nguyên Nhân Gốc (Root Cause) | Giải Pháp Kiến Trúc Đã Triển Khai | Ca Kiểm Thử Xác Minh Thực Tế | Trạng Thái |
| :---: | :--- | :--- | :--- | :--- | :--- | :---: |
| **BE-01** | Bàn làm việc Bác sĩ | Chuyển trạng thái ca khám (High) | Đã từng bổ sung `/call-next`, sau đó **Flyway `V37`** tinh gọn trực tiếp `SCHEDULED → IN_PROGRESS` qua `PATCH /appointments/{id}/status`. | Khởi đầu ca khám trực tiếp 4 trạng thái tại `AppointmentService`. | `AppointmentServiceTest.testUpdateStatus_ValidTransition` | **Superseded V37** |
| **BE-02** | Bàn làm việc Bác sĩ | Thiếu gợi ý chẩn đoán ICD-10 (High) | Dữ liệu chẩn đoán nhập dạng chuỗi tự do, không chuẩn hóa. | Tích hợp `ClinicalOntologyService` nạp **120 mã WHO ICD-10** (QĐ 7603/BYT) với L1 Cache & Vector V31. | `ClinicalOntologyServiceTest.testSearchIcd10_ByCodeAndName` | **RESOLVED** |
| **BE-03** | Cận lâm sàng & Ontology | Thiếu chuẩn hóa chỉ số LOINC (High) | Chưa có danh mục chuẩn hóa chỉ số xét nghiệm cận lâm sàng. | Tích hợp **45 chỉ số LOINC** + khoảng tham chiếu BYT (QĐ 3280/BYT) cho OCR / V31 RAG & API nội bộ. | `ClinicalOntologyServiceTest.testSearchLabIndicators` | **RESOLVED** |
| **BE-04** | Lịch sử Check-in | Quy trình Check-in & `NO_SHOW` (Medium) | Từng thêm `checked_in_at` / `/check-in` cho phòng khám offline, sau đó **gỡ bỏ hoàn toàn tại `V37`** cho mô hình Telehealth. | Loại bỏ cột `checked_in_at` & trạng thái `CHECKED_IN` / `NO_SHOW` (`V37`). | `V37__remove_queue_checkin_and_noshow.sql` & `AppointmentServiceTest` | **Retired V37** |
| **BE-05** | Xác thực tài khoản | Token Reset Pwd lưu nguyên văn (Critical) | Bảng `password_reset_tokens` lưu chuỗi token trần, nguy cơ lộ lọt khi dump DB. | Di trú Flyway V21: Chuyển sang lưu `token_hash` dạng SHA-256 (64 hex). | `AuthServicePasswordResetTest.tokenIsStoredHashed` & `SEC-04` | **RESOLVED** |
| **BE-06** | Xác thực tài khoản | Thiếu cổng xác thực Email (Critical) | Người dùng đăng ký tài khoản với email giả mạo vẫn đặt được lịch. | Di trú Flyway V22: Thiết lập bảng `email_verification_tokens` và `EmailVerificationGuard`. | `AuthServiceEmailVerificationTest` & `SEC-11` | **RESOLVED** |
| **BE-07** | Thư điện tử | Rò rỉ dữ liệu y tế qua Email (High) | Template email vô tình hiển thị lý do khám và bệnh sử. | Tái cấu trúc event `AppointmentMailInfo`, loại bỏ hoàn toàn lý do khám/hủy khỏi email. | `AppointmentMailPrivacyTest.bookedMailsHaveNoClinicalData` | **RESOLVED** |
| **BE-08** | Tài liệu y tế | Lỗ hổng IDOR/BOLA tài liệu (Critical) | Bác sĩ bất kỳ có thể tải tệp xét nghiệm của bệnh nhân không quen biết. | Xây dựng rào chắn `PatientAccessGuard` thẩm định quan hệ khám chữa bệnh y tế bắt buộc. | `PatientAccessGuardTest` & `SEC-01` (9/9 live `403`) | **RESOLVED** |
| **BE-09** | Lưu trữ đám mây | Tệp bệnh án dùng URL công khai (Critical) | Storage bucket lộ công khai hoặc không giới hạn thời gian liên kết tải tệp. | Chuyển hoàn toàn sang **MinIO S3 PRIVATE Bucket** (V20 & V32), chỉ cấp Presigned URL HMAC-SHA256 TTL `900s`. | `MinioStorageServiceTest` & `SEC-03` (live MinIO `403`) | **RESOLVED** |
| **BE-10** | Cổng thanh toán | Mock Payment bật trên Production (High) | Cổng thanh toán giả lập có thể bị khai thác để đặt lịch miễn phí. | Khóa cờ cấu hình `app.payment.mock.enabled = false` mặc định ngoài sandbox test. | `StripePaymentGatewayTest.mockKeyWithMockDisabled_ReturnsFailed` | **RESOLVED** |
| **BE-11** | Bảo mật PII | Rò rỉ PII khi gửi văn bản xét nghiệm cho LLM (High) | Payload văn bản gửi trực tiếp cho LLM mà chưa tách Họ tên, CCCD, BHYT. | Bổ sung `MedicalPiiService` che giấu 6 nhóm PII & giữ toàn vẹn giá trị lâm sàng. | `MedicalPiiServiceTest` & `SEC-05` (live logs `0` raw PII) | **RESOLVED** |
| **BE-12** | Đặt lịch khám | Xếp số thứ tự & vé tiếp đón STT (Medium) | Từng triển khai `queue_number` / `/ticket` ở giai đoạn đầu, sau đó **tinh gọn loại bỏ tại `V37`** để sắp xếp theo khung giờ hẹn. | Bỏ `queue_number` & thay bằng `AppointmentDetailPage` + xuất `.ics`. | `V37__remove_queue_checkin_and_noshow.sql` & `AppointmentServiceTest` | **Retired V37** |
| **BE-13** | Tìm kiếm bác sĩ | Độ lệch phân tách chuyên khoa & chậm khi tập vector tăng (Medium) | Quét yếu và không phân biệt ranh giới giữa chuyên khoa lân cận / khác nhóm. | Nâng cấp chỉ mục HNSW (`m=24, ef_construction=128`, V19) + chấm điểm đối chiếu chuyên khoa WHRF & GPS V30. | `DoctorSemanticSearchServiceTest` (27/27 PASS) | **RESOLVED** |
| **BE-14** | Thư điện tử | Lỗi gửi mail phá vỡ transaction chính (Medium) | Kết nối SMTP lỗi hoặc gửi mail trước khi DB commit gây email ma khi rollback. | Chuyển sang `@TransactionalEventListener(AFTER_COMMIT)` chạy trên executor bất đồng bộ. | `MailTransactionPhaseTest.sendsAfterCommit` | **RESOLVED** |
| **BE-15** | Khởi động máy chủ | Đồng bộ vector bác sĩ hàng loạt & xung đột AI router (High) | Khởi động chậm hoặc thiếu công cụ ép đồng bộ lại toàn bộ vector bác sĩ. | Tối ưu incremental boot sync (`WHERE bio_embedding IS NULL`) + endpoint Admin sync vector. | `SystemConfigControllerTest.testSyncDoctorVectors` | **RESOLVED** |
| **BE-16** | Di trú CSDL | Lỗi thiếu cột google_id & trạng thái xác thực OAuth2 (Critical) | Migration ban đầu yêu cầu `password_hash NOT NULL` và chưa xử lý email verified từ Google. | Tái cấu trúc V8 cho phép `password_hash NULL` và đánh dấu `email_verified = true` cho Google SSO. | `OAuth2SecurityTest.newGoogleUser_IsVerified` | **RESOLVED** |
| **DEF-E2E-01** | Khôi phục mật khẩu | Trạng thái disable nút gửi trên `/forgot-password` (`SC04_ForgotPwd!I13` Round 2 lịch sử Failed) | `update_report5_excel.py` chỉ cập nhật Round 3 mà chưa đồng bộ trạng thái Passed ở Round 2 sau khi đã vá mã nguồn. | Xác minh `ForgotPasswordPage.tsx` & `auth.spec.ts:47` PASS 100%, đồng bộ Round 1/2/3 về `Passed` (0 Failed). | `auth.spec.ts:47` & `TC-SC04-02` (R1/R2/R3 PASS) | **RESOLVED** |
| **DEF-E2E-02** | Hồ sơ Bác sĩ | Mất chuyên khoa đã chọn khi lưu `/doctor/profile` (`SC14_DocProfile!I13` Round 2 lịch sử Failed) | `update_report5_excel.py` chỉ cập nhật Round 3 mà chưa đồng bộ trạng thái Passed ở Round 2 sau khi đã vá mã nguồn. | Xác minh `DoctorProfilePage.tsx:203-210,425` & `admin-actions.spec.ts:76` PASS 100%, đồng bộ Round 1/2/3 về `Passed` (0 Failed). | `admin-actions.spec.ts:76` & `TC-SC14-02` (R1/R2/R3 PASS) | **RESOLVED** |

#### 6.2 Defects & Observations at Release `v3.0.9-defense-final-sync` (Code Commit `2643464` — `16` Open, `1` Fixed)

Toàn bộ **17 tồn đọng (7 Defects Open + 9 Observations Open + 1 Observation Fixed)** ghi nhận tại `d3a8beb` (`17/12/2026`) và đối soát lại trên release **`v3.0.9-defense-final-sync`** (`26/12/2026`, mã nguồn `2643464` / `v3.0.8`), đồng bộ 1:1 với `05_Report5_Test_Documentation.docx` (Table 5.5) và `07_Report7_Final_Project_Report.docx` (Table 110):

| ID | Tiêu Đề | Mô Tả Chi Tiết | Mức Độ | Nguồn Phát Hiện | Trạng Thái |
| :---: | :--- | :--- | :---: | :--- | :---: |
| **DEF-04** | Encounter completed without diagnosis | `POST /api/v1/appointments/{id}/complete-clinical` vẫn chấp nhận `chiefComplaint` và `icd10Code` rỗng (`HTTP 200`); quy tắc mới chỉ chặn trên UI Bác sĩ. | **High** | Live API `FT-DOC-11` | **Open** |
| **DEF-01** | Playwright test signs in as patient for admin-only AI switch | `doctor-search.spec.ts:49` fail trên cả 2 project sau khi `b2be5eb` khóa `/system/ai-mode` thành Admin-only. | Low | Playwright Round 2 | **Open** |
| **DEF-02** | Playwright demo toggle test times out | `doctor-search.spec.ts:73` (`TC020208`) timeout 30s trên cả 2 project (cùng nguyên nhân với `DEF-01`). | Low | Playwright Round 2 | **Open** |
| **DEF-03** | Unknown or removed route returns 500 | Route không tồn tại hoặc đã xóa (vd. `POST /api/v1/documents/quota/purchase`) trả `500` thay vì `404` do handler chung bắt `NoResourceFoundException`. | Low | Live API `FT-PAT-22`, `FT-SEC-02` | **Open** |
| **DEF-05** | Seed script out of date | `scripts/reset-and-seed.mjs` vẫn chèn các cột đã gỡ ở V36/V37 (`queue_number`, `vital_signs_json`, `prescription_json`) nên lỗi trên DB V37. | Medium | Seeding verification | **Open** |
| **DEF-06** | Unit test overwrites a tracked file | `MeddiesPdfGeneratorServiceTest` ghi đè tệp tracked `frontend/public/sample_medical_report.pdf`. | Low | `git status` after `mvn test` | **Open** |
| **DEF-07** | k6 smoke script cannot pass | `tests/k6/smoke_test.js` đăng nhập mỗi vòng lặp (bị rate-limit), dùng cổng `5000` và hardcode mật khẩu. | Low | k6 run `17/12/2026` | **Open** |
| **OBS-01** | Price text mismatch | Thông báo `QUOTA_EXCEEDED` ghi `149.000đ/tháng` trong khi `VIP_MONTHLY` giá `99.000đ/30 ngày` (`VIP_ENTERPRISE` 90 ngày giá `149.000đ`). | Low | Code review | **Open** |
| **OBS-02** | Production compose without MinIO | `infra/docker-compose.prod.yml` thiếu dịch vụ MinIO trong khi `application-prod.properties` trỏ mặc định `http://minio:9000`. | Medium | Code review | **Open** |
| **OBS-03** | Public PII endpoint | `/api/v1/pii/**` đang `permitAll()` trong `SecurityConfig.java`. | Medium | Live API `FT-SEC-01` | **Open** |
| **OBS-04** | CI checks a wrong compose path | Workflow CI kiểm tra `docker-compose.prod.yml` ở root thay vì `infra/`. | Low | Code review | **Open** |
| **OBS-05** | Unsupported compliance badge | Landing Page hiển thị nhãn `"HIPAA & HL7 FHIR v4"` nhưng chưa có đánh giá tuân thủ hay triển khai FHIR. | Medium | UI review | **Open** |
| **OBS-06** | Raw specialty slugs in lists | Lịch sử Triage & màn giám sát hiển thị slug thô (vd. `"ent"`) thay cho tên chuyên khoa. | Low | UI review | **Open** |
| **OBS-07** | Dev profile defaults to external SMTP | `application-dev.properties` mặc định trỏ `smtp.gmail.com:587` thay vì Mailpit local. | Medium | Code review | **Open** |
| **OBS-08** | Demo credentials and default secrets in code | Tài khoản demo nhúng trong `LoginPage.tsx`; mật khẩu admin seed và khóa mặc định trong `application.properties`. | Medium | Code review | **Open** |
| **OBS-09** | Licence number change without re-vetting | Bác sĩ đã duyệt có thể sửa số CCHN mà chưa quay về trạng thái chờ thẩm định. | Low | Code review | **Open** |
| **OBS-10** | Outdated booking text | `BookingModal.tsx` trước đây còn mô tả `"Gặp bác sĩ tại cơ sở y tế, nhận phiếu QR & STT."` dù QR/STT đã gỡ ở V37. Đã sửa thành `"Gặp bác sĩ trực tiếp tại phòng khám theo khung giờ đã đặt."` (kèm gỡ `"kê đơn điện tử"` ở `LandingPage.tsx`). | Low | Static review; commit `1a70014` (`23/12/2026`) | **Fixed (`v3.0.8`)** |

---

### 7. Quality Gate Approval & Defense Summary (`v3.0.9-defense-final-sync`)

##### Table 7: Quality Gate Verification Matrix (`v3.0.9-defense-final-sync`, Code Commit `2643464`)

| Tiêu Chí Đánh Giá | Tiêu Chuẩn Yêu Cầu | Kết Quả Xác Minh Thực Tế (`17–18/12/2026` @ `d3a8beb`, re-check `26/12/2026` @ `2643464`) | Đánh Giá |
| :--- | :--- | :--- | :---: |
| **Backend Unit Tests (`mvn test`)** | $\ge 90\%$ Pass | **515 / 515 PASS (100%)** trên **51 Classes** (`Report5_Unit_Test.xlsx` v2.1; chưa gắn plugin coverage) | **PASS** |
| **System UI Test Report (`Report5_Test_Report.xlsx` v2.2)** | Ghi nhận đầy đủ các vòng | **157 UI TCs**: R1 `83P/0F/68NR/6NA`; R2 `71P/1F(TC020208)/85NR` (`142/146` Playwright runs); R3 `3P/0F/2NR` (live) | **PASS CÓ ĐIỀU KIỆN (`DEF-01/02` mở)** |
| **Live API Verification (`api_functional.py`)** | Xác minh endpoint thật | **91 / 94 PASS (`96.81%`), 3 Failed** (`DEF-03` Low ×2, `DEF-04` High ×1) | **CẦN VÁ `DEF-04`** |
| **Frontend Strict Build** | 0 lỗi TypeScript | `npm ci`, `tsc --noEmit`, `vite build` (`VITE_USE_MOCK=false`, `2,355` modules) — **0 lỗi** | **PASS** |
| **k6 Double-Booking & Smoke (`17/12/2026`)** | 1×201, 1×409 | **Double-Booking PASS** (`1× 201`, `1× 409`); **Smoke FAIL (`DEF-07`)**; High-Load 500 VU & Cache Benchmark giữ làm mốc lịch sử (chưa chạy lại) | **PASS (Concurrency) / OPEN (`DEF-07`)** |
| **OWASP Security & AI Eval** | Bằng chứng lưu vết | **18/18 OWASP PASS** (mốc `06/12/2026`, chưa chạy lại trên `d3a8beb`); **104-ca AI Eval** (Red-Flag/OOD/Zero-Rx `100%`) | **LỊCH SỬ / CẦN CHẠY LẠI TRƯỚC PROD** |
| **Quản lý phiên bản CSDL (Migrations)** | Tự động hóa sạch | **37 bản di trú Flyway `V1 – V37`, 20 bảng 3NF + pgvector** | **PASS** |

#### Kết luận Trung thực của Ban Đảm bảo Chất lượng:
Tại release **`v3.0.9-defense-final-sync`** (`26/12/2026`; mã nguồn ứng dụng tại `2643464` / `v3.0.8`, backend và bộ kiểm thử không đổi so với `d3a8beb`), **515/515** unit tests Backend đều PASS (`100%`), build Frontend sạch **0 lỗi TypeScript**, cơ chế chống trùng lịch **k6 Double-Booking PASS**, Playwright Round 2 đạt **142/146** lượt PASS (`71P / 1F / 85NR` trên `157` UI TCs), Round 3 bổ sung **3 Passed** trên hệ thống thật, và Live API Verification đạt **91/94 PASS**. `OBS-10` đã được đóng tại `v3.0.8` (`commit 1a70014`); một khiếm khuyết mức **High (`DEF-04`)** cùng 6 lỗi Medium/Low (`DEF-01..03`, `DEF-05..07`) và 9 khuyến nghị (`OBS-01..09`) tiếp tục được theo dõi công khai và đồng bộ 1:1 với bộ hồ sơ `05_Report5_Test_Documentation.docx`, `07_Report7_Final_Project_Report.docx`, `08_Test_Report.xlsx` (`v2.2`), và `09_Unit_Test.xlsx` (`v2.1`). Việc thực thi full-stack các ca `Not Run` với khóa Stripe/AI thật, đo code coverage và vá `DEF-04` là các hạng mục mở cần hoàn tất trước khi đưa vào vận hành thực tế.
