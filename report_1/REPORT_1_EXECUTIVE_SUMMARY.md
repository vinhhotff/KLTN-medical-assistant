# BẢN TÓM TẮT QUẢN TRỊ REPORT 1 (EXECUTIVE SUMMARY)
## Đồ Án Tốt Nghiệp: MediAssist-AI (FPTU-KLTN-2026-MEDIASSIST)

---

### 🌟 1. ĐỊNH VỊ BÀI TOÁN & GIÁ TRỊ CỐT LÕI (2 CÂU CHUẨN HỘI ĐỒNG)

> **"MediAssist-AI là nền tảng y tế số theo mô hình Online-to-Offline (O2O), giải quyết tình trạng quá tải bệnh viện và tự chẩn đoán sai lệch ("Dr. Google") bằng cách ứng dụng AI phân luồng triệu chứng chuẩn SBAR, ghép nối ngữ nghĩa bác sĩ qua pgvector HNSW và giải nghĩa phiếu xét nghiệm theo chuẩn LOINC.**  
> **Dự án tích hợp cơ chế đặt lịch giữ chỗ O2O có bảo vệ tương tranh, chuyển tiếp toàn vẹn dữ liệu lâm sàng lên Bàn làm việc Bác sĩ với rào chắn bảo mật BOLA/IDOR và tuân thủ Nghị định 13/2023/NĐ-CP."**

---

### 🎯 2. MA TRẬN 3 ĐIỂM CHẠM CỐT LÕI (HÀNH TRÌNH BỆNH NHÂN O2O)

```
[BỆNH NHÂN TẠI NHÀ]                                         [PHÒNG KHÁM OFFLINE]
     │
     ├─► [ĐIỂM CHẠM 1: TỔNG HỢP TRIỆU CHỨNG] 
     │   Chat mô tả tự nhiên ──► Lọc Cấp Cứu 115 ──► Tóm tắt cấu trúc y khoa chuẩn SBAR
     │
     ├─► [ĐIỂM CHẠM 2: GHÉP NỐI BÁC SĨ & ĐẶT LỊCH]
     │   Embedding 1536-d ──► pgvector HNSW + WHRF ──► Chọn Bác sĩ ──► Vé khám QR STT
     │
     └─► [ĐIỂM CHẠM 3: GIẢI THÍCH BỆNH ÁN / XÉT NGHIỆM]
         Chụp phiếu xét nghiệm ──► Khử PII ──► Vision OCR ──► Giải thích chỉ số LOINC
```

---

### 📊 3. SỐ LIỆU ĐO ĐẠC THỰC NGHIỆM ĐANH THÉP (DATA-DRIVEN EVIDENCE)

| Tiêu Chí Kỹ Thuật | Phương Pháp / Công Cụ Đo Đạc | Kết Quả Thực Nghiệm Đạt Được | Ý Nghĩa Trước Hội Đồng |
| :--- | :--- | :--- | :--- |
| **Kiểm thử tự động** | Maven Clean Test (`48 Test Classes`) | **457 / 457 Tests & 126/126 TCs PASS (100%)** | Mã nguồn Backend hoạt động hoàn hảo, 0 lỗi logic (`20.221s`). |
| **Biên dịch & E2E Frontend** | TypeScript Strict + Vite + Playwright | **2,357 Modules - 0 TS Error, 74/74 E2E PASS** | Giao diện React 18 sạch 100%, luồng nghiệp vụ thông suốt. |
| **Kiểm thử chịu tải** | k6 Load Testing (5 phút liên tục) | **500 VUs - 0.00% Error Rate** | Hệ thống chịu tải cao ổn định, P95 $< 18\text{ms}$. |
| **Độ chính xác AI HNSW** | 2,355 ca phân tầng trên 150k ca Meddies | **V31 KB Recall@5: 57.62% (Top-1: 28.79%)** | Giải quyết lệch ngữ nghĩa lâm sàng; Doctors R@5 **42.08%**. |
| **Độ trễ truy vấn vector** | PostgreSQL 16 pgvector HNSW | **2.87 ms** (mẫu 2,355 ca; 0.72ms trên mẫu 500 ca) | Đáp ứng chuẩn thời gian thực (Real-time). |
| **Khử định danh PII** | 100 tài liệu Meddies PII | **82.72% Precision toàn diện** | Tuân thủ Nghị định 13/2023/NĐ-CP & HIPAA. |

---

### 🛡️ 4. BẢNG PHẢN BIỆN NHANH 5 CÂU HỎI THƯỜNG GẶP CỦA HỘI ĐỒNG

#### ❓ Câu 1: Đề tài này là Software Engineering hay Data Science/AI?
> **Trả lời:** *"Dạ thưa Thầy Cô, đây là **đề tài Kỹ thuật Phần mềm (Software Engineering) hoàn chỉnh**. Nền tảng cốt lõi là hệ thống phân tầng Clean Layered Architecture, quy trình kiểm thử **457 tests / 48 classes** (kèm **126 TCs**), CSDL chuẩn hóa 3NF với **32 bản di trú Flyway (`V1–V32`)** và kiểm soát tương tranh. AI đóng vai trò là **lớp tăng cường thông minh (Intelligence Augmentation)** giải quyết bài toán phân luồng và giải nghĩa xét nghiệm, không phải là phần mềm trang trí."*

#### ❓ Câu 2: Dùng API ngoài thì có rủi ro gì và nhóm giải quyết thế nào?
> **Trả lời:** *"Dạ thưa Thầy Cô, nhóm đã nhận diện rõ 3 rủi ro khi dùng API:  
> 1. **Chi phí:** Nhóm xây dựng bảng FinOps `ai_token_usage` kiểm toán từng micro-USD và băm SHA-256 để trả kết quả 0 đồng cho các phiếu đã quét.  
> 2. **Rò rỉ dữ liệu:** Động cơ `MedicalPiiService` che mờ 6 trường định danh trước khi gửi ra Cloud AI.  
> 3. **Đứt mạng:** Hệ thống có cơ chế Fallback cục bộ bằng **Feature Hashing FNV-1a 1536 chiều** kết hợp Trigram Full-text, đảm bảo không bao giờ bị sập."*

#### ❓ Câu 3: Làm sao đảm bảo AI không bịa đặt (Hallucination) nguy hiểm đến tính mạng?
> **Trả lời:** *"Nhóm áp dụng **4 tầng rào chắn kỹ thuật cứng**:  
> 1. Stage 1 Regex ngắt luồng gọi Cấp cứu 115 khi phát hiện dấu hiệu sinh tử.  
> 2. Bóc tách phủ định Vietnamese NegEx cách ly triệu chứng 'không sốt'.  
> 3. Ràng buộc ánh xạ cứng vào danh mục quốc tế WHO ICD-10 và LOINC của Bộ Y Tế.  
> 4. Định vị Trợ lý tiền khám (Human-in-the-Loop): Bác sĩ có chứng chỉ hành nghề mới là người ra quyết định chẩn đoán và ký đơn thuốc."*

#### ❓ Câu 4: Vì sao tách `users`, `patient_profiles` và `doctor_profiles` thành quan hệ 1:1?
> **Trả lời:** *"Hệ thống áp dụng mẫu thiết kế **Table-per-Type (Profile Pattern)**: `users` quản lý danh tính bảo mật đăng nhập; `doctor_profiles` lưu CCHN, biểu phí và vector 1536 chiều; `patient_profiles` lưu mã BHYT, CCCD và nhóm máu. Tách 1:1 qua `user_id FK UNIQUE` giúp đạt chuẩn hóa **3NF**, loại bỏ hoàn toàn các cột `NULL`, tối ưu hóa trang đĩa và ngăn ngừa xung đột vai trò trong cùng một phiên khám."*

#### ❓ Câu 5: Bằng chứng kiểm thử của nhóm ở đâu?
> **Trả lời:** *"Dạ thưa Thầy Cô, bằng chứng được ghi nhận đầy đủ trong Báo cáo Kiểm thử **Report 5**:  
> - Báo cáo thực thi tự động **48 tệp Surefire XML cho 457/457 bài test Backend** chạy sạch (`20.221s` suite / `35.798s` Maven clean test) & **126/126 System TCs**.  
> - Log biên dịch Frontend **2,357 modules sạch 100%** và Playwright Chromium E2E **74/74 PASS**.  
> - File cấu hình và báo cáo HTML kết quả kiểm thử tải **k6 với 500 Virtual Users** đạt 0.00% lỗi."*
