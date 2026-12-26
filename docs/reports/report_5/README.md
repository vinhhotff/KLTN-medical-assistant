# THƯ MỤC BÁO CÁO REPORT 5 – SOFTWARE TEST DOCUMENTATION & VERIFICATION (STR)
## Đồ Án Tốt Nghiệp: MediAssist-AI (FPTU-KLTN-2026-MEDIASSIST)

> **Baseline Đồng Bộ:** Release **`v3.0.9-defense-final-sync`** (`26/12/2026`; mã nguồn ứng dụng tại `2643464` / `v3.0.8`) — khớp 1:1 với bộ hồ sơ nộp `word_work (1)`.

---

### 📂 DANH MỤC TỆP TRONG THƯ MỤC `docs/reports/report_5/`

| Tên Tệp Tin | Định Dạng | Mô Tả Vai Trò & Hướng Dẫn Sử Dụng |
| :--- | :---: | :--- |
| **`REPORT_5_TEST_REPORT_AND_VERIFICATION.md`** | Markdown | **Văn bản Báo cáo Khóa luận Chính thức (Report 5):** Chuẩn kép IEEE Std 829-2008 & ISO/IEC/IEEE 29119, bao gồm **515/515 Unit Tests (51 Classes)**, **157 System UI Test Cases (Rounds 1–3)**, **94 Live API Checks (91P/3F)**, k6 Double-Booking PASS, benchmark Neural HNSW (`2,355` ca / `150k` Meddies), mốc lịch sử OWASP `18/18` (`06/12/2026`) và danh mục 17 tồn đọng (`7` Defects Open, `9` Observations Open, **`OBS-10` Fixed** ở `v3.0.8`). |
| **`REPORT_5_EXECUTIVE_SUMMARY.md`** | Markdown | **Bản Tóm Tắt Quản Trị Dành Cho Hội Đồng:** Bảng tổng hợp kết quả thực thi tại `v3.0.9-defense-final-sync` (515/515 unit tests, 157 UI TCs, 94 Live API checks, `OBS-10` Fixed), phân bổ 515 tests theo 13 miền nghiệp vụ và các bằng chứng lịch sử tham chiếu. |
| **`index.html`** | HTML5 / JS | **Trình Xem Tương Tác & Xuất PDF Trực Quan (Interactive Viewer):** Render biểu đồ Mermaid, sidebar điều hướng và nút **Print / Save PDF** chuẩn A4. |
| **`Report5_Test_Report.xlsx`** | Excel (`.xlsx`) | **Bảng Tính Báo Cáo Kiểm Thử Tổng Thể (`v2.2`):** Khớp SHA-256 1:1 với `08_Test_Report.xlsx` — gồm `157` UI TCs (Rounds 1–3), sheet `Live API Verification` (`94` checks), `Automated Evidence`, **đã tái tính toán đủ `249/249` cached values bằng Microsoft Excel (`0` lỗi công thức)**. |
| **`Report5_Unit_Test.xlsx`** | Excel (`.xlsx`) | **Bảng Tính Chi Tiết Kiểm Thử Đơn Vị (`v2.1`):** Khớp SHA-256 1:1 với `09_Unit_Test.xlsx` — **51 Unit Test Classes / 515 Unit Tests PASS 100%** (`N=345, A=133, B=37`), **đủ `3,092/3,092` cached values (`0` lỗi công thức)**. |
| **`README.md`** | Markdown | Tệp hướng dẫn tổng quan danh mục tài liệu (tệp này). |

---

### 🖥️ HƯỚNG DẪN MỞ & XUẤT REPORT 5 SANG FILE PDF

#### Cách 1: Xem trực quan và In ra PDF bằng Trình duyệt Web (Khuyên dùng)
1. Mở terminal tại thư mục gốc repository và khởi chạy web server cục bộ:
   ```bash
   cd docs/reports/report_5
   python3 -m http.server 8080
   ```
2. Mở trình duyệt truy cập **`http://localhost:8080`**, bấm **"Print / Save PDF"** (hoặc `Ctrl + P` / `Cmd + P`):
   - Destination: **Save as PDF**
   - Layout: **Portrait**
   - Background graphics: **Enabled**

#### Cách 2: Đọc trực tiếp trên GitHub hoặc VS Code / Cursor
* Mở tệp `REPORT_5_TEST_REPORT_AND_VERIFICATION.md` trực tiếp trên GitHub hoặc VS Code để xem Markdown & Mermaid.

---

### 🔗 DANH MỤC TRUY VẾT LIÊN KẾT BỘ 5 BÁO CÁO CAPSTONE
* **Report 1:** `docs/reports/report_1/REPORT_1_PROJECT_CHARTER_AND_PLAN.md` (Project Charter & PMBOK Plan)
* **Report 2:** `docs/reports/report_2/REPORT_2_REQUIREMENTS_ANALYSIS_AND_DOMAIN_MODEL.md` (ISO 29148 & DDD)
* **Report 3:** `docs/reports/report_3/REPORT_3_SRS_SOFTWARE_REQUIREMENTS_SPECIFICATION.md` (IEEE 830 — 41 Active Use Cases)
* **Report 4:** `docs/reports/report_4/REPORT_4_SDD_SOFTWARE_DESIGN_DOCUMENT.md` (IEEE 1016 — 20 Tables, V1–V37)
* **Report 5:** `docs/reports/report_5/REPORT_5_TEST_REPORT_AND_VERIFICATION.md` (IEEE 829 — `515/515` Unit Tests, `157` System UI TCs, `94` Live API Checks, `OBS-10` Fixed)
* **Slide Bảo Vệ:** `docs/CAPSTONE_PRESENTATION_SLIDES.md` (24 Slides)
* **Hỏi Đáp Hội Đồng:** `docs/CAPSTONE_DEFENSE.md` (Top 25 Q&A)
