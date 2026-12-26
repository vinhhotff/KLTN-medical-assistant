# MediAssist-AI: Nền Tảng Khám Bệnh Từ Xa Tích Hợp AI Phân Luồng & Giải Nghĩa Bệnh Án

## Enterprise-Grade Resilient Telehealth Platform with Multimodal Clinical AI

[![Java 21](https://img.shields.io/badge/Java-21%20LTS-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot 3.4](https://img.shields.io/badge/Spring_Boot-3.4.3-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16%20%2B%20pgvector-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)](https://github.com/pgvector/pgvector)
[![Redis](https://img.shields.io/badge/Redis-7_Two_Layer_Cache-DC382D?style=for-the-badge&logo=redis&logoColor=white)](https://redis.io/)
[![React 18](https://img.shields.io/badge/React-18.3%20%2B%20Vite%20%2B%20TS-61DAFB?style=for-the-badge&logo=react&logoColor=black)](https://react.dev/)
[![Docker](https://img.shields.io/badge/Docker-Compose_Ready-2496ED?style=for-the-badge&logo=docker&logoColor=white)](https://www.docker.com/)

> **Kho lưu trữ chính thức:** [github.com/vinhhotff/KLTN-medical-assistant](https://github.com/vinhhotff/KLTN-medical-assistant.git)  
> **Đề tài Khóa Luận Tốt Nghiệp:** Kỹ Sư Kỹ Thuật Phần Mềm & Trí Tuệ Nhân Tạo (FPT University — SE-AI Capstone)  
> **Baseline Hiện Tại:** **41 Active Use Cases** • **20 Bảng PostgreSQL (`V1–V37`)** • **515/515 Backend Unit Tests** • **157 System UI TCs & 94 Live API Checks** • **18/18 OWASP Live Checks** (release `v3.0.9-defense-final-sync`)

---

## 📑 Mục Lục Nhanh

- [1. Tổng Quan Dự Án & Kiến Trúc](#1-tổng-quan-dự-án--kiến-trúc)
- [2. Cấu Trúc Thư Mục Chuẩn 7 Khối](#2-cấu-trúc-thư-mục-chuẩn-7-khối)
- [3. Trung Tâm Tài Liệu Kỹ Thuật & Báo Cáo](#3-trung-tâm-tài-liệu-kỹ-thuật--báo-cáo)
- [4. Phân Bổ Vai Trò Nhóm](#4-phân-bổ-vai-trò-nhóm)
- [5. Hướng Dẫn Chạy Hệ Thống Cục Bộ & Production](#5-hướng-dẫn-chạy-hệ-thống-cục-bộ--production)
- [6. Quy Chuẩn Đóng Góp & Chỉ Thị Cho AI Assistant](#6-quy-chuẩn-đóng-góp--chỉ-thị-cho-ai-assistant)

---

## 1. Tổng Quan Dự Án & Kiến Trúc

**MediAssist-AI** là nền tảng Telehealth O2O kết hợp AI lâm sàng được thiết kế theo mô hình **Modular Monolith**:

1. **AI Phân Luồng Triệu Chứng (`TriageService` + Hard Red-Flag Guardrail):** Chặn ca cấp cứu trước khi gọi LLM, đối chiếu RAG trên **189 chunks kiến thức (`V31`)** và trả lời kèm phân tầng chuyên khoa.
2. **Đọc & Bình Dân Hóa Phiếu Khám / Xét Nghiệm (Multimodal OCR + LOINC):** Trích xuất PDF/ảnh xét nghiệm qua MinIO S3 Private Bucket, đối chiếu ngưỡng **45 chỉ số LOINC BYT** và **120 mã WHO ICD-10**, giải thích dễ hiểu bằng tiếng Việt kèm cảnh báo y tế cố định.
3. **Tìm Kiếm & Xếp Hạng Bác Sĩ Ngữ Nghĩa (`pgvector` HNSW + WHRF-SOTA):** Tìm kiếm vector 1536 chiều kết hợp lexical, độ tin cậy rating, kinh nghiệm, lịch rảnh thực tế và khoảng cách Haversine.
4. **Đặt Lịch, Thanh Toán & Hoàn Tiền Tự Động:** Khóa slot chống đặt trùng ở mức PostgreSQL (`SLOT_CONFLICT` HTTP 409), thanh toán **Stripe Checkout Sandbox** idempotent via Webhook, và auto-refund theo mốc thời gian hủy.

```
[ Bệnh Nhân / Bác Sĩ / Quản Trị Viên ]
                  │
                  ▼ (HTTPS / TLS - Dual Auth: HttpOnly Cookie + Bearer JWT)
[ React 18 SPA ] ─── Vite 6 + TypeScript (strict) + Tailwind CSS + Zustand
                  │
                  ▼
[ Java 21 LTS / Spring Boot 3.4.3 Enterprise Core ]
    ├── Security Pipeline (Stateless JWT, BCrypt, RBAC & BOLA/IDOR PatientAccessGuard)
    ├── Two-Layer Cache (L1 Caffeine In-Memory < 1ms + L2 Redis 7 1-3ms)
    ├── Clinical AI Orchestrator (Red-Flag 115 Guardrail + PII Shield + Multimodal RAG)
    ├── Financial & Booking Engine (Stripe Checkout Sandbox + Pessimistic/DB Slot Lock)
    └── Private Object & Mail Adapters (MinIO S3 Private Bucket + Mailpit / SMTP)
                  │
                  ▼
[ PostgreSQL 16 + pgvector (Port 5433) ]
    ├── 20 3NF Relational Tables (Flyway Migrations V1–V37)
    └── HNSW Vector Indexes (1536-dim Cosine Similarity Search)
```

---

## 2. Cấu Trúc Thư Mục Chuẩn 7 Khối

Toàn bộ kho lưu trữ được quy hoạch gọn thành **7 thư mục chính** ở root giúp dễ kiểm toán, CI/CD và bàn giao Hội đồng:

```text
KLTN/
├── backend/                  # Spring Boot 3.4.3 + Java 21 API, Flyway V1–V37, 515 Unit Tests
├── frontend/                 # React 18 + Vite 6 + TypeScript SPA & Playwright E2E specs
├── infra/                    # Production/Home Docker Compose, Nginx SSL proxy, 16GB pgvector stack
│   ├── nginx/                # Reverse proxy configs & SSL templates
│   ├── pgvector-scaling/     # Docker Compose & pipeline benchmark 16GB pgvector
│   ├── docker-compose.home.yml
│   └── docker-compose.prod.yml
├── data/                     # Grounding clinical datasets (WHO ICD-10, LOINC, Meddies corpora)
├── scripts/                  # AI E2E eval, OWASP live verifier, bundle compiler, QA workbook scripts
├── tests/                    # k6 load & real DB concurrency scripts, Flyway migration tests
├── docs/                     # Single Source of Truth cho toàn bộ tài liệu & báo cáo
│   ├── portal/               # WordCraft Offline Portal (index.html, docs-bundle.js, review_2/)
│   ├── reports/              # Bộ 5 Báo cáo Capstone (report_1..report_5/ + Excel Test Reports)
│   ├── diagrams/             # Interactive Mermaid architecture & sequence viewer
│   ├── design/               # UI/UX mockups & design tokens (Stitch)
│   ├── images/               # Screenshots & visual assets
│   ├── internal/             # Tài liệu nội bộ nhóm, review checklist, UX audit
│   └── archive/              # Các biên bản và bản thảo lịch sử đã lưu trữ
├── .github/                  # GitHub Actions CI & CONTRIBUTING.md
├── .githooks/                # Local Git hooks kiểm tra chất lượng commit/build
├── docker-compose.yml        # Local Dev stack (PostgreSQL 16 pgvector :5433, Redis :6379, MinIO, Mailpit)
├── AGENTS.md                 # Chỉ thị bắt buộc cho AI Assistant & kiểm chứng tự động
└── GEMINI.md                 # Project directives cho Antigravity / Gemini CLI
```

---

## 3. Trung Tâm Tài Liệu Kỹ Thuật & Báo Cáo

> 🧭 **Khởi đầu nhanh:** Mở [`docs/README.md`](./docs/README.md) để xem lộ trình đọc tài liệu theo vai trò, hoặc mở cổng HTML ngoại tuyến [`docs/portal/index.html`](./docs/portal/index.html) qua HTTP server cục bộ để duyệt toàn bộ **21 tài liệu Markdown** và xuất PDF.

| Tài Liệu / Cổng Xem | Nội Dung Trọng Tâm | Đường Dẫn |
| :--- | :--- | :---: |
| **🌐 Interactive Docs Portal** | WordCraft Studio đọc offline 21 tài liệu + 5 Capstone Reports + Xuất PDF | [`docs/portal/index.html`](./docs/portal/index.html) |
| **🗺️ Bản Đồ Tài Liệu (`docs/`)** | Luồng đọc hiểu theo vai trò, mapping 5 chương KLTN | [`docs/README.md`](./docs/README.md) |
| **⭐ Sổ Tra Cứu & RTM** | Ma trận truy vết 41 Active Use Cases — Code, DB (`V1–V37`), Thuật toán & Tests | [`docs/MASTER_TRACEABILITY_INDEX.md`](./docs/MASTER_TRACEABILITY_INDEX.md) |
| **📘 Report 1–5 Capstone** | Bộ 5 báo cáo chuẩn PMBOK / ISO 29148 / IEEE 830 / IEEE 1016 / IEEE 829 + Excel | [`docs/reports/`](./docs/reports/report_1/README.md) |
| **🏗️ Kiến Trúc Hệ Thống** | Đặc tả kiến trúc Modular Monolith, hạ tầng, SLA, cache 2 tầng | [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md) |
| **🗄️ Thiết Kế Cơ Sở Dữ Liệu** | DDL 20 bảng 3NF qua 37 Flyway migrations (`V1–V37`), HNSW vector search | [`docs/DATABASE_DESIGN.md`](./docs/DATABASE_DESIGN.md) |
| **📋 Đặc Tả Use Cases & SRS** | 41 Active Use Cases (5 Common, 14 Patient, 11 Doctor, 11 Admin) | [`docs/USE_CASES.md`](./docs/USE_CASES.md) |
| **🧪 Báo Cáo Kiểm Thử & QA** | 515/515 Unit Tests, 157 System UI TCs & 94 Live API Checks, 18/18 OWASP Live, k6 concurrency | [`docs/TEST_REPORT_MediAssist_AI.md`](./docs/TEST_REPORT_MediAssist_AI.md) |
| **⚡ Thuật Toán Doanh Nghiệp** | Hedged Requests P99, Progressive Sieve, WHRF-SOTA, Zero-Rx Guardrail | [`docs/ENTERPRISE_ALGORITHMS_AND_RESILIENCE.md`](./docs/ENTERPRISE_ALGORITHMS_AND_RESILIENCE.md) |
| **⚖️ Biên Bản & Bảo Vệ KLTN** | Biên bản giải trình Hội đồng 1.1 -> 1.2, Top 25 Q&A, 24 Slides | [`docs/BIEN_BAN_GIAI_TRINH_HOI_DONG.md`](./docs/BIEN_BAN_GIAI_TRINH_HOI_DONG.md) |
| **📝 Nhật Ký Phát Triển** | Lịch sử thay đổi, file `[NEW]/[MOD]/[DEL]` & kết quả test từng phiên | [`docs/WORK_LOG.md`](./docs/WORK_LOG.md) |

---

## 4. Phân Bổ Vai Trò Nhóm

| Vai Trò | Tỷ Lệ Công Việc | Trách Nhiệm Trọng Tâm |
| :--- | :--- | :--- |
| **1. Tech Lead / Architect** | 30% Code — 50% Review — 20% Quản lý | Kiến trúc Modular Monolith, Security/BOLA, Docker infra, Two-Layer Cache, PR Review |
| **2. Core Developers** | 80% Code — 15% Unit Test — 5% Báo cáo | AI Triage, Multimodal OCR, Vector Search HNSW, Booking/Stripe, React SPA UI |
| **3. Doc Lead / QA Specialist** | 15% Code — 25% QA/Test — 60% Tài Liệu & Luận Văn | Báo cáo IEEE/ISO (Reports 1–5), k6/OWASP/Excel Test Evidence, Seeded Data |

---

## 5. Hướng Dẫn Chạy Hệ Thống Cục Bộ & Production

### Yêu Cầu Môi Trường
- Docker Desktop (Docker Compose v2)
- JDK 21 LTS (`JAVA_HOME` trỏ tới Java 21) + Apache Maven 3.9+
- Node.js 20+ & npm

### Bước 1: Khởi động Hạ tầng Dev (PostgreSQL `pgvector`, Redis, MinIO, Mailpit)
```bash
cp .env.example .env
docker compose up -d
```
- **PostgreSQL 16 + pgvector:** `localhost:5433`
- **Redis 7:** `localhost:6379`
- **Mailpit UI (SMTP sandbox):** `http://localhost:8025` (nhận email ở cổng `1025`, không gửi ra Internet)

### Bước 2: Chạy Backend & Kiểm Thử Đơn Vị
```bash
# Chạy toàn bộ 515 Unit Tests (51 Test Classes)
mvn -f backend/pom.xml test

# Khởi động Spring Boot API (cổng 5001)
mvn -f backend/pom.xml spring-boot:run -Dspring-boot.run.profiles=dev
```
- **Health Check:** `http://localhost:5001/api/v1/health/ready`

### Bước 3: Build & Chạy Frontend SPA
```bash
cd frontend
npm install
VITE_USE_MOCK=false npm run build   # Kiểm tra 0 lỗi TypeScript & build production
npm run dev                         # Dev server tại http://localhost:5173
```

### Production / Home Deployment
- Các cấu hình triển khai Production và Home LAN nằm tập trung trong [`infra/`](./infra/docker-compose.prod.yml):
  ```bash
  docker compose -f infra/docker-compose.prod.yml config
  ```

---

## 6. Quy Chuẩn Đóng Góp & Chỉ Thị Cho AI Assistant

- **Quy chuẩn GitFlow:** Tham khảo [`.github/CONTRIBUTING.md`](./.github/CONTRIBUTING.md) (`master` chỉ nhận merge từ `develop` kèm Git Tag `vX.Y.Z-*`; phát triển trên `feature/*`).
- **Đồng bộ tài liệu bắt buộc:** Mọi thay đổi DB, Endpoint hoặc UI phải cập nhật đồng thời `docs/` và [`docs/WORK_LOG.md`](./docs/WORK_LOG.md) theo [`AGENTS.md`](./AGENTS.md) và [`GEMINI.md`](./GEMINI.md).
- **Cập nhật Interactive Bundle:** Sau khi sửa các tài liệu chính trong `docs/`, chạy `/usr/bin/python3 scripts/compile_docs_bundle.py` để đồng bộ [`docs/portal/docs-bundle.js`](./docs/portal/docs-bundle.js).
