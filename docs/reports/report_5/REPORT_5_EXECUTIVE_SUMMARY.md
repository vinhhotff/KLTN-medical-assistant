# BẢN TÓM TẮT QUẢN TRỊ REPORT 5 (EXECUTIVE SUMMARY)
## Đồ Án Tốt Nghiệp: MediAssist-AI (FPTU-KLTN-2026-MEDIASSIST)
### Báo Cáo Kiểm Thử Phần Mềm & Đảm Bảo Chất Lượng (Software Test Report - IEEE 829 / ISO 29119)

> **Baseline Đồng Bộ:** **`v3.1.0-defense-zero-defect`** (`26/12/2026` — **`0` Open Defects**) — đồng bộ 1:1 với hồ sơ nộp cuối kỳ `05_Report5_Test_Documentation.docx`, `08_Test_Report.xlsx` (`v2.3`, đủ `249/249` cached values), và `09_Unit_Test.xlsx` (`v2.2`, đủ `3,092/3,092` cached values).

---

### 1. TỔNG QUAN KẾT QUẢ KIỂM THỬ THỰC TẾ (VERIFIED AT `d3a8beb` — 17–18/12/2026)

> **Quy tắc đếm minh bạch:** Unit Tests (`515` hàm JUnit), System UI Test Cases (`157` ca nghiệp vụ qua 3 vòng kiểm thử) và Live API Verification (`94` kiểm tra API) có phạm vi và phương pháp đo khác nhau nên được báo cáo độc lập, tuyệt đối không cộng gộp.

| Hạng Mục Kiểm Thử | Công Cụ & Môi Trường (`d3a8beb`) | Kết Quả Xác Minh Thực Tế | Trạng Thái / Ghi Chú |
| :--- | :--- | :--- | :--- |
| **Backend Unit Tests** | `mvn test` (`JDK 21`, `Maven 3.9`, JUnit 5 + Mockito; 1 lớp `MockMvc`) | **515 / 515 PASS (100%)** trên **51 Test Classes** (`N=345 [66.99%]`, `A=133 [25.83%]`, `B=37 [7.18%]`; 0 Failed / 0 Error / 0 Skipped) | Đồng bộ 1:1 với `Report5_Unit_Test.xlsx` (chưa gắn plugin đo code coverage) |
| **System UI Tests — Round 1 (Lịch sử)** | `08/12/2026` @ `14ffda2` (Playwright MockAPI + 12 SQL checks) | **83 Passed / 0 Failed / 68 Not Run / 6 N/A** trên **157 UI TCs** | Mốc lịch sử trước `v3.0.7` |
| **System UI Tests — Round 2 (`d3a8beb`) & Regression (`v3.1.0`)** | `17/12/2026` lịch sử (`142/146`, 4 fail `DEF-01/02`) → **`26/12/2026` @ `v3.1.0` (`npx playwright test --workers=2`)** | **146 / 146 Playwright active runs PASS (100%, 0 Failed, 64 skipped `ux-capture`)** | Đã vá `DEF-01/02` trong `DoctorSearchPage.tsx`; `TC020208` **Passed** |
| **System UI Tests — Round 3 (Live System)** | `18/12/2026` @ `d3a8beb` — 5 ca mục tiêu trên hệ thống thật | **3 Passed / 0 Failed / 2 Not Run (thực thi bán phần)** | Ghi nhận trong `Report5_Test_Report.xlsx` v2.3 |
| **Live API Verification** | `17/12/2026` @ `d3a8beb` — `api_functional.py` (port `5001`, dev profile, PG16 + Redis + MinIO + Mailpit) | **91 / 94 PASS (`96.81%`), 3 Failed**: Common `16/0`, Patient `32/1`, Doctor `19/1`, Admin `18/0`, Security `6/1` | 3 fail: `DEF-03` (`FT-PAT-22`, `FT-SEC-02`: route đã xóa/không tồn tại trả `500` thay vì `404`), `DEF-04` (`FT-DOC-11`: `complete-clinical` chưa chặn chẩn đoán rỗng ở server) |
| **Frontend Strict Build** | `npm ci`, `tsc --noEmit`, `vite build` (`VITE_USE_MOCK=false`) | **0 lỗi TypeScript**, đóng gói sạch **2,355 modules** | PASS |
| **k6 Concurrency & Smoke (`17/12/2026`)** | `tests/k6/double_booking_real_test.js` & `tests/k6/smoke_test.js` | **Double-Booking PASS** (`1× 201 Created`, `1× 409 SLOT_CONFLICT`); **Smoke FAIL** (`DEF-07`: login mỗi iteration chạm rate-limit + hardcode port `5000`) | `high_load_test.js` (500–700 VU) và `cache_benchmark.js` **không chạy lại** tại mốc `17/12/2026` (số liệu lịch sử bên dưới giữ nguyên làm tham chiếu) |
| **OWASP Security & AI Eval (Lịch sử)** | `scripts/verify_security_owasp.py` (`06/12/2026`) & `eval_ai_end_to_end.py` | **18 / 18 OWASP PASS** (mốc lịch sử `06/12/2026`, chưa chạy lại trên `d3a8beb`); **104-ca AI Eval** (Red-Flag 115 `100%`, OOD `100%`, Zero-Rx `100%`) | Lưu vết tại `docs/reports/report_5/images/security/` & `data/meddies/ai_eval_report.json` |
| **Defects & Observations (`v3.1.0-defense-zero-defect`)** | Tổng hợp & xác minh lại toàn bộ ngày `26/12/2026` | **`0` Defects Open** (**`7/7` Defects `DEF-01..07` Fixed**), **`3` Observations Fixed (`OBS-04`, `OBS-05`, `OBS-10`)**, **`7` Observations Open (`OBS-01..03`, `OBS-06..09`)** | Xem Mục 3 & `REPORT_5_TEST_REPORT_AND_VERIFICATION.md` |

---

### 2. PHÂN BỔ 515 UNIT TESTS (51 TEST CLASSES) THEO MIỀN NGHIỆP VỤ (`d3a8beb`)

| Khu Vực Nghiệp Vụ | Số Hàm `@Test` | Kết Quả (`17/12/2026`) |
| :--- | :---: | :---: |
| Authentication & Account | 61 | 61 Passed |
| Security & Rate Limiting | 17 | 17 Passed |
| AI Symptom Triage | 57 | 57 Passed |
| Clinical AI, RAG & Embeddings | 68 | 68 Passed |
| Doctor Search & Profile | 31 | 31 Passed |
| Medical Documents & Storage | 98 | 98 Passed |
| Appointments, Refund & Review | 54 | 54 Passed |
| Doctor Schedule & Workstation | 30 | 30 Passed |
| Payment | 25 | 25 Passed |
| Telehealth Consultation | 15 | 15 Passed |
| Administration | 28 | 28 Passed |
| Notification & E-mail | 27 | 27 Passed |
| Cache & Infrastructure | 4 | 4 Passed |
| **Tổng cộng (`51` Test Classes / `192` hàm được kiểm thử)** | **515** | **515 Passed (100%)** |

*(Thay đổi từ `v3.0.6` [513] sang `v3.0.7` [515]: Commit `b2be5eb` bổ sung 5 bài test mới trong `AppointmentServiceTest` và `DoctorReviewServiceTest`, đồng thời gỡ 3 bài test gắn với 2 endpoint đã xóa là `POST /api/v1/documents/quota/purchase` và `POST /api/v1/storage/doctor/license`.)*

---

### 3. DANH MỤC 17 MỤC TẠI `v3.1.0-defense-zero-defect` (`0` OPEN DEFECTS, `10` FIXED, `7` OPEN OBSERVATIONS)

- **7 Defects (`7/7` Fixed trong `v3.1.0-defense-zero-defect` — `26/12/2026`):**
  - **`DEF-04` (High — `Fixed`):** `AppointmentService.completeClinicalEncounter()` đã chặn `chiefComplaint` rỗng (`400 MISSING_CHIEF_COMPLAINT`) và mã ICD-10 rỗng (`400 MISSING_ICD_DIAGNOSIS`); có unit test trong `AppointmentServiceTest`.
  - **`DEF-05` (Medium — `Fixed`):** `scripts/reset-and-seed.mjs` đã bỏ các cột V36/V37 (`queue_number`, `vital_signs_json`, `prescription_json`, `icd10code`) và tương thích động `icd10_name`/`icd10name`.
  - **`DEF-01`, `DEF-02` (Low — `Fixed`):** `DoctorSearchPage.tsx` gọi `loadAiModeStatus()` khi `canToggleAiMode` và cho phép bấm toggle demo nhận toast `403` admin-only; Playwright **`146/146 PASS`**.
  - **`DEF-03` (Low — `Fixed`):** `GlobalExceptionHandler.java` đã map `NoResourceFoundException` → `404 NOT_FOUND` và `HttpRequestMethodNotSupportedException` → `405 METHOD_NOT_ALLOWED`.
  - **`DEF-06` (Low — `Fixed`):** `MeddiesPdfGeneratorServiceTest.exportStaticSamplePdf()` ghi vào `@TempDir`, không còn ghi đè `frontend/public/sample_medical_report.pdf`.
  - **`DEF-07` (Low — `Fixed`):** `tests/k6/smoke_test.js` mặc định port `5001`, bỏ mật khẩu hardcode và chỉ login 1 lần trong `setup()`.
- **10 Observations (`3` Fixed, `7` Open):**
  - **`OBS-01` (Low — Open):** Thông báo `QUOTA_EXCEEDED` ghi `149.000đ/tháng` trong khi `VIP_MONTHLY` là `99.000đ/30 ngày` (`VIP_ENTERPRISE` 90 ngày là `149.000đ`).
  - **`OBS-02` (Medium — Open):** `infra/docker-compose.prod.yml` chưa khai báo container MinIO trong khi `application-prod.properties` trỏ mặc định `http://minio:9000`.
  - **`OBS-03` (Medium — Open):** `/api/v1/pii/**` đang mở `permitAll()` trong `SecurityConfig.java` (`FT-SEC-01`).
  - **`OBS-04` (Low — `Fixed in v3.1.0`):** `.github/workflows/ci.yml` đã sửa sang `docker compose -f infra/docker-compose.prod.yml config -q` (CI xanh 100%).
  - **`OBS-05` (Medium — `Fixed in v3.1.0`):** Đã gỡ toàn bộ nhãn `"HIPAA & HL7 FHIR v4"` / `"FHIR-R4"` trên `LandingPage.tsx` (thay bằng `ICD-10 & LOINC`, `PII Masking`, `RBAC`, `NĐ 13/2023`).
  - **`OBS-06` (Low — Open):** Lịch sử Triage & màn giám sát hiển thị slug chuyên khoa thô (vd. `"ent"`).
  - **`OBS-07` (Medium — Open):** `application-dev.properties` mặc định trỏ `smtp.gmail.com:587` thay vì Mailpit local.
  - **`OBS-08` (Medium — Open):** Thông tin đăng nhập demo nằm trong `LoginPage.tsx` và mật khẩu/khóa mặc định còn trong `application.properties`.
  - **`OBS-09` (Low — Open):** Bác sĩ đã duyệt có thể sửa số CCHN mà chưa tự động chuyển lại trạng thái chờ thẩm định.
  - **`OBS-10` (Low — `Fixed in v3.0.8`, commit `1a70014`):** `BookingModal.tsx` đã sửa phụ đề thành `"Gặp bác sĩ trực tiếp tại phòng khám theo khung giờ đã đặt."` (đồng thời gỡ `"kê đơn điện tử"` trên `LandingPage.tsx`).

---

### 4. BẰNG CHỨNG LỊCH SỬ THAM CHIẾU (HISTORICAL ARTIFACTS — CHƯA CHẠY LẠI TẠI `d3a8beb`)

Các bằng chứng định lượng từ các mốc trước `v3.0.7` vẫn được lưu nguyên bản trong `docs/reports/report_5/images/` để đối chứng kiến trúc:
- **k6 High-Load 500 VU (mốc lịch sử, không chạy lại ngày 17/12/2026):** `196,532` requests, `6,447.45 req/s`, `0.00%` lỗi, P95 `3.89 ms`, RAM `~330 MB` (`images/test_evidence/k6_500vu_high_load_test.png`).
- **k6 Two-Layer Cache Benchmark (mốc lịch sử, không chạy lại ngày 17/12/2026):** `83,737` requests, `95.03%` Hit Rate, L1 Caffeine `1.80 ms` vs L2 Redis `7.50 ms` (`images/test_evidence/k6_cache_benchmark.png`).
- **OWASP Security Suite (`06/12/2026`, chưa chạy lại trên `d3a8beb`):** `18/18 PASS` (`images/security/owasp_security_results.json`, 5 ảnh chứng cứ `owasp_proof_*.png`).
- **Neural HNSW Benchmark (2,355 ca phân tầng từ 150,000 ca Meddies):** V31 KB Recall@5 `57.62%` (Top-1 `28.79%`), Doctors Recall@5 `42.08%`, độ trễ `2.87 ms`.
