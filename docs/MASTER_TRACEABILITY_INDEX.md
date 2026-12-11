# Sổ Tra Cứu Tổng Hợp & Ma Trận Truy Vết Toàn Diện (MASTER_TRACEABILITY_INDEX.md)
## MediAssist-AI Master Traceability Matrix & Capstone Engineering Index (1-to-1 Full Mapping)

> **Mục đích:** Đóng vai trò là **Điểm Neo Thông Tin Duy Nhất (Single Source of Truth - SSOT)** của đồ án Khóa Luận Tốt Nghiệp MediAssist-AI.  
> **Khả năng tra cứu (Traceability 1-1):** Cho phép thành viên trong nhóm, Tech Lead, Giảng viên Hướng dẫn và Hội đồng Đánh giá truy vết tức thì:  
> Bất kỳ **Yêu cầu (Use Case)** $\rightarrow$ được code ở **Tệp Frontend/Backend nào** $\rightarrow$ lưu ở **Bảng CSDL & Flyway nào** $\rightarrow$ ứng dụng **Thuật toán nào** $\rightarrow$ được kiểm thử bởi **Test Case / Script nào**.
> 
> **Phạm vi kiểm kê 1-to-1 thực tế (Codebase Reality Baseline):**
> - **49 Use Cases** chuẩn RUP/IEEE 830 (6 Common, 18 Patient, 14 Doctor, 11 Admin; mở rộng **59 UCs** tại tài liệu đồng bộ `USE_CASES.md` / Google Doc)
> - **17 REST Controllers** (bao gồm 15 Core REST Controllers / 87 Endpoints + `ConsultationController` Telehealth/STOMP + `StorageController` MinIO)
> - **33 Backend Services** triển khai Clean Modular Architecture
> - **18 Spring Data Repositories**
> - **20 Bảng CSDL Chuẩn 3NF** (bao gồm `doctor_schedule_exceptions`, `consultation_messages`, `clinical_knowledge_chunks` & 28 tệp Entity/Enum)
> - **37 Bản di trú Flyway** (`V1__initial_schema.sql` đến `V37__remove_queue_checkin_and_noshow.sql`)
> - **29 tệp Frontend Pages + Modals/Drawers** với Zero-Flicker Zustand & Code-Splitting Lazy Loading
> - **51 Lớp Kiểm Thử Tự Động (Unit & Slice Integration Tests)** với **513 Tests 100% PASS** (`N=271, A=146, B=96` qua `mvn -f backend/pom.xml clean test`, đồng bộ `Report5_Unit_Test.xlsx` v3.3) + **18/18 OWASP Security Proofs Live**
> - **Nhật ký phiên làm việc** ghi nhận liên tục tại `docs/WORK_LOG.md`

---

## 📑 Mục Lục Điều Hướng Nhanh

- [1. Bản Đồ Tổng Hợp Hệ Thống Tài Liệu (`docs/`)](#1-bản-đồ-tổng-hợp-hệ-thống-tài-liệu-docs)
- [2. Ma Trận Truy Vết Yêu Cầu Kỹ Thuật Toàn Diện (RTM 49 Use Cases)](#2-ma-trận-truy-vết-yêu-cầu-kỹ-thuật-toàn-diện-rtm-49-use-cases)
- [3. Bản Đồ Bộ 5 Thuật Toán Độc Quyền Cấp Doanh Nghiệp](#3-bản-đồ-bộ-5-thuật-toán-độc-quyền-cấp-doanh-nghiệp)
- [4. Bản Đồ Cơ Sở Dữ Liệu & Lộ Trình Di Trú Flyway (V1 – V37)](#4-bản-đồ-cơ-sở-dữ-liệu--37-bản-di-trú-flyway-v1---v37)
- [5. Danh Mục Toàn Diện 17 Controllers & 114 REST Endpoints (+ 2 STOMP WebSocket)](#5-danh-mục-toàn-diện-17-controllers--114-rest-endpoints)
- [6. Danh Mục Toàn Diện 34 Backend Services & 18 Repositories](#6-danh-mục-toàn-diện-34-backend-services--18-repositories)
- [7. Danh Mục Toàn Diện 29 Trang Giao Diện Frontend React & Điều Hướng Tuyến](#7-danh-mục-toàn-diện-29-trang-giao-diện-frontend-react--điều-hướng-tuyến)
- [8. Bản Đồ Bộ Kiểm Thử Chất Lượng (51 Lớp Test, 513 Unit Tests 100% PASS)](#8-bản-đồ-bộ-kiểm-thử-chất-lượng-51-lớp-test-513-unit-tests-100-pass)
- [9. Cẩm Nang Lệnh Vận Hành Nhanh (Fast Operations Cheatsheet)](#9-cẩm-nang-lệnh-vận-hành-nhanh-fast-operations-cheatsheet)

---

## 1. Bản Đồ Tổng Hợp Hệ Thống Tài Liệu (`docs/`)

Khi cần tìm kiếm tài liệu phục vụ viết báo cáo luận văn, slide bảo vệ hoặc chuẩn bị demo, hãy tra cứu theo bảng điều hướng dưới đây:

| Tên Tệp Tài Liệu | Nội Dung Trọng Tâm | Dành Cho Ai? | Đường Dẫn |
| :--- | :--- | :---: | :---: |
| **`MASTER_TRACEABILITY_INDEX.md`** *(Tệp này)* | Ma trận truy vết từ Use Case $\rightarrow$ Code $\rightarrow$ DB $\rightarrow$ Test (`513` tests / `51` classes, `17` controllers, `34` services, `V1–V37`) | Toàn bộ nhóm & Hội đồng | [`docs/MASTER_TRACEABILITY_INDEX.md`](./MASTER_TRACEABILITY_INDEX.md) |
| **`PROJECT_CHARTER_AND_PLAN.md`** | Khởi động & Kế hoạch Quản lý Dự án (Capstone Report 1) chuẩn PMBOK/Agile, WBS, RACI, 7 Milestones, FinOps | Giảng viên hướng dẫn & Tech Lead | [`docs/PROJECT_CHARTER_AND_PLAN.md`](./PROJECT_CHARTER_AND_PLAN.md) |
| **`REQUIREMENTS_ANALYSIS_AND_DOMAIN_MODEL.md`** | Phân tích Nghiệp vụ & Mô hình hóa Miền (Capstone Report 2) chuẩn ISO 29148, Mô hình O2O, 3 Personas, DDD | Business Analyst & Hội đồng | [`docs/REQUIREMENTS_ANALYSIS_AND_DOMAIN_MODEL.md`](./REQUIREMENTS_ANALYSIS_AND_DOMAIN_MODEL.md) |
| **`SRS_MediAssist_AI.md`** | Hồ sơ Đặc tả Yêu cầu Phần mềm (Capstone Report 3) chuẩn IEEE 830 / ISO 29148, 57 Active UCs (V37), Màn hình, RTM | Hội đồng chấm đồ án & Nhóm | [`docs/SRS_MediAssist_AI.md`](./SRS_MediAssist_AI.md) |
| **`SDD_MediAssist_AI.md`** | Hồ sơ Thiết kế Phần mềm (Capstone Report 4) chuẩn FPT Capstone, Biểu đồ Mermaid Class & Sequence, 20 Bảng CSDL | Giảng viên phản biện & Dev | [`docs/SDD_MediAssist_AI.md`](./SDD_MediAssist_AI.md) |
| **`TEST_REPORT_MediAssist_AI.md`** | Báo cáo Kiểm thử Phần mềm & Đảm bảo Chất lượng (Capstone Report 5) chuẩn IEEE 829 / ISO 29119, 513 Tests (51 Classes), 143 TCs (30 SC), 18/18 OWASP, 12 Playwright Specs (MockAPI), k6 | Ban Đảm bảo Chất lượng & Hội đồng | [`docs/TEST_REPORT_MediAssist_AI.md`](./TEST_REPORT_MediAssist_AI.md) |
| **`ENTERPRISE_ALGORITHMS_AND_RESILIENCE.md`** | Đặc tả chi tiết 5 thuật toán doanh nghiệp độc quyền (Hedged Requests, Progressive Sieve, XFetch, v.v.) | Tech Lead & Giám khảo chấm điểm | [`docs/ENTERPRISE_ALGORITHMS_AND_RESILIENCE.md`](./ENTERPRISE_ALGORITHMS_AND_RESILIENCE.md) |
| **`CAPSTONE_DEFENSE.md`** | Cẩm nang bảo vệ: Đề cương 5 chương, kịch bản thuyết trình 15p, checklist live demo, bộ câu hỏi phản biện Q&A | Cả nhóm đi bảo vệ | [`docs/CAPSTONE_DEFENSE.md`](./CAPSTONE_DEFENSE.md) |
| **`USE_CASES.md`** | Đặc tả chi tiết Use Cases chuẩn RUP/IEEE 830, luồng sự kiện, ngoại lệ, API endpoints 1-1 | Toàn bộ nhóm | [`docs/USE_CASES.md`](./USE_CASES.md) |
| **`DATABASE_DESIGN.md`** | Thiết kế CSDL 3NF (`20` bảng), sơ đồ Mermaid ERD, HNSW Indexing, 32 bản di trú Flyway (`V1–V32`) | Dev 1 & Tech Lead | [`docs/DATABASE_DESIGN.md`](./DATABASE_DESIGN.md) |
| **`STORYTELLING.md`** | Bối cảnh y tế VN, nỗi đau quá tải bệnh viện, chân dung người dùng (Personas), đạo đức AI | Mở đầu slide & Chương 1 | [`docs/STORYTELLING.md`](./STORYTELLING.md) |
| **`WORK_LOG.md`** | Nhật ký kiểm duyệt kiến trúc liên tục (`#001` trở đi), bằng chứng test, CI/CD & tài liệu | Toàn bộ nhóm & Giảng viên | [`docs/WORK_LOG.md`](./WORK_LOG.md) |

---

## 2. Ma Trận Truy Vết Yêu Cầu Kỹ Thuật Toàn Diện (RTM 49 Use Cases)

Bảng ma trận dưới đây thiết lập **quan hệ ánh xạ 1-1 tuyệt đối** giữa 49 Use Cases nghiệp vụ với toàn bộ thành phần mã nguồn, cơ sở dữ liệu và kiểm thử tự động:

| Use Case ID | Tên Yêu Cầu (Use Case Name) | Tác Nhân | Backend Controller & Endpoint | Tệp Frontend & Tuyến Route | Bảng CSDL & Flyway | Lớp Kiểm Thử (Unit Test Class) | Trạng Thái |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :---: |
| **UC-COMM-01** | **Xác Thực Kép & Single Sign-On** | Tất cả vai trò | `AuthController`<br>`/api/v1/auth/login` | `LoginPage.tsx`<br>`/login` | `users`<br>`V1, V8` | `SecurityHardeningTest.java, OAuth2SecurityTest.java` | **100% PASS** |
| **UC-COMM-02** | **Đăng Xuất An Toàn & Hủy Cookie Phiên** | Tất cả vai trò đã đăng nhập | `AuthController`<br>`/api/v1/auth/logout` | `Navbar / Sidebar Logout Button`<br>`Tất cả layouts (AdminLayout` | `users`<br>`V1` | `SecurityHardeningTest.java` | **100% PASS** |
| **UC-COMM-03** | **Đổi Mật Khẩu & Bảo Mật Bcrypt** | Tất cả vai trò đã đăng nhập | `AuthController`<br>`/api/v1/auth/reset-password` | `ResetPasswordPage.tsx`<br>`/reset-password` | `users`<br>`V1` | `AuthServicePasswordResetTest.java` | **100% PASS** |
| **UC-COMM-04** | **Quản Lý & Cập Nhật Hồ Sơ Căn Cước Y Tế** | Patient, Doctor, Admin | `PatientProfileController`<br>`/api/v1/patient/profile` | `PatientDashboard.tsx (Tab Hồ sơ bệnh án)`<br>`/patient` | `patient_profiles`<br>`V1` | `PatientProfileServiceTest.java` | **100% PASS** |
| **UC-COMM-05** | **Quên Mật Khẩu & Đặt Lại Qua Token Hash SHA-256** | Tất cả người dùng | `AuthController`<br>`/api/v1/auth/forgot-password` | `ForgotPasswordPage.tsx`<br>`/forgot-password` | `password_reset_tokens`<br>`V16` | `AuthServicePasswordResetTest.java` | **100% PASS** |
| **UC-COMM-06** | **Rào Chắn Xác Thực Địa Chỉ Email** | Tất cả người dùng mới đăng ký | `AuthController`<br>`/api/v1/auth/verify-email` | `VerifyEmailPage.tsx`<br>`/verify-email` | `email_verification_tokens`<br>`V22` | `AuthServiceEmailVerificationTest.java` | **100% PASS** |
| **UC-PAT-01** | **Phân Luồng Triệu Chứng Bằng AI Đa Lượt & Xuất SBAR** | Patient | `TriageController`<br>`/api/v1/triage/assess` | `SymptomTriagePage.tsx`<br>`/patient/triage` | `triage_sessions`<br>`V1` | `TriageServiceTest.java` | **100% PASS** |
| **UC-PAT-02** | **Hệ Thống Phòng Thủ Lâm Sàng 5 Cấp Độ** | Patient | `TriageController, MedicalDocumentController`<br>`/api/v1/triage/assess` | `SymptomTriagePage.tsx`<br>`/patient/triage` | `specialties`<br>`V1` | `ClinicalQueryDefenseEngineTest.java` | **100% PASS** |
| **UC-PAT-03** | **Tìm Kiếm Bác Sĩ Bằng Vector Tương Đồng & Xếp Hạng WHRF** | Patient | `TriageController, DoctorController`<br>`/api/v1/triage/search/semantic` | `DoctorSearchPage.tsx`<br>`/patient/doctors` | `doctor_profiles`<br>`V1` | `DoctorSemanticSearchServiceTest.java` | **100% PASS** |
| **UC-PAT-04** | **Xem Chi Tiết Bác Sĩ, Chứng Chỉ CCHN & Khung Giờ Khám** | Patient | `DoctorController`<br>`/api/v1/doctors/{id}` | `DoctorSearchPage.tsx`<br>`/patient/doctors` | `doctor_profiles`<br>`V1` | `DoctorServiceTest.java` | **100% PASS** |
| **UC-PAT-05** | **Tải Lên Hồ Sơ Cận Lâm Sàng & Phân Tích OCR Đa Phương Thức** | Patient | `MedicalDocumentController`<br>`/api/v1/documents/analyze` | `DocumentSummarizerPage.tsx`<br>`/patient/documents` | `medical_documents`<br>`V4` | `MedicalDocumentAnalysisServiceTest.java` | **100% PASS** |
| **UC-PAT-06** | **Tra Cứu Chỉ Số Sinh Học, Mã Hóa LOINC & Tóm Tắt Dễ Hiểu** | Patient | `MedicalDocumentController`<br>`/api/v1/documents/{id}/analysis` | `DocumentSummarizerPage.tsx`<br>`/patient/documents` | `medical_documents`<br>`V4` | `MedicalDocumentAnalysisServiceTest.java` | **100% PASS** |
| **UC-PAT-07** | **Tải & Xem Tệp Gốc Qua Signed URL Ngắn Hạn 15 Phút** | Patient, Doctor | `MedicalDocumentController`<br>`/api/v1/documents/{id}/signed-url` | `DocumentSummarizerPage.tsx`<br>`/patient/documents` | `medical_documents`<br>`V20` | `MedicalDocumentFileAccessServiceTest.java` | **100% PASS** |
| **UC-PAT-08** | **Nạp Lượt Quét & Kích Hoạt Hội Viên MediPass VIP** | Patient | `MedicalDocumentController, PaymentController`<br>`/api/v1/documents/quota/purchase` | `DocumentSummarizerPage.tsx (Nạp lượt phân tích)`<br>`/patient/documents` | `users`<br>`V4` | `MedicalDocumentAnalysisServiceTest.java` | **100% PASS** |
| **UC-PAT-09** | **Đặt Lịch Khám Trực Tiếp & Chống Race Condition Đặt Trùng Slot** | Patient | `AppointmentController`<br>`/api/v1/appointments` | `DoctorSearchPage.tsx`<br>`/patient/doctors` | `appointments`<br>`V1, V7` | `AppointmentServiceTest.java` | **100% PASS** |
| **UC-PAT-10** | **Thanh Toán Đa Cổng VietQR / Stripe Sandbox & Đối Soát Sổ Cái** | Patient | `PaymentController`<br>`/api/v1/payments/checkout` | `PaymentSuccessPage.tsx`<br>`/payment/success` | `payment_transactions`<br>`V13` | `PaymentServiceTest.java` | **100% PASS** |
| **UC-PAT-11** | **[Retired V37] Xem Phiếu Khám STT (Chuyển sang Chi Tiết Lịch Hẹn)** | Patient | `AppointmentController`<br>`/api/v1/appointments/my` | `AppointmentDetailPage.tsx`<br>`/patient/appointments/:id` | `appointments`<br>`V37` | `AppointmentServiceTest.java` | **Retired V37** |
| **UC-PAT-12** | **Tra Cứu Lịch Sử Khám Bệnh & Trạng Thái Lịch Hẹn** | Patient | `AppointmentController`<br>`/api/v1/appointments/my` | `PatientDashboard.tsx (Tab Lịch hẹn)`<br>`/patient` | `appointments`<br>`V1, V37` | `AppointmentServiceTest.java` | **100% PASS** |
| **UC-PAT-13** | **[Retired V37] Check-in Phòng Khám (Chuyển thẳng `SCHEDULED → IN_PROGRESS`)** | — | — | `DoctorDashboard.tsx`<br>`/doctor` | `appointments`<br>`V37` | `AppointmentServiceTest.java` | **Retired V37** |
| **UC-PAT-14** | **Dời Lịch Hẹn Sang Khung Giờ Mới** | Patient | `AppointmentController`<br>`/api/v1/appointments/{id}/reschedule` | `PatientDashboard.tsx (Action Đổi lịch)`<br>`/patient` | `appointments`<br>`V1` | `AppointmentServiceTest.java` | **100% PASS** |
| **UC-PAT-15** | **Hủy Lịch Hẹn & Tự Động Hoàn Tiền Theo Chính Sách** | Patient | `AppointmentController`<br>`/api/v1/appointments/{id}/status` | `PatientDashboard.tsx (Action Hủy lịch)`<br>`/patient` | `appointments`<br>`V1` | `AppointmentServiceTest.java` | **100% PASS** |
| **UC-PAT-16** | **Đánh Giá & Chấm Sao Bác Sĩ Sau Ca Khám** | Patient | `DoctorReviewController`<br>`/api/v1/appointments/{id}/review` | `PatientDashboard.tsx`<br>`/patient` | `doctor_reviews`<br>`V17` | `DoctorReviewServiceTest.java` | **100% PASS** |
| **UC-PAT-17** | **Tra Cứu Lịch Sử Phân Luồng Triage AI & Tóm Tắt SBAR** | Patient | `TriageController`<br>`/api/v1/triage/history` | `SymptomTriagePage.tsx (Tab Lịch sử tư vấn)`<br>`/patient/triage` | `triage_sessions`<br>`V1` | `TriageServiceTest.java` | **100% PASS** |
| **UC-PAT-18** | **Khử Định Danh Dữ Liệu PII Y Tế Chuẩn NĐ 13/2023 & HIPAA** | Patient, Doctor, Admin | `MedicalPiiController`<br>`/api/v1/pii/deidentify` | `DocumentSummarizerPage.tsx (Bảo vệ PII trước khi gửi AI)`<br>`/patient/documents` | `N/A (Stateless Memory)`<br>`N/A` | `MedicalPiiServiceTest.java` | **100% PASS** |
| **UC-DOC-01** | **Trạm Lâm Sàng Thời Gian Thực, KPIs & Tiến Độ Ca Khám** | Doctor | `DoctorController`<br>`/api/v1/doctors/me/stats` | `DoctorDashboard.tsx`<br>`/doctor` | `doctor_profiles`<br>`V1` | `DoctorServiceTest.java` | **100% PASS** |
| **UC-DOC-02** | **Cấu Hình & Khóa Khung Giờ Khám Tuần Hoàn** | Doctor | `DoctorController`<br>`/api/v1/doctors/me/schedules` | `DoctorProfilePage.tsx`<br>`/doctor/profile` | `doctor_schedule_slots`<br>`V1` | `DoctorServiceTest.java` | **100% PASS** |
| **UC-DOC-03** | **Danh Sách Ca Hẹn Hôm Nay & Bắt Đầu Khám (`V37` 4-State)** | Doctor | `DoctorController, AppointmentController`<br>`/api/v1/doctors/me/patients` & `/appointments/{id}/status` | `DoctorDashboard.tsx`<br>`/doctor` | `appointments`<br>`V1, V37` | `DoctorServiceTest.java` | **100% PASS** |
| **UC-DOC-04** | **Khảo Sát Lâm Sàng Chia Màn Hình Pre-Encounter Split-Screen** | Doctor | `MedicalDocumentController, TriageController`<br>`/api/v1/documents/{id}/file` | `DoctorDashboard.tsx (Split View)`<br>`/doctor` | `medical_documents`<br>`V20` | `MedicalDocumentFileAccessServiceTest.java` | **100% PASS** |
| **UC-DOC-05** | **Kiểm Soát Quyền Truy Cập Hồ Sơ Bệnh Nhân Qua PatientAccessGuard** | Doctor | `AppointmentController, PatientProfileController, MedicalDocumentController`<br>`/api/v1/appointments/patient/{patientId}` | `DoctorPatientRecordsPage.tsx`<br>`/doctor/patients` | `appointments`<br>`V1` | `PatientAccessGuardTest.java` | **100% PASS** |
| **UC-DOC-06** | **Gợi Ý & Tự Động Hoàn Thành Mã Chẩn Đoán WHO ICD-10 (120 mã)** | Doctor | `ClinicalOntologyController`<br>`/api/v1/clinical/ontology/icd10` | `DoctorDashboard.tsx (Modal Kết thúc ca khám)`<br>`/doctor` | `N/A (In-Memory Caffeine L1 + QĐ 7603/QĐ-BYT)`<br>`V23` | `ClinicalOntologyServiceTest.java` | **100% PASS** |
| **UC-DOC-07** | **Gợi Ý & Chuẩn Hóa Chỉ Số Xét Nghiệm Theo LOINC (45 mã)** | Doctor | `ClinicalOntologyController`<br>`/api/v1/clinical/ontology/lab-indicators` | `DoctorDashboard.tsx`<br>`/doctor` | `N/A (In-Memory Caffeine L1 + QĐ 3280/BYT)`<br>`N/A` | `ClinicalOntologyServiceTest.java` | **100% PASS** |
| **UC-DOC-08** | **Hoàn Tất Khám Lâm Sàng (ICD-10, Ghi Chú & Phác Đồ V36)** | Doctor | `AppointmentController`<br>`/api/v1/appointments/{id}/complete-clinical` | `DoctorDashboard.tsx (Modal Khám lâm sàng)`<br>`/doctor` | `appointments`<br>`V1, V36` | `AppointmentServiceTest.java` | **100% PASS** |
| **UC-DOC-09** | **Lên Lịch Hẹn Tái Khám Trực Tiếp Cho Bệnh Nhân** | Doctor | `AppointmentController`<br>`/api/v1/appointments/follow-up` | `DoctorDashboard.tsx (Form Hẹn tái khám)`<br>`/doctor` | `appointments`<br>`V1` | `AppointmentServiceTest.java` | **100% PASS** |
| **UC-DOC-10** | **Bác Sĩ Hủy Lịch Khẩn Cấp & Tự Động Hoàn Tiền 100% Cho Bệnh Nhân** | Doctor | `AppointmentController`<br>`/api/v1/appointments/{id}/status` | `DoctorDashboard.tsx (Action Hủy ca khám)`<br>`/doctor` | `appointments`<br>`V1` | `AppointmentServiceTest.java` | **100% PASS** |
| **UC-DOC-11** | **Theo Dõi Đánh Giá, Phản Hồi & Thang Điểm Uy Tín Của Bác Sĩ** | Doctor | `DoctorReviewController`<br>`/api/v1/doctors/{doctorId}/reviews` | `DoctorProfilePage.tsx`<br>`/doctor/profile` | `doctor_reviews`<br>`V17` | `DoctorReviewServiceTest.java` | **100% PASS** |
| **UC-DOC-12** | **Cập Nhật Hồ Sơ Chuyên Môn, Tải Scan CCHN Lên MinIO S3 & Tái Tạo Vector AI** | Doctor | `DoctorController`<br>`/api/v1/doctors/me/profile`<br>`/api/v1/doctors/me/license-document` | `DoctorProfilePage.tsx`<br>`/doctor/profile` | `doctor_profiles`<br>`V1, V25` | `DoctorServiceTest.java` | **100% PASS** |
| **UC-DOC-13** | **Xuất Phiếu Khám & Đơn Thuốc Điện Tử Ra Tệp PDF Chuẩn Meddies** | Doctor, Patient | `MedicalDocumentController, AppointmentController`<br>`/api/v1/documents/sample-random-pdf` | `DoctorDashboard.tsx`<br>`/doctor` | `appointments`<br>`V1` | `MeddiesPdfGeneratorServiceTest.java` | **100% PASS** |
| **UC-DOC-14** | **Quản Lý & Đăng Ký Danh Mục Chuyên Khoa Khám Bệnh** | Doctor | `SpecialtyController, DoctorController`<br>`/api/v1/specialties` | `DoctorProfilePage.tsx`<br>`/doctor/profile` | `specialties`<br>`V1` | `DoctorServiceTest.java` | **100% PASS** |
| **UC-ADM-01** | **Giám Sát Vận Hành Toàn Viện, KPIs & Sức Khỏe Hạ Tầng** | Admin | `AdminController, HealthController`<br>`/api/v1/admin/stats` | `AdminDashboard.tsx`<br>`/admin` | `users`<br>`V1` | `AdminVettingServiceTest.java` | **100% PASS** |
| **UC-ADM-02** | **Giám Sát FinOps Tiêu Thụ Token & Chi Phí Mô Hình AI** | Admin | `AdminController`<br>`/api/v1/admin/ai-usage` | `AdminDashboard.tsx (Card FinOps AI Analytics)`<br>`/admin` | `ai_token_usage`<br>`V18` | `AiUsageAnalyticsServiceTest.java` | **100% PASS** |
| **UC-ADM-03** | **Chuyển Đổi Nhà Cung Cấp Mô Hình AI & Kiểm Thử Fallback Offline** | Admin | `SystemConfigController`<br>`/api/v1/system/ai-mode/toggle` | `AdminDashboard.tsx (Công tắc AI Engine Switcher)`<br>`/admin` | `doctor_profiles`<br>`V10` | `SystemConfigControllerTest.java` | **100% PASS** |
| **UC-ADM-04** | **Đồng Bộ Hóa Hàng Loạt Vector Embedding Bác Sĩ** | Admin | `AdminController, SystemConfigController`<br>`/api/v1/admin/doctors/sync-vectors` | `DoctorManagementPage.tsx (Nút Đồng bộ Vector)`<br>`/admin/doctors` | `doctor_profiles`<br>`V10` | `EmbeddingServiceTest.java` | **100% PASS** |
| **UC-ADM-05** | **Thẩm Định Chứng Chỉ Hành Nghề CCHN & Phê Duyệt Bác Sĩ** | Admin | `AdminController`<br>`/api/v1/admin/doctors/{id}/vet` | `DoctorManagementPage.tsx`<br>`/admin/doctors` | `doctor_profiles`<br>`V1, V25` | `AdminVettingServiceTest.java` | **100% PASS** |
| **UC-ADM-06** | **Quản Lý Danh Sách, Phân Trang Offset & Trạng Thái Bác Sĩ** | Admin | `AdminController`<br>`/api/v1/admin/doctors/paged` | `DoctorManagementPage.tsx`<br>`/admin/doctors` | `doctor_profiles`<br>`V1` | `DoctorServiceTest.java` | **100% PASS** |
| **UC-ADM-07** | **Quản Trị Tài Khoản Người Dùng, Phân Quyền RBAC & Khóa Tài Khoản** | Admin | `AdminController`<br>`/api/v1/admin/users` | `UserManagementPage.tsx`<br>`/admin/users` | `users`<br>`V1` | `SecurityHardeningTest.java` | **100% PASS** |
| **UC-ADM-08** | **Quản Lý Danh Mục Chuyên Khoa Lâm Sàng Toàn Viện** | Admin | `AdminController, SpecialtyController`<br>`/api/v1/admin/specialties` | `SpecialtyManagementPage.tsx`<br>`/admin/specialties` | `specialties`<br>`V1` | `DoctorServiceTest.java` | **100% PASS** |
| **UC-ADM-09** | **Giám Sát Toàn Bộ Lịch Hẹn Khám Bệnh & Can Thiệp Hủy Cưỡng Chế** | Admin | `AdminController`<br>`/api/v1/admin/appointments` | `AppointmentSupervisionPage.tsx`<br>`/admin/appointments` | `appointments`<br>`V1` | `AppointmentServiceTest.java` | **100% PASS** |
| **UC-ADM-10** | **Giám Sát An Toàn Các Phiên Phân Luồng Triage AI** | Admin | `AdminController`<br>`/api/v1/admin/triage-sessions` | `TriageSupervisionPage.tsx`<br>`/admin/triage` | `triage_sessions`<br>`V1` | `TriageServiceTest.java` | **100% PASS** |
| **UC-ADM-11** | **Nhật Ký Kiểm Toán An Ninh Bất Biến & Chống IDOR** | Admin | `AdminController`<br>`/api/v1/admin/audit-logs` | `AuditLogPage.tsx`<br>`/admin/audit-logs` | `audit_logs`<br>`V1` | `PatientAccessGuardTest.java` | **100% PASS** |

---

## 3. Bản Đồ Bộ 5 Thuật Toán Độc Quyền Cấp Doanh Nghiệp

Hệ thống tích hợp 5 thuật toán chuyên sâu để giải quyết bài toán hiệu năng cao, chống nghẽn và an toàn y tế lâm sàng:

| Thuật Toán | Mục Tiêu & Vấn Đề Giải Quyết | Triển Khai Trong Mã Nguồn | Độ Phức Tạp | Vị Trí Lưu Trữ |
| :--- | :--- | :--- | :---: | :--- |
| **1. Hedged Requests Pattern** | Xóa bỏ độ trễ đuôi (p99 latency spikes) khi gọi LLM ngoài; đua song song giữa Google Gemini & Local Fallback sau 1500ms. | `ClinicalRagService.java`, `AiModelRouterTest.java` | $\mathcal{O}(1)$ | [`docs/ENTERPRISE_ALGORITHMS_AND_RESILIENCE.md`](./ENTERPRISE_ALGORITHMS_AND_RESILIENCE.md#thuật-toán-1) |
| **2. Progressive Sieve** | Sàng lọc 5 tầng từ vựng y tế, khử tiếng lóng teen-code, bóc tách phủ định NegEx và chặn 115 cờ đỏ cấp cứu y khoa. | `ClinicalQueryDefenseEngine.java`, `RedFlagService.java` | $\mathcal{O}(N)$ | [`docs/ENTERPRISE_ALGORITHMS_AND_RESILIENCE.md`](./ENTERPRISE_ALGORITHMS_AND_RESILIENCE.md#thuật-toán-2) |
| **3. XFetch (Probabilistic Early Expiration)** | Chống bão tuyết cache (Cache Stampede) trên Redis L2 cho 500+ truy vấn bác sĩ đồng thời; tính toán xác suất $\Delta \cdot \beta \cdot \ln(\text{rand()})$. | `TwoLayerCacheService.java`, `TwoLayerCacheServiceTest.java` | $\mathcal{O}(1)$ | [`docs/ENTERPRISE_ALGORITHMS_AND_RESILIENCE.md`](./ENTERPRISE_ALGORITHMS_AND_RESILIENCE.md#thuật-toán-3) |
| **4. WHRF-SOTA Re-ranking** | Xếp hạng bác sĩ đa mục tiêu: kết hợp độ tương đồng Cosine 1536 chiều với tỷ lệ đặt khám, điểm đánh giá sao và kinh nghiệm thực chiến. | `DoctorSemanticSearchService.java`, `DoctorSemanticSearchServiceTest.java` | $\mathcal{O}(K \log K)$ | [`docs/ENTERPRISE_ALGORITHMS_AND_RESILIENCE.md`](./ENTERPRISE_ALGORITHMS_AND_RESILIENCE.md#thuật-toán-4) |
| **5. Slotted Concurrency Collision Guard** | Ngăn chặn Race Condition và trùng lịch khám (Double Booking) khi hàng trăm bệnh nhân cùng bấm đặt 1 khung giờ. | `AppointmentService.java`, `AppointmentServiceTest.java` | $\mathcal{O}(1)$ | [`docs/ENTERPRISE_ALGORITHMS_AND_RESILIENCE.md`](./ENTERPRISE_ALGORITHMS_AND_RESILIENCE.md#thuật-toán-5) |

---

## 4. Bản Đồ Cơ Sở Dữ Liệu & 23 Bản Di Trú Flyway (V1 - V23)

Cơ sở dữ liệu PostgreSQL 16 tích hợp extension `pgvector` được di trú và quản lý nghiêm ngặt qua 23 bản Flyway:

| Phiên Bản Flyway | Tên Tệp Di Trú (Migration File) | Mục Tiêu & Bảng Thay Đổi | Vai Trò Trong Đồ Án |
| :---: | :--- | :--- | :--- |
| **V1** | `V1__initial_schema.sql` | Khởi tạo 11 bảng cốt lõi (users, specialties, doctor_profiles, appointments, triage_sessions, v.v.) | Nền tảng CSDL cốt lõi |
| **V2** | `V2__seed_rich_hospital_data.sql` | Seed 10 bác sĩ mẫu, lịch khám, chuyên khoa và bệnh viện thực tế | Dữ liệu thử nghiệm |
| **V3** | `V3__account_lockout_and_security_hardening.sql` | Thêm cột khóa tài khoản `failed_attempts`, `locked_until` cho bảo mật | Phòng thủ Brute-force |
| **V4** | `V4__cloud_storage_and_quota_management.sql` | Bảng `medical_documents`, quản trị quota phân tích cận lâm sàng | Phân hệ OCR tài liệu |
| **V5** | `V5__add_document_analysis_metadata.sql` | Bảng `document_analyses`, lưu trữ JSON kết quả bóc tách chỉ số và hash SHA-256 | Phân tích AI đa phương thức |
| **V6** | `V6__fix_user_status_and_audit_logs.sql` | Bảng `audit_logs`, enum UserStatus, lưu vết truy cập IDOR | Nhật ký kiểm toán an ninh |
| **V7** | `V7__slot_collision_guard_and_dedup_constraints.sql` | Ràng buộc duy nhất `unique_slot_booking`, chống Race Condition đặt lịch | Chống trùng lịch |
| **V8** | `V8__allow_null_password_hash_for_oauth.sql` | Cho phép `password_hash` null khi đăng nhập qua Google OAuth2 | Tích hợp Google SSO |
| **V9** | `V9__verify_all_specialties_and_seed_pending_doctors.sql` | Seed bác sĩ chờ thẩm định CCHN và xác minh danh mục chuyên khoa | Thẩm định bác sĩ |
| **V10** | `V10__optimize_doctor_hnsw_index.sql` | Khởi tạo HNSW Vector Index trên vector 1536-d (`m=16, ef_construction=64`) | Tìm kiếm ngữ nghĩa |
| **V11** | `V11__add_composite_performance_indexes.sql` | Thêm Composite Index trên `appointments(doctor_id, appointment_date)` | Tối ưu hóa truy vấn |
| **V12** | `V12__supervision_and_realtime_performance_indexes.sql` | Tối ưu hóa các truy vấn Dashboard Admin và Trạm lâm sàng Bác sĩ | Giám sát thời gian thực |
| **V13** | `V13__create_payment_transactions.sql` | Bảng `payment_transactions`, quản lý mã giao dịch, số tiền và trạng thái thanh toán | Sổ cái tài chính |
| **V14** | `V14__add_medical_document_to_appointments.sql` | Khóa ngoại `medical_document_id` liên kết hồ sơ cận lâm sàng vào lịch khám | Tương tác lâm sàng O2O |
| **V15** | `V15__add_triage_session_and_refund_to_appointments.sql` | Liên kết `triage_session_id` và các cột hoàn tiền tự động trong `appointments` | Phân luồng & hoàn tiền |
| **V16** | `V16__create_password_reset_and_notifications.sql` | Bảng `password_reset_tokens` và `notifications` cho thông báo nội bộ | Thông báo & đặt lại MK |
| **V17** | `V17__create_doctor_reviews_and_rating_system.sql` | Bảng `doctor_reviews`, tính điểm trung bình và số lượng đánh giá của bác sĩ | Đánh giá bác sĩ |
| **V18** | `V18__align_ai_token_usage_schema.sql` | Bảng `ai_token_usage`, lưu trữ prompt tokens, completion tokens và chi phí FinOps | FinOps Quản trị AI |
| **V19** | `V19__optimize_clinical_pgvector_hnsw_and_hybrid_gin.sql` | Nâng cấp HNSW Index (`m=24, ef_construction=128`) và GIN Trigram index | Vector Search nâng cao |
| **V20** | `V20__private_document_storage_path.sql` | Thêm cột `storage_path`, chuyển đổi sang MinIO S3 Private S3 Storage | Bảo mật tài liệu riêng tư |
| **V21** | `V21__password_reset_token_hash.sql` | Lưu trữ `token_hash` SHA-256 thay vì token thô chống rò rỉ dữ liệu | Bảo mật Zero-Trust |
| **V22** | `V22__email_verification.sql` | Bảng `email_verification_tokens`, xác thực email người dùng khi đăng ký | Kích hoạt tài khoản |
| **V23** | `V23__refactor_icd_code_and_version.sql` | Tái cấu trúc mã chẩn đoán ICD-10 và chuẩn hóa danh mục bệnh QĐ 7603/QĐ-BYT | Chuẩn hóa chẩn đoán lâm sàng |

### Danh Sách 17 Bảng CSDL Chuẩn 3NF & 6 Enums Hệ Thống (23 Files)

| STT | Tên Bảng (Physical Table) | Tệp Entity Java | Khóa Chính (PK) | Các Khóa Ngoại (FK) & Liên Kết Chính |
| :---: | :--- | :--- | :--- | :--- |
| 1 | `users` | `User.java` | `id (UUID)` | Tài khoản gốc của Patient, Doctor, Admin |
| 2 | `specialties` | `Specialty.java` | `id (UUID)` | Danh mục chuyên khoa y tế |
| 3 | `doctor_profiles` | `DoctorProfile.java` | `id (UUID)` | user_id -> users(id) |
| 4 | `doctor_specialties` | `N/A (JPA JoinTable)` | `(doctor_id, specialty_id)` | Liên kết n-n giữa bác sĩ và chuyên khoa |
| 5 | `doctor_schedule_slots` | `DoctorScheduleSlot.java` | `id (UUID)` | doctor_id -> doctor_profiles(id) |
| 6 | `patient_profiles` | `PatientProfile.java` | `id (UUID)` | user_id -> users(id) |
| 7 | `appointments` | `Appointment.java` | `id (UUID)` | patient_id, doctor_id, slot_id, document_id, triage_id |
| 8 | `triage_sessions` | `TriageSession.java` | `id (UUID)` | user_id -> users(id) (có thể null nếu khách vãng lai) |
| 9 | `medical_documents` | `MedicalDocument.java` | `id (UUID)` | patient_id -> users(id) |
| 10 | `document_analyses` | `DocumentAnalysis.java` | `id (UUID)` | document_id -> medical_documents(id) (1-1) |
| 11 | `payment_transactions` | `PaymentTransaction.java` | `id (UUID)` | appointment_id -> appointments(id), user_id -> users(id) |
| 12 | `password_reset_tokens` | `PasswordResetToken.java` | `id (UUID)` | user_id -> users(id) |
| 13 | `email_verification_tokens` | `EmailVerificationToken.java` | `id (UUID)` | user_id -> users(id) |
| 14 | `notifications` | `Notification.java` | `id (UUID)` | user_id -> users(id) |
| 15 | `doctor_reviews` | `DoctorReview.java` | `id (UUID)` | doctor_id -> doctor_profiles(id), appointment_id, patient_id |
| 16 | `audit_logs` | `AuditLog.java` | `id (UUID)` | actor_user_id -> users(id), target_resource_id |
| 17 | `ai_token_usage` | `AiTokenUsage.java` | `id (UUID)` | user_id -> users(id) |

**6 Java Enums:** `Role` (PATIENT, DOCTOR, ADMIN), `UserStatus` (ACTIVE, SUSPENDED, PENDING_VERIFICATION), `AppointmentStatus` (SCHEDULED, CONFIRMED, IN_PROGRESS, COMPLETED, CANCELLED), `PaymentStatus` (PENDING, PAID, FAILED, REFUNDED), `OrderType` (APPOINTMENT_FEE, QUOTA_PURCHASE, MEMBERSHIP_VIP), `TriageUrgencyLevel` (EMERGENT, URGENT, ROUTINE, SELF_CARE).

---

## 5. Danh Mục Toàn Diện 15 Controllers & 87 REST Endpoints

Dưới đây là **toàn bộ 87 endpoints vật lý** được biên dịch và vận hành trong mã nguồn:

| STT | Controller | HTTP Verb | Full Endpoint Path | Java Method Name | PreAuthorize / Bảo Mật | Use Case |
| :---: | :--- | :---: | :--- | :--- | :--- | :---: |
| 1 | `AdminController` | `GET` | `/api/v1/admin/ai-usage` | `getAiUsageStats` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-02** |
| 2 | `AdminController` | `GET` | `/api/v1/admin/doctors` | `getAllDoctors` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-06** |
| 3 | `AdminController` | `GET` | `/api/v1/admin/doctors/paged` | `getDoctorsPaged` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-06** |
| 4 | `AdminController` | `POST` | `/api/v1/admin/doctors` | `createDoctor` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-06** |
| 5 | `AdminController` | `PUT` | `/api/v1/admin/doctors/{id}` | `updateDoctor` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-06** |
| 6 | `AdminController` | `PATCH` | `/api/v1/admin/doctors/{id}/toggle-status` | `toggleDoctorStatus` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-06** |
| 7 | `AdminController` | `POST` | `/api/v1/admin/doctors/{id}/sync-vector` | `syncDoctorVector` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-04** |
| 8 | `AdminController` | `POST` | `/api/v1/admin/doctors/sync-vectors` | `syncAllDoctorVectors` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-04** |
| 9 | `AdminController` | `GET` | `/api/v1/admin/doctors/pending` | `getPendingDoctors` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-05** |
| 10 | `AdminController` | `POST` | `/api/v1/admin/doctors/{id}/vet` | `vetDoctor` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-05** |
| 11 | `AdminController` | `GET` | `/api/v1/admin/users` | `getAllUsers` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-07** |
| 12 | `AdminController` | `PATCH` | `/api/v1/admin/users/{id}/status` | `updateUserStatus` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-07** |
| 13 | `AdminController` | `POST` | `/api/v1/admin/specialties` | `createSpecialty` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-08** |
| 14 | `AdminController` | `GET` | `/api/v1/admin/stats` | `getSystemStats` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-01** |
| 15 | `AdminController` | `GET` | `/api/v1/admin/appointments` | `getAllAppointments` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-09** |
| 16 | `AdminController` | `PATCH` | `/api/v1/admin/appointments/{id}/cancel` | `adminCancelAppointment` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-09** |
| 17 | `AdminController` | `GET` | `/api/v1/admin/triage-sessions` | `getTriageSessions` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-10** |
| 18 | `AdminController` | `GET` | `/api/v1/admin/audit-logs` | `getAuditLogs` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-11** |
| 19 | `AppointmentController` | `POST` | `/api/v1/appointments` | `bookAppointment` | `hasAnyRole('PATIENT', 'ADMIN` | **UC-PAT-09** |
| 20 | `AppointmentController` | `GET` | `/api/v1/appointments/my` | `getMyAppointments` | `isAuthenticated()` | **UC-PAT-12** |
| 21 | `AppointmentController` | `PATCH` | `/api/v1/appointments/{id}/status` | `updateStatus` | `isAuthenticated()` | **UC-PAT-15, UC-DOC-10** |
| 22 | `AppointmentController` | `PATCH` | `/api/v1/appointments/{id}/reschedule` | `rescheduleAppointment` | `isAuthenticated()` | **UC-PAT-14** |
| 23 | `AppointmentController` | `POST` | `/api/v1/appointments/{id}/complete-clinical` | `completeClinical` | `hasRole('DOCTOR` | **UC-DOC-08** |
| 24 | `AppointmentController` | `GET` | `/api/v1/appointments/patient/{patientId}` | `getPatientHistory` | `hasAnyRole('DOCTOR', 'ADMIN')` | **UC-DOC-05** |
| 25 | `AppointmentController` | `POST` | `/api/v1/appointments/follow-up` | `createFollowUp` | `hasRole('DOCTOR')` | **UC-DOC-09** |
| 28 | `AuthController` | `POST` | `/api/v1/auth/login` | `login` | `PUBLIC / AUTH_DEFAULT` | **UC-COMM-01** |
| 29 | `AuthController` | `POST` | `/api/v1/auth/register` | `register` | `PUBLIC / AUTH_DEFAULT` | **UC-COMM-01, UC-COMM-06** |
| 30 | `AuthController` | `GET` | `/api/v1/auth/me` | `getCurrentUser` | `PUBLIC / AUTH_DEFAULT` | **UC-COMM-01** |
| 31 | `AuthController` | `POST` | `/api/v1/auth/logout` | `logout` | `PUBLIC / AUTH_DEFAULT` | **UC-COMM-02** |
| 32 | `AuthController` | `POST` | `/api/v1/auth/forgot-password` | `forgotPassword` | `PUBLIC / AUTH_DEFAULT` | **UC-COMM-05** |
| 33 | `AuthController` | `GET` | `/api/v1/auth/reset-password/validate` | `validateResetToken` | `PUBLIC / AUTH_DEFAULT` | **UC-COMM-05** |
| 34 | `AuthController` | `POST` | `/api/v1/auth/reset-password` | `resetPassword` | `PUBLIC / AUTH_DEFAULT` | **UC-COMM-03, UC-COMM-05** |
| 35 | `AuthController` | `POST` | `/api/v1/auth/verify-email` | `verifyEmail` | `PUBLIC / AUTH_DEFAULT` | **UC-COMM-06** |
| 36 | `AuthController` | `POST` | `/api/v1/auth/resend-verification` | `resendVerification` | `PUBLIC / AUTH_DEFAULT` | **UC-COMM-06** |
| 37 | `ClinicalOntologyController` | `GET` | `/api/v1/clinical/ontology/icd10` | `searchIcd10` | `hasAnyRole('DOCTOR', 'ADMIN')` | **UC-DOC-06** |
| 38 | `ClinicalOntologyController` | `GET` | `/api/v1/clinical/ontology/icd10/{code}` | `getIcd10ByCode` | `hasAnyRole('DOCTOR', 'ADMIN')` | **UC-DOC-06** |
| 39 | `ClinicalOntologyController` | `GET` | `/api/v1/clinical/ontology/lab-indicators` | `searchLabIndicators` | `hasAnyRole('DOCTOR', 'ADMIN')` | **UC-DOC-07** |
| 40 | `ClinicalOntologyController` | `GET` | `/api/v1/clinical/ontology/lab-indicators/{loincCode}` | `getLabIndicatorByLoinc` | `hasAnyRole('DOCTOR', 'ADMIN')` | **UC-DOC-07** |
| 41 | `DoctorController` | `GET` | `/api/v1/doctors` | `getDoctors` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-03** |
| 42 | `DoctorController` | `GET` | `/api/v1/doctors/{id}` | `getDoctorById` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-04** |
| 43 | `DoctorController` | `GET` | `/api/v1/doctors/{id}/slots` | `getDoctorSlots` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-04** |
| 44 | `DoctorController` | `PUT` | `/api/v1/doctors/me/profile` | `updateMyProfile` | `hasRole('DOCTOR` | **UC-DOC-12, UC-DOC-14** |
| 45 | `DoctorController` | `GET` | `/api/v1/doctors/me/stats` | `getMyStats` | `hasRole('DOCTOR` | **UC-DOC-01** |
| 46 | `DoctorController` | `GET` | `/api/v1/doctors/me/schedules` | `getMySchedules` | `hasRole('DOCTOR` | **UC-DOC-02** |
| 47 | `DoctorController` | `PUT` | `/api/v1/doctors/me/schedules` | `updateMySchedules` | `hasRole('DOCTOR` | **UC-DOC-02** |
| 48 | `DoctorController` | `GET` | `/api/v1/doctors/me/patients` | `getMyPatients` | `hasRole('DOCTOR')` | **UC-DOC-03** |
| 50 | `DoctorReviewController` | `POST` | `/api/v1/appointments/{id}/review` | `submitReview` | `hasRole('PATIENT')` | **UC-PAT-16** |
| 51 | `DoctorReviewController` | `GET` | `/api/v1/appointments/{id}/review` | `getAppointmentReview` | `isAuthenticated()` | **UC-PAT-16** |
| 52 | `DoctorReviewController` | `GET` | `/api/v1/doctors/{doctorId}/reviews` | `getDoctorReviews` | `permitAll()` | **UC-DOC-11** |
| 53 | `DoctorReviewController` | `GET` | `/api/v1/reviews/my` | `getMyReviews` | `hasRole('PATIENT')` | **UC-PAT-16** |
| 54 | `HealthController` | `GET` | `/` | `checkLiveness` | `permitAll()` | **UC-ADM-01** |
| 55 | `HealthController` | `GET` | `/ready` | `checkReadiness` | `permitAll()` | **UC-ADM-01** |
| 56 | `MedicalDocumentController` | `POST` | `/api/v1/documents/analyze` | `analyzeDocument` | `isAuthenticated()` | **UC-PAT-05** |
| 57 | `MedicalDocumentController` | `POST` | `/api/v1/documents/analyze-preview` | `analyzeDocumentPreview` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-05** |
| 58 | `MedicalDocumentController` | `GET` | `/api/v1/documents/my` | `getMyDocuments` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-06** |
| 59 | `MedicalDocumentController` | `GET` | `/api/v1/documents/patient/{patientId}` | `getPatientDocuments` | `PUBLIC / AUTH_DEFAULT` | **UC-DOC-05** |
| 60 | `MedicalDocumentController` | `GET` | `/api/v1/documents/quota` | `getUserQuota` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-08** |
| 61 | `MedicalDocumentController` | `POST` | `/api/v1/documents/quota/purchase` | `purchaseQuota` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-08** |
| 62 | `MedicalDocumentController` | `GET` | `/api/v1/documents/sample-random-pdf` | `downloadSampleRandomPdf` | `PUBLIC / AUTH_DEFAULT` | **UC-DOC-13** |
| 63 | `MedicalDocumentController` | `GET` | `/api/v1/documents/{id}/analysis` | `getDocumentAnalysis` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-06** |
| 64 | `MedicalDocumentController` | `GET` | `/api/v1/documents/{id}/signed-url` | `getSignedFileUrl` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-07** |
| 65 | `MedicalDocumentController` | `GET` | `/api/v1/documents/{id}/file` | `viewOrDownloadFile` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-07, UC-DOC-04** |
| 66 | `MedicalPiiController` | `POST` | `/api/v1/pii/deidentify` | `deidentifyText` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-18** |
| 67 | `NotificationController` | `GET` | `/api/v1/notifications/my` | `getMyNotifications` | `isAuthenticated()` | **UC-COMM-04, UC-PAT-09** |
| 68 | `NotificationController` | `GET` | `/api/v1/notifications/unread-count` | `getUnreadCount` | `isAuthenticated()` | **UC-COMM-04, UC-PAT-09** |
| 69 | `NotificationController` | `PATCH` | `/api/v1/notifications/{id}/read` | `markAsRead` | `isAuthenticated()` | **UC-COMM-04, UC-PAT-09** |
| 70 | `NotificationController` | `PATCH` | `/api/v1/notifications/read-all` | `markAllAsRead` | `isAuthenticated()` | **UC-COMM-04, UC-PAT-09** |
| 71 | `PatientProfileController` | `GET` | `/api/v1/patient/profile` | `getMyProfile` | `PUBLIC / AUTH_DEFAULT` | **UC-COMM-04** |
| 72 | `PatientProfileController` | `PUT` | `/api/v1/patient/profile` | `updateMyProfile` | `PUBLIC / AUTH_DEFAULT` | **UC-COMM-04** |
| 73 | `PatientProfileController` | `GET` | `/api/v1/patient/profile/by-user/{userId}` | `getProfileByUserId` | `hasAnyRole('DOCTOR', 'ADMIN` | **UC-DOC-05** |
| 74 | `PaymentController` | `POST` | `/api/v1/payments/checkout` | `createCheckout` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-10** |
| 75 | `PaymentController` | `POST` | `/api/v1/payments/verify` | `verifyPayment` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-10** |
| 76 | `PaymentController` | `POST` | `/api/v1/payments/webhook/stripe` | `handleStripeWebhook` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-10** |
| 77 | `PaymentController` | `GET` | `/api/v1/payments/history` | `getPaymentHistory` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-10** |
| 78 | `PaymentController` | `GET` | `/api/v1/payments/packages` | `getPricingPackages` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-08** |
| 79 | `PaymentController` | `GET` | `/api/v1/payments/transactions/{code}` | `getTransactionDetails` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-10** |
| 80 | `SpecialtyController` | `GET` | `/api/v1/specialties` | `getSpecialties` | `PUBLIC / AUTH_DEFAULT` | **UC-DOC-14, UC-ADM-08** |
| 81 | `SystemConfigController` | `GET` | `/api/v1/system/ai-mode` | `getAiModeStatus` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-03** |
| 82 | `SystemConfigController` | `POST` | `/api/v1/system/ai-mode/toggle` | `toggleAiMode` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-03** |
| 83 | `SystemConfigController` | `POST` | `/api/v1/system/ai-mode/sync-vectors` | `syncDoctorVectors` | `PUBLIC / AUTH_DEFAULT` | **UC-ADM-03, UC-ADM-04** |
| 84 | `TriageController` | `POST` | `/api/v1/triage/assess` | `assessSymptoms` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-01, UC-PAT-02** |
| 85 | `TriageController` | `GET` | `/api/v1/triage/history` | `getHistory` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-17** |
| 86 | `TriageController` | `GET` | `/api/v1/triage/search/semantic` | `searchDoctorsSemantic` | `PUBLIC / AUTH_DEFAULT` | **UC-PAT-03** |
| 87 | `TriageController` | `GET` | `/api/v1/triage/patient/{patientId}` | `getPatientTriageHistory` | `hasAnyRole('DOCTOR', 'ADMIN` | **UC-DOC-04, UC-DOC-05** |

---

## 6. Danh Mục Toàn Diện 31 Backend Services & 16 Repositories

### Danh Sách 31 Backend Services

| STT | Tên Dịch Vụ (Service Class) | Trách Nhiệm Cốt Lõi | Các Use Cases Phục Vụ |
| :---: | :--- | :--- | :--- |
| 1 | `AdminVettingService` | Thẩm định giấy phép hành nghề y (CCHN), phê duyệt và quản lý trạng thái xác thực bác sĩ | **UC-ADM-01, UC-ADM-05** |
| 2 | `AiUsageAnalyticsService` | Theo dõi thống kê tiêu thụ token AI và tính toán chi phí FinOps theo USD / VNĐ | **UC-ADM-02** |
| 3 | `AppointmentRefundService` | Tính toán và thực thi chính sách hoàn tiền tự động nhiều cấp độ khi hủy lịch khám | **UC-PAT-15, UC-DOC-10, UC-ADM-09** |
| 4 | `AppointmentService` | Quản lý vòng đời lịch khám, chống Race Condition, cấp số STT và kết thúc ca khám lâm sàng | **UC-PAT-09..15, UC-DOC-03, UC-DOC-08..10, UC-ADM-09** |
| 5 | `AuthService` | Xác thực kép JWT + Cookie, đăng ký, đăng nhập SSO Google, đổi và đặt lại mật khẩu | **UC-COMM-01..03, UC-COMM-05..06, UC-ADM-07** |
| 6 | `ClinicalOntologyService` | Tra cứu bản thể luận y tế WHO ICD-10 (QĐ 7603) và chỉ số xét nghiệm LOINC (QĐ 3280) | **UC-PAT-01, UC-PAT-06, UC-DOC-06, UC-DOC-07** |
| 7 | `ClinicalQueryDefenseEngine` | Phòng thủ 5 cấp: Chặn 115 cờ đỏ cấp cứu, teen-code slang, NegEx phủ định và OOD chatter | **UC-PAT-01, UC-PAT-02** |
| 8 | `ClinicalRagService` | Điều phối RAG lâm sàng, Hedged Requests đa mô hình AI (Gemini, OpenRouter, Local Fallback) | **UC-PAT-01** |
| 9 | `DoctorReviewService` | Quản lý đánh giá sao và nhận xét của bệnh nhân, tính điểm tín nhiệm bác sĩ | **UC-PAT-16, UC-DOC-11** |
| 10 | `DoctorSemanticSearchService` | Tìm kiếm bác sĩ bằng vector ngữ nghĩa 1536 chiều pgvector HNSW và xếp hạng WHRF | **UC-PAT-03, UC-ADM-03** |
| 11 | `DoctorService` | Quản lý hồ sơ bác sĩ, cấu hình khung giờ khám, điều phối hàng đợi và đồng bộ vector | **UC-PAT-03..04, UC-DOC-01..03, UC-DOC-12..14, UC-ADM-04..08** |
| 12 | `EmailVerificationGuard` | Rào chắn kiểm tra trạng thái kích hoạt tài khoản email trước khi đặt lịch hoặc thanh toán | **UC-COMM-06, UC-PAT-09** |
| 13 | `EmbeddingService` | Tạo vector nhúng 1536 chiều từ mô hình OpenAI text-embedding-3-small hoặc Fallback | **UC-PAT-03, UC-DOC-12, UC-ADM-03, UC-ADM-04** |
| 14 | `MeddiesPdfGeneratorService` | Xuất phiếu khám bệnh và đơn thuốc điện tử ra định dạng PDF chuẩn Meddies | **UC-DOC-13** |
| 15 | `MedicalDocumentAnalysisService` | Bóc tách OCR đa phương thức phiếu xét nghiệm, trích xuất biomarkers và tóm tắt AI | **UC-PAT-05, UC-PAT-06, UC-PAT-08** |
| 16 | `MedicalDocumentFileAccessService` | Kiểm soát truy cập tệp y tế và cấp Signed URL ngắn hạn 15 phút từ MinIO S3 | **UC-PAT-07, UC-DOC-04** |
| 17 | `MedicalDocumentValidator` | Kiểm tra tính hợp lệ của tệp y tế (PDF/ảnh, dung lượng <= 10MB, định dạng cho phép) | **UC-PAT-05** |
| 18 | `MedicalPiiService` | Khử định danh PII y tế (CCCD, SĐT, tên) theo Nghị định 13/2023/NĐ-CP và HIPAA | **UC-PAT-18** |
| 19 | `NotificationService` | Gửi và quản lý thông báo nội bộ thời gian thực cho người dùng trong toàn viện | **UC-COMM-04, UC-PAT-09..15, UC-DOC-03, UC-DOC-08..10, UC-ADM-05** |
| 20 | `PatientAccessGuard` | Rào chắn kiểm soát quyền truy cập hồ sơ bệnh án theo quan hệ điều trị và ghi nhật ký IDOR | **UC-PAT-07, UC-DOC-04..05, UC-ADM-11** |
| 21 | `PatientProfileService` | Quản lý hồ sơ y tế căn cước bệnh nhân, nhóm máu, tiền sử bệnh và cảnh báo dị ứng | **UC-COMM-04, UC-DOC-05** |
| 22 | `PaymentService` | Khởi tạo thanh toán VietQR / Stripe Sandbox, xác thực webhook và quản trị giao dịch | **UC-PAT-08, UC-PAT-10** |
| 23 | `PdfExtractionService` | Trích xuất văn bản thô từ tệp PDF bằng Apache PDFBox phục vụ pipeline OCR | **UC-PAT-05** |
| 24 | `RedFlagService` | Bộ quy tắc nhận diện nhanh 115 cờ đỏ cấp cứu y tế để chuyển hướng khẩn cấp | **UC-PAT-01, UC-PAT-02** |
| 25 | `SecurityRateLimiterService` | Chống tấn công Brute-force và khóa tài khoản người dùng sau 5 lần thất bại | **UC-COMM-01, UC-COMM-05..06, UC-ADM-07** |
| 26 | `StorageService` | Giao diện trừu tượng hóa dịch vụ lưu trữ tệp tin y tế | **UC-PAT-05** |
| 27 | `MinioStorageService` | Hiện thực hóa lưu trữ tệp y tế trên MinIO S3 Private Storage Bucket S3-compatible | **UC-PAT-05, UC-PAT-07** |
| 28 | `ClinicalKnowledgeRagService` | Đồng bộ **189 vector chunks** (`V31`: 120 WHO ICD-10 / 45 LOINC / 24 BYT) và truy xuất Strict Vector-RAG | **UC-PAT-01, UC-PAT-05, UC-ONT-01** |
| 29 | `TriageRateLimiterService` | Giới hạn tần suất gọi AI phân luồng triệu chứng tránh cạn kiệt tài nguyên | **UC-PAT-01** |
| 30 | `TriageService` | Quản lý phiên hội thoại phân luồng triệu chứng và xuất báo cáo lâm sàng SBAR | **UC-PAT-01, UC-PAT-17, UC-DOC-04, UC-ADM-10** |
| 31 | `TwoLayerCacheService` | Bộ đệm 2 lớp: L1 In-Memory Caffeine (<1ms) + L2 Redis Distributed (1-3ms) kèm XFetch | **UC-PAT-03..04, UC-PAT-16, UC-DOC-06..07, UC-DOC-12, UC-ADM-01..08** |
| 32 | `ConsultationService` | Phòng khám Telehealth WebRTC/STOMP chat, khóa thanh toán và chuyển trạng thái trực tuyến | **UC-PAT-11, UC-DOC-08** |
| 33 | `ClinicalSafetyGuardrailService` | Hậu kiểm an toàn lâm sàng Zero-Prescription chặn kê đơn/kháng sinh trong phản hồi AI | **UC-PAT-01, UC-PAT-05** |

### Danh Sách 18 Spring Data Repositories (16 Core + 2 Bổ Sung V26/V29)

| STT | Tên Repository | Thực Thể Quản Lý (Entity) | Các Phương Thức Truy Vấn Tiêu Biểu |
| :---: | :--- | :--- | :--- |
| 1 | `AiTokenUsageRepository` | `AiTokenUsage` | `findByUserId, calculateTotalCostInPeriod, getUsageSummaryByModel` |
| 2 | `AppointmentRepository` | `Appointment` | `findByPatientId, findByDoctorIdAndDate, existsSlotConflict, updateStatus` |
| 3 | `AuditLogRepository` | `AuditLog` | `findByActorUserId, findByActionType, findAllPagedWithFilters` |
| 4 | `DoctorProfileRepository` | `DoctorProfile` | `findVerifiedDoctorsHnswVector, findPendingDoctors, findByUserId` |
| 5 | `DoctorReviewRepository` | `DoctorReview` | `findByDoctorId, findByAppointmentId, calculateAverageRatingByDoctor` |
| 6 | `DoctorScheduleSlotRepository` | `DoctorScheduleSlot` | `findByDoctorIdAndDayOfWeek, findActiveSlotsByDoctor` |
| 7 | `DocumentAnalysisRepository` | `DocumentAnalysis` | `findByDocumentId, findByDocumentSha256Hash` |
| 8 | `EmailVerificationTokenRepository` | `EmailVerificationToken` | `findByTokenHash, deleteExpiredTokens` |
| 9 | `MedicalDocumentRepository` | `MedicalDocument` | `findByPatientId, findByIdAndPatientId, findBySha256Hash` |
| 10 | `NotificationRepository` | `Notification` | `findByUserIdAndIsReadFalse, markAllAsReadByUserId` |
| 11 | `PasswordResetTokenRepository` | `PasswordResetToken` | `findByTokenHash, deleteExpiredTokens` |
| 12 | `PatientProfileRepository` | `PatientProfile` | `findByUserId, existsByCccdNumber` |
| 13 | `PaymentTransactionRepository` | `PaymentTransaction` | `findByTransactionCode, findByUserId, findByAppointmentId` |
| 14 | `SpecialtyRepository` | `Specialty` | `findAllActive, findByNameContainingIgnoreCase, findByCode` |
| 15 | `TriageSessionRepository` | `TriageSession` | `findByUserIdOrderByCreatedAtDesc, findEmergentSessions` |
| 16 | `UserRepository` | `User` | `findByEmail, existsByEmail, findByGoogleId, findByRole` |

---

## 7. Danh Mục Toàn Diện 22 Trang Giao Diện Frontend React & Điều Hướng Tuyến

Toàn bộ 22 trang giao diện được tổ chức theo kiến trúc phân vùng vai trò bảo vệ (`ProtectedRoute`) và tối ưu hóa tải trang qua `lazy()` / `Suspense`:

| STT | Đường Dẫn Tuyến (Route Path) | Tệp Giao Diện (Page Component) | Bố Cục (Layout) | Phân Quyền (Allowed Roles) | Chức Năng Chính | Use Case Phục Vụ |
| :---: | :--- | :--- | :--- | :--- | :--- | :---: |
| 1 | `/` | `LandingPage.tsx` | Public | `Khách vãng lai` | Trang chủ y tế số, mô phỏng EKG Canvas, Live Triage Simulator | **UC-PAT-01, UC-COMM-01** |
| 2 | `/landing` | `LandingPage.tsx` | Public | `Khách vãng lai` | Bí danh trang chủ (Alias) | **UC-PAT-01, UC-COMM-01** |
| 3 | `/login` | `LoginPage.tsx` | AuthCard | `Khách vãng lai` | Đăng nhập với Email/Password hoặc Google OAuth2 SSO | **UC-COMM-01** |
| 4 | `/forgot-password` | `ForgotPasswordPage.tsx` | AuthCard | `Khách vãng lai` | Yêu cầu gửi liên kết đặt lại mật khẩu bảo mật | **UC-COMM-05** |
| 5 | `/reset-password` | `ResetPasswordPage.tsx` | AuthCard | `Khách vãng lai` | Xác thực token hash SHA-256 và nhập mật khẩu mới | **UC-COMM-03, UC-COMM-05** |
| 6 | `/verify-email` | `VerifyEmailPage.tsx` | AuthCard | `Khách vãng lai` | Xác minh tài khoản email qua liên kết kích hoạt | **UC-COMM-06** |
| 7 | `/oauth2/callback` | `OAuth2CallbackPage.tsx` | Public | `Khách vãng lai` | Tiếp nhận redirect Google OAuth2 và trích xuất token | **UC-COMM-01** |
| 8 | `/payment/success` | `PaymentSuccessPage.tsx` | PatientLayout | `Bệnh nhân` | Biên nhận thanh toán thành công và đối soát mã giao dịch | **UC-PAT-10** |
| 9 | `/admin` | `AdminDashboard.tsx` | AdminLayout | `ADMIN` | Tổng quan vận hành toàn viện, FinOps AI Token, KPIs & AI Switcher | **UC-ADM-01..03** |
| 10 | `/admin/appointments` | `AppointmentSupervisionPage.tsx` | AdminLayout | `ADMIN` | Giám sát lịch khám bệnh viện, can thiệp hủy cưỡng chế & hoàn tiền | **UC-ADM-09, UC-PAT-13** |
| 11 | `/admin/triage` | `TriageSupervisionPage.tsx` | AdminLayout | `ADMIN` | Giám sát an toàn lâm sàng các phiên phân luồng AI & SBAR | **UC-ADM-10** |
| 12 | `/admin/doctors` | `DoctorManagementPage.tsx` | AdminLayout | `ADMIN` | Quản lý danh sách bác sĩ, phân trang offset, đồng bộ vector | **UC-ADM-04, UC-ADM-06** |
| 13 | `/admin/doctors (Vetting)` | `DoctorVettingPage.tsx` | AdminLayout | `ADMIN` | Thẩm định chứng chỉ CCHN, xem bằng chứng và phê duyệt | **UC-ADM-05** |
| 14 | `/admin/users` | `UserManagementPage.tsx` | AdminLayout | `ADMIN` | Quản lý tài khoản người dùng, đổi quyền RBAC, khóa tài khoản | **UC-ADM-07** |
| 15 | `/admin/specialties` | `SpecialtyManagementPage.tsx` | AdminLayout | `ADMIN` | Danh mục chuyên khoa y tế và phân loại bệnh viện | **UC-ADM-08** |
| 16 | `/admin/audit-logs` | `AuditLogPage.tsx` | AdminLayout | `ADMIN` | Nhật ký kiểm toán an ninh, phát hiện truy cập trái phép IDOR | **UC-ADM-11** |
| 17 | `/doctor` | `DoctorDashboard.tsx` | DoctorLayout | `DOCTOR` | Bàn làm việc lâm sàng, hàng đợi bệnh nhân, gọi khám theo STT | **UC-DOC-01, 03, 04, 06..10, 13** |
| 18 | `/doctor/patients` | `DoctorPatientRecordsPage.tsx` | DoctorLayout | `DOCTOR` | Tra cứu hồ sơ bệnh án dài hạn theo quan hệ điều trị | **UC-DOC-04, UC-DOC-05, UC-COMM-04** |
| 19 | `/doctor/profile` | `DoctorProfilePage.tsx` | DoctorLayout | `DOCTOR` | Hồ sơ chuyên môn bác sĩ, cấu hình khung giờ khám & đánh giá | **UC-DOC-02, 11, 12, 14, UC-COMM-03** |
| 20 | `/patient` | `PatientDashboard.tsx` | PatientLayout | `PATIENT` | Hộ chiếu y tế, lịch hẹn khám, phiếu khám STT và quản lý hồ sơ | **UC-COMM-04, UC-PAT-09, 11..16** |
| 21 | `/patient/triage` | `SymptomTriagePage.tsx` | PatientLayout | `PATIENT` | Trợ lý phân luồng triệu chứng AI, phòng thủ cờ đỏ & xuất SBAR | **UC-PAT-01, UC-PAT-02, UC-PAT-17** |
| 22 | `/patient/documents` | `DocumentSummarizerPage.tsx` | PatientLayout | `PATIENT` | Tải lên & giải nghĩa hồ sơ cận lâm sàng, nạp lượt phân tích | **UC-PAT-05..08, UC-PAT-10, UC-PAT-18** |
| 23 | `/patient/doctors` | `DoctorSearchPage.tsx` | PatientLayout | `PATIENT` | Tìm kiếm bác sĩ bằng AI pgvector HNSW và đặt lịch trực tiếp | **UC-PAT-03, UC-PAT-04, UC-PAT-09** |

---

## 8. Bản Đồ Bộ Kiểm Thử Chất Lượng (51 Lớp Test, 513 Unit Tests 100% PASS)

Hệ thống duy trì bộ kiểm thử tự động toàn diện gồm **51 lớp test thực tế** trên nhánh `master` đạt tỷ lệ vượt qua **100% (513/513 tests pass, N=271 · A=146 · B=96, `mvn -f backend/pom.xml clean test`, đồng bộ 1:1 với `report_5/Report5_Unit_Test.xlsx` v3.3)**:

| STT | Lớp Kiểm Thử (Test Class) | Gói Java (Package) | Số Lượng Tests | Phân Vùng Chức Năng & Thuật Toán Được Kiểm Thử |
| :---: | :--- | :--- | :---: | :--- |
| 1 | `AdminVettingServiceTest.java` | `com.mediassist.service` | **28 tests** | Thẩm định CCHN bác sĩ (Flyway V25), phê duyệt đồng bộ HNSW, từ chối kèm lý do, cấp Signed URL MinIO S3 (`MINIO_SIGNED`), `REVISE` & ghi audit `ADMIN_VIEW_DOCTOR_LICENSE` |
| 2 | `AiModelRouterTest.java` | `com.mediassist.ai` | **7 tests** | Định tuyến 3 tầng (`Gemini 3 Flash Preview` $\rightarrow$ `OpenRouter` $\rightarrow$ Fallback Offline) & Hedged Failover |
| 3 | `AiUsageAnalyticsServiceTest.java` | `com.mediassist` | **9 tests** | Tính toán FinOps tiêu thụ token AI (`ai_token_usage`), chi phí USD/VNĐ, lọc theo khoảng ngày & thống kê tiết kiệm cache |
| 4 | `AppointmentMailPrivacyTest.java` | `com.mediassist.mail` | **4 tests** | Đảm bảo email đặt/hủy lịch tuyệt đối không rò rỉ dữ liệu lâm sàng nhạy cảm |
| 5 | `AppointmentRefundServiceTest.java` | `com.mediassist.service` | **4 tests** | Hoàn tiền tự động phân tầng ($\ge 24\text{h}$ `100%`, `2-24h` `80%`, $< 2\text{h}$ `0%`; Bác sĩ hủy luôn `100%`) |
| 6 | `AppointmentServiceTest.java` | `com.mediassist` | **32 tests** | Vòng đời 4 trạng thái V37, chống race condition (`REPEATABLE_READ` + `idx_appointment_unique_active_slot`), hoàn tất khám ICD-10 & sự kiện hủy hoàn tiền `100%/80%/0%` |
| 7 | `AuthControllerPasswordResetTest.java` | `com.mediassist.controller` | **5 tests** | Endpoint `/forgot-password` chống user enumeration, chuẩn hóa email và rate-limit `429` theo IP |
| 8 | `AuthServiceDoctorRegistrationTest.java` | `com.mediassist.service` | **7 tests** | Đăng ký multipart bác sĩ kèm avatar & chứng chỉ CCHN lên MinIO S3, gộp GPS, xác nhận `PENDING` và từ chối định dạng file không hợp lệ |
| 9 | `AuthServiceEmailVerificationTest.java` | `com.mediassist.service` | **19 tests** | Xác minh token email SHA-256 (V22), rào chắn chặn tài khoản chưa kích hoạt, rate-limit gửi lại OTP và đăng ký 2 bước |
| 10 | `AuthServicePasswordResetTest.java` | `com.mediassist.service` | **10 tests** | Quy trình quên mật khẩu, sinh token hash SHA-256 (V21), chống replay token và từ chối mật khẩu yếu |
| 11 | `ClientRequestInfoTest.java` | `com.mediassist.common` | **2 tests** | Trích xuất IP client sau reverse proxy (`X-Forwarded-For`) cho Rate Limiter & Audit Log |
| 12 | `ClinicalKnowledgeRagServiceTest.java` | `com.mediassist.service` | **11 tests** | Đồng bộ `189` vector chunks (`V31`: 120 ICD-10 + 45 LOINC + 24 BYT), truy xuất lai Strict Vector-RAG, tự động tái nhúng & thống kê ontology |
| 13 | `ClinicalOntologyControllerTest.java` | `com.mediassist.controller` | **6 tests** | Kiểm thử HTTP endpoints WHO ICD-10 & LOINC trên `/api/v1/clinical/ontology/*` và phân quyền `DOCTOR`/`ADMIN` (`401/403/200`) |
| 14 | `ClinicalOntologyServiceTest.java` | `com.mediassist.service` | **9 tests** | Tra cứu 120 ICD-10 (QĐ 7603/BYT) & 45 LOINC (`23` ngưỡng nguy kịch, QĐ 3280/BYT) qua Caffeine L1 |
| 15 | `ClinicalQueryDefenseEngineTest.java` | `com.mediassist.service` | **9 tests** | Phòng thủ 5 cấp: teen-code slang, NegEx phủ định tiếng Việt, lọc ngoài miền và 115 cờ đỏ cấp cứu |
| 16 | `ClinicalRagServiceTest.java` | `com.mediassist.service` | **12 tests** | Điều phối Strict Vector-RAG cho Symptom Triage & Document Scan (`isMedicalRelated`, `ZERO-PRESCRIPTION`, Offline Top-1 KB fallback & bảng LOINC) |
| 17 | `ClinicalSafetyGuardrailServiceTest.java` | `com.mediassist.service` | **10 tests** | Hậu kiểm Zero-Prescription (`sanitizePatientAdvice` & `sanitizeDocumentAdvice`) chặn kê thuốc/kháng sinh mà không chặn nhầm đơn vị xét nghiệm |
| 18 | `ConsultationControllerTest.java` | `com.mediassist.controller` | **4 tests** | REST & STOMP WebSocket `/consultations/{id}` cho WebRTC video call room và chat trực tuyến |
| 19 | `ConsultationServiceTest.java` | `com.mediassist.service` | **11 tests** | Khóa thanh toán Telehealth trước khi vào phòng online, kiểm quyền Bác sĩ bắt đầu ca khám & WebRTC signal relay |
| 20 | `DoctorDisplayUtilsTest.java` | `com.mediassist.util` | **4 tests** | Chuẩn hóa hiển thị học hàm/học vị bác sĩ (`BS.CKI`, `PGS.TS.BS`), tránh lặp tiền tố |
| 21 | `DoctorReviewServiceTest.java` | `com.mediassist` | **7 tests** | Gửi đánh giá sao, tính trung bình xếp hạng và ngăn chặn đánh giá trùng lặp |
| 22 | `DoctorScheduleManagementTest.java` | `com.mediassist.service` | **7 tests** | Ca trực hàng tuần, lịch ngoại lệ `schedule_exceptions`, buffer giữa ca và cảnh báo xung đột đặt lịch |
| 23 | `DoctorSemanticSearchServiceTest.java` | `com.mediassist` | **27 tests** | Tìm kiếm pgvector HNSW 1536-d, WHRF SOTA, GPS proximity V30, NegEx & incremental vector boot sync |
| 24 | `DoctorServiceScheduleTest.java` | `com.mediassist.service` | **6 tests** | Khởi tạo lịch trực mặc định, phát hiện ngày nghỉ xung đột và bảo toàn cấu hình lịch khám khi bác sĩ lưu thiết lập |
| 25 | `DoctorServiceTest.java` | `com.mediassist` | **17 tests** | Quản trị danh bạ bác sĩ, Schedule V2 slots, KPIs & MinIO Signed URL (`MINIO_SIGNED`) |
| 26 | `EmailServiceTest.java` | `com.mediassist.mail` | **6 tests** | Gửi email xác thực, đặt lại mật khẩu và biên lai lịch khám qua JavaMailSender |
| 27 | `EmbeddingServiceTest.java` | `com.mediassist` | **7 tests** | Sinh vector nhúng 1536 chiều `text-embedding-3-small` và fallback cục bộ FNV-1a khi ngoại tuyến |
| 28 | `MailNotificationListenerTest.java` | `com.mediassist.mail` | **10 tests** | Bắt sự kiện nghiệp vụ bất đồng bộ để điều phối gửi email đặt/hủy/hoàn tiền/thẩm định |
| 29 | `MailTransactionPhaseTest.java` | `com.mediassist.mail` | **3 tests** | Đảm bảo email chỉ phát hành sau khi transaction DB commit thành công (`AFTER_COMMIT`) |
| 30 | `MeddiesPdfGeneratorServiceTest.java` | `com.mediassist` | **5 tests** | Tạo tệp PDF phiếu xét nghiệm mẫu chuẩn Unicode tiếng Việt |
| 31 | `MedicalDocumentAnalysisServiceTest.java` | `com.mediassist` | **41 tests** | Pipeline bóc tách OCR đa phương thức, chống trùng lặp SHA-256, bảo toàn 5-arg LOINC khi KB rỗng, cổng phi y tế & hậu kiểm Zero-Rx |
| 32 | `MedicalDocumentFileAccessServiceTest.java` | `com.mediassist.service` | **11 tests** | Kiểm tra quyền truy cập tệp y tế & cấp Signed URL ngắn hạn 15 phút từ MinIO Private Bucket |
| 33 | `MedicalDocumentFileEndpointTest.java` | `com.mediassist.controller` | **7 tests** | Kiểm thử HTTP `/documents/{id}/file` stream tệp an toàn và `Content-Disposition` |
| 34 | `MedicalDocumentValidatorTest.java` | `com.mediassist` | **5 tests** | Kiểm tra magic bytes, MIME type (`PDF/PNG/JPEG`) và giới hạn dung lượng $\le 10\text{ MB}$ |
| 35 | `MedicalPiiServiceTest.java` | `com.mediassist` | **4 tests** | Khử định danh 6 trường PII (Họ tên, CCCD, BHYT, SĐT, địa chỉ, ngày sinh) và khôi phục an toàn |
| 36 | `MinioStorageServiceTest.java` | `com.mediassist.service` | **17 tests** | Tương tác MinIO S3 PRIVATE Bucket, upload/delete/stream object key, lọc `..`, tạo Presigned URL TTL 900s & chống path traversal |
| 37 | `NotificationServiceTest.java` | `com.mediassist` | **4 tests** | Tạo thông báo trong ứng dụng, đếm số chưa đọc và đánh dấu đã đọc |
| 38 | `OAuth2SecurityTest.java` | `com.mediassist` | **15 tests** | Xác thực Google OAuth2/OIDC SSO, liên kết `google_id`, cookie `HttpOnly` & kiểm tra migration V8 |
| 39 | `PatientAccessGuardTest.java` | `com.mediassist.service` | **7 tests** | Rào chắn kiểm soát quyền xem hồ sơ bệnh án theo quan hệ điều trị & chặn BOLA/IDOR |
| 40 | `PatientClinicalContextBuilderTest.java` | `com.mediassist.service` | **5 tests** | Tổng hợp bối cảnh lâm sàng dọc (bệnh nền, dị ứng thuốc, xét nghiệm bất thường) cho AI Triage |
| 41 | `PatientProfileServiceTest.java` | `com.mediassist` | **4 tests** | Cập nhật căn cước y tế bệnh nhân, nhóm máu, tiền sử dị ứng & đồng bộ thông tin |
| 42 | `PatientRecordAccessControllerTest.java` | `com.mediassist.controller` | **8 tests** | Kiểm thử tích hợp HTTP `200`/`403` các endpoint truy cập hồ sơ bệnh án & Triage của bác sĩ và admin |
| 43 | `PaymentServiceTest.java` | `com.mediassist.service` | **17 tests** | Tạo thanh toán VietQR / Stripe, webhook idempotency, kiểm tra quyền giao dịch & hủy đơn |
| 44 | `RedFlagServiceTest.java` | `com.mediassist` | **10 tests** | Nhận diện nhanh từ khóa cấp cứu, NegEx phủ định & kích hoạt chỉ thị cấp cứu 115 lập tức |
| 45 | `SecurityHardeningTest.java` | `com.mediassist` | **10 tests** | Bảo mật tài khoản, khóa brute-force sau 5 lần sai, rate-limit và bộ lọc JWT Filter |
| 46 | `SecurityRateLimiterEmailFlowTest.java` | `com.mediassist.service` | **3 tests** | Giới hạn tần suất yêu cầu đặt lại mật khẩu theo IP và khóa hash email |
| 47 | `StorageControllerTest.java` | `com.mediassist.controller` | **10 tests** | Upload tệp lên MinIO S3 `/api/v1/storage/upload` và phục vụ tệp có kiểm quyền |
| 48 | `StripePaymentGatewayTest.java` | `com.mediassist.payment` | **8 tests** | Stripe Checkout zero-decimal VND, từ chối số tiền thấp, xác thực chữ ký HMAC webhook & hoàn tiền SDK |
| 49 | `SystemConfigControllerTest.java` | `com.mediassist.controller` | **3 tests** | Bật/tắt chế độ AI Engine (`ONLINE`/`OFFLINE`) và kích hoạt đồng bộ vector bác sĩ |
| 50 | `TriageServiceTest.java` | `com.mediassist` | **22 tests** | Phân luồng triệu chứng Strict Vector-RAG, Offline Top-1 DB fallback, lọc ngoài miền (`isMedical=false`), Zero-Rx & không lộ `evidenceSources` |
| 51 | `TwoLayerCacheServiceTest.java` | `com.mediassist` | **4 tests** | Bộ đệm Caffeine L1 + Redis L2 và thuật toán chống bão tuyết `XFetch` |
---

## 9. Cẩm Nang Lệnh Vận Hành Nhanh (Fast Operations Cheatsheet)

```bash
# 1. Kiểm tra toàn bộ Unit Tests sạch phía Backend (51 Test Classes / 513 Tests)
mvn -f backend/pom.xml clean test

# 2. Kiểm tra biên dịch & 0 lỗi TypeScript phía Frontend (2,355 modules, VITE_USE_MOCK=false)
npm --prefix frontend run build

# 3. Biên dịch lại toàn bộ hồ sơ báo cáo luận văn (docs-bundle)
python3 scripts/compile_docs_bundle.py

# 4. Khởi động môi trường kiểm thử tích hợp (Docker Compose: Postgres + Redis + MinIO)
docker compose up -d postgres redis minio

# 5. Xem trạng thái dịch vụ kiểm toán và giám sát
curl http://localhost:5001/api/v1/health/ready
```
