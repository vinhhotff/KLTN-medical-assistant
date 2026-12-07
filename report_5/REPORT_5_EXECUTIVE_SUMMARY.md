# BẢN TÓM TẮT QUẢN TRỊ REPORT 5 (EXECUTIVE SUMMARY)
## Đồ Án Tốt Nghiệp: MediAssist-AI (FPTU-KLTN-2026-MEDIASSIST)
### Báo Cáo Kiểm Thử Phần Mềm & Đảm Bảo Chất Lượng (Software Test Report - IEEE 829 / ISO 29119)

---

### 🌟 1. TỔNG QUAN KẾT QUẢ KIỂM THỬ THỰC TẾ (DATA-DRIVEN TESTING EVIDENCE)

Báo cáo **Report 5 (STR – Software Test Documentation & Verification Report)** cung cấp toàn bộ bằng chứng thực nghiệm, dữ liệu kiểm thử định lượng và ảnh chụp bằng chứng màn hình (Screenshot Evidence) của hệ thống MediAssist-AI theo chuẩn mực quốc tế **IEEE Std 829-2008** và **ISO/IEC/IEEE 29119**:

| Hạng Mục Đảm Bảo Chất Lượng | Công Cụ & Môi Trường Đo Đạc | Kết Quả Thực Nghiệm Đạt Được | Bằng Chứng Xác Minh (Evidence) |
| :--- | :--- | :--- | :---: |
| **Backend Automated Tests** | Maven Clean Test (`JUnit 5 + Mockito + AssertJ`) | **457 / 457 Tests PASS (100%)** qua **48 Test Classes** (`N=231, A=144, B=82`, suite `20.221s`, clean `35.798s`) | [Hình 1.2: Terminal Log](#hinh-12) & [Hình 1.3: Surefire HTML](#hinh-13) |
| **Frontend Strict Build** | TypeScript Compiler (`tsc`) & Vite 6.2.0 Bundler | **2,357 modules compiled (0 Error TypeScript, 9.67s)** | [Hình 1.4: Frontend Build](#hinh-14) |
| **Playwright Chromium E2E** | `npx playwright test --project=chromium` | **74 passed, 0 failed** (`32` UX screenshot-audit specs skipped) | `frontend/e2e/*.spec.ts` |
| **Kiểm thử Chịu tải cao** | k6 Stress Suite (500 Virtual Users đồng thời) | **196,532 requests, 6,447 req/s, Tỷ lệ lỗi 0.00%** (P95 3.89ms, RAM 330MB) | [Hình 1.5: k6 Stress Test](#hinh-15) |
| **Bộ đệm 2 tầng chống sập** | k6 Cache Benchmark (50 VUs, 83,737 reqs) | **95.03% Hit Rate, L1 Caffeine: 1.80ms vs L2 Redis: 7.50ms** | [Hình 1.6: k6 Cache Benchmark](#hinh-16) |
| **Neural HNSW Search & RAG** | **2,355 ca phân tầng** từ 150,000 ca Meddies (`ef_search=100`) | **V31 KB Recall@5: 57.62% (Top-1: 28.79%)**, **Doctors Recall@5: 42.08%**, **2.87ms** | `scripts/meddies_pipeline/benchmark_hnsw.py` |
| **Bảo vệ rò rỉ dữ liệu PII** | 100 tài liệu bệnh viện từ `Meddies/meddies-pii` | **82.72% Precision toàn diện** theo Nghị định 13/2023/NĐ-CP | `MedicalPiiServiceTest` (4 tests) |
| **Thâm nhập an ninh BOLA** | Kiến trúc phân quyền quan hệ điều trị (`Guard` + `Controller`) | **15 / 15 Ca BOLA/IDOR (HTTP 403 Forbidden)** vượt qua 100% | `PatientAccessGuardTest` (7) + `PatientRecordAccessControllerTest` (8) |
| **Xử lý sự cố phần mềm** | Nhật ký khiếm khuyết (Defect Log BE-1 – BE-16) | **16 / 16 Khiếm khuyết đã được vá dứt điểm 100%** | Defect Log (Mục 6 Report 5) |

---

### 📸 BẰNG CHỨNG HÌNH ẢNH THỰC TẾ (VISUAL TEST EVIDENCE)

<a id="hinh-11"></a>
![Backend Health Readiness Probe](images/test_evidence/backend_health_ready.png)
*Hình 1.1: Trạng thái sẵn sàng (Readiness Probe `GET /api/v1/health/ready`) xác nhận kết nối trực tiếp tới PostgreSQL 16 pgvector (`"database":"UP"`), Redis 7 (`"redis":"UP"`) và Two-Layer Cache L1 Caffeine (`"twoLayerCache":"UP"`).*

<a id="hinh-12"></a>
![Maven Surefire Execution Result](images/test_evidence/unit_test_mvn_success.png)
*Hình 1.2: Bằng chứng thực thi `mvn test` với 100% Unit & Slice Integration Tests vượt qua hoàn hảo (0 Failures, 0 Errors, 0 Skipped; suite hiện hành đã mở rộng lên **48 Classes / 457 Tests** trên lần chạy `mvn clean test`).*

<a id="hinh-13"></a>
![Maven Surefire HTML Report Overview](images/test_evidence/surefire_report_overview.png)
*Hình 1.3: Báo cáo Maven Surefire HTML Report thống kê chi tiết toàn bộ Test Classes và Test Cases đạt tỷ lệ thành công 100% không khiếm khuyết.*

<a id="hinh-14"></a>
![Frontend Production Build & Strict TypeCheck](images/test_evidence/frontend_build_success.png)
*Hình 1.4: Bằng chứng đóng gói Frontend `npm run build` sạch 0 lỗi TypeScript strict (phiên bản hiện hành biên dịch **2,357 modules** trong **9.67s**).*

<a id="hinh-15"></a>
![k6 High-Load Stress Test 500 VUs Execution](images/test_evidence/k6_500vu_high_load_test.png)
*Hình 1.5: Bằng chứng thực nghiệm đo đạc tải cao k6 với 500 Virtual Users đồng thời đạt thông lượng 6,447 yêu cầu/giây, xử lý thành công 196,532 requests với 0.00% lỗi và bộ nhớ RAM máy chủ chỉ tiêu thụ ~330 MB.*

<a id="hinh-16"></a>
![Two-Layer Cache Benchmark k6 Result](images/test_evidence/k6_cache_benchmark.png)
*Hình 1.6: Bằng chứng kiểm chuẩn hiệu năng Two-Layer Cache với k6: L1 Caffeine đạt độ trễ 1.80ms, tỷ lệ trúng cache đạt 95.03%, triệt tiêu 95% áp lực truy vấn trực tiếp vào đĩa cứng PostgreSQL.*

---

### 🏛️ 2. PHÂN BỔ 457 BÀI KIỂM THỬ (48 TEST CLASSES) TRÊN 8 MIỀN NGHIỆP VỤ LÂM SÀNG

```
                           [457 TESTS / 48 CLASSES AUTOMATED SUITE]
                                              │
     ┌────────────────────────┬───────────────┴───────────────┬────────────────────────┐
     ▼                        ▼                               ▼                        ▼
[I. AUTH & OAUTH2 (66)]  [II. CLINICAL SAFETY (50)]     [III. SEARCH & AI (74)]  [IV. BOOKING & TELEHEALTH (67)]
- EmailVerification (19) - TriageServiceTest (13)       - SemanticSearch (19)    - AppointmentServiceTest (37)
- OAuth2SecurityTest(15) - SafetyGuardrail (7)          - DoctorServiceTest (15) - ConsultationServiceTest (9)
- PasswordReset (10+5)   - RedFlag & Defense (7+5)      - Ontology & Ctrl (12+6) - DoctorScheduleMgmt (7+6)
- Hardening & Reg (10+7) - RAG & KnowledgeRAG (7+11)    - Review,Emb,Ai,Cfg(7753)- ConsultationCtrl,Pat (4+4)
     │                        │                               │                        │
     ▼                        ▼                               ▼                        ▼
[V. DOCS & MINIO (83)]   [VI. BOLA & PII (23)]          [VII. BILLING & FIN (36)][VIII. CACHE, MAIL, KYC (58)]
- DocumentAnalysis (32)  - RecordAccessCtrl (8)         - PaymentService (17)    - AdminVettingService (28)
- FileAccess &Ctrl(11+7) - PatientAccessGuard (7)       - StripePaymentGw (8)    - MailListener & Phase (10+3)
- MinIO & Storage (17+8) - MedicalPiiService (4)        - AppointmentRefund (4)  - EmailService & RateLim (6+3)
- Validator & PDF (5+3)  - AppointmentMailPriv (4)      - AiUsageAnalytics (7)   - TwoLayerCache & Notif (4+4)
```

---

### 📊 3. THỰC NGHIỆM ĐO ĐẠC TẢI CAO K6 VÀ BENCHMARK HNSW

#### 3.1 Kết quả kiểm thử chịu tải k6 (500 Virtual Users đồng thời)
* **Kịch bản kiểm thử:** Giả lập 500 bệnh nhân ảo đồng thời gửi yêu cầu tìm kiếm bác sĩ ngữ nghĩa, thẩm định triage khẩn cấp và kiểm tra trạng thái hệ thống trong phiên chạy cao điểm liên tục.
* **Số liệu đo đạc chính thức:**
  - **Tổng số lượt yêu cầu:** **196,532 requests**.
  - **Thông lượng xử lý trung bình:** $\mathbf{6,447.45\text{ req/s}}$ (Vượt gấp 32 lần tiêu chuẩn SLA doanh nghiệp $> 200\text{ req/s}$).
  - **Tỷ lệ lỗi (Error Rate):** $\mathbf{0.00\%}$ (0 thất bại trên 196,532 requests).
  - **Độ trễ trung bình:** $2.32\text{ ms}$; **Độ trễ phân vị $P90$:** $2.76\text{ ms}$; **Độ trễ phân vị $P95$:** $\mathbf{3.89\text{ ms}}$; **$P99$:** $18.74\text{ ms}$.
  - **Độ trễ tìm kiếm bác sĩ (Two-Layer Cache):** Trung bình $2.24\text{ ms}$, P95: $3.71\text{ ms}$.
  - **Mức tiêu thụ tài nguyên máy chủ:** Duy trì ở mức **~330 MB RAM (RSS)** nhờ cơ chế luồng ảo Java 21 Project Loom (`spring.threads.virtual.enabled=true`).

#### 3.2 Kết quả kiểm chuẩn Bộ đệm 2 tầng (Two-Layer Cache)
* **Quy mô thực nghiệm:** 50 VUs liên tục gửi 83,737 yêu cầu tìm kiếm danh bạ bác sĩ và danh mục chuyên khoa.
* **Tỷ lệ trúng Cache (Hit Rate):** $\mathbf{95.03\%}$ (79,577 trên 83,737 requests được đáp ứng ngay trên tầng bộ đệm).
* **Độ trễ tầng L1 Caffeine In-Memory Heap:** $\mathbf{1.80\text{ ms}}$ (P95: $3.00\text{ ms}$).
* **Độ trễ tầng L2 Redis Distributed Cluster:** $\mathbf{7.50\text{ ms}}$ (P95: $10.00\text{ ms}$).
* **Độ trễ truy vấn trực tiếp CSDL Cold Database:** $\mathbf{7.30\text{ ms}}$ (P95: $11.00\text{ ms}$).
* **Hiệu quả kỹ thuật:** Ngăn chặn $95.03\%$ áp lực truy vấn trực tiếp xuống PostgreSQL 16, loại trừ hoàn toàn nguy cơ Thundering Herd và cạn kiệt Connection Pool.

#### 3.3 Kết quả thực nghiệm Neural HNSW trên 150,000 ca bệnh Meddies (2,355 Stratified Cases)
* **Tập dữ liệu:** Trọn vẹn **150,000** hồ sơ bệnh nhân từ 2 shard Parquet của Hugging Face `Meddies/meddies-persona-vie`, rút mẫu phân tầng cân bằng **2,355 ca** trên 12 chuyên khoa (`ef_search=100`, `openai/text-embedding-3-small`).

$$\begin{array}{|l|c|c|c|}
\hline
\textbf{Chỉ Số Đánh Giá (Metric)} & \textbf{Hồ Sơ Bác Sĩ (36 Doctors)} & \textbf{Kho Tri Thức V31 (102 Chunks)} & \textbf{Độ Trễ HNSW} \\
\hline
\text{Top-1 Accuracy} & 20.55\% & \mathbf{28.79\%} & \mathbf{2.87\text{ ms}} \\
\text{Recall@3} & 32.27\% & \mathbf{46.54\%} & \mathbf{2.87\text{ ms}} \\
\text{Recall@5} & 42.08\% & \mathbf{57.62\%} & \mathbf{2.87\text{ ms}} \\
\hline
\end{array}$$

> *Đối chứng lịch sử làm giàu hồ sơ (mẫu 500 ca `ef_search=120`):* Top-1 tăng từ **6.00%** $\rightarrow$ **23.20%** (**+17.2% / gấp 3.9 lần**), Recall@3 tăng **19.00%** $\rightarrow$ **33.00%**, MRR tăng **0.1573** $\rightarrow$ **0.2931** với độ trễ **0.72 ms**.

---

### 💬 4. KỊCH BẢN PHẢN BIỆN NHANH 5 CÂU HỎI HỘI ĐỒNG (REPORT 5 - TESTING)

#### ❓ Câu 1: Thầy Cô hỏi: "Nhóm nói đã test rồi, vậy bằng chứng thực tế nằm ở đâu?"
> **Trả lời:** *"Dạ thưa Thầy Cô, toàn bộ bằng chứng kiểm thử của nhóm đều là số liệu thực nghiệm đo đạc định lượng có lưu vết đầy đủ trong hệ thống:  
> 1. **Kiểm thử tự động Backend (`mvn clean test`):** Toàn bộ **457 bài test** trên **48 Test Classes** được lưu vết chi tiết trong thư mục `backend/target/surefire-reports/` gồm 48 tệp `TEST-*.xml` và `surefire.html`, ghi nhận thời gian chạy suite **20.221 giây** (tổng clean build **35.798s**, **0 Failure, 0 Error, 0 Skipped**).  
> 2. **Kiểm thử E2E Chromium (`Playwright`):** Đạt **74/74 ca chức năng PASS** (32 kịch bản chụp ảnh UX chủ động bỏ qua).  
> 3. **Kiểm thử chịu tải thực tế `k6`:** Thực thi qua `tests/k6/high_load_test.js` dưới tải **500 Virtual Users đồng thời**, xử lý thành công **196,532 requests**, đạt thông lượng **6,447 req/s với 0.00% lỗi** (minh chứng tại **Hình 1.5**).  
> 4. **Kiểm chuẩn Two-Layer Cache & Frontend:** Tỷ lệ trúng cache đạt **95.03%**, L1 Caffeine chỉ tốn **1.80ms** (**Hình 1.6**); Frontend biên dịch **2,357 modules** trong **9.67s** với 0 lỗi TypeScript."*

#### ❓ Câu 2: Làm thế nào nhóm kiểm thử được lỗ hổng bảo mật Broken Object Level Authorization (BOLA/IDOR)?
> **Trả lời:** *"Nhóm xây dựng cặp bộ kiểm thử chuyên biệt ở cả tầng Service và Controller: **`PatientAccessGuardTest` (7 ca)** và **`PatientRecordAccessControllerTest` (8 ca)** (tổng **15 kịch bản**):  
> - Bác sĩ A cố tình dùng Bearer Token hợp lệ của mình để đọc hồ sơ bệnh án hoặc tệp xét nghiệm của Bệnh nhân B (không có quan hệ lịch hẹn điều trị).  
> - Các bài test xác minh `PatientAccessGuard` phát hiện thiếu quan hệ lâm sàng `CARE_RELATIONSHIP`, lập tức chặn đứng với HTTP **403 Forbidden**, đồng thời cho phép Bệnh nhân tự xem hồ sơ của mình (`200 OK`) và Admin xem dưới chế độ ghi nhận `audit_logs`."*

#### ❓ Câu 3: Khi chạy tải cao 500 người dùng ảo đồng thời, tại sao CPU hoặc RAM máy chủ không bị quá tải?
> **Trả lời:** *"Hệ thống đạt được độ ổn định này nhờ 2 quyết định kiến trúc đột phá:  
> 1. **Project Loom Virtual Threads trên Java 21 LTS (`spring.threads.virtual.enabled=true`):** Mỗi kết nối HTTP được xử lý trên một luồng ảo (Virtual Thread) chỉ tốn vài trăm byte bộ nhớ heap. Khi gặp I/O (chờ CSDL hoặc Redis), Virtual Thread tự động nhường Carrier Thread cho tác vụ khác. Vì vậy máy chủ chỉ tiêu thụ **~330 MB RAM (RSS)** ngay cả ở thông lượng đỉnh 6,447 req/s.  
> 2. **Bộ nhớ đệm lai Two-Layer Cache (Caffeine + Redis):** $95.03\%$ các yêu cầu tìm kiếm danh bạ bác sĩ và danh mục chuyên khoa được phục vụ ngay từ bộ nhớ RAM L1 Caffeine ($1.80\text{ ms}$), triệt tiêu hầu hết áp lực đọc tới đĩa cứng PostgreSQL."*

#### ❓ Câu 4: Nhóm đã phát hiện và xử lý những khiếm khuyết (Defects) nào trong quá trình phát triển?
> **Trả lời:** *"Trong Báo cáo Kiểm thử Report 5 (Mục 6), nhóm duy trì **Nhật ký khiếm khuyết Defect Log từ BE-1 đến BE-16** ánh xạ trực tiếp 1:1 tới tên các hàm `@Test` kiểm chứng thực tế:  
> - Tiêu biểu là **BE-09**: Chuyển toàn bộ tài liệu y tế và chứng chỉ CCHN sang **MinIO S3 PRIVATE Bucket** (Flyway V20 & V32), phát hành Presigned URL TTL 900 giây, kiểm chứng qua `MinioStorageServiceTest.createSignedUrl_GeneratesPresignedUrlWithDisposition` (17 ca).  
> - Lỗi **BE-16**: Xung đột migration CSDL Flyway V8 khi tạo database sạch cho luồng Google OAuth2; kiểm chứng qua `OAuth2SecurityTest.newGoogleUser_IsVerified` (15 ca).  
> Toàn bộ 16 khiếm khuyết đều có nguyên nhân gốc rễ (Root Cause), bản vá và phương thức unit test xác minh rõ ràng."*

#### ❓ Câu 5: Tiêu chuẩn chấp thuận nghiệm thu (Quality Gate Approval) của nhóm trước khi bảo vệ là gì?
> **Trả lời:** *"Dạ thưa Thầy Cô, nhóm áp dụng **Quy tắc cổng chất lượng nghiêm ngặt (Strict Quality Gate)**:  
> - Tỷ lệ vượt qua kiểm thử tự động Backend bắt buộc phải đạt **100.0%** (**457/457 bài test** trên **48 Test Classes**) và Playwright E2E đạt **74/74 PASS**.  
> - Biên dịch TypeScript ở chế độ strict mode phải đạt **0 Error**.  
> - Mọi Pull Request vi phạm bất kỳ bài test nào đều bị chặn merge tự động. Nhờ quy trình kỷ luật này, sản phẩm hiện tại đã sẵn sàng 100% cho buổi bảo vệ chính thức trước Hội đồng."*
