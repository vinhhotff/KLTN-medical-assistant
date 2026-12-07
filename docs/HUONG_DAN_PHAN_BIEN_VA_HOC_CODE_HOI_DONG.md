# CẨM NANG PHẢN BIỆN & LÀM CHỦ MÃ NGUỒN TRƯỚC HỘI ĐỒNG — MEDIASSIST-AI

> **Mục đích:** Tài liệu đọc riêng dành cho nhóm trước buổi bảo vệ chính thức, tổng hợp toàn bộ 14 điểm Hội đồng đã chất vấn, 5 nguyên tắc sống còn, bảng tra cứu mở code `< 5 giây`, giải thích thuật ngữ UI và kịch bản demo 1 luồng xuyên suốt.

---

## 1. Năm Nguyên Tắc Sống Còn Khi Bảo Vệ Chính Thức

1. **Trung thực tuyệt đối về số liệu:** Làm gì báo cáo đúng cái đó; cái gì chưa làm trả lời thẳng *"chưa làm, hướng khắc phục là..."*. Tuyệt đối **không** nói *"lọc 2.000 mẫu Meddies làm RAG"*.
2. **Hiểu & mở đúng dòng code trong `< 5 giây`:** Khi giám khảo hỏi tới luồng nào, mở đúng file & hàm trên IDE, giải thích rõ từ `Controller -> Service -> Repository -> DB`. Tuyệt đối **không** trả lời *"chưa tìm hiểu"*, *"do AI viết"*, *"thấy đa số làm vậy"*, hay *"vì chỉ có 36 bác sĩ"*.
3. **100% Test Case Pass & Có Security Test độc lập:** Không để sót bất kỳ case Fail nào trong báo cáo Excel; tách riêng Security Test Report (BOLA/IDOR, Brute-force, SHA-256, Signed URL 15 phút, PII Shield), không dùng test Login thường thay thế.
4. **GitHub Go-Live chuẩn:** Nhánh `master` phải là code mới nhất (merge từ `feature/functionall` $\rightarrow$ `develop` $\rightarrow$ `master` + gắn tag phát hành), link repo trong báo cáo mở ẩn danh truy cập được ngay.
5. **Demo sâu 1 luồng xuyên suốt (dưới 5 phút):**
   - `/patient/documents` (Upload/PDF $\rightarrow$ OCR chuẩn hóa LOINC)
   - $\rightarrow$ `/patient/triage` (AI tư vấn SBAR & gợi ý bác sĩ chuyên khoa)
   - $\rightarrow$ Đặt lịch khám (chống trùng lịch)
   - $\rightarrow$ `/doctor` (Check-in hàng đợi, đọc SBAR, ghi sinh hiệu tự đo tại nhà NEWS-2, kê đơn E-Rx).
   - Khi trình bày slide: đọc rõ số mục (*"Mục 1 là..."*, *"Mục 2 là..."*), không nhảy cóc.

---

## 2. Thống Nhất Thông Điệp Dữ Liệu & Kiến Trúc (Tránh Mâu Thuẫn)

### 2.1. Phân biệt rõ 150.000 hồ sơ Meddies vs 102 chunks BYT vs 60 ICD-10 / 30 LOINC
| Nguồn dữ liệu | Bản chất & Pháp lý (PII) | Vai trò thực tế trong hệ thống | File / Minh chứng |
| :--- | :--- | :--- | :--- |
| **150.000 hồ sơ Meddies** (`Meddies/meddies-persona-vie`) | Dữ liệu **tổng hợp (Synthetic 100%)** công khai trên HuggingFace / meddies.ai, **không chứa PII bệnh nhân thật**. | (1) Thống kê phân bố 12 chuyên khoa để chọn bộ bệnh đại diện; (2) Làm giàu từ vựng tìm bác sĩ; (3) Benchmark HNSW (2.355 ca) & tạo PDF mẫu test OCR. | `data/meddies/persona_150k_stats.json`, `scripts/meddies_pipeline/fetch_dataset.py` |
| **102 chunks RAG** | Tri thức y khoa chuẩn từ **WHO ICD-10 (QĐ 4469)**, **LOINC (QĐ 3280)** & **12 hướng dẫn Bộ Y Tế**. | Kho vector tri thức nền trong PostgreSQL `pgvector` (`clinical_knowledge_chunks`), kéo Top-5 chunks làm ngữ cảnh Strict Vector-RAG cho AI Triage. | `V31__clinical_knowledge_vector_kb.sql`, `ClinicalKnowledgeRagService.java` |
| **60 mã ICD-10 & 30 chỉ số LOINC** | Danh mục chuẩn hóa từ WHO ICD-10 2019 & LOINC v2.76. | **60 ICD-10:** Định tuyến Triage & gợi ý mã bệnh EMR.<br>**30 LOINC:** Chuẩn hóa chỉ số xét nghiệm OCR, đối soát ngưỡng min/max & bật cảnh báo `CRITICAL_PANIC`. | `ClinicalOntologyController.java` (`L17-58`), `icd10_vietnam_standard.json`, `lab_indicators_loinc_byt.json` |

### 2.2. Vì sao chuyển Supabase $\rightarrow$ MinIO S3?
- Chuyển sang **MinIO S3 Self-hosted** sau ngày nộp bản nháp để làm chủ **Private Bucket**, cấp **Pre-signed URL hết hạn sau 15 phút**, định hướng đáp ứng chuẩn lưu trữ y tế (SSE-KMS / Object Lock) và **0đ chi phí cloud**.
- Toàn bộ runtime code hiện tại chỉ sử dụng `MinioStorageService.java` (không còn phụ thuộc Supabase Storage).

### 2.3. Vì sao Báo cáo có 14 Use Cases Bác sĩ nhưng Slide 9 chỉ ghi 8 tính năng?
- 8 mục trên Slide 9 là **8 nhóm module tổng hợp** (gom từ 14 Use Cases chi tiết trong `docs/USE_CASES.md`) để slide trình chiếu gọn và dễ theo dõi.

### 2.4. Phân biệt 3 thuật ngữ UI màn hình Bác sĩ (hay bị hỏi xoáy)
- **Consultation Desk (Bàn khám):** Màn hình làm việc chính nơi bác sĩ xem chi tiết ca bệnh, đọc tóm tắt SBAR, xem sinh hiệu bệnh nhân tự đo tại nhà (NEWS-2), ghi lâm sàng & kê đơn E-Rx.
- **Queue (Hàng đợi):** Danh sách số thứ tự (`STT 01`, `STT 02`...) các bệnh nhân đã check-in trong ngày đang chờ bác sĩ gọi vào khám.
- **Follow-up Visit (Hẹn tái khám):** Tạo lịch hẹn mới vào một ngày khác sau khi kết thúc ca khám hiện tại (khác với lượt khám hiện tại trên Consultation Desk).

### 2.5. Giải thích nghiệp vụ Sinh hiệu (Vital Signs) trong Telehealth Online
- **Câu hỏi:** *"Khám online sao lại có form đo huyết áp/nhịp tim như khám offline?"*
- **Trả lời chuẩn:** Đây là **chỉ số bệnh nhân tự đo tại nhà trước buổi khám** (bằng máy đo huyết áp điện tử, nhiệt kế, kẹp SpO2 gia đình) nhập vào để hệ thống tự động tính điểm cảnh báo sớm **NEWS-2** (cảnh báo ca nặng cần đi viện gấp). Phần này tách biệt hoàn toàn với **Clinical Notes** (ghi chú chẩn đoán & hướng xử trí của bác sĩ).

### 2.6. Giải thích quy trình Duyệt Bác sĩ (Admin Vetting)
- **Câu hỏi:** *"Admin dân IT làm sao tự duyệt CCHN bác sĩ bằng mắt và để bác sĩ tự chọn chuyên khoa?"*
- **Trả lời chuẩn:** Trong phạm vi đồ án chưa kết nối API xác thực trực tiếp với cơ sở dữ liệu Bộ Y Tế. Vì vậy hệ thống thiết kế quy trình đối soát bán tự động trên `DoctorVettingPage.tsx`: Admin mở bản scan CCHN lưu trên MinIO Private Bucket, có **link tra cứu trực tiếp Cổng CCHN Bộ Y Tế** và **Checklist thẩm định bắt buộc 3 bước** (đối chiếu số hiệu/ngày cấp CCHN, kiểm tra con dấu/chữ ký, xác nhận phạm vi hành nghề khớp với chuyên khoa đăng ký) mới được bấm Phê duyệt; mọi lượt xem/duyệt/từ chối đều ghi `AuditLog`.

---

## 3. Bảng Tra Cứu Mở Code `< 5 Giây` (`Tech_QA_Master`)

| Câu hỏi chất vấn của Hội đồng | File & Dòng Code cần mở ngay | Câu trả lời kỹ thuật chuẩn |
| :--- | :--- | :--- |
| **1. Tại sao Backend vẫn validate `doctorId` dù Frontend đã chọn?** | `AppointmentService.java` (`L99-123`) | Frontend không bao giờ đáng tin: kẻ tấn công có thể dùng Postman/DevTools sửa `doctorId` thành ID của Bệnh nhân khác hoặc bác sĩ chưa duyệt CCHN (**BOLA/IDOR & Payload Tampering**). Backend bắt buộc xác minh `Role == DOCTOR`, `Status == ACTIVE` và `isVerified == true` trước khi đặt lịch. |
| **2. Chống trùng lịch khi 2 người bấm cùng mili-giây chạy thế nào?** | `AppointmentService.java` (`L99`, `L159`, `L225-228`) + Partial Unique Index `idx_appointment_unique_active_slot` | **Lớp 1:** Transaction `Isolation.REPEATABLE_READ` + kiểm tra slot trống & `existsConflict()` $\rightarrow$ trả `409`.<br>**Lớp 2:** Nếu 2 request lọt qua cùng lúc, **Partial Unique Index** trên PostgreSQL (`WHERE status <> 'CANCELLED'`) chặn INSERT trùng ở tầng DB và ném `DataIntegrityViolationException`; Java catch lại trả HTTP `409 SLOT_CONFLICT` an toàn (hiệu quả hơn `@Version` vốn dùng cho UPDATE row đã tồn tại). |
| **3. Vì sao lưu đơn thuốc bằng JSON (`prescription_json`)? Làm sao thống kê thuốc kê nhiều nhất?** | `Appointment.java` (`prescription_json`) + hướng nâng cấp `V36` | Giai đoạn MVP chưa làm module kho dược nên lưu snapshot mảng JSON gắn 1-1 với ca khám để đọc 1 query không cần JOIN. Tiếp thu góp ý Hội đồng về thống kê lâu dài, hệ thống cần tách sang bảng quan hệ `prescriptions` + `prescription_items` (hoặc nâng `JSONB` + GIN index) để chạy SQL `COUNT`/`GROUP BY` theo `active_ingredient` / tên thuốc. |
| **4. AI chỉ trả tên chuyên khoa, code làm sao match ra Bác sĩ và xử lý khi bác sĩ bận?** | `TriageService.java` (`L85-300`, `L517`) + `DoctorSemanticSearchService.java` (`L267-410`) | Chạy 2 vòng: (1) LLM chốt 1/12 chuyên khoa; (2) `buildFocusedTriageDoctorQuery()` gọi `searchDoctors()` quét `pgvector` HNSW (`SET LOCAL hnsw.ef_search = 120`) lấy ứng viên rồi chấm điểm **WHRF-SOTA** (Vector Sigmoid + Từ khóa + Rating hãm độ tin cậy + Kinh nghiệm + Học vị + Thưởng/Phạt chuyên khoa + khoảng cách GPS Haversine). Khi bác sĩ bận/kín lịch, `DoctorService.getAvailableSlots()` loại khung giờ đã đặt/ngày nghỉ để đẩy sang slot trống kế tiếp hoặc bác sĩ hạng kế. |
| **5. Tại sao dùng Cache RAM? Lên 10.000 bác sĩ có tràn RAM không?** | `DoctorSemanticSearchService.java` (`L59-65`) + `TwoLayerCacheService.java` (`L13-88`) | Nhóm **không** lưu cố định toàn bộ database lên RAM. **Caffeine** chỉ làm **L1 Query Cache** có giới hạn cứng (`maximumSize` + **TTL tự hủy** + LRU eviction khi đầy), kết hợp **Redis L2** phân tán. Khi mở rộng 10.000+ bác sĩ, RAM vẫn ổn định ở mức giới hạn cấu hình vì dữ liệu gốc nằm trên PostgreSQL `pgvector`. |
| **6. Tiền xử lý & Hậu xử lý LLM xử lý câu hỏi nhiễu (VD: *"vừa đau đầu vừa uống bia"*) thế nào?** | `ClinicalQueryDefenseEngine.java` (`L104`) + `ClinicalSafetyGuardrailService.java` (`L100-195`) | **Tiền xử lý:** Lọc độ dài/HTML $\rightarrow$ Kiểm tra từ khóa cấp cứu `115` $\rightarrow$ Chuẩn hóa teen-code $\rightarrow$ Bắt phủ định **NegEx** $\rightarrow$ Chặn câu ngoài y tế (OOD) $\rightarrow$ Che PII (`MedicalPiiService`). Sau đó kéo Top-5 chunk từ `pgvector`.<br>**Hậu xử lý:** Khóa JSON theo schema, lọc **Zero-Prescription** cấm AI tự kê tên thuốc/liều lượng. |
| **7. Danh mục 60 ICD-10 & 30 LOINC quản lý & tra cứu ở đâu?** | `ClinicalOntologyController.java` (`L17-58`) | Có REST API công khai nội bộ tra cứu live `/api/v1/ontology/icd10` và `/api/v1/ontology/lab-indicators` (kèm chi tiết theo mã), phục vụ chuẩn hóa Triage, gợi ý mã bệnh EMR và cảnh báo `CRITICAL_PANIC` khi xét nghiệm vượt ngưỡng. |

---

## 4. Checklist Tự Kiểm Tra Trước Giờ G

- [ ] Mở thử `AppointmentService.java:99`, `TriageService.java:85`, `DoctorSemanticSearchService.java:59`, `ClinicalQueryDefenseEngine.java:104`, `ClinicalSafetyGuardrailService.java:100` trong `< 5 giây`.
- [ ] Nhắc lại rành mạch sự khác nhau giữa `150K Meddies` (synthetic benchmark/OCR/từ vựng) và `102 BYT chunks` (RAG).
- [ ] Kiểm tra `GET /api/v1/system/ai-mode` trả `ONLINE`, có key dự phòng Gemini + OpenRouter.
- [ ] Chạy thử 1 vòng luồng demo chuẩn (OCR $\rightarrow$ Triage $\rightarrow$ Đặt lịch $\rightarrow$ Bác sĩ khám) trên dữ liệu thật, không mock.
