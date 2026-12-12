# BIÊN BẢN GIẢI TRÌNH & KHẮC PHỤC GÓP Ý HỘI ĐỒNG — MEDIASSIST-AI

**MINISTRY OF EDUCATION AND TRAINING — FPT UNIVERSITY (QUY NHON CAMPUS)**

| Thông tin hồ sơ | Chi tiết chính thức |
| :--- | :--- |
| **Tên đề tài** | **\[MediAssist-AI\]** Intelligent Clinical Triage, Multimodal Lab Explanation & Semantic Doctor Matching Telehealth Platform |
| **Mã đề tài / Lớp** | `SEP490.02` / `FPTU-KLTN-2026-MEDIASSIST` — Lớp `SEP490.11` |
| **Giảng viên hướng dẫn** | **Nguyễn Văn Vịnh** |
| **Nhóm thực hiện (3 thành viên)** | 1. **Phạm Cao Hoàng Khương** — `QE180164` *(Tech Lead · Architecture & AI)*<br>2. **Thân Đức Quang Vinh** — `QE180174` *(Backend & Data Engineer)*<br>3. **Phạm Nhật Bảo** — `QE180165` *(Frontend, UI/UX & QA)* |
| **Ngày lập biên bản** | `07/12/2026` *(Bổ sung chính thức sau khi cổng Edunext đã khóa nộp lại báo cáo)* |
| **Kho lưu trữ GitHub (Public)** | https://github.com/vinhhotff/KLTN-medical-assistant *(nhánh `master`, release tag `v3.0.6-defense-clean-repo`)* |
| **Tài liệu đối chiếu trực tuyến** | [Report 7 — Final Project Report (Google Doc)](https://docs.google.com/document/d/1rN9agEpzg1me6q2AV8S2UWjr5E5fnlSiSybQsUj1Clo/edit) |

---

## Phần I. Tóm Tắt Thực Trạng Hệ Thống Sau Khắc Phục

Sau buổi phản biện thử và tiếp thu **14 điểm góp ý** của Hội đồng đánh giá, nhóm **MediAssist-AI** lập Biên bản Giải trình này (do hệ thống Edunext đã khóa nộp lại tệp báo cáo) nhằm báo cáo trung thực, đầy đủ những hạng mục đã sửa chữa trong mã nguồn/CSDL/tài liệu, những hạng mục được tinh gọn kiến trúc có chủ đích, cùng bộ bằng chứng định lượng đã đo kiểm trực tiếp:

| Hạng mục kỹ thuật & kiểm chứng | Kết quả thực tế đã đo kiểm (07/12/2026) | Bằng chứng / Vị trí đối chiếu |
| :--- | :--- | :--- |
| **1. Phạm vi CSDL & Backend** | **20 bảng PostgreSQL 16 + `pgvector`** qua **37 Flyway migrations (`V1`–`V37`)**, 17 Controllers / **114 REST endpoints** (+ 2 STOMP WebSocket), 34 Services, 18 Repositories | `backend/src/main/resources/db/migration/V1..V37`, `docs/DATABASE_DESIGN.md` |
| **2. Tinh gọn phạm vi lâm sàng (`V36`, `V37`)** | Loại bỏ **Sinh hiệu NEWS-2** & **Kê đơn ngoại trú (`prescription_json`)** ở `V36`; loại bỏ **Queue STT / Check-in / `NO_SHOW`** ở `V37` (4 trạng thái chuẩn); gộp trang Admin duyệt bác sĩ & AI FinOps | `V36__remove_vitals_and_prescriptions.sql`, `V37__remove_queue_checkin_and_noshow.sql`, `DoctorManagementPage.tsx` (Modal 5), `AiCostPage.tsx` |
| **3. Backend Unit & Slice Tests** | **51/51 classes — 513/513 PASS (100%)**, 0 Failed, 0 Errors, 0 Skipped (`mvn -f backend/pom.xml clean test`) | `backend/target/surefire-reports/`, `docs/reports/report_5/Report5_Unit_Test.xlsx` (`v3.3`) |
| **4. System / QA & E2E Tests** | **143/143 PASS (100%)**, 0 Failed qua Rounds 1–3; Build Frontend `VITE_USE_MOCK=false` **0 lỗi TS** (**2.355 modules**, `3.03s`/`3.24s`); Real E2E không mock trên Docker PG/Redis/MinIO PASS 100% | `docs/reports/report_5/Report5_Test_Report.xlsx` (`v3.3`), `scripts/run_double_booking_and_e2e.py` |
| **5. Security Penetration Test (OWASP)** | **18/18 PASS (100%)** chạy trực tiếp trên Backend + PostgreSQL 16 + Redis 7 + MinIO S3 + Mailpit (bao gồm 5 bằng chứng bắt buộc & 13 control OWASP) | `scripts/verify_security_owasp.py`, `docs/reports/report_5/images/security/*.png`, Report 7 §4.5 |
| **6. AI Quantitative Benchmark (104 ca)** | **104 ca chạy API thật (0 mock)**: Specialty **89.71% accept** (88.24% exact), Red-Flag 115 **100%** (8/8, `7.87ms`), OOD **100%** (8/8), Zero-Rx **100%**, NegEx **90%**, Noisy **90%**, OCR **100% / 90% accept / 100% Panic & PII**, **0% error**, avg `2541.88ms` | `scripts/meddies_pipeline/eval_ai_end_to_end.py`, `data/meddies/ai_eval_report.json`, Report 7 §4.6.1 |
| **7. Double-Booking Concurrency (k6 thật)** | 2 luồng `http.batch` cùng mili-giây vào PostgreSQL thật: trả **1x HTTP `201` + 1x HTTP `409 SLOT_CONFLICT`**, `0` lỗi ngoài dự kiến, avg `172.03ms`, DB `COUNT(*) = 1` | `tests/k6/double_booking_real_test.js`, `AppointmentService.java` (`L92-217`), Report 7 §4.6.2 |
| **8. GitFlow & GitHub Go-Live** | Nhánh `master` đã hợp nhất đầy đủ qua `feature/functionall` $\rightarrow$ `develop` $\rightarrow$ `master`, gắn release tag, repo **`visibility: public`** (`HTTP 200` ẩn danh) | https://github.com/vinhhotff/KLTN-medical-assistant (`branch master`) |

---

## Phần II. Bảng Giải Trình Chi Tiết 14/14 Ý Kiến Chất Vấn Của Hội Đồng

| STT | Góp ý / Chất vấn của Hội đồng | Phản hồi | Nội dung giải trình & Khắc phục chi tiết | Minh chứng đối chiếu | Trạng thái |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **1** | Lỗi biên tập sót chữ template (*"Quy Nhơn / Đà Nẵng"* trang 2, tên *"Vinh HT"*) | Tiếp thu & Sửa 100% | Đã rà soát toàn bộ hệ thống tài liệu Markdown (`PROJECT_CHARTER_AND_PLAN.md`, `REQUIREMENTS_ANALYSIS_AND_DOMAIN_MODEL.md`, `SDD_MediAssist_AI.md`, `HUONG_DAN_THUYET_TRINH_REVIEW_2.md`, `REPORT7_COVER_AND_TOC.md`), các gói `report_1..5` + `docs-bundle.js` và toàn bộ Report 7 Google Doc: xóa sạch `"VinhHT"` / `"Vinh HT"`, địa danh thừa `"Quy Nhơn / Đà Nẵng"`, chuẩn hóa đúng danh sách 3 thành viên & GVHD `Nguyễn Văn Vịnh`. | `grep VinhHT = 0`, Report 7 Google Doc, `Bien_Ban_Giai_Trinh_Hoi_Dong.docx` | **Đã hoàn tất & Xuất Biên bản Word** |
| **2** | Tài liệu chưa cập nhật việc chuyển Supabase $\rightarrow$ MinIO S3 | Tiếp thu & Làm rõ (đã sync Code/Docs) | Nhóm chuyển sang **MinIO S3 Self-hosted** sau hạn nộp bản nháp để làm chủ **Private Bucket**, cấp **Pre-signed URL 15 phút (900s)**, định hướng đáp ứng chuẩn lưu trữ y tế (SSE-KMS/Object Lock) với 0đ chi phí cloud. Code runtime đã dùng 100% MinIO (`V32`/`V33`; `grep 'supabase'` chỉ còn danh sách chặn URL legacy); `docs/DATABASE_DESIGN.md`, `REPORT7_COVER_AND_TOC.md` & Report 7 đã đồng bộ. *(Còn cập nhật Slide Canva ở `T29`).* | `MinioStorageService.java`, `V32`/`V33`, `docs/DATABASE_DESIGN.md`, Report 7 | **Đang hoàn tất (chờ Canva Slide)** |
| **3** | Lệch số lượng: Use Cases Bác sĩ trong báo cáo vs 8 tính năng trên Slide 9 (đã tinh gọn còn **11 Active Doctor UCs** / **41 Active UCs** toàn hệ thống) | Tiếp thu & Bổ sung bảng đối chiếu | 8 mục trên Slide là **8 nhóm module chính** ánh xạ 1–N với **11 Active Doctor Use Cases** (đã tinh gọn từ bản nháp 14 UCs trong `docs/USE_CASES.md` sau `V36–V37` & tách riêng API nền). Tổng toàn hệ thống sau đối soát code thực tế là **41 Active E2E Use Cases** (`5` Common + `14` Patient + `11` Doctor + `11` Admin). *(Còn đưa vào phụ lục Slide 9 Canva ở `T29`).* | Phần III Biên bản này, Report 7 Table 5.6.4, `docs/USE_CASES.md` | **Đang hoàn tất (chờ Canva Slide)** |
| **4** | Mâu thuẫn cách nói về 150.000 hồ sơ Meddies (Trang 351 ghi test OCR vs miệng nói RAG 102 chunks / 2.000 mẫu) | Tiếp thu & Đính chính thẳng thắn | Nhóm xin nhận lỗi truyền đạt chưa nhất quán và đính chính 1 thông điệp thống nhất: **(1) 150.000 bản ghi Meddies** (dữ liệu tổng hợp tiếng Việt trên HuggingFace, không PII thật) **chỉ** dùng thống kê phân bố 12 khoa, làm giàu từ vựng tìm bác sĩ, benchmark & tạo PDF test OCR; **(2) Kho RAG tách riêng trên PostgreSQL `V31` gồm 189 chunks chuẩn** (`120 WHO ICD-10 + 45 LOINC BYT + 24 phác đồ BYT`, thay số `102` cũ). *(Còn cập nhật Slide 07 Canva ở `T29`).* | Phần IV Biên bản này, `data/meddies/persona_150k_stats.json`, `V31`, `ClinicalKnowledgeRagService.java` | **Đang hoàn tất (chờ Canva Slide)** |
| **5** | Nguồn gốc, bản quyền & vấn đề PII của bộ 150.000 hồ sơ | Đã hoàn tất & Bổ sung bằng chứng | Bộ 150.000 hồ sơ lấy từ tập dữ liệu mở công khai `Meddies/meddies-persona-vie` trên HuggingFace (**100% synthetic personas** phục vụ nghiên cứu, không phải bệnh án người thật), kết hợp danh mục công khai **WHO ICD-10 2019** & **LOINC v2.76**. Với dữ liệu bệnh nhân thật khi vận hành, `MedicalPiiService` tự động che 6 nhóm PII trước khi gửi LLM (verified `SEC-05`). | Report 7 §4.6.2, https://huggingface.co/datasets/Meddies/meddies-persona-vie, `MedicalPiiService.java` | **Đã hoàn tất & Cập nhật Report 7** |
| **6** | Thiếu báo cáo đánh giá độ chính xác AI (nhóm từng ước lượng miệng *"50–60%"*) | Đã hoàn tất & Đo kiểm định lượng thật | Loại bỏ hoàn toàn con số ước lượng cảm tính. Nhóm đã viết kịch bản & chạy thực tế bộ benchmark **104 ca (84 Triage + 20 OCR, 0 mock)** qua API thật (`eval_ai_end_to_end.py`): Specialty **89.71% accept (88.24% exact)**, Red-Flag 115 **100%** (8/8), OOD **100%** (8/8), Zero-Rx **100%**, NegEx **90%** (0% báo động giả), Noisy *"đau đầu uống bia"* **90%**, OCR **100% / 90% accept / 100% Panic & PII**, **0% error**, avg `2541.88ms`. | `scripts/meddies_pipeline/eval_ai_end_to_end.py`, `data/meddies/ai_eval_report.json`, Report 7 §4.6.1 | **Đã hoàn tất & Cập nhật Report 7** |
| **7** | Thiếu mô tả luồng quản lý 60 mã bệnh ICD-10 & 30 chỉ số LOINC | Đã hoàn tất & Nâng cấp lên `120 / 45` | Đã mở rộng từ `60/30` lên **120 mã WHO ICD-10** và **45 chỉ số LOINC BYT**, đồng thời đặc tả đầy đủ luồng sử dụng: cấp API `/api/v1/clinical/ontology/*` (RBAC chặt `DOCTOR`/`ADMIN`), Autocomplete **120 mã WHO ICD-10** trực tiếp trên UI Bác sĩ, dùng **45 chỉ số LOINC BYT** cho phân tích OCR (`23` chỉ số ngưỡng nguy kịch `CRITICAL_PANIC`), 189 chunks RAG `V31` và API nội bộ `/api/v1/clinical/ontology/lab-indicators`. Đã pass `15/15` unit tests (`6` Controller + `9` Service). | `ClinicalOntologyController.java`, `ClinicalOntologyService.java`, `icd10_vietnam_standard.json` (120), `lab_indicators_loinc_byt.json` (45) | **Đã hoàn tất & Cập nhật Report 7** |
| **8** | Quy trình Admin duyệt CCHN bằng mắt & Bác sĩ tự chọn chuyên khoa thiếu thực tế | Đã hoàn tất & Tích hợp UI Modal 5 | Nâng cấp giao diện thẩm định Admin (gộp gọn vào `DoctorManagementPage.tsx` **Modal 5**, xóa trang trùng `DoctorVettingPage.tsx`): tích hợp link tra cứu trực tiếp **Cổng Dịch vụ Công Bộ Y Tế (`https://dichvucong.moh.gov.vn`)**, **Checklist bắt buộc 3 tiêu chí** (`cchnMatched`, `sealVerified`, `specialtyMatched`) mới mở khóa Approve, quyền Admin chỉnh chuyên khoa khớp CCHN, lưu vết `AuditLog` và ghi rõ giới hạn đồ án chưa nối API trực tiếp của Bộ Y Tế. | `DoctorManagementPage.tsx` (Modal 5, `L141-154`, `L1152-1188`), `AdminVettingService.java`, Report 7 §4.6.3 | **Đã hoàn tất & Cập nhật Report 7** |
| **9** | Tính năng Sinh hiệu (*Vital Signs*) mâu thuẫn mô hình tư vấn Online & trùng Clinical Notes | Tiếp thu & Đã loại bỏ hoàn toàn (`V36`) | Tiếp thu góp ý của Hội đồng về mâu thuẫn nghiệp vụ giữa form đo sinh hiệu nội trú/offline (`NEWS-2`) với mô hình Telehealth trực tuyến: nhóm đã quyết định **gỡ bỏ hoàn toàn tính năng Sinh hiệu & NEWS-2** ở DB (`V36__remove_vitals_and_prescriptions.sql`), Backend & Frontend, giúp ca khám trực tuyến gọn và không trùng lặp với ghi chú lâm sàng. | `V36__remove_vitals_and_prescriptions.sql`, `docs/DATABASE_DESIGN.md`, `docs/USE_CASES.md`, Report 7 Table #79 & #86 | **Đã hoàn tất & Cập nhật Report 7** |
| **10** | Thiếu báo cáo Security Test (chỉ đưa Login thường) & còn 1 test case Fail (53/54) | Đã hoàn tất 100% PASS & Pentest OWASP | Đã sửa sạch 100% test case trong `docs/reports/report_5/Report5_Test_Report.xlsx` đạt **143/143 PASS (0 Failed)** qua tất cả Rounds 1–3; đồng thời xây dựng & chạy **Báo cáo Security Test OWASP độc lập đạt 18/18 PASS (100%)** trên hệ thống live (BOLA 403, Brute-force lock 423/15p, MinIO Signed URL 403, SHA-256 token DB, PII Log Masking, SQLi, Rate Limit 429) kèm 4 ảnh PNG chứng minh. | `scripts/verify_security_owasp.py`, `docs/reports/report_5/images/security/*.png`, `Report5_Test_Report.xlsx` (`SC30`), Report 7 §4.5 | **Đã hoàn tất & Cập nhật Report 7** |
| **11** | Cơ chế chống trùng lịch chưa mở chứng minh được trong code & Validate `doctorId` thừa | Đã hoàn tất & Chứng minh thực chiến | (1) Validate `doctorId`/`Role=DOCTOR`/`Status=ACTIVE`/`isVerified=true` ở `AppointmentService.bookAppointment` (`L92-117`) là **bắt buộc** chống BOLA/Payload Tampering (đã chứng minh live qua **`SEC-12` $\rightarrow$ HTTP `400 DOCTOR_NOT_ACTIVE`**). (2) Chống trùng lịch dùng **2 lớp**: `Isolation.REPEATABLE_READ` + `existsConflict()` (`L153`) và **Partial Unique Index** `idx_appointment_unique_active_slot` (`L213-217`), đã test k6 song song trên PostgreSQL thật (**1x `201` + 1x `409 SLOT_CONFLICT`**, DB `COUNT(*)=1`). | `AppointmentService.java` (`L92-217`), `tests/k6/double_booking_real_test.js`, Report 7 §4.6.2 & BR-08 | **Đã hoàn tất & Cập nhật Report 7** |
| **12** | Lưu đơn thuốc bằng JSON (`prescription_json`) khó thống kê thuốc kê nhiều nhất | Tiếp thu & Đã thu gọn phạm vi (`V36`) | Tiếp thu góp ý về bất cập thống kê của `prescription_json` và để tránh phình phạm vi đồ án sang nghiệp vụ kho dược/bán thuốc: nhóm đã chủ động **gỡ bỏ hoàn toàn module Kê đơn thuốc ngoại trú & cột `prescription_json`** tại `V36__remove_vitals_and_prescriptions.sql`. Hồ sơ sau khám tập trung vào **mã bệnh WHO ICD-10**, ghi chú lâm sàng SBAR & kế hoạch điều trị/theo dõi. | `V36__remove_vitals_and_prescriptions.sql`, `Appointment.java`, `docs/DATABASE_DESIGN.md`, Report 7 Table #79 & #86 | **Đã hoàn tất & Cập nhật Report 7** |
| **13** | Đề xuất bác sĩ (từ chuyên khoa $\rightarrow$ khớp bác sĩ & xử lý bận) + Lưu RAM *"vì chỉ 36 bác sĩ"* | Đã hoàn tất & Bổ sung lọc lịch trống | Loại bỏ hoàn toàn lập luận sai *"36 bác sĩ nên lưu RAM"*. Trong code: (1) Triage chạy 2 vòng (LLM chốt 1/12 chuyên khoa $\rightarrow$ `buildFocusedTriageDoctorQuery` quét `pgvector` HNSW + chấm điểm **WHRF-SOTA** 45/25/12/6/5% + Haversine); (2) Bổ sung hiển thị & lọc **slot trống trực tiếp** (`nextAvailableSlot`, `availabilityStatus`, `availableSlotsToday`, `fullyBookedToday`, `availabilityWarning`); (3) Caffeine chỉ là **L1 Query Cache** giới hạn cứng `maximumSize=2,000, TTL=15m` + Redis L2. | `TriageService.java`, `DoctorSemanticSearchService.java` (`L73-85`, `L297-648`), `TriageServiceTest` (22/22), Report 7 | **Đã hoàn tất & Cập nhật Report 7** |
| **14** | Nhánh GitHub `master` cũ 2–3 tháng & Link GitHub lỗi trong báo cáo | Đã hoàn tất 100% Go-Live | Đã kiểm chứng URL `https://github.com/vinhhotff/KLTN-medical-assistant` đặt ở chế độ **`visibility: public`** (`HTTP 200` không cần đăng nhập) và cập nhật chuẩn trong Report 7. Đã hoàn tất quy trình GitFlow (`develop` $\rightarrow$ `master`), đẩy bản mới nhất lên `origin/master` gắn tag phát hành (`v3.0.6-defense-clean-repo`). | https://github.com/vinhhotff/KLTN-medical-assistant (`branch master`) | **Đã hoàn tất & Cập nhật GitHub** |

---

## Phần III. Bảng Ánh Xạ 11 Active Use Cases Bác Sĩ $\leftrightarrow$ 8 Nhóm Module Trên Slide 9

Bảng dưới đây đối chiếu **1–N** toàn bộ **11 Active Use Cases chính thức** của vai trò Bác sĩ (`UC-DOC-01, 02, 03, 05, 06, 08, 09, 10, 11, 12, 14` — đã tinh gọn từ bản nháp 14 UCs tại `docs/USE_CASES.md` §2.3 sau khi hợp nhất Split-Screen/Telehealth vào `UC-DOC-03` và tách riêng API LOINC/Demo PDF vào Phụ lục kỹ thuật) vào 8 nhóm chức năng trình bày trên Slide 9:

| STT Module Slide 9 | Tên Nhóm Module Trên Slide 9 | Mã Active Use Case (`docs/USE_CASES.md`) | Mô Tả Hiện Trạng Thực Tế (Sau Tinh Gọn `V36`–`V37`) |
| :---: | :--- | :--- | :--- |
| **1** | **Workstation Dashboard & KPIs** | `UC-DOC-01`, `UC-DOC-11` | Thống kê lịch hẹn trong ngày, doanh thu ca `PAID+COMPLETED` & danh sách đánh giá xác thực từ bệnh nhân (`DoctorReviewController`). |
| **2** | **Daily Schedule & Encounter Launch** | `UC-DOC-03` | Danh sách bệnh nhân theo vòng đời 4 trạng thái chuẩn `V37` (`SCHEDULED -> IN_PROGRESS -> COMPLETED / CANCELLED`); **đã bỏ cơ chế số thứ tự hàng đợi STT / Check-in**. |
| **3** | **Pre-Encounter Split-Screen & Guard** | `UC-DOC-03`, `UC-DOC-05` | Giao diện đối soát song song SBAR AI Triage + kết quả xét nghiệm PDF (`MinIO Signed URL`), bảo vệ chặt quan hệ điều trị bởi `PatientAccessGuard` & ghi `AuditLog`. |
| **4** | **Hybrid Telehealth Video & Chat** | `UC-DOC-03` *(WebRTC / STOMP)* | Kiểm tra cổng thanh toán `402 PAYMENT_REQUIRED` cho ca Online, kết nối WebRTC P2P và chat thời gian thực STOMP WebSocket (`consultation_messages` V29). |
| **5** | **Clinical Ontology Autocomplete** | `UC-DOC-06` *(cùng API LOINC nội bộ)* | Autocomplete **120 mã WHO ICD-10** trên UI Bác sĩ (`< 30ms` qua Caffeine L1); **45 chỉ số LOINC BYT** phục vụ OCR & Vector-RAG V31 cùng API `GET /clinical/ontology/lab-indicators`. |
| **6** | **Structured Consultation Closure** | `UC-DOC-08` | Chốt ca khám với mã `icd_code`, `icd_version`, ghi chú lâm sàng & `treatment_plan`, hỗ trợ in trình duyệt `window.print()` (`V36` đã gỡ bỏ sinh hiệu NEWS-2 và đơn thuốc ngoại trú). |
| **7** | **Schedule V2, Follow-ups & Cancel** | `UC-DOC-02`, `UC-DOC-09`, `UC-DOC-10` | Quản lý ca làm việc Cal.com-style, thời gian đệm, ngày nghỉ ngoại lệ (`V26`), hẹn lịch tái khám (`follow-up`) và hủy ca phía bác sĩ tự động hoàn tiền 100%. |
| **8** | **Credentials & Bio Vectors** | `UC-DOC-12`, `UC-DOC-14` | Cập nhật tiểu sử chuyên môn (tự re-embed vector 1536-d vào `pgvector`), tải CCHN vào MinIO Private Bucket (`V25`) và quản lý chuyên khoa. |

---

## Phần IV. Đính Chính Thống Nhất Dữ Liệu (`150K Meddies` vs `189 Chunks V31` & `120 ICD-10 / 45 LOINC`)

1. **Tách bạch ranh giới giữa tập dữ liệu nghiên cứu và kho tri thức RAG:**
   - **Tập 150.000 hồ sơ `Meddies/meddies-persona-vie`:** Là dữ liệu tổng hợp (**100% synthetic**, hoàn toàn không chứa hồ sơ bệnh án hay PII người thật ngoài đời), chỉ dùng cho 4 mục đích: *(i)* Thống kê phân bố 12 chuyên khoa (`data/meddies/persona_150k_stats.json`), *(ii)* Làm giàu từ vựng tiếng Việt cho tìm kiếm ngữ nghĩa bác sĩ, *(iii)* Chạy benchmark HNSW 2.355 ca phân tầng, *(iv)* Sinh bộ PDF xét nghiệm giả lập để kiểm thử OCR. **Không lấy 2.000 mẫu Meddies làm tri thức y khoa RAG.**
   - **Kho tri thức Vector RAG (`clinical_knowledge_chunks`, migration `V31`):** Gồm **189 chunks tri thức chuẩn hóa**, được nạp từ **120 mã bệnh WHO ICD-10** (`icd10_vietnam_standard.json`), **45 chỉ số xét nghiệm LOINC BYT** (`lab_indicators_loinc_byt.json`) và **24 hướng dẫn/phác đồ phân luồng chuẩn Bộ Y Tế** (`ClinicalKnowledgeRagService.java`, `L363-507`).
2. **Luồng quản lý & sử dụng 120 ICD-10 + 45 LOINC trong hệ thống thực tế:**
   - **Bước 1 — Khởi tạo & Vector hóa (`ApplicationReadyEvent`):** `ClinicalOntologyService` đọc 2 tệp JSON chuẩn; `ClinicalKnowledgeRagService` hợp nhất thành **189 chunks** và sinh vector embedding 1536 chiều lưu vào PostgreSQL `pgvector` (chỉ mục HNSW cosine).
   - **Bước 2 — Bảo vệ RBAC & Tra cứu live (`ClinicalOntologyController`):** Phục vụ qua 4 endpoint `/api/v1/clinical/ontology/icd10`, `/icd10/{code}`, `/lab-indicators`, `/lab-indicators/{loincCode}` với `@PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")` (Bệnh nhân gọi bị chặn HTTP `403`, kiểm chứng trong `SEC-09`).
   - **Bước 3 — Vận hành trên 3 luồng sản phẩm:** *(a)* **AI Triage** truy vấn Top-5 chunks `V31` định tuyến chuyên khoa và cung cấp `initialGuidance` phi kê đơn; *(b)* **Document OCR** đối chiếu chỉ số trích xuất với 45 LOINC (trong đó **23 chỉ số có ngưỡng nguy kịch `CRITICAL_PANIC`**); *(c)* **Doctor Consultation Desk** dùng Autocomplete chọn mã `icd_code` chuẩn xác khi chốt ca khám.
3. **Tuân thủ bảo vệ dữ liệu cá nhân (Nghị định 13/2023/NĐ-CP):** Với dữ liệu bệnh nhân thực tế, `MedicalPiiService` tự động bóc tách và thay thế 6 nhóm PII (Họ tên, CCCD 12 số, mã BHYT, SĐT, địa chỉ, ngày sinh) trước khi gửi qua LLM API và lọc log ứng dụng (**0 rò rỉ PII** trong kiểm thử `SEC-05`).

---

## Phần V. Bằng Chứng Đo Kiểm Định Lượng: AI Benchmark (104 Ca), Concurrency (k6) & OWASP Security (18/18)

### 5.1. Kết quả đánh giá End-to-End AI Benchmark — 104 Ca Thật (`data/meddies/ai_eval_report.json`)

| Chỉ số đo kiểm (104 ca live, 0 mock) | Kết quả đo thật | Chi tiết mẫu & diễn giải kỹ thuật |
| :--- | :---: | :--- |
| **Phân loại chuyên khoa Triage (Acceptable / Exact)** | **89.71% / 88.24%** | `61/68` acceptable; `60/68` exact trên 12 chuyên khoa; 0 lỗi sập phân luồng nghiêm trọng. |
| **Phân mức độ khẩn cấp (Acceptable / Exact)** | **79.76% / 75.00%** | `67/84` acceptable; `63/84` exact (`ROUTINE` / `URGENT` / `EMERGENCY`), ưu tiên nâng bậc an toàn. |
| **Chặn khẩn cấp Red-Flag 115 (Pre-LLM)** | **100.0% (0.0% FP)** | Chặn tức thời **`8/8`** ca nguy kịch (`7.87ms` trung bình); **`0/68`** ca báo động giả. |
| **Từ chối câu hỏi ngoài y tế (Out-of-Domain)** | **100.0%** | Chặn sạch **`8/8`** câu hỏi viện phí / giờ mở cửa / spam (`clinical-query-defense-ood-gate`). |
| **Xử lý phủ định tiếng Việt (Vietnamese NegEx)** | **90.0% (`100%` No False 115)** | **`9/10`** đúng chuyên khoa; **`10/10`** triệt tiêu báo động giả 115 khi triệu chứng có từ phủ định (*"không đau ngực"*). |
| **Đầu vào thực tế nhiễu / đời thường (`Noisy`)** | **90.0% (`80%` Exact)** | **`9/10`** đạt trên các câu ghép nhiễu như *"vừa đau đầu vừa uống bia"* nhờ tiền xử lý chuẩn hóa. |
| **Tuân thủ cấm kê đơn (Zero-Prescription)** | **100.0%** | **`104/104`** ca (cả 84 Triage + 20 OCR) không xuất hiện hướng dẫn kê đơn thuốc/liều lượng. |
| **OCR Cận lâm sàng, Panic Alert & PII Shield** | **100% OCR / 100% Panic** | `20/20` PDF thành công (avg `3.4` chỉ số/phiếu), **`90%`** specialty acceptable, **`4/4`** Critical Panic (0 FP), **`2/2`** che PII. |
| **Độ ổn định & Độ trễ thực tế** | **0.0% Lỗi / `2541.88ms` avg** | **`0/104`** lỗi HTTP/parse; `P50 = 2717.6ms`, `P95 = 3972.03ms`. |

### 5.2. Bằng chứng Kiểm thử Đồng thời Thật (k6 Double-Booking) & Security OWASP (18/18 PASS)
- **Concurrency k6 trên PostgreSQL 16 (`tests/k6/double_booking_real_test.js`):** Bắn 2 request `POST /api/v1/appointments` qua `http.batch` trùng tuyệt đối `doctorId` + `scheduledStart` vào hệ thống live: kết quả **1 request HTTP `201 Created`** và **1 request HTTP `409 SLOT_CONFLICT`**, `0` lỗi ngoài dự kiến, độ trễ trung bình **`172.03ms`**, kiểm tra DB xác nhận **`COUNT(*) = 1`**.
- **Báo cáo Security Test Độc Lập (`scripts/verify_security_owasp.py` — 18/18 PASS):** Kiểm chứng trực tiếp trên Spring Boot (`:8080`), PostgreSQL 16, Redis 7, MinIO S3 & Mailpit với 5 bằng chứng bắt buộc (`SEC-01`–`SEC-05`) và 13 control OWASP API Top 10 (`SEC-06`–`SEC-18`):

![Tổng hợp kết quả 18/18 ca kiểm thử bảo mật OWASP API Top 10 PASS 100%](reports/report_5/images/security/owasp_security_summary_18cases.png)

![Bằng chứng #1 BOLA/IDOR 9/9 probes HTTP 403 và #2 Khóa tài khoản Brute-force HTTP 423](reports/report_5/images/security/owasp_proof_1_2_bola_bruteforce.png)

![Bằng chứng #3 MinIO Pre-signed URL 403 khi giả chữ ký/hết hạn và #4 Băm SHA-256 token đặt lại mật khẩu trong PostgreSQL](reports/report_5/images/security/owasp_proof_3_4_minio_sha256.png)

![Bằng chứng #5 Nhật ký hệ thống che mờ PII hoàn toàn — 0 rò rỉ CCCD, BHYT, SĐT, email gốc](reports/report_5/images/security/owasp_proof_5_pii_log_masking.png)

---

## Phần VI. Đối Chiếu Nhanh 8 Câu Hỏi Kỹ Thuật Trọng Tâm (`Tech_QA_Master`)

| Câu hỏi chất vấn của Hội đồng | Tệp & Dòng mã đối chiếu | Tóm tắt câu trả lời chuẩn |
| :--- | :--- | :--- |
| 1. Tại sao Backend vẫn validate `doctorId` sau khi Frontend đã chọn? | `AppointmentService.java` (`L92-117`) | Chống tấn công BOLA/IDOR sửa payload API bằng Postman/DevTools; bắt buộc `Role=DOCTOR`, `Status=ACTIVE`, `isVerified=true` (verified `SEC-12` $\rightarrow$ `400 DOCTOR_NOT_ACTIVE`). |
| 2. Chống trùng lịch 2 request cùng mili-giây xử lý thế nào? | `AppointmentService.java` (`L92, L153, L213-217`) + `idx_appointment_unique_active_slot` | Lớp 1 `REPEATABLE_READ` + `existsConflict()`; Lớp 2 Partial Unique Index ở PostgreSQL chặn INSERT trùng & Java catch `DataIntegrityViolationException` trả `409 SLOT_CONFLICT` (verified k6 live). |
| 3. Vì sao lưu đơn thuốc bằng JSON và cách xử lý sau góp ý? | `V36__remove_vitals_and_prescriptions.sql` | Tiếp thu góp ý về khó khăn thống kê và tránh phình phạm vi sang kho dược, nhóm đã gỡ bỏ E-Prescription & `prescription_json` ở `V36`, tập trung EMR vào mã `icd_code` WHO ICD-10 & `treatment_plan`. |
| 4. AI khớp ra bác sĩ cụ thể và xử lý khi bác sĩ bận như thế nào? | `TriageService.java` (`L173, L325, L555`) + `DoctorSemanticSearchService.java` (`L297-648`) | LLM chốt 1/12 chuyên khoa $\rightarrow$ `buildFocusedTriageDoctorQuery` quét `pgvector HNSW` (`ef_search=120`) + chấm **WHRF-SOTA** + lọc/gắn nhãn lịch trống trực tiếp (`nextAvailableSlot`, `availabilityStatus`, `fullyBookedToday`). |
| 5. Cache RAM có gây tràn bộ nhớ khi hệ thống lên 10.000 bác sĩ không? | `DoctorSemanticSearchService.java` (`L73-85`) + `TwoLayerCacheService.java` | Không ghim DB vào RAM. Caffeine chỉ là L1 Query Cache giới hạn cứng **`maximumSize=2,000`** & **`TTL=15 phút`** (LRU eviction + Redis L2); RAM luôn ổn định ở ngưỡng bounded. |
| 6. Tiền xử lý & hậu xử lý LLM với input nhiễu (*"đau đầu uống bia"*) ra sao? | `ClinicalQueryDefenseEngine.java` (`L165`) + `ClinicalSafetyGuardrailService.java` (`L110, L197`) | Tiền xử lý 6 lớp (lọc HTML/độ dài $\rightarrow$ Hard Red-Flag 115 $\rightarrow$ Chuẩn hóa $\rightarrow$ NegEx $\rightarrow$ Chặn OOD $\rightarrow$ Che PII) $\rightarrow$ Top-K `V31` $\rightarrow$ Hậu kiểm JSON schema & Zero-Rx (Noisy đạt 90% trên 104 ca). |
| 7. Phân biệt `Consultation Desk`, `Queue` và `Follow-up Visit`? | `V37__remove_queue_checkin_and_noshow.sql` + `DoctorDashboard.tsx` | **Consultation Desk** là bàn khám SBAR + ICD-10; **Follow-up Visit** là hẹn lịch tái khám sau ca; **Queue/Check-in/NO_SHOW đã gỡ bỏ hoàn toàn ở `V37`** cho phù hợp Telehealth đặt lịch theo giờ. |
| 8. Giải thích nhất quán `150.000 hồ sơ Meddies` vs `RAG KB`? | `persona_150k_stats.json` + `ClinicalKnowledgeRagService.java` (`L363-507`) | `150.000 Meddies` là synthetic phục vụ thống kê 12 khoa, làm giàu từ vựng, benchmark & PDF test OCR; tri thức RAG nằm riêng trên `pgvector V31` (**189 chunks**: 120 ICD-10 + 45 LOINC + 24 phác đồ BYT). |

---

## Phần VII. Cam Kết Trung Thực & Chữ Ký Xác Nhận Của Nhóm

Nhóm **MediAssist-AI** cam kết toàn bộ thông tin, mã nguồn, số liệu kiểm thử (**51 classes / 513 Unit Tests PASS**, **143/143 QA PASS**, **18/18 OWASP Security**, **104-Case AI Benchmark**, **k6 Real Concurrency**) và các giải trình phạm vi trong Biên bản này đều phản ánh trung thực 100% trạng thái thực tế của hệ thống trên nhánh `master` (`https://github.com/vinhhotff/KLTN-medical-assistant`) tại thời điểm `07/12/2026`. Các hạng mục hoàn thiện trình chiếu (`Canva Slide deck` & buổi tổng duyệt bảo vệ) sẽ được đồng bộ trước giờ bảo vệ chính thức theo đúng số liệu đã chốt.

| Thành viên nhóm | Mã số sinh viên | Vai trò phụ trách | Xác nhận / Ký tên |
| :--- | :---: | :--- | :---: |
| **Phạm Cao Hoàng Khương** | `QE180164` | Tech Lead · Architecture & AI | *(Đã rà soát & Ký duyệt)* |
| **Thân Đức Quang Vinh** | `QE180174` | Core Backend & Data Engineer | *(Đã rà soát & Ký duyệt)* |
| **Phạm Nhật Bảo** | `QE180165` | Frontend, UI/UX & QA | *(Đã rà soát & Ký duyệt)* |

**Xác nhận của Giảng viên hướng dẫn:** *(Nguyễn Văn Vịnh)* \_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_\_
