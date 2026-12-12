# CẨM NANG PHẢN BIỆN & LÀM CHỦ MÃ NGUỒN TRƯỚC HỘI ĐỒNG — MEDIASSIST-AI

> **Mục đích:** Tài liệu đọc riêng dành cho nhóm trước buổi bảo vệ chính thức, tổng hợp toàn bộ 14 điểm Hội đồng đã chất vấn, 5 nguyên tắc sống còn, bảng tra cứu mở code `< 5 giây`, giải thích thuật ngữ UI sau đợt tinh gọn `V36`–`V37` và kịch bản demo 1 luồng xuyên suốt.  
> **Cập nhật Baseline:** Nhánh `master` tag `v3.0.6-defense-clean-repo` · 51 Test Classes / 513 Unit Tests PASS 100% · 143/143 Test Cases (0 Failed) · 18/18 OWASP Security · 104-Case AI Benchmark · k6 Live Concurrency.

---

## 1. Năm Nguyên Tắc Sống Còn Khi Bảo Vệ Chính Thức

1. **Trung thực tuyệt đối về số liệu:** Làm gì báo cáo đúng cái đó; cái gì chưa làm trả lời thẳng *"chưa làm, hướng khắc phục là..."*. Tuyệt đối **không** nói *"lọc 2.000 mẫu Meddies làm RAG"* hay *"AI đoán đúng 50–60%"* (đã có bộ benchmark thật **104 ca**).
2. **Hiểu & mở đúng dòng code trong `< 5 giây`:** Khi giám khảo hỏi tới luồng nào, mở đúng file & hàm trên IDE, giải thích rõ từ `Controller -> Service -> Repository -> DB`. Tuyệt đối **không** trả lời *"chưa tìm hiểu"*, *"do AI viết"*, *"thấy đa số làm vậy"*, hay *"vì chỉ có 36 bác sĩ"*.
3. **100% Test Case Pass & Có Security Test độc lập:** Không để sót bất kỳ case Fail nào trong báo cáo Excel (**143/143 PASS**); có báo cáo **Security Test OWASP 18/18 PASS** độc lập (BOLA/IDOR, Brute-force lock, SHA-256 token, MinIO Signed URL 15 phút, PII Shield), không dùng test Login thường thay thế.
4. **GitHub Go-Live chuẩn:** Nhánh `master` đã đồng bộ code mới nhất (`feature/functionall` $\rightarrow$ `develop` $\rightarrow$ `master`, nhánh `master` tag `v3.0.6-defense-clean-repo`), repo public truy cập thẳng không cần đăng nhập tại `https://github.com/vinhhotff/KLTN-medical-assistant`.
5. **Demo sâu 1 luồng xuyên suốt (dưới 5 phút) theo đúng phiên bản tinh gọn sau `V36`–`V37`:**
   - `/patient/documents` (Upload/PDF $\rightarrow$ Gemini Vision OCR + đối soát chuẩn LOINC + cảnh báo `CRITICAL_PANIC` + Zero-Rx).
   - $\rightarrow$ `/patient/triage` (AI Phân luồng Strict Vector-RAG V31 **189 chunks** $\rightarrow$ SBAR $\rightarrow$ Gợi ý bác sĩ theo ngữ nghĩa + lọc **slot trống trực tiếp**).
   - $\rightarrow$ Đặt lịch khám (`POST /api/v1/appointments` $\rightarrow$ chống trùng lịch 2 lớp `REPEATABLE_READ` + Partial Unique Index).
   - $\rightarrow$ `/doctor` **Consultation Desk** (`SCHEDULED` $\rightarrow$ `IN_PROGRESS` $\rightarrow$ `COMPLETED`, đọc SBAR + xem PDF đối soát + chẩn đoán **WHO ICD-10 (120 mã)** + ghi chú lâm sàng & kế hoạch điều trị).
   - *Lưu ý phạm vi sau `V36`/`V37`:* Đã loại bỏ **Sinh hiệu NEWS-2** & **Kê đơn ngoại trú (`prescription_json`)** ở `V36`, và loại bỏ **Queue STT / Check-in / `NO_SHOW`** ở `V37` để mô hình Telehealth gọn, nhất quán 4 trạng thái (`PENDING_PAYMENT`/`SCHEDULED` $\rightarrow$ `IN_PROGRESS` $\rightarrow$ `COMPLETED`/`CANCELLED`).
   - Khi trình bày slide: đọc rõ số mục (*"Mục 1 là..."*, *"Mục 2 là..."*), không nhảy cóc.

---

## 2. Thống Nhất Thông Điệp Dữ Liệu & Kiến Trúc (Tránh Mâu Thuẫn)

### 2.1. Phân biệt rõ `150.000 hồ sơ Meddies` vs `189 chunks V31 RAG` vs `120 ICD-10 / 45 LOINC`

| Nguồn dữ liệu | Bản chất & Pháp lý (PII) | Vai trò thực tế trong hệ thống | File / Minh chứng |
| :--- | :--- | :--- | :--- |
| **150.000 hồ sơ Meddies** (`Meddies/meddies-persona-vie`) | Dữ liệu **tổng hợp (Synthetic 100%)** công khai trên HuggingFace / meddies.ai, **không chứa PII bệnh nhân thật**. | (1) Thống kê phân bố 12 chuyên khoa; (2) Làm giàu từ vựng tìm bác sĩ; (3) Benchmark HNSW (2.355 ca) & tạo PDF mẫu test OCR. | `data/meddies/persona_150k_stats.json`, `scripts/meddies_pipeline/fetch_dataset.py` |
| **189 chunks Vector KB (`V31`)** | Tri thức y khoa chuẩn hóa gồm **120 WHO ICD-10** + **45 LOINC BYT** + **24 hướng dẫn/phác đồ Bộ Y Tế** (`120 + 45 + 24 = 189`). | Kho vector tri thức nền trong PostgreSQL `pgvector` (`clinical_knowledge_chunks`), kéo Top-K chunks làm ngữ cảnh Strict Vector-RAG cho AI Triage & OCR. | `V31__clinical_knowledge_vector_kb.sql`, `ClinicalKnowledgeRagService.java` (`L363-507`) |
| **120 mã ICD-10 & 45 chỉ số LOINC** | Danh mục chuẩn hóa từ WHO ICD-10 2019 (QĐ 4469) & LOINC v2.76 (QĐ 3280/QĐ-BYT). | **120 ICD-10:** Định tuyến Triage & Autocomplete mã bệnh EMR trên UI Bác sĩ.<br>**45 LOINC:** Chuẩn hóa chỉ số xét nghiệm OCR, đối soát ngưỡng min/max & bật cảnh báo `CRITICAL_PANIC` (23 chỉ số có ngưỡng nguy kịch). | `ClinicalOntologyController.java` (`L15-55`), `icd10_vietnam_standard.json`, `lab_indicators_loinc_byt.json` |

### 2.2. Vì sao chuyển Supabase $\rightarrow$ MinIO S3?
- Chuyển sang **MinIO S3 Self-hosted** sau ngày nộp bản nháp để làm chủ **Private Bucket**, cấp **Pre-signed URL hết hạn sau 15 phút (900s)**, định hướng đáp ứng chuẩn lưu trữ y tế (SSE-KMS / Object Lock) và **0đ chi phí cloud**.
- Toàn bộ runtime code hiện tại chỉ sử dụng `MinioStorageService.java` (`V32`/`V33`); lệnh `grep 'supabase'` trong code runtime chỉ còn danh sách chặn URL ảnh avatar legacy ở `DoctorDisplayUtils.java` & `doctorDisplay.ts` (0 kết nối Supabase thật).

### 2.3. Đối chiếu 11 Active Use Cases Bác sĩ $\leftrightarrow$ 8 Nhóm Module trên Slide 9
8 mục trên Slide 9 là **8 nhóm module tổng hợp** ánh xạ 1–N với **11 Active Use Cases Bác sĩ** (`41` Active UCs toàn hệ thống trong `docs/USE_CASES.md` §2.3 & `docs/SRS_MediAssist_AI.md`):

| Nhóm Module trên Slide 9 | Active Use Case (`UC-DOC-*`) tương ứng | Hiện trạng sau tinh gọn `V36`–`V37` |
| :--- | :--- | :--- |
| **1. Workstation Dashboard & KPIs** | `UC-DOC-01` (Dashboard Stats), `UC-DOC-11` (Xem đánh giá) | KPI trực tiếp trong ngày, doanh thu `PAID+COMPLETED` & rating xác thực |
| **2. Daily Schedule & Encounter Launch** | `UC-DOC-03` (Danh sách bệnh nhân & mở ca) | Vòng đời 4 trạng thái `V37` (`SCHEDULED -> IN_PROGRESS -> COMPLETED`); đã bỏ STT/Check-in |
| **3. Pre-Encounter Split-Screen & Guard** | `UC-DOC-03` (Split View), `UC-DOC-05` (`PatientAccessGuard`) | Xem song song PDF xét nghiệm + SBAR; kiểm soát BOLA + ghi `AuditLog` |
| **4. Hybrid Telehealth Video & Chat** | `UC-DOC-03` (WebRTC P2P + STOMP Chat tích hợp) | Cổng thanh toán `402` cho ca Online, WebRTC P2P & lưu `consultation_messages` |
| **5. Clinical Ontology Autocomplete** | `UC-DOC-06` (120 WHO ICD-10 UI; 45 LOINC qua API nội bộ) | Tra cứu Caffeine L1 `< 30ms` với RBAC `hasAnyRole('DOCTOR','ADMIN')` |
| **6. Structured Consultation Closure** | `UC-DOC-08` (Hoàn tất ca khám & in trình duyệt `window.print()`) | Lưu `icd_code`, `icd_version`, ghi chú lâm sàng & `treatment_plan` (`V36` đã bỏ sinh hiệu/E-Rx) |
| **7. Schedule V2, Follow-ups & Cancel** | `UC-DOC-02` (Lịch chuẩn), `UC-DOC-09` (Hẹn tái khám), `UC-DOC-10` (Hủy hoàn 100%) | Ca tuần, buffer, ngày nghỉ ngoại lệ (`doctor_schedule_exceptions`), tái khám & hoàn 100% |
| **8. Credentials & Bio Vectors** | `UC-DOC-12` (Hồ sơ CCHN & bio vector), `UC-DOC-14` (Chuyên khoa) | Tự động re-embed vector 1536-d, tải CCHN MinIO Private Storage `V25` |

### 2.4. Phân biệt thuật ngữ UI màn hình Bác sĩ (đã tinh gọn sau `V37`)
- **Consultation Desk (Bàn khám):** Màn hình làm việc chính nơi bác sĩ xem chi tiết ca bệnh, đọc tóm tắt SBAR, đối soát phiếu xét nghiệm OCR, chẩn đoán **WHO ICD-10** và ghi kế hoạch điều trị.
- **Follow-up Visit (Hẹn tái khám):** Tạo lịch hẹn mới vào một ngày khác sau khi kết thúc ca khám hiện tại.
- **Lưu ý về `Queue` / `Check-in` / `NO_SHOW`:** Trước đây có cơ chế số thứ tự hàng đợi offline, nhưng **đã được gỡ bỏ hoàn toàn ở migration `V37__remove_queue_checkin_and_noshow.sql`** (kèm xóa `AdmissionTicketModal.tsx`, `/ticket`, `/check-in`, `/call-next`) vì mô hình đặt lịch Telehealth theo khung giờ không cần xếp số offline. Nếu Hội đồng hỏi tới, trả lời thẳng nhóm đã tinh gọn bỏ `Queue` ở `V37`.

### 2.5. Giải thích việc gỡ bỏ Sinh hiệu (`NEWS-2`) & Đơn thuốc ngoại trú (`V36`)
- **Hội đồng từng chất vấn:** *"Khám online sao có form đo sinh hiệu như khám offline và trùng Clinical Notes?"* và *"Lưu `prescription_json` khó thống kê thuốc kê nhiều nhất"*.
- **Quyết định kỹ thuật dứt khoát tại `V36__remove_vitals_and_prescriptions.sql`:** Nhóm tiếp thu phản biện về mâu thuẫn mô hình khám trực tuyến và tránh phình phạm vi sang module kho dược/bán thuốc, nên **loại bỏ hoàn toàn Sinh hiệu NEWS-2 (`vital_signs_json`) và Kê đơn thuốc ngoại trú (`prescription_json`)**. Sau khám, bác sĩ tập trung vào mã bệnh **WHO ICD-10**, ghi chú lâm sàng SBAR và kế hoạch điều trị/theo dõi; đồng thời giữ nguyên rào chắn **Zero-Prescription** cấm AI tự kê thuốc.

### 2.6. Giải thích quy trình Duyệt Bác sĩ (Admin Vetting — đã gộp gọn vào Modal 5)
- **Câu hỏi:** *"Admin dân IT làm sao tự duyệt CCHN bác sĩ bằng mắt và để bác sĩ tự chọn chuyên khoa?"*
- **Trả lời chuẩn:** Trong phạm vi đồ án chưa kết nối API xác thực trực tiếp với cơ sở dữ liệu Bộ Y Tế. Quy trình bán tự động hiện tích hợp gọn tại **Modal 5** của `DoctorManagementPage.tsx` (`L141-154`, `L1152-1188` — đã xóa trang trùng lặp `DoctorVettingPage.tsx`): Admin mở bản scan CCHN qua Signed URL 15 phút từ MinIO Private Bucket, có **link tra cứu trực tiếp Cổng Bộ Y Tế (`https://dichvucong.moh.gov.vn`)**, được quyền chỉnh lại chuyên khoa cho khớp giấy phép, và **bắt buộc tích đủ Checklist 3 tiêu chí** (`cchnMatched`, `sealVerified`, `specialtyMatched`) mới mở khóa nút Phê duyệt. Mọi hành động đều lưu `AuditLog`.

---

## 3. Bảng Tra Cứu Mở Code `< 5 Giây` (`Tech_QA_Master`)

| Câu hỏi chất vấn của Hội đồng | File & Dòng Code cần mở ngay | Câu trả lời kỹ thuật chuẩn |
| :--- | :--- | :--- |
| **1. Tại sao Backend vẫn validate `doctorId` dù Frontend đã chọn?** | `AppointmentService.java` (`L92-117`) | Frontend không bao giờ đáng tin: kẻ tấn công có thể dùng Postman/DevTools sửa `doctorId` thành ID bệnh nhân khác hoặc bác sĩ chưa duyệt CCHN (**BOLA/IDOR & Payload Tampering**). Backend bắt buộc xác minh `Role == DOCTOR`, `Status == ACTIVE` và `isVerified == true` (đã chứng minh live qua **`SEC-12` $\rightarrow$ HTTP `400 DOCTOR_NOT_ACTIVE`**). |
| **2. Chống trùng lịch khi 2 người bấm cùng mili-giây chạy thế nào?** | `AppointmentService.java` (`L92`, `L153`, `L213-217`) + `idx_appointment_unique_active_slot` | **Lớp 1:** `@Transactional(isolation = Isolation.REPEATABLE_READ)` + `existsConflict()` $\rightarrow$ `409`.<br>**Lớp 2:** Nếu 2 request lọt qua cùng mili-giây, **Partial Unique Index** trên PostgreSQL (`WHERE status <> 'CANCELLED'`) chặn INSERT trùng ở tầng DB và ném `DataIntegrityViolationException`; Java catch trả HTTP `409 SLOT_CONFLICT`. **Đã chạy k6 thật (`tests/k6/double_booking_real_test.js`):** 2 batch đồng thời trả **1x `201` + 1x `409`**, DB `COUNT(*)=1`, avg `172.03ms`. |
| **3. Vì sao trước đây lưu đơn thuốc JSON, giờ xử lý ra sao?** | `V36__remove_vitals_and_prescriptions.sql` + `Appointment.java` | Trước đây lưu `prescription_json` để gắn 1-1 nhanh cho MVP. Tiếp thu góp ý Hội đồng về thống kê chuẩn hóa và tránh phình sang kho dược, nhóm đã **gỡ bỏ hoàn toàn E-Prescription & cột `prescription_json` tại `V36`**, tập trung EMR vào mã bệnh **WHO ICD-10**, ghi chú lâm sàng & kế hoạch điều trị. |
| **4. AI chỉ ra chuyên khoa, code làm sao khớp ra Bác sĩ và xử lý khi bác sĩ bận?** | `TriageService.java` (`L173`, `L325`, `L555`) + `DoctorSemanticSearchService.java` (`L297-648`) | Chạy 2 vòng: (1) LLM chốt 1/12 chuyên khoa; (2) `buildFocusedTriageDoctorQuery()` gọi `searchDoctors()` quét `pgvector` HNSW (`ef_search = 120`) lấy ứng viên rồi chấm **WHRF-SOTA** (45% Vector Sigmoid + 25% Từ khóa + 12% Rating hãm độ tin cậy + 6% Kinh nghiệm + 5% Học vị + Thưởng/Phạt chuyên khoa + Haversine). Khi bác sĩ bận/kín lịch, hệ thống gắn nhãn trực tiếp **`nextAvailableSlot`, `availabilityStatus`, `availableSlotsToday`, `fullyBookedToday`, `availabilityWarning`** để đẩy sang slot kế tiếp hoặc bác sĩ phù hợp khác (22/22 `TriageServiceTest` & 27/27 `DoctorSemanticSearchServiceTest`). |
| **5. Tại sao dùng Cache RAM? Lên 10.000 bác sĩ có tràn RAM không?** | `DoctorSemanticSearchService.java` (`L73-85`) + `TwoLayerCacheService.java` | Nhóm **không** ghim toàn bộ database lên RAM. **Caffeine** chỉ là **L1 Query Cache** có giới hạn cứng **`maximumSize = 2,000`** và **`TTL = 15 phút`** (`doctorSearchCache` & `liveCandidateCache` tự hủy theo TTL và đẩy LRU khi quá 2.000 keys), kết hợp **Redis L2** & eviction khi đổi lịch. Khi mở rộng 10.000+ bác sĩ, RAM luôn bounded vì dữ liệu gốc nằm trên PostgreSQL `pgvector`. |
| **6. Tiền xử lý & Hậu xử lý LLM xử lý câu hỏi nhiễu (VD: *"đau đầu uống bia"*) thế nào?** | `ClinicalQueryDefenseEngine.java` (`L165`) + `ClinicalSafetyGuardrailService.java` (`L110`, `L197`) | **Tiền xử lý:** Lọc độ dài/HTML $\rightarrow$ Chặn cấp cứu `115` pre-LLM $\rightarrow$ Chuẩn hóa teen-code $\rightarrow$ Bắt phủ định **NegEx** $\rightarrow$ Lọc câu ngoài y tế (OOD) $\rightarrow$ Che PII (`MedicalPiiService`). Sau đó kéo Top-K chunks từ `pgvector V31`. **Hậu xử lý:** Khóa JSON schema + lọc **Zero-Prescription**. **Đo thật 104 ca (T20):** Red-Flag **100%** (8/8), OOD **100%** (8/8), Zero-Rx **100%**, NegEx **90%** (0% báo động giả), Noisy *"đau đầu uống bia"* **90%**, Specialty **89.71% accept**, **0% error**, avg `2541.88ms`. |
| **7. Danh mục 120 ICD-10 & 45 LOINC quản lý & tra cứu ở đâu?** | `ClinicalOntologyController.java` (`L15-55`) + `ClinicalKnowledgeRagService.java` (`L363-507`) | Phục vụ qua API `/api/v1/clinical/ontology/icd10` & `/lab-indicators` (bảo vệ RBAC `hasAnyRole('DOCTOR','ADMIN')`, `PATIENT` nhận `403`) và đồng bộ tự động vào **189 chunks `V31`** cho Triage/OCR + cảnh báo `CRITICAL_PANIC` (15/15 unit tests `ClinicalOntologyControllerTest` + `ClinicalOntologyServiceTest`). |

---

## 4. Checklist Tự Kiểm Tra Trước Giờ G

- [ ] Mở thử `AppointmentService.java:92`, `TriageService.java:325`, `DoctorSemanticSearchService.java:73`, `ClinicalQueryDefenseEngine.java:165`, `DoctorManagementPage.tsx:1152` trong `< 5 giây`.
- [ ] Nhắc rành mạch sự khác nhau giữa **`150K Meddies`** (synthetic thống kê/từ vựng/benchmark/PDF OCR) và **`189 chunks V31`** (`120 ICD-10 + 45 LOINC + 24 phác đồ BYT` cho RAG).
- [ ] Kiểm tra `GET /api/v1/system/ai-mode` trả `ONLINE`, nạp API key Gemini + OpenRouter dự phòng sạch (lưu ý quota key free cũ bị cạn sau khi chạy 104 ca T20) và quay video backup 1 luồng chuẩn.
- [ ] Đồng bộ Canva Slide deck `DAHb4VpfAYA` với Report 7 & bảng trên (bỏ NEWS-2/E-Rx/Queue STT, cập nhật 513 tests, 189 chunks, 104-case AI, 18/18 OWASP, mapping 14 UC).
- [ ] Chạy tổng duyệt Mock Defense 2 lần (< 5 phút 1 luồng demo thật, không dùng `VITE_USE_MOCK`).
