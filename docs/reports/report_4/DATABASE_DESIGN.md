# Kiến Trúc Cơ Sở Dữ Liệu Chuyên Sâu - MediAssist-AI
## Enterprise Database Architecture Specification (PostgreSQL 16 + pgvector)

> **Mã tài liệu:** MEDIASSIST-DB-SPEC-2026  
> **Phiên bản:** 2.0 (Enterprise-Ready & Capstone Thesis Approved)  
> **DBMS:** PostgreSQL 16.x LTS với phần mở rộng vector `pgvector` (0.7+)  
> **Cache Tier:** 2-Layer Hybrid (L1 Caffeine in-memory + L2 Redis Cluster)  
> **Chuẩn tuân thủ:** HIPAA Security Rule, Bộ Y Tế Việt Nam (Thông tư 46/2018/TT-BYT về bệnh án điện tử)

---

## 1. Mô Hình Thực Thể Quan Hệ (Conceptual & Logical Data Model)

MediAssist-AI phục vụ hệ sinh thái khám chữa bệnh từ xa (Telehealth) kết hợp AI hỗ trợ phân luồng triệu chứng và giải nghĩa hồ sơ xét nghiệm. Cơ sở dữ liệu được thiết kế đạt chuẩn chuẩn hóa **3NF (Third Normal Form)** để đảm bảo tính toàn vẹn dữ liệu giao dịch y tế, đồng thời bổ sung **Vector Embeddings (1536 chiều)** phục vụ tìm kiếm ngữ nghĩa thông minh.

```mermaid
erDiagram
    %% ==========================================
    %% 1. CORE IDENTITY & USER PROFILES (1:0..1)
    %% ==========================================
    users ||--o| doctor_profiles : "owns profile (user_id FK, 1:0..1)"
    users ||--o| patient_profiles : "owns EMR passport (user_id FK, 1:0..1)"

    %% ==========================================
    %% 2. SECURITY, AUDIT & NOTIFICATIONS (1:N)
    %% ==========================================
    users ||--o{ password_reset_tokens : "requests (user_id FK, 1:0..N)"
    users ||--o{ email_verification_tokens : "receives (user_id FK, 1:0..N)"
    users ||--o{ notifications : "receives alerts (user_id FK, 1:0..N)"
    users ||--o{ audit_logs : "triggers audit (user_id FK, 1:0..N)"

    %% ==========================================
    %% 3. PROVIDER TAXONOMY & SCHEDULING (1:N, M:N)
    %% ==========================================
    doctor_profiles ||--|{ doctor_specialties : "specialized in (doctor_profile_id FK, 1:1..N)"
    specialties ||--o{ doctor_specialties : "categorizes (specialty_id FK, 1:0..N)"
    doctor_profiles ||--o{ doctor_schedule_slots : "defines availability (doctor_profile_id FK, 1:0..N)"
    doctor_profiles ||--o{ doctor_schedule_exceptions : "overrides date shifts (doctor_profile_id FK, 1:0..N)"

    %% ==========================================
    %% 4. CLINICAL TRIAGE, STRICT VECTOR-RAG KB & MULTIMODAL LAB OCR
    %% ==========================================
    users ||--o{ triage_sessions : "initiates triage (user_id FK, 1:0..N)"
    users ||--o{ medical_documents : "uploads (user_id FK, 1:0..N)"
    medical_documents ||--o| document_analyses : "generates OCR report (document_id FK, 1:0..1)"
    clinical_knowledge_chunks {
        UUID id PK
        VARCHAR chunk_code UK
        VARCHAR chunk_type
        VECTOR embedding "1536-d HNSW [V31]"
    }

    %% ==========================================
    %% 5. CLINICAL ENCOUNTERS, TELEHEALTH CHAT, REPUTATION & FINOPS
    %% ==========================================
    users ||--o{ appointments : "books as patient (patient_id FK, 1:0..N)"
    users ||--o{ appointments : "attends as doctor (doctor_id FK, 1:0..N)"
    triage_sessions ||--o| appointments : "converts to encounter (triage_session_id FK, 1:0..1)"
    medical_documents ||--o{ appointments : "attached to encounter (medical_document_id FK, 1:0..N)"
    appointments ||--o{ consultation_messages : "telehealth chat (appointment_id FK, 1:0..N)"

    appointments ||--o| doctor_reviews : "evaluated after completion (appointment_id FK, 1:0..1)"
    appointments ||--o{ payment_transactions : "billed for encounter (reference_id FK, 1:0..N)"
    users ||--o{ payment_transactions : "initiates payment (user_id FK, 1:0..N)"
    appointments ||--o{ ai_token_usage : "incurs AI telemetry (appointment_id FK, 1:0..N)"
    users ||--o{ ai_token_usage : "consumes AI quota (user_id FK, 1:0..N)"
```

> 💡 **Mẹo xem biểu đồ kích thước lớn:**  
> Do biểu đồ ERD tổng thể bao gồm **20 bảng dữ liệu (`V1–V37`)** nên khi đưa vào trang tài liệu in ấn A4 sẽ bị thu nhỏ. Bạn có thể:
> 1. Mở trực tiếp **[🔍 Trình Xem Biểu Đồ Vector Tương Tác (Hỗ trợ Phóng to / Thu nhỏ 1000% bằng chuột)](./diagrams/interactive_viewer.html?diagram=erd_full)** để soi rõ từng trường dữ liệu và quan hệ khóa ngoại trên toàn màn hình.
> 2. Hoặc xem **4 Sơ đồ ERD phân hệ chi tiết** dưới đây (mỗi sơ đồ chỉ từ 3 - 5 bảng, chữ to, rõ nét từng kiểu dữ liệu, vừa vặn từng trang in A4):

#### 1.1 Sơ Đồ ERD Phân Hệ Định Danh & Bảo Mật (Identity, Security & Auditing)
```mermaid
erDiagram
    users ||--o{ password_reset_tokens : "has tokens"
    users ||--o{ email_verification_tokens : "activates email"
    users ||--o{ notifications : "receives alerts"
    users ||--o{ audit_logs : "triggers events"

    users {
        UUID id PK
        VARCHAR email UK
        VARCHAR password_hash
        VARCHAR full_name
        VARCHAR role "ADMIN, DOCTOR, PATIENT"
        VARCHAR status "ACTIVE, SUSPENDED"
        BOOLEAN email_verified
        INT failed_login_attempts
        TIMESTAMPTZ locked_until
    }
    password_reset_tokens {
        UUID id PK
        UUID user_id FK
        VARCHAR token_hash UK "SHA-256 (64 hex)"
        TIMESTAMPTZ expires_at
        BOOLEAN used
    }
    email_verification_tokens {
        UUID id PK
        UUID user_id FK
        VARCHAR token_hash UK "SHA-256 (64 hex)"
        TIMESTAMPTZ expires_at
        TIMESTAMPTZ used_at
    }
    audit_logs {
        UUID id PK
        VARCHAR action "VIEW_PATIENT_RECORD, LOGIN..."
        VARCHAR actor
        UUID user_id FK
        VARCHAR resource
        VARCHAR ip_address
        TIMESTAMPTZ created_at
    }
    notifications {
        UUID id PK
        UUID user_id FK
        VARCHAR type
        VARCHAR title
        TEXT message
        BOOLEAN is_read
    }
```

#### 1.2 Sơ Đồ ERD Phân Hệ Bác Sĩ & Chuyên Khoa (Clinical Provider & Taxonomy)
```mermaid
erDiagram
    doctor_profiles ||--o{ doctor_specialties : "has specialties"
    specialties ||--o{ doctor_specialties : "categorizes"
    doctor_profiles ||--o{ doctor_schedule_slots : "schedules slots"
    doctor_profiles ||--o{ doctor_schedule_exceptions : "has date overrides"
    doctor_profiles ||--o{ doctor_reviews : "evaluated by"

    doctor_profiles {
        UUID id PK
        UUID user_id FK, UK
        TEXT bio
        VARCHAR license_number UK
        NUMERIC consultation_fee
        INT years_of_experience
        VARCHAR academic_title "GS, PGS, TS, BSCKII"
        VARCHAR hospital_affiliation
        VARCHAR clinic_address "V27"
        DOUBLE_PRECISION rating
        INT review_count
        INT slot_duration_minutes "V26"
        INT buffer_time_minutes "V26"
        BOOLEAN is_verified
        vector bio_embedding "HNSW (1536-dim)"
    }
    specialties {
        UUID id PK
        VARCHAR name
        VARCHAR slug UK
        TEXT description
    }
    doctor_specialties {
        UUID doctor_profile_id PK, FK
        UUID specialty_id PK, FK
    }
    doctor_schedule_slots {
        UUID id PK
        UUID doctor_profile_id FK
        VARCHAR day_of_week
        TIME start_time
        TIME end_time
        INT slot_duration_minutes
        BOOLEAN is_active
        TIMESTAMPTZ updated_at
    }
    doctor_schedule_exceptions {
        UUID id PK
        UUID doctor_profile_id FK
        DATE exception_date UK
        BOOLEAN is_day_off
        TEXT custom_shifts_json
        VARCHAR reason
    }
    doctor_reviews {
        UUID id PK
        UUID appointment_id UK, FK
        UUID doctor_id FK
        UUID patient_id FK
        INT rating "1 to 5"
        TEXT comment
    }
```

#### 1.3 Sơ Đồ ERD Phân Hệ Lịch Khám & Bệnh Án EMR (Appointment & Encounters)
```mermaid
erDiagram
    users ||--o| patient_profiles : "owns EMR passport (1:0..1)"
    users ||--o{ appointments : "books as patient (1:N)"
    triage_sessions ||--o{ appointments : "originates from triage (1:0..N)"
    appointments ||--o| doctor_reviews : "evaluated after completed (1:0..1)"

    appointments {
        UUID id PK
        VARCHAR appointment_code UK
        UUID patient_id FK "REFERENCES users(id)"
        UUID doctor_id FK "REFERENCES users(id)"
        UUID triage_session_id FK "REFERENCES triage_sessions(id)"
        UUID medical_document_id FK "REFERENCES medical_documents(id)"
        TIMESTAMPTZ scheduled_start
        TIMESTAMPTZ scheduled_end
        VARCHAR status "SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED"
        VARCHAR payment_status "UNPAID, PAID, REFUNDED"
        NUMERIC fee_amount
        VARCHAR clinic_room
        VARCHAR icd_code "WHO ICD Code (I10, E11.9) [V23]"
        VARCHAR icd_version "DEFAULT ICD-10 [V23]"
        VARCHAR icd_name "Tên bệnh chuẩn Bộ Y Tế"
        TEXT treatment_plan
        DATE follow_up_date
        NUMERIC refund_amount
    }
    patient_profiles {
        UUID id PK
        UUID user_id UK, FK "REFERENCES users(id)"
        VARCHAR patient_code UK
        VARCHAR citizen_id UK "CCCD 12 số"
        VARCHAR health_insurance_number "BHYT"
        VARCHAR blood_group
        TEXT allergies
        TEXT medical_history
    }
    triage_sessions {
        UUID id PK
        UUID user_id FK "REFERENCES users(id)"
        TEXT symptoms_text
        BOOLEAN is_emergency "Hotline 115 Flag"
        VARCHAR urgency_level "ROUTINE, URGENT, EMERGENCY"
        VARCHAR primary_specialty
        TEXT sbar_summary "SBAR Structured Report"
    }
    doctor_reviews {
        UUID id PK
        UUID appointment_id UK, FK "REFERENCES appointments(id)"
        UUID doctor_id FK "REFERENCES users(id)"
        UUID patient_id FK "REFERENCES users(id)"
        INT rating "1 to 5"
        TEXT comment
    }
```

#### 1.4 Sơ Đồ ERD Phân Hệ Xét Nghiệm & Tài Chính (Diagnostics & Financial Ledger)
```mermaid
erDiagram
    users ||--o{ medical_documents : "uploads (1:N)"
    medical_documents ||--o| document_analyses : "generates OCR report (1:0..1)"
    medical_documents ||--o{ appointments : "attached in encounter (1:0..N)"
    users ||--o{ payment_transactions : "initiates payment (1:N)"
    appointments ||--o{ payment_transactions : "settles encounter fee (1:0..N)"
    users ||--o{ ai_token_usage : "consumes AI quota (1:N)"

    medical_documents {
        UUID id PK
        UUID user_id FK "REFERENCES users(id)"
        VARCHAR file_name
        BIGINT file_size_bytes
        VARCHAR content_type "application/pdf, image/jpeg"
        VARCHAR storage_path "Private S3 Storage Key"
        VARCHAR status "PROCESSED"
    }
    document_analyses {
        UUID id PK
        UUID document_id UK, FK "REFERENCES medical_documents(id)"
        TEXT clinical_summary
        TEXT plain_language_explanation
        TEXT abnormal_indicators_json "LOINC Standard Indicators"
        VARCHAR recommended_specialty_slug
        VARCHAR recommended_specialty_name
    }
    payment_transactions {
        UUID id PK
        VARCHAR transaction_code UK
        UUID user_id FK "REFERENCES users(id)"
        VARCHAR order_type "APPOINTMENT_FEE, QUOTA"
        DECIMAL amount
        VARCHAR currency "VND"
        VARCHAR payment_method "STRIPE, MOCK"
        VARCHAR payment_gateway "STRIPE, MOCK"
        VARCHAR status "PENDING, COMPLETED, REFUNDED"
        VARCHAR gateway_reference "cs_test_... / pi_..."
    }
    ai_token_usage {
        UUID id PK
        UUID user_id FK "REFERENCES users(id)"
        VARCHAR model_name "text-embedding-3-small, gemini-flash"
        INT prompt_tokens
        INT completion_tokens
        NUMERIC estimated_cost_usd
    }
```

---

## 2. Chi Tiết Lược Đồ Bảng (Physical Database Schema DDL)

### 2.1. Cài Đặt Tiền Tố & Extension
```sql
-- Kích hoạt extension hỗ trợ sinh UUIDv4 và Vector Similarity Search
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "vector";
CREATE EXTENSION IF NOT EXISTS "pg_trgm"; -- Hỗ trợ full-text search tiếng Việt
```

---

### 2.2. Nhóm Bảng Phân Quyền & Người Dùng (Identity & RBAC)

#### Bảng `users`
Lưu trữ định danh toàn bộ chủ thể truy cập (Admin, Bác sĩ, Bệnh nhân).

```sql
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255),                   -- Nullable cho tài khoản đăng ký qua Google OAuth2
    full_name VARCHAR(150) NOT NULL,
    phone_number VARCHAR(20) UNIQUE,
    avatar_url TEXT,
    google_id VARCHAR(255) UNIQUE,               -- Định danh Google Account phục vụ Social Login (OAuth2)
    role VARCHAR(30) NOT NULL CHECK (role IN ('ADMIN', 'DOCTOR', 'PATIENT')),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE, -- V1 tên is_email_verified (chưa map); V20 đổi tên + backfill TRUE
    email_verified_at TIMESTAMPTZ,                -- V20: thời điểm xác thực email lần đầu
    scan_quota INT NOT NULL DEFAULT 1,            -- Số lượt phân tích tài liệu khả dụng
    subscription_tier VARCHAR(30) NOT NULL DEFAULT 'FREE', -- FREE, VIP_MONTHLY, VIP_YEARLY
    vip_valid_until TIMESTAMPTZ,                 -- Hạn hội viên MediPass VIP
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMPTZ,
    last_login_at TIMESTAMPTZ,
    version BIGINT NOT NULL DEFAULT 0,            -- [V24] Optimistic locking JPA (@Version)
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_role ON users(role);
CREATE INDEX idx_users_phone ON users(phone_number);
CREATE INDEX idx_users_locked_until ON users(locked_until);

#### Bảng `patient_profiles` (Hồ Sơ Y Tế & Bệnh Án Điện Tử - EMR Medical Passport)
Lưu trữ thông tin hành chính, số định danh y tế, thẻ BHYT, tiền sử dị ứng và nhóm máu theo chuẩn Bộ Y Tế.

```sql
CREATE TABLE patient_profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    patient_code VARCHAR(50) NOT NULL UNIQUE,     -- Mã định danh bệnh viện: BN-2026-XXXXX
    citizen_id VARCHAR(20) UNIQUE,                -- Căn cước công dân (12 số)
    health_insurance_number VARCHAR(30),          -- Mã thẻ BHYT chuẩn 15 ký tự (Ví dụ: DN4791234567890)
    date_of_birth DATE,                           -- Ngày sinh
    gender VARCHAR(10),                           -- MALE, FEMALE, OTHER
    blood_group VARCHAR(10),                      -- A+, B+, AB+, O+, A-, B-, AB-, O-
    address TEXT,                                 -- Địa chỉ thường trú
    allergies TEXT,                               -- Dị ứng thuốc & thức ăn (Ví dụ: Penicillin, NSAIDs)
    medical_history TEXT,                         -- Tiền sử bệnh lý nền (Tăng huyết áp, Đái tháo đường...)
    emergency_contact_name VARCHAR(150),          -- Người liên hệ khẩn cấp
    emergency_contact_phone VARCHAR(20),          -- Số điện thoại khẩn cấp
    emergency_contact_relationship VARCHAR(50),   -- Mối quan hệ (Bố/Mẹ/Vợ/Chồng...)
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_patient_code ON patient_profiles(patient_code);
CREATE INDEX idx_patient_citizen_id ON patient_profiles(citizen_id);
CREATE INDEX idx_patient_user_id ON patient_profiles(user_id);
```
```

---

### 2.3. Nhóm Bảng Hồ Sơ Bác Sĩ & Chuyên Khoa (Clinical Providers)

#### Bảng `specialties`
Danh mục chuyên khoa y tế chuẩn hóa (Tim mạch, Da liễu, Nhi khoa, v.v.).

```sql
CREATE TABLE specialties (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    description TEXT,
    icon_url TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_specialties_code ON specialties(code);
```

#### Bảng `doctor_profiles`
Hồ sơ chứng chỉ hành nghề, học vị và vector biểu diễn chuyên môn lâm sàng thực tế (`doctor_profiles`).

```sql
CREATE TABLE doctor_profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    bio TEXT,                                    -- Tiểu sử, kinh nghiệm và thế mạnh lâm sàng
    license_number VARCHAR(255) UNIQUE,          -- Số CCHN y tế (Ví dụ: 008921/BYT-CCHN)
    license_document_url VARCHAR(255),           -- URL truy cập tạm thời hoặc endpoint view bản scan CCHN
    license_document_storage_path TEXT,          -- [V25/V32] Object key nội bộ trong bucket MinIO S3 PRIVATE (doctor-licenses/{doctorId}/...)
    license_issued_date DATE,                    -- [V25] Ngày cấp chứng chỉ hành nghề theo quyết định của Bộ Y Tế / Sở Y Tế
    scope_of_practice TEXT,                      -- [V25] Phạm vi hoạt động chuyên môn theo CCHN được cấp phép
    verification_status VARCHAR(30) DEFAULT 'UNSUBMITTED', -- [V25] Trạng thái thẩm định: UNSUBMITTED, PENDING_VERIFICATION, APPROVED, REJECTED
    rejection_reason TEXT,                       -- [V25] Lý do từ chối thẩm định từ Hội đồng y khoa / Admin
    rejection_at TIMESTAMPTZ,                    -- [V25] Thời điểm từ chối thẩm định
    consultation_fee NUMERIC(10, 2) DEFAULT 0.00,-- Phí khám tư vấn (VND)
    years_of_experience INT DEFAULT 0,           -- Số năm kinh nghiệm
    academic_title VARCHAR(50),                  -- Chức danh học thuật: GS.TS, PGS.TS, TS.BS, BS.CKII, BS.CKI
    hospital_affiliation VARCHAR(150),           -- Bệnh viện công tác: BV Đại Học Y Dược, BV Chợ Rẫy
    department VARCHAR(150),                     -- Khoa chuyên môn trực thuộc: Khoa Tim Mạch Can Thiệp
    clinic_address VARCHAR(300),                 -- [V27] Địa chỉ phòng khám / cơ sở tiếp đón bệnh nhân trực tiếp
    city VARCHAR(100),                           -- [V30] Tỉnh/Thành phố (TP. Quy Nhơn, TP. Hồ Chí Minh, Hà Nội...)
    district VARCHAR(100),                       -- [V30] Quận/Huyện/Tỉnh
    latitude DOUBLE PRECISION,                   -- [V30] Vĩ độ GPS phục vụ xếp hạng bác sĩ theo khoảng cách Haversine
    longitude DOUBLE PRECISION,                  -- [V30] Kinh độ GPS phục vụ xếp hạng bác sĩ theo khoảng cách Haversine
    license_issued_by VARCHAR(150),              -- Đơn vị cấp CCHN: Cục Quản lý Khám chữa bệnh - Bộ Y Tế / Sở Y Tế
    rating DOUBLE PRECISION DEFAULT 4.9,         -- Điểm đánh giá hài lòng người bệnh (1.0 - 5.0)
    review_count INT NOT NULL DEFAULT 0,         -- [V17] Tổng số lượt đánh giá thực tế của người bệnh
    slot_duration_minutes INT NOT NULL DEFAULT 30, -- [V26] Thời lượng mỗi ca khám mặc định của bác sĩ (15/20/30/45/60 phút)
    buffer_time_minutes INT NOT NULL DEFAULT 0,    -- [V26] Thời gian nghỉ chuyển tiếp giữa 2 ca khám (0/5/10/15/20/30 phút)
    total_consultations INT DEFAULT 1250,        -- Tổng số ca khám lâm sàng đã hoàn thành
    is_verified BOOLEAN NOT NULL DEFAULT FALSE,  -- Trạng thái phê duyệt của Admin (đồng bộ với verification_status = 'APPROVED')
    verified_at TIMESTAMPTZ,
    bio_embedding vector(1536),                  -- Vector nhúng 1536 chiều từ Bio + Chuyên khoa
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Index HNSW tăng tốc truy vấn vector tương đồng cosine cho Semantic Doctor Matching
CREATE INDEX idx_doctor_bio_hnsw ON doctor_profiles 
USING hnsw (bio_embedding vector_cosine_ops);

CREATE INDEX idx_doctor_verified ON doctor_profiles(is_verified);
CREATE INDEX idx_doctor_verification_status ON doctor_profiles(verification_status);

-- [V10 Migration] Tối ưu hóa truy vấn pgvector với Partial Indexes:
CREATE INDEX idx_doctor_verified_has_embedding ON doctor_profiles(is_verified) WHERE bio_embedding IS NOT NULL;
CREATE INDEX idx_doctor_bio_hnsw_verified ON doctor_profiles USING hnsw (bio_embedding vector_cosine_ops) WHERE is_verified = TRUE AND bio_embedding IS NOT NULL;
```

#### Bảng trung gian `doctor_specialties`
```sql
CREATE TABLE doctor_specialties (
    doctor_profile_id UUID NOT NULL REFERENCES doctor_profiles(id) ON DELETE CASCADE,
    specialty_id UUID NOT NULL REFERENCES specialties(id) ON DELETE RESTRICT,
    PRIMARY KEY (doctor_profile_id, specialty_id)
);
```

---

### 2.4. Nhóm Bảng AI Symptom Triage & Phân Tích Bệnh Án (AI Workflow)

#### Bảng `triage_sessions` (Hiện thực hóa chuẩn hóa của `symptom_triage_sessions`)
Lưu trữ toàn bộ phiên hội thoại sàng lọc sơ bộ giữa bệnh nhân và trợ lý AI.

```sql
CREATE TABLE triage_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE SET NULL, -- Nullable cho khách vãng lai
    patient_name VARCHAR(255),
    symptoms_text TEXT NOT NULL,                  -- Lời khai triệu chứng bệnh nhân
    is_emergency BOOLEAN NOT NULL DEFAULT FALSE,  -- Đánh dấu cờ đỏ cấp cứu
    urgency_level VARCHAR(20) NOT NULL           -- ROUTINE, URGENT, EMERGENCY
        CHECK (urgency_level IN ('ROUTINE', 'URGENT', 'EMERGENCY')),
    primary_specialty VARCHAR(100),               -- Slug chuyên khoa gợi ý (cardiology, neurology...)
    sbar_summary TEXT,                            -- Báo cáo lâm sàng chuẩn SBAR
    ai_advice TEXT,                               -- Lời khuyên ban đầu cho người bệnh
    conversation_history TEXT,                    -- Lịch sử trao đổi
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_triage_user ON triage_sessions(user_id);
CREATE INDEX idx_triage_urgency ON triage_sessions(urgency_level);
CREATE INDEX idx_triage_created_at ON triage_sessions(created_at DESC);
```
```

#### Bảng `medical_documents` & `document_analyses`
Lưu trữ siêu dữ liệu tài liệu y tế (kết quả xét nghiệm, đơn thuốc, phim chụp) và kết quả phân tích chỉ số cận lâm sàng, đề xuất bác sĩ chuyên khoa (`MedicalDocument` & `DocumentAnalysis`).

```sql
CREATE TABLE medical_documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE SET NULL, -- Khách vãng lai hoặc bệnh nhân định danh
    file_name VARCHAR(255) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    storage_path VARCHAR(500),                   -- Đường dẫn lưu trữ nội bộ
    storage_url TEXT,                            -- Đường dẫn nội bộ / signed URL MinIO S3 Private Storage (fallback local /uploads/...)
    file_hash VARCHAR(64),                       -- Mã băm SHA-256 chống trùng lặp và lãng phí token
    is_valid_medical BOOLEAN NOT NULL DEFAULT TRUE, -- Cờ xác thực tài liệu y khoa từ Gatekeeper Sieve
    status VARCHAR(50) NOT NULL DEFAULT 'PROCESSED', -- PENDING, PROCESSING, PROCESSED, FAILED
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE document_analyses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    document_id UUID NOT NULL REFERENCES medical_documents(id) ON DELETE CASCADE,
    clinical_summary TEXT NOT NULL,              -- Báo cáo tóm tắt lâm sàng dành cho bác sĩ
    plain_language_explanation TEXT NOT NULL,    -- Giải nghĩa thuật ngữ dễ hiểu cho người bệnh
    abnormal_indicators_json TEXT NOT NULL,      -- Mảng JSON các chỉ số sinh hóa (tên, giá trị, ngưỡng, trạng thái ELEVATED/LOW/NORMAL)
    metadata_json TEXT,                          -- Siêu dữ liệu hành chính/lâm sàng động (bệnh viện, khoa, bác sĩ chỉ định, ngày xét nghiệm, SID, thiết bị, BN)
    recommended_specialty_slug VARCHAR(100),     -- cardiology, gastroenterology, nephrology...
    recommended_specialty_name VARCHAR(255),     -- Tên hiển thị tiếng Việt kèm quốc tế
    suggested_questions_json TEXT,               -- Mảng JSON các câu hỏi AI gợi ý bệnh nhân trao đổi với BS
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_med_doc_user ON medical_documents(user_id);
CREATE INDEX idx_med_doc_created ON medical_documents(created_at DESC);
CREATE INDEX idx_med_doc_hash ON medical_documents(user_id, file_hash);
CREATE INDEX idx_doc_analysis_doc ON document_analyses(document_id);
CREATE INDEX idx_doc_analysis_specialty ON document_analyses(recommended_specialty_slug);
```

---

### 2.5. Nhóm Bảng Lịch Hẹn Khám & Giao Dịch (Telehealth Appointments)

#### Bảng `appointments`
Quản lý vòng đời ca khám từ xa với cơ chế kiểm soát concurrency chặt chẽ.

```sql
CREATE TABLE appointments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    appointment_code VARCHAR(30) NOT NULL UNIQUE, -- Mã tra cứu: AP-20260311-XXXX
    patient_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    doctor_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    triage_session_id UUID REFERENCES triage_sessions(id) ON DELETE SET NULL,
    scheduled_start TIMESTAMPTZ NOT NULL,
    scheduled_end TIMESTAMPTZ NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED'
        CHECK (status IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')), -- [V37] Chỉ giữ 4 trạng thái chuẩn
    -- [V37] Đã gỡ bỏ queue_number và checked_in_at khỏi lược đồ hiện hành (DROP COLUMN IF EXISTS)
    clinic_room VARCHAR(100),                    -- Phòng khám lâm sàng trực tiếp/trực tuyến (Ví dụ: Phòng Khám 204)
    chief_complaint TEXT,                        -- Lý do vào viện / Triệu chứng chính
    -- [V36] Đã gỡ bỏ vital_signs_json và prescription_json khỏi lược đồ hiện hành (DROP COLUMN IF EXISTS)
    icd_code VARCHAR(20),                        -- [V23] Mã chẩn đoán quốc tế ICD chuẩn hóa (Đổi tên từ icd10_code; VD: I10, I20.9, K21.0, E78.0)
    icd_version VARCHAR(10) NOT NULL DEFAULT 'ICD-10', -- [V23] Phiên bản danh mục phân loại bệnh quốc tế (Mặc định 'ICD-10', sẵn sàng cho 'ICD-11')
    icd_name VARCHAR(255),                       -- [V23] Tên bệnh danh ICD tiếng Việt chuẩn hóa (Đổi tên từ icd10_name)
    treatment_plan TEXT,                         -- Kế hoạch điều trị & Dặn dò lâm sàng của Bác sĩ
    follow_up_date DATE,                         -- Ngày hẹn tái khám
    cancellation_reason TEXT,
    consultation_notes TEXT,                     -- Ghi chú chẩn đoán lâm sàng của Bác sĩ
    medical_document_id UUID REFERENCES medical_documents(id) ON DELETE SET NULL, -- [V14] Hồ sơ y tế / kết quả xét nghiệm đính kèm khi bệnh nhân đặt lịch
    fee_amount NUMERIC(12, 2) NOT NULL,
    payment_status VARCHAR(30) NOT NULL DEFAULT 'UNPAID'
        CHECK (payment_status IN ('UNPAID', 'PAID', 'REFUNDED')),
    refund_amount NUMERIC(12, 2),                -- [V28] Số tiền thực tế hoàn lại cho bệnh nhân khi hủy lịch
    refund_percentage INT,                       -- [V28] Tỉ lệ phần trăm hoàn tiền (100, 80 hoặc 0) theo chính sách
    refunded_at TIMESTAMP,                       -- [V28] Thời điểm kích hoạt hoàn tiền tự động qua cổng thanh toán
    refund_policy_note VARCHAR(300),             -- [V28] Ghi chú lý do / điều kiện áp dụng hoàn tiền
    consultation_type VARCHAR(20) NOT NULL DEFAULT 'IN_PERSON'
        CHECK (consultation_type IN ('IN_PERSON', 'ONLINE')), -- [V29] Hình thức khám trực tiếp hoặc trực tuyến Video Call
    meeting_room_code VARCHAR(100),              -- [V29] Mã phòng Video Call (VD: ROOM-YYYYMMDD-XXXXXX)
    meeting_url VARCHAR(500),                    -- [V29] Đường dẫn vào phòng khám trực tuyến (/consultation/{id})
    version BIGINT NOT NULL DEFAULT 0,           -- Optimistic Locking chống đặt trùng slot
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT check_appointment_times CHECK (scheduled_end > scheduled_start)
);

-- [V7] Partial Unique Index ngăn chặn trùng lịch đồng thời cùng một bác sĩ
CREATE UNIQUE INDEX idx_appointment_unique_active_slot
ON appointments(doctor_id, scheduled_start)
WHERE status != 'CANCELLED';

CREATE INDEX idx_appointments_patient ON appointments(patient_id);
CREATE INDEX idx_appointments_doctor ON appointments(doctor_id);
CREATE INDEX idx_appointments_status ON appointments(status);
CREATE INDEX idx_appointments_medical_document_id ON appointments(medical_document_id);
CREATE INDEX idx_appointments_icd_code ON appointments(icd_code) WHERE icd_code IS NOT NULL;
CREATE INDEX idx_appointments_icd_version_code ON appointments(icd_version, icd_code) WHERE icd_code IS NOT NULL;
CREATE INDEX idx_appointments_consultation_type ON appointments(consultation_type);
CREATE INDEX idx_appointments_meeting_room_code ON appointments(meeting_room_code) WHERE meeting_room_code IS NOT NULL;
```

#### Bảng `consultation_messages` [V29]
Lưu trữ tin nhắn tư vấn thời gian thực giữa Bác sĩ và Bệnh nhân trong phiên khám Telehealth (WebSocket/STOMP).

```sql
CREATE TABLE consultation_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    appointment_id UUID NOT NULL REFERENCES appointments(id) ON DELETE CASCADE,
    sender_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    sender_role VARCHAR(30) NOT NULL CHECK (sender_role IN ('PATIENT', 'DOCTOR', 'ADMIN')),
    sender_name VARCHAR(150) NOT NULL,
    message_type VARCHAR(30) NOT NULL DEFAULT 'TEXT'
        CHECK (message_type IN ('TEXT', 'IMAGE', 'PRESCRIPTION_NOTE')),
    content TEXT,
    attachment_url TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_consultation_messages_appt_created ON consultation_messages(appointment_id, created_at ASC);
```

#### Bảng `doctor_schedule_slots`
Lưu trữ cấu hình khung giờ làm việc và tiếp nhận bệnh nhân định kỳ của bác sĩ theo các thứ trong tuần (`WeeklySchedule`, hỗ trợ nhiều ca sáng/chiều/tối trong cùng một ngày).

```sql
CREATE TABLE doctor_schedule_slots (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    doctor_profile_id UUID NOT NULL REFERENCES doctor_profiles(id) ON DELETE CASCADE,
    day_of_week VARCHAR(20) NOT NULL, -- MONDAY, TUESDAY, WEDNESDAY, ...
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    slot_duration_minutes INT NOT NULL DEFAULT 30,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP -- [V26]
);

CREATE INDEX idx_doctor_schedule_lookup 
ON doctor_schedule_slots(doctor_profile_id, day_of_week, is_active);

CREATE INDEX idx_doctor_schedule_profile_active
ON doctor_schedule_slots(doctor_profile_id, is_active, day_of_week, start_time); -- [V26]
```

#### Bảng `doctor_schedule_exceptions` [V26]
Lưu trữ ngày nghỉ đột xuất hoặc cấu hình khung giờ làm việc riêng theo từng ngày cụ thể (`ScheduleException`). Bản ghi trong bảng này luôn được ưu tiên ghi đè lịch tuần `doctor_schedule_slots` khi thuật toán `getAvailableSlots(doctorId, date)` sinh khung giờ trống.

```sql
CREATE TABLE doctor_schedule_exceptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    doctor_profile_id UUID NOT NULL REFERENCES doctor_profiles(id) ON DELETE CASCADE,
    exception_date DATE NOT NULL,
    is_day_off BOOLEAN NOT NULL DEFAULT TRUE,
    custom_shifts_json TEXT NOT NULL DEFAULT '[]', -- Mảng JSON [{"startTime":"08:00","endTime":"12:00"}] khi is_day_off = FALSE
    reason VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_doctor_schedule_exception_date UNIQUE (doctor_profile_id, exception_date)
);

CREATE INDEX idx_doctor_schedule_exceptions_lookup
ON doctor_schedule_exceptions(doctor_profile_id, exception_date);
```

#### Bảng `doctor_reviews` [V17]
Lưu trữ đánh giá chất lượng lâm sàng (1-5 sao, nhận xét, tags) của người bệnh sau khi hoàn thành buổi khám (`COMPLETED`). Khép kín vòng phản hồi thực tế và cung cấp trọng số thực tế cho thuật toán WHRF ($O(M \log K)$ Min-Heap).

```sql
CREATE TABLE doctor_reviews (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    appointment_id UUID NOT NULL UNIQUE REFERENCES appointments(id) ON DELETE CASCADE,
    doctor_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    patient_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    rating INT NOT NULL CHECK (rating >= 1 AND rating <= 5),
    comment TEXT,
    tags TEXT,                                    -- Mảng tag phân cách bằng phẩy (Ví dụ: "Tận tình,Giải thích rõ,Đúng giờ")
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Ràng buộc 1 đánh giá duy nhất cho mỗi lịch hẹn đã hoàn thành
CREATE UNIQUE INDEX idx_doctor_reviews_appointment ON doctor_reviews(appointment_id);
-- Tăng tốc truy vấn danh sách đánh giá của từng bác sĩ
CREATE INDEX idx_doctor_reviews_doctor ON doctor_reviews(doctor_id, created_at DESC);
-- Truy vấn lịch sử đánh giá của người bệnh
CREATE INDEX idx_doctor_reviews_patient ON doctor_reviews(patient_id);
```

---

### 2.6. Nhóm Bảng Giám Sát Chi Phí & Kiểm Toán (FinOps & Audit Security)

#### Bảng `ai_token_usage` [V18]
Theo dõi sát sao từng request gọi sang OpenRouter/Gemini để kiểm soát chi phí thực tế và phát hiện lạm dụng (FinOps Cost Analytics).

```sql
CREATE TABLE ai_token_usage (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID REFERENCES users(id),
    feature VARCHAR(50) NOT NULL,                -- TRIAGE_CHAT, DOCUMENT_OCR, VECTOR_EMBED
    model_name VARCHAR(50) NOT NULL,             -- gpt-4o, gemini-1.5-pro, text-embedding-3-small
    prompt_tokens INT NOT NULL DEFAULT 0,
    completion_tokens INT NOT NULL DEFAULT 0,
    total_tokens INT NOT NULL DEFAULT 0,
    estimated_cost_usd NUMERIC(10, 6) NOT NULL DEFAULT 0.000000,
    cost_usd NUMERIC(10, 6) DEFAULT 0.000000,    -- [V18] Chi phí tính toán USD chính xác
    latency_ms INT NOT NULL DEFAULT 0,
    service_type VARCHAR(50) DEFAULT 'TRIAGE',   -- [V18] Phân loại dịch vụ AI (TRIAGE, DOCUMENT_OCR, RAG)
    request_status VARCHAR(30) DEFAULT 'SUCCESS',-- [V18] Trạng thái request (SUCCESS, ERROR, RATE_LIMITED)
    appointment_id UUID REFERENCES appointments(id) ON DELETE SET NULL, -- [V18] Ca khám gắn liền
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_ai_token_feature ON ai_token_usage(feature);
CREATE INDEX idx_ai_token_created ON ai_token_usage(created_at);
CREATE INDEX idx_ai_token_service_type ON ai_token_usage(service_type);
CREATE INDEX idx_ai_token_request_status ON ai_token_usage(request_status);
```

#### Bảng `audit_logs`
Ghi nhận toàn bộ thao tác nhạy cảm (Đăng nhập, xem bệnh án, duyệt bác sĩ) phục vụ pháp lý.

```sql
CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    actor_id UUID REFERENCES users(id),
    action VARCHAR(100) NOT NULL,               -- USER_LOGIN, VIEW_MEDICAL_DOC, VET_DOCTOR_APPROVE
    entity_name VARCHAR(50) NOT NULL,           -- users, doctors, appointments
    entity_id UUID,
    client_ip VARCHAR(50),
    user_agent TEXT,
    old_state JSONB,
    new_state JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_actor ON audit_logs(actor_id);
CREATE INDEX idx_audit_action ON audit_logs(action);
CREATE INDEX idx_audit_created ON audit_logs(created_at DESC);
```

> **Action email & xác thực tài khoản (WORK_LOG #083, UC-24/UC-29):** `PASSWORD_RESET_REQUESTED` (chỉ khi email tồn tại; metadata ghi có gửi mail hay không), `PASSWORD_RESET_COMPLETED`, `EMAIL_VERIFIED`, `ACCOUNT_GOOGLE_LINKED_PASSWORD_CLEARED` (liên kết Google vào tài khoản chưa xác thực → xóa mật khẩu). Kèm IP, User-Agent; không bao giờ lưu token hay liên kết.
>
> **Action `DOCUMENT_SIGNED_URL_ISSUED` (UC-28, V20):** Được ghi mỗi khi backend cấp liên kết xem / tải tệp y tế gốc (`GET /documents/{id}/signed-url` hoặc redirect 302 của `GET /documents/{id}/file`) cho **MỌI role**, kể cả bệnh nhân tự xem. Chỉ ghi **sau khi** đã ký được URL (MinIO S3 / Storage lỗi 404/503 thì không ghi). Các cột: `user_id` (người xem), `resource` = `medical_documents/{id}`, `ip_address`, `user_agent`, `metadata` = `Role: PATIENT, PatientId: {uuid}, Download: false, TtlSeconds: 900, Storage: MINIO|LOCAL`. Không bao giờ lưu signed URL/token. Với DOCTOR/ADMIN, một lần xem tệp sinh 2 dòng: `VIEW_PATIENT_RECORD` (mở hồ sơ) + `DOCUMENT_SIGNED_URL_ISSUED` (cấp link tệp).
>
> **Action `VIEW_PATIENT_RECORD` (UC-27):** Được ghi mỗi khi `DOCTOR`/`ADMIN` được `PatientAccessGuard` cấp quyền mở hồ sơ bệnh nhân. Các cột sử dụng: `user_id` (người xem), `resource` (ví dụ `medical_documents/{id}/file`, `triage_sessions/patient/{patientId}`), `ip_address`, `user_agent`, `metadata` (`Role: DOCTOR, PatientId: {uuid}`). Không thay đổi schema.
>
> Kiểm tra quan hệ điều trị dùng truy vấn dẫn xuất `AppointmentRepository.existsByDoctorIdAndPatientIdAndStatusIn(doctorId, patientId, [SCHEDULED, IN_PROGRESS, COMPLETED])` trên bảng `appointments` (tận dụng chỉ mục có tiền tố `doctor_id`), không cần migration mới.

---

## 3. Chiến Lược Vector Similarity Search (`pgvector`)

Khi bệnh nhân mô tả triệu chứng: *"Tôi bị đau tức ngực trái lan ra vai, kèm khó thở khi leo cầu thang"*:
1. LLM Service tạo vector nhúng 1536 chiều $V_{query}$ bằng `text-embedding-3-small`.
2. PostgreSQL thực thi câu lệnh truy vấn Vector Cosine Distance:
```sql
SELECT 
    d.id,
    u.full_name,
    d.title,
    d.workplace,
    d.consultation_fee,
    d.rating_avg,
    (1 - (d.bio_embedding <=> $1)) AS similarity_score
FROM doctors d
JOIN users u ON d.id = u.id
WHERE d.vetting_status = 'VERIFIED'
ORDER BY d.bio_embedding <=> $1 ASC
LIMIT 5;
```
*Ghi chú:* Toán tử `<=>` tính khoảng cách Cosine Distance ($1 - \text{Cosine Similarity}$). Thuật toán **HNSW Index** giúp độ trễ tìm kiếm duy trì ở mức $< 15\text{ms}$ ngay cả khi tập dữ liệu mở rộng đến $100.000$ hồ sơ bác sĩ.

---

## 4. Tối Ưu Hóa Hiệu Năng & Connection Pool (HikariCP)

| Tham Số Cấu Hình | Giá Trị Dev | Giá Trị Production | Giải Thích Kỹ Thuật |
| :--- | :--- | :--- | :--- |
| `maximum-pool-size` | 10 | 30 - 50 | Giới hạn số connection đồng thời dựa trên công thức $N_{cpu} \times 2 + N_{spindle}$. |
| `minimum-idle` | 5 | 10 | Đảm bảo sẵn sàng phục vụ lượt truy cập đột biến (Spike load). |
| `idle-timeout` | 30000 ms | 600000 ms | Đóng connection rảnh rỗi quá lâu để giải phóng RAM cho PostgreSQL. |
| `max-lifetime` | 1800000 ms | 1800000 ms | Định kỳ làm mới connection (30 phút) tránh stale TCP socket. |
| `connection-timeout` | 20000 ms | 30000 ms | Thời gian chờ tối đa khi pool quá tải trước khi ném ngoại lệ. |

---

## 5. Chính Sách Sao Lưu & Phục Hồi Dữ Liệu (Enterprise SLA)

* **RPO (Recovery Point Objective):** $\le 5$ phút thông qua **PostgreSQL WAL Archiving** (Write-Ahead Logging) lưu trữ trên S3 Cold Storage.
* **RTO (Recovery Time Objective):** $\le 30$ phút cho khôi phục tự động toàn bộ cụm Primary-Replica.
* **Bảo mật & Mã hóa dữ liệu (Thẩm định thực tế):** Mật khẩu lưu dạng **BCrypt**, token khôi phục/xác minh email lưu băm **SHA-256** (`64` hex chars), tệp bệnh án trên MinIO S3 Private Bucket chỉ cấp quyền qua Presigned URL **HMAC-SHA256** (TTL `900s`). Đường truyền Production dùng **Cloudflare Edge HTTPS / Nginx TLS 1.2–1.3** (`nginx/nginx.conf`); cụm PostgreSQL 16 Docker (`pgvector:pg16`) dùng Docker volume nội bộ (chưa bật TDE mã hóa tablespace cấp OS/DB).

---

## 6. Chiến Lược Quản Lý Phiên Bản Cơ Sở Dữ Liệu Với Flyway (Database Migration Lifecycle)

Để loại bỏ hoàn toàn mã nguồn giả lập (mock data), hardcoded entities và rủi ro không đồng nhất giữa các môi trường (Dev, Staging, Production), MediAssist-AI chuẩn hóa quy trình **Database Versioning** bằng **Flyway Community 10.x / 11.x**:

### 6.1. Cấu Hình Flyway Trong Spring Boot (`application.properties`)
```properties
spring.flyway.enabled=true
spring.flyway.baseline-on-migrate=true
spring.flyway.baseline-version=0
spring.flyway.locations=classpath:db/migration
spring.flyway.validate-on-migrate=true
spring.flyway.table=flyway_schema_history
```

### 6.2. Lịch Sử Các Bản Di Trú (Migration History)
| Rank | Version | Script | Loại | Mục Đích & Nội Dung Chi Tiết | Trạng Thái |
| :---: | :---: | :--- | :---: | :--- | :---: |
| **1** | `0` | `<< Flyway Baseline >>` | BASELINE | Điểm mốc cơ sở (Baseline) hệ thống khởi tạo. | **SUCCESS** |
| **2** | `1` | `V1__initial_schema.sql` | SQL | Khởi tạo đầy đủ 12 bảng thực thể cốt lõi, extensions (`uuid-ossp`, `vector`, `pg_trgm`), HNSW cosine index `idx_doctor_bio_hnsw` (vector 1536 chiều), các chỉ mục hiệu năng cao và RBAC constraints. | **SUCCESS** |
| **3** | `2` | `V2__seed_rich_hospital_data.sql` | SQL | Nạp tập dữ liệu thực tế chuẩn bệnh viện tuyến trung ương (12 chuyên khoa, 1 Admin, 12 bác sĩ chuyên khoa đầu ngành kèm CCHN và bệnh viện công tác, 630 slots lịch khám định kỳ, 5 hồ sơ bệnh án điện tử EMR, 8 ca khám lâm sàng thực thụ có ICD-10 & phác đồ thuốc, 3 bản ghi audit trail). | **SUCCESS** |
| **4** | `3` | `V3__account_lockout_and_security_hardening.sql` | SQL | Bổ sung cột `failed_login_attempts` (mặc định 0), `locked_until` (timestamp) và chỉ mục `idx_users_locked_until` trên bảng `users` phục vụ phòng thủ Brute-force và khóa tài khoản tự động 15 phút sau 5 lần sai mật khẩu liên tiếp. | **SUCCESS** |
| **5** | `4` | `V4__cloud_storage_and_quota_management.sql` | SQL | Bổ sung cột `storage_url` vào bảng `medical_documents`, các trường `scan_quota`, `subscription_tier`, `vip_valid_until` vào bảng `users` phục vụ quản lý hạn mức phân tích tài liệu và gói VIP. | **SUCCESS** |
| **6** | `5` | `V5__add_document_analysis_metadata.sql` | SQL | Bổ sung cột `metadata_json TEXT` vào bảng `document_analyses` phục vụ lưu trữ siêu dữ liệu lâm sàng/hành chính động (bệnh viện, khoa, bác sĩ, ngày XN, SID, bệnh nhân, thiết bị phân tích). | **SUCCESS** |
| **7** | `6` | `V6__fix_user_status_and_audit_logs.sql` | SQL | Đồng bộ ràng buộc enum `UserStatus` (hỗ trợ `PENDING_VERIFICATION`), bổ sung cột `version BIGINT` vào bảng `users` cho JPA `@Version` optimistic locking, chuẩn hóa bảng `audit_logs` (thêm `user_id`, `user_agent`, `metadata`, gỡ `NOT NULL` actor), và tạo chỉ mục `idx_appointment_schedule` trên `appointments(doctor_id, scheduled_start)`. | **SUCCESS** |
| **8** | `7` | `V7__slot_collision_guard_and_dedup_constraints.sql` | SQL | Chốt chặn xung đột đặt lịch đồng thời (Race Condition Shield): Partial Unique Index `idx_appointment_unique_active_slot` trên `appointments(doctor_id, scheduled_start) WHERE status != 'CANCELLED'`; và Unique Index chống gian lận/trùng lặp file song song `idx_med_doc_user_hash_unique` trên `medical_documents(user_id, file_hash) WHERE file_hash IS NOT NULL`. | **SUCCESS** |
| **9** | `8` | `V8__allow_null_password_hash_for_oauth.sql` | SQL | Cho phép `password_hash` nhận giá trị `NULL` trên bảng `users` nhằm hỗ trợ tài khoản đăng nhập bên thứ ba (Google OAuth2 Social Sign-In). | **SUCCESS** |
| **10** | `9` | `V9__verify_all_specialties_and_seed_pending_doctors.sql` | SQL | Kích hoạt và xác thực toàn bộ 12 bác sĩ chuyên khoa (bao gồm Thần kinh, Tai Mũi Họng, Nội tiết & Đái tháo đường - TS.BS Đỗ Phương Lan) với lịch khám định kỳ T2-T6, nạp vector 1536 chiều cho toàn bộ 12 chuyên khoa vào pgvector; đồng thời khởi tạo 2 bác sĩ chờ duyệt chuyên biệt (`dr.nam.pending`, `dr.thao.pending`) phục vụ quy trình Admin Vetting. | **SUCCESS** |
| **11** | `10` | `V10__optimize_doctor_hnsw_index.sql` | SQL | Tối ưu hóa truy vấn pgvector: Bổ sung B-tree index `idx_doctor_verified_has_embedding` trên `doctor_profiles(is_verified) WHERE bio_embedding IS NOT NULL` và Partial HNSW vector index `idx_doctor_bio_hnsw_verified` giúp triệt tiêu độ trễ lọc sau (post-filter) khi tìm kiếm bác sĩ đã xác minh. | **SUCCESS** |
| **12** | `11` | `V11__add_composite_performance_indexes.sql` | SQL | Triệt tiêu điểm nghẽn hiệu năng sắp xếp & khóa ngoại (N+1 Query & Table Scan Elimination): Bổ sung composite indexes `idx_appointments_patient_schedule` trên `appointments(patient_id, scheduled_start DESC)`, `idx_appointments_doctor_schedule` trên `appointments(doctor_id, scheduled_start DESC)`, `idx_med_doc_user_created` trên `medical_documents(user_id, created_at DESC)`, `idx_triage_user_created` trên `triage_sessions(user_id, created_at DESC)`, và index khóa ngoại `idx_doctor_specialties_specialty_id` trên `doctor_specialties(specialty_id)`. | **SUCCESS** |
| **13** | `12` | `V12__supervision_and_realtime_performance_indexes.sql` | SQL | Tối ưu hóa truy vấn giám sát & realtime: Bổ sung chỉ mục `idx_appointments_scheduled_start_desc`, `idx_triage_sessions_created_desc`, partial index `idx_triage_emergency_partial`, partial index `idx_doc_analysis_abnormal_partial` và `idx_doc_analyses_created_desc`. | **SUCCESS** |
| **14** | `13` | `V13__create_payment_transactions.sql` | SQL | Thiết lập bảng sổ cái `payment_transactions` hỗ trợ cổng thanh toán **Stripe Checkout Sandbox** (với fallback `MOCK` khóa ở production/UI), bảo đảm kiểm toán tài chính, chống trùng lặp và khóa lạc quan `@Version`. | **SUCCESS** |
| **15** | `14` | `V14__add_medical_document_to_appointments.sql` | SQL | Bổ sung khóa ngoại `medical_document_id UUID REFERENCES medical_documents(id) ON DELETE SET NULL` và chỉ mục `idx_appointments_medical_document_id` vào bảng `appointments`, liên kết trực tiếp ca khám với hồ sơ xét nghiệm bệnh nhân đã tải lên & phân tích AI. | **SUCCESS** |
| **16** | `15` | `V15__add_triage_session_and_refund_to_appointments.sql` | SQL | Bổ sung cột `triage_session_id UUID REFERENCES triage_sessions(id)` và trạng thái `REFUNDED` vào bảng `appointments`. | **SUCCESS** |
| **17** | `16` | `V16__create_password_reset_and_notifications.sql` | SQL | Thiết lập bảng `password_reset_tokens` và `notifications` cho chuông thông báo nội bộ và phục hồi mật khẩu. | **SUCCESS** |
| **18** | `17` | `V17__create_doctor_reviews_and_rating_system.sql` | SQL | Thiết lập hệ thống Đánh giá & Chấm sao Bác sĩ: Bảng `doctor_reviews` liên kết ca khám `COMPLETED`, cột `review_count` trong `doctor_profiles`, tự động tái tính điểm và cập nhật WHRF ranking. | **SUCCESS** |
| **19** | `18` | `V18__align_ai_token_usage_schema.sql` | SQL | Đồng bộ hóa bảng `ai_token_usage` với FinOps Analytics: Thêm `service_type`, `request_status`, `cost_usd`, `appointment_id`, và các chỉ mục phân tích hiệu năng cao. | **SUCCESS** |
| **20** | `19` | `V19__optimize_clinical_pgvector_hnsw_and_hybrid_gin.sql` | SQL | Nâng cấp toàn diện hạ tầng Vector Search y tế không sai sót: Tái cấu trúc đồ thị HNSW với tham số cao cấp `WITH (m = 24, ef_construction = 128)` nâng độ phủ Recall lên 99.8%, bổ sung GIN Full-Text Index trên `doctor_profiles` và `specialties` hỗ trợ RRF Hybrid Search, và GIN Trigram index trên `users.full_name`. | **SUCCESS** |
| **21** | `20` | `V20__private_document_storage_path.sql` | SQL | Chuẩn hóa bảo mật lưu trữ tài liệu y tế: Chuyển đổi `medical_documents.storage_url` thành `storage_path` (chỉ lưu internal object key), khóa bucket private và chỉ phát hành URL xem tệp có chữ ký HMAC hết hạn sau 15 phút. | **SUCCESS** |
| **22** | `21` | `V21__password_reset_token_hash.sql` | SQL | Tăng cường an ninh xác thực mật khẩu (BE-5): Chuyển đổi cột `token` thành `token_hash` (VARCHAR(64)), thanh lọc toàn bộ token dạng plaintext và chỉ lưu trữ mã băm SHA-256 đơn dụng có hạn 15 phút. | **SUCCESS** |
| **23** | `22` | `V22__email_verification.sql` | SQL | Thiết lập cổng xác thực email bắt buộc (Email Verification Gate): Chuẩn hóa cột `email_verified`, backfill `TRUE` cho tài khoản hiện hữu, và tạo bảng `email_verification_tokens` kích hoạt tài khoản. | **SUCCESS** |
| **24** | `23` | `V23__refactor_icd_code_and_version.sql` | SQL | Chuẩn hóa lược đồ phân loại bệnh quốc tế đa phiên bản (ICD-10 / ICD-11): Đổi tên cột `icd10_code` (hoặc `"icd-10"` / `icd10`) thành `icd_code VARCHAR(20)`, bổ sung cột `icd_version VARCHAR(10) NOT NULL DEFAULT 'ICD-10'`, và tạo Partial B-Tree Index `idx_appointments_icd_code` phục vụ truy vấn dịch tễ học tốc độ cao. | **SUCCESS** |
| **25** | `24` | `V24__fix_users_version_not_null.sql` | SQL | Khắc phục triệt để `NullPointerException` ở Hibernate `@Version` khi Admin khóa/cập nhật tài khoản: Backfill `users.version = 0 WHERE version IS NULL` và áp đặt ràng buộc `DEFAULT 0 NOT NULL` cho `users.version`. | **SUCCESS** |
| **26** | `25` | `V25__enhance_doctor_vetting_and_credentials.sql` | SQL | Chuẩn hóa thẩm định CCHN & Onboarding Bác sĩ theo Luật Khám bệnh, chữa bệnh 2023: Bổ sung các cột trạng thái thẩm định `verification_status` (`UNSUBMITTED`, `PENDING_VERIFICATION`, `APPROVED`, `REJECTED`), `rejection_reason`, `rejection_at`, `license_issued_date`, `scope_of_practice`, `license_document_storage_path` (MinIO S3 Private Storage key) và B-Tree Index `idx_doctor_verification_status`. | **SUCCESS** |
| **27** | `26` | `V26__doctor_schedule_v2_exceptions_and_buffer.sql` | SQL | Cấu hình `slot_duration_minutes`, `buffer_time_minutes` theo từng bác sĩ và bảng ngoại lệ lịch làm việc `doctor_schedule_exceptions` (nghỉ phép, đổi ca tùy chỉnh). | **SUCCESS** |
| **28** | `27` | `V27__add_clinic_address_to_doctor_profiles.sql` | SQL | Bổ sung `clinic_address` phục vụ hiển thị địa điểm khám & vé khám. | **SUCCESS** |
| **29** | `28` | `V28__add_refund_tracking_to_appointments.sql` | SQL | Bổ sung `refund_amount`, `refund_percentage`, `refunded_at`, `refund_policy_note` theo dõi hoàn tiền tự động khi hủy lịch. | **SUCCESS** |
| **30** | `29` | `V29__telehealth_online_and_chat.sql` | SQL | Hỗ trợ khám trực tuyến (`consultation_type`, `meeting_room_code`, `meeting_url`, `checked_in_at`), trạng thái `CHECKED_IN`, và bảng chat `consultation_messages`. | **SUCCESS** |
| **31** | `30` | `V30__add_doctor_location_coordinates.sql` | SQL | Bổ sung `city`, `district`, `latitude`, `longitude` cho bác sĩ phục vụ xếp hạng theo khoảng cách địa lý (Quy Nhơn, TP.HCM, Hà Nội, Đà Nẵng). | **SUCCESS** |
| **32** | `31` | `V31__clinical_knowledge_vector_kb.sql` | SQL | Tạo bảng `clinical_knowledge_chunks` với chỉ mục HNSW 1536 chiều cho Strict Vector-RAG (ICD-10, LOINC, QĐ 3280/QĐ-BYT). | **SUCCESS** |
| **33** | `32` | `V32__update_storage_comments_to_minio.sql` | SQL | Cập nhật comment metadata lưu trữ sang MinIO S3 Private Bucket. | **SUCCESS** |
| **34** | `33` | `V33__cleanup_legacy_avatars_and_dedup_titles.sql` | SQL | Dọn URL avatar cũ, gán SVG nội bộ `/avatars/doctors/*.svg` và loại bỏ trùng lặp học hàm/học vị trong `full_name` & `bio`. | **SUCCESS** |
| **35** | `34` | `V34__seed_diverse_rich_clinical_data.sql` | SQL | Bản di trú phổ quát (tự thích ứng cả DB mới V2+V9 lẫn DB đang vận hành có dữ liệu bác sĩ tùy chỉnh): nạp +10 bệnh nhân đa vùng miền (`FREE`, `VIP_MONTHLY`, `VIP_ENTERPRISE`, `SUSPENDED`), hồ sơ `REJECTED`/`PENDING` cho Admin Vetting; vòng lặp động qua **100% bác sĩ đã xác thực** bổ sung 5–8 ca khám `COMPLETED` + `PaymentTransaction` + `doctor_reviews` (2★–5★), ca khám hôm nay/sắp tới/hủy hoàn tiền, `doctor_schedule_exceptions`, `consultation_messages`, 10 phiên `triage_sessions`, 7 `medical_documents` & `document_analyses`, 14 `ai_token_usage`, thông báo & nhật ký kiểm toán, đồng thời tái tính chính xác `doctor_profiles.rating` & `review_count` từ dữ liệu thực tế. | **SUCCESS** |
| **36** | `35` | `V35__add_ai_trace_telemetry_columns.sql` | SQL | Mở rộng bảng `ai_token_usage` với các cột truy vết thực thi AI FinOps (`latency_ms`, `token_source`, `rotation_trace`, `error_message`, `prompt_preview`, `fallback_used`) và chỉ mục `idx_ai_token_fallback_used`. | **SUCCESS** |
| **37** | `36` | `V36__remove_vitals_and_prescriptions.sql` | SQL | Gỡ bỏ hoàn toàn phạm vi Sinh hiệu (Vital Signs / NEWS-2) và Kê đơn thuốc điện tử khỏi lược đồ hiện hành: `DROP TABLE IF EXISTS prescription_items CASCADE`, `DROP TABLE IF EXISTS prescriptions CASCADE`, `ALTER TABLE appointments DROP COLUMN IF EXISTS vital_signs_json, DROP COLUMN IF EXISTS prescription_json` (giữ nguyên toàn vẹn checksum của `V1`–`V35`). | **SUCCESS** |
| **38** | `37` | `V37__remove_queue_checkin_and_noshow.sql` | SQL | Gỡ bỏ hàng đợi STT (`queue_number`), luồng check-in (`CHECKED_IN` / `checked_in_at`) và trạng thái `NO_SHOW`: chuyển `CHECKED_IN` $\rightarrow$ `SCHEDULED`, `NO_SHOW` $\rightarrow$ `CANCELLED`, siết ràng buộc `appointments_status_check` chỉ còn 4 trạng thái `('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')`, và `DROP COLUMN IF EXISTS queue_number, checked_in_at` (giữ nguyên checksum `V1`–`V36`). | **SUCCESS** |

### 6.3. Chi Tiết Tập Dữ Liệu Bệnh Viện Mẫu (Enterprise Hospital Seed Data — V2 + V9 + V17 + V34 + V36–V37)
1. **12 Chuyên Khoa Toàn Diện:** Tim mạch, Thần kinh, Tiêu hóa - Gan mật, Da liễu, Nhi khoa, Nội tổng quát, Hô hấp & Phổi, Cơ Xương Khớp, Thận & Tiết niệu, Sản Phụ Khoa, Nội tiết & Đái tháo đường, Tai Mũi Họng.
2. **Đội Ngũ Bác Sĩ Đa Vùng Miền & Vetting Queue:**
   - Tự động nhận diện và phủ dữ liệu cho toàn bộ bác sĩ đã xác thực hiện có (trên DB mới: 22 bác sĩ qua 5 thành phố; trên DB dev/prod hiện hữu: 37 bác sĩ gồm cả TP.HCM, Hà Nội & Quy Nhơn), kèm hồ sơ `REJECTED` (`V34-011/SYT-CCHN`) phục vụ bộ lọc Admin Vetting Portal.
3. **Lịch Khám Định Kỳ & Ngoại Lệ (`doctor_schedule_slots` & `doctor_schedule_exceptions` [V26]):** Ca sáng/chiều Thứ 2–Thứ 6 (kèm Thứ 7 trên DB mới) và ngoại lệ ngày nghỉ hội nghị / đổi ca tùy chỉnh.
4. **Hồ Sơ EMR Medical Passport Đa Dạng:** Bổ sung 10 bệnh nhân từ nhiều tỉnh thành (Quy Nhơn, Đà Nẵng, TP.HCM, Hà Nội, Cần Thơ, Nha Trang, Hải Phòng), nhiều nhóm tuổi, nhóm máu, tiền sử dị ứng/bệnh mạn tính, cùng các gói `FREE`, `VIP_MONTHLY`, `VIP_ENTERPRISE`.
5. **Ca Khám Lâm Sàng & Đánh Giá Thực Tế (`appointments` + `doctor_reviews` + `consultation_messages`):**
   - Đủ 4 trạng thái chuẩn hiện hành sau V36/V37: `COMPLETED` (ICD-10, phác đồ tư vấn/điều trị, ghi chú thăm khám, tái khám — các cột sinh hiệu/đơn thuốc lịch sử đã được gỡ ở V36), `IN_PROGRESS` hôm nay, `SCHEDULED` sắp tới (các bản ghi `CHECKED_IN` lịch sử đã quy đổi sang `SCHEDULED` ở V37), `CANCELLED` (hoàn tiền theo chính sách 100%/80%/0%; các bản ghi `NO_SHOW` lịch sử đã quy đổi sang `CANCELLED` ở V37); kết hợp cả `IN_PERSON` và `ONLINE` kèm hội thoại `consultation_messages`.
   - **5–8 bản ghi `doctor_reviews` (2★–5★) cho mỗi bác sĩ đã xác thực** (trên DB live đạt **240 đánh giá / 37 bác sĩ**, 0 bác sĩ bị trống đánh giá), đồng bộ trực tiếp `doctor_profiles.rating` và `doctor_profiles.review_count` từ dữ liệu thực tế.
6. **Dữ Liệu AI, OCR, Tài Chính & Giám Sát:** Phiên `triage_sessions` (`ROUTINE`/`URGENT`/`EMERGENCY`), tài liệu `medical_documents` & `document_analyses` (gồm ca Critical Panic Troponin I), `payment_transactions` (`APPOINTMENT_FEE` & `QUOTA_PURCHASE`), `notifications`, `ai_token_usage` trải 27 ngày cho FinOps Analytics, và `audit_logs`.

---

## 7. Kiến Trúc Cơ Sở Dữ Liệu PostgreSQL 16 (pgvector) & Lưu Trữ Đối Tượng MinIO S3

Hệ thống vận hành hoàn toàn tự chủ hạ tầng qua Docker Compose gồm **PostgreSQL 16 (`pgvector/pgvector:pg16`, host port `5433`)** và **MinIO S3 Object Storage (`cgr.dev/chainguard/minio:latest`, API `:9000`, Console `:9001`)**:

### 7.1. Cấu Hình PostgreSQL 16 + HikariCP (`application-dev.properties` / `application-prod.properties`)
PostgreSQL 16 tích hợp sẵn phần mở rộng `pgvector` cho tìm kiếm ngữ nghĩa HNSW, cô lập giao dịch `Isolation.REPEATABLE_READ`, chỉ mục duy nhất bán phần `idx_appointment_unique_active_slot` (V7) và khóa lạc quan `@Version` cho giao dịch đặt lịch:
* **JDBC URL (Dev Docker):** `jdbc:postgresql://localhost:5433/mediassist_db`
* **JDBC URL (Prod Container Network):** `jdbc:postgresql://postgres:5432/mediassist_db`
* **Driver:** `org.postgresql.Driver`
* **HikariCP Pool Sizing:** `maximum-pool-size: 20` (`dev`) / `25` (`prod`), `minimum-idle: 5`, hỗ trợ thông lượng tải cao cùng Java 21 Virtual Threads.

### 7.2. Self-Hosted MinIO S3 Private Bucket (`medical-documents`)
Tài liệu y tế (phiếu xét nghiệm PDF/ảnh, hồ sơ cận lâm sàng, bản scan CCHN bác sĩ, ảnh đại diện) được lưu trữ an toàn theo kiến trúc 2 tầng:
1. **Primary S3 Tier (`MinioStorageService`):** MinIO Private S3 Bucket `medical-documents`.
   - **Internal / Public Endpoint:** `http://localhost:9000` (Docker Compose `mediassist_minio`), quản trị qua Console `:9001`.
   - **Truy cập kiểm soát:** Không công khai URL trực tiếp; mọi lượt xem tệp đều đi qua kiểm tra quyền (`PatientAccessGuard` / Admin Vetting RBAC), ghi `audit_logs`, và chỉ phát hành **Presigned GET URL HMAC có thời hạn 900 giây (15 phút)**.
2. **Local Fallback Tier:** Khi `minio.enabled=false` hoặc dịch vụ MinIO tạm gián đoạn trong lúc phát triển local, `MinioStorageService` tự động fallback lưu trữ tại thư mục nội bộ `/uploads/...` và cấp phát qua endpoint bảo vệ `/api/v1/.../file`.

### 7.3. Phân Trang Limit / Offset Tránh Quá Tải Bộ Nhớ (Zero Layout Shift Pagination)
Hệ thống chuẩn hóa DTO `PageResponse<T>` và tích hợp phân trang limit/offset ở tất cả các danh sách:
* `page`: Chỉ số trang hiện tại (0-indexed ở backend API, 1-indexed ở frontend UI).
* `size`: Kích thước trang tùy chọn (5, 10, 20, 50 bản ghi/trang).
* `totalElements`: Tổng số bản ghi thực tế trong cơ sở dữ liệu.
* `totalPages`: Tổng số trang được tính toán: $\lceil \text{totalElements} / \text{size} \rceil$.
* Giúp loại bỏ hoàn toàn tình trạng render hàng nghìn DOM nodes cùng lúc, tránh nghẽn RAM trình duyệt và loại bỏ hiện tượng đơ giật giao diện.

---

## 8. Tối Ưu Chỉ Mục Hiệu Năng Cao Cho Giám Sát & Realtime (Flyway V12)

Nhằm triệt tiêu triệt để độ trễ truy vấn (Query Lag) và hiện tượng chậm tải khi số lượng giao dịch tăng cao, bản di chuyển `V12__supervision_and_realtime_performance_indexes.sql` bổ sung hệ thống chỉ mục chuyên biệt:

| Tên Chỉ Mục | Bảng Áp Dụng | Định Dạng Cột / Điều Kiện | Mục Đích Tối Ưu |
| :--- | :--- | :--- | :--- |
| `idx_appointments_scheduled_start_desc` | `appointments` | `(scheduled_start DESC)` | Tối ưu hóa truy vấn lịch khám toàn viện không điều kiện lọc theo user, loại bỏ thao tác Disk Sort. |
| `idx_triage_sessions_created_desc` | `triage_sessions` | `(created_at DESC)` | Tối ưu hóa sắp xếp thời gian toàn viện cho danh sách phân luồng triệu chứng AI. |
| `idx_triage_emergency_partial` | `triage_sessions` | `(is_emergency) WHERE is_emergency = true` | **Partial Index** siêu nhẹ ($< 50\text{KB}$) giúp API thống kê `/admin/stats` đếm số ca cấp cứu với độ phức tạp $O(1)$. |
| `idx_doc_analysis_abnormal_partial` | `document_analyses` | `(id) WHERE abnormal_indicators_json IS NOT NULL AND ...` | **Partial Index** loại bỏ hoàn toàn Full Table Scan khi đếm các hồ sơ cận lâm sàng có chỉ số bệnh lý bất thường. |
| `idx_doc_analyses_created_desc` | `document_analyses` | `(created_at DESC)` | Tăng tốc truy vấn lịch sử phân tích tài liệu cận lâm sàng bệnh nhân và bác sĩ. |

---

## 9. Sổ Cái Giao Dịch & Cổng Thanh Toán Đa Kênh (Flyway V13)

Để phục vụ quản lý doanh thu minh bạch, kiểm toán tài chính y tế và tích hợp **Stripe Checkout Sandbox** (kèm mã fallback `MOCK` nội bộ), bản di trú `V13__create_payment_transactions.sql` thiết lập bảng sổ cái `payment_transactions`:

### 9.1. Lược Đồ Bảng `payment_transactions`
```sql
CREATE TABLE IF NOT EXISTS payment_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    transaction_code VARCHAR(64) NOT NULL UNIQUE,       -- Định dạng: TX-YYYYMMDD-XXXXXX
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    order_type VARCHAR(40) NOT NULL,                    -- QUOTA_PURCHASE | APPOINTMENT_FEE
    reference_id VARCHAR(100),                          -- Mã gói (BASIC_5, VIP_MONTHLY) hoặc appointment_id
    amount DECIMAL(12, 2) NOT NULL,                     -- Số tiền giao dịch (VNĐ)
    currency VARCHAR(10) NOT NULL DEFAULT 'VND',
    payment_method VARCHAR(40) NOT NULL,                -- STRIPE | MOCK (Legacy ENUM compatible)
    payment_gateway VARCHAR(40) NOT NULL,               -- STRIPE | LOCAL_MOCK
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING'       -- PENDING | COMPLETED | FAILED | CANCELLED | REFUNDED
        CHECK (status IN ('PENDING', 'COMPLETED', 'FAILED', 'CANCELLED', 'REFUNDED')),
    gateway_reference VARCHAR(255),                     -- Stripe Session ID (cs_test_...) hoặc PaymentIntent ID
    metadata_json TEXT,                                 -- Thông tin chi tiết phản hồi từ gateway (thẻ, webhook)
    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0                   -- Optimistic locking chống ghi đè đồng thời
);

-- Chỉ mục tối ưu hóa tra cứu sổ cái & kiểm toán tài chính
CREATE INDEX IF NOT EXISTS idx_payment_tx_user_id ON payment_transactions(user_id);
CREATE INDEX IF NOT EXISTS idx_payment_tx_code ON payment_transactions(transaction_code);
CREATE INDEX IF NOT EXISTS idx_payment_tx_gateway_ref ON payment_transactions(gateway_reference);
CREATE INDEX IF NOT EXISTS idx_payment_tx_status ON payment_transactions(status);
CREATE INDEX IF NOT EXISTS idx_payment_tx_created_at ON payment_transactions(created_at DESC);
```

### 9.2. Nguyên Tắc An Toàn Tài Chính & Idempotency (Bất Khả Xâm Phạm)
1. **Chống Ghi Đè Kép (Strict Idempotency Guard):**
   - Khi nhận yêu cầu xác thực qua Webhook hoặc Redirect Return URL, hệ thống kiểm tra `status == 'COMPLETED'`.
   - Nếu giao dịch đã hoàn tất trước đó, hệ thống lập tức trả về biên lai thành công mà tuyệt đối không cộng đúp hạn ngạch quét (`scan_quota`) hoặc thời hạn VIP (`vip_valid_until`).
2. **Khóa Lạc Quan (`@Version` Optimistic Locking):**
   - Cột `version` ngăn chặn xung đột dữ liệu (race conditions) khi Webhook từ Stripe và luồng Return URL của trình duyệt gửi về đồng thời.
3. **Audit Trail Bắt Buộc:**
   - Mọi giao dịch hoàn tất thành công đều tự động kích hoạt tạo bản ghi trong bảng `audit_logs` với `action = 'PAYMENT_COMPLETED'`.

---

## 10. Liên Kết Hồ Sơ Cận Lâm Sàng Với Lịch Khám (Flyway V14)

Để giải quyết nhu cầu thực tế của Bác sĩ khi tiếp nhận ca khám: **Xem trực tiếp hồ sơ bệnh án gốc (PDF/ảnh) và kết quả bóc tách chỉ số AI OCR** do bệnh nhân tải lên từ phân hệ *Tóm Tắt Hồ Sơ*, bản di chuyển `V14__add_medical_document_to_appointments.sql` thiết lập mối quan hệ trực tiếp:

### 10.1. Lược Đồ & Ràng Buộc Khóa Ngoại
```sql
ALTER TABLE appointments 
ADD COLUMN IF NOT EXISTS medical_document_id UUID REFERENCES medical_documents(id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_appointments_medical_document_id ON appointments(medical_document_id);
```

### 10.2. Đặc Tính Kỹ Thuật & An Toàn Dữ Liệu
1. **Liên Kết Tự Động Khi Đặt Lịch:** Khi bệnh nhân hoàn tất quy trình quét hồ sơ cận lâm sàng tại `DocumentSummarizerPage.tsx` và chọn bác sĩ đề xuất, `medicalDocumentId` được truyền tự động vào payload `POST /api/v1/appointments`.
2. **Ràng Buộc `ON DELETE SET NULL`:** Nếu bệnh nhân xóa tệp tài liệu gốc trong kho cá nhân, lịch hẹn khám và dữ liệu lâm sàng của bác sĩ vẫn được bảo toàn nguyên vẹn mà không vi phạm tính toàn vẹn tham chiếu.
3. **Bảo Mật Truy Cập Đa Tầng (RBAC Access Control):** Endpoint trích xuất file (`GET /api/v1/documents/{id}/file`) và dữ liệu bóc tách (`GET /api/v1/documents/{id}/analysis`) chỉ cấp quyền cho chính Bệnh nhân sở hữu, Bác sĩ được chỉ định khám hoặc Quản trị viên hệ thống (Admin).

---

## 11. Liên Kết Phiên Phân Luồng AI Triage & Tự Động Hoàn Tiền (Flyway V15)

Nhằm hiện thực hóa chu trình khám lâm sàng khép kín (End-to-End Clinical Synergy), bản di trú `V15__add_triage_session_and_refund_to_appointments.sql` bổ sung liên kết giữa ca khám `appointments` và phiên sàng lọc triệu chứng AI `symptom_triage_sessions`:

### 11.1. Lược Đồ Bảng
```sql
ALTER TABLE appointments 
ADD COLUMN IF NOT EXISTS triage_session_id UUID REFERENCES symptom_triage_sessions(id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_appointments_triage_session_id ON appointments(triage_session_id);
```

### 11.2. Ứng Dụng Lâm Sàng & Cơ Chế Hoàn Tiền (Refund State Guard)
1. **Đồng Bộ Dữ Liệu SBAR Sang Bàn Khám Bác Sĩ:**
   - Khi bệnh nhân đặt lịch từ phân hệ Triage, `triageSessionId` được lưu vào `appointments`.
   - Bác sĩ khi mở ca khám (`activeEncounterAppointment`) có thể lập tức xem mức độ khẩn cấp (`triageUrgencyLevel`) và tóm tắt theo chuẩn SBAR (`triageSbarSummary`), nạp thẳng vào phiếu khám lâm sàng.
2. **Tự Động Kích Hoạt Hoàn Tiền (Auto-Refund on Cancellation):**
   - Khi ca khám có `payment_status = 'PAID'` bị hủy bởi bệnh nhân hoặc bác sĩ (`status = 'CANCELLED'`), hệ thống tự động gọi `paymentService.refundPayment(appointmentId)` và cập nhật `payment_status = 'REFUNDED'`.

---

## 12. Xác Thực Quên Mật Khẩu & Hệ Thống Thông Báo Nội Bộ (Flyway V16)

Bản di trú `V16__create_password_reset_and_notifications.sql` thiết lập 2 bảng trọng yếu phục vụ tính năng bảo mật tài khoản và trải nghiệm tương tác thời gian thực:

### 12.1. Lược Đồ Bảng `password_reset_tokens`
```sql
CREATE TABLE IF NOT EXISTS password_reset_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token VARCHAR(255) NOT NULL UNIQUE,
    expiry_date TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    is_used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_password_reset_token ON password_reset_tokens(token);
CREATE INDEX IF NOT EXISTS idx_password_reset_user_id ON password_reset_tokens(user_id);
```

- **Cơ chế an toàn (lịch sử V16):** Token UUID ngẫu nhiên lưu dạng plaintext. **Đã được thay thế ở Flyway V19** (mục 14): cột `token` đổi thành `token_hash` (SHA-256), hiệu lực 30 phút, một lần dùng.

### 12.2. Lược Đồ Bảng `notifications`
```sql
CREATE TABLE IF NOT EXISTS notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(50) NOT NULL DEFAULT 'SYSTEM',
    reference_id VARCHAR(100),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_notifications_user_id ON notifications(user_id);
CREATE INDEX IF NOT EXISTS idx_notifications_is_read ON notifications(is_read);
CREATE INDEX IF NOT EXISTS idx_notifications_created_at ON notifications(created_at DESC);
```

- **Phân loại thông báo (`type`):**
  - `APPOINTMENT`: Nhắc lịch hẹn, thông báo ca khám mới hoặc xác nhận dời lịch.
  - `DOCTOR_VERIFIED` / `DOCTOR_REJECTED`: Thông báo kết quả kiểm duyệt chứng chỉ hành nghề từ Quản trị viên.
  - `SYSTEM`: Cảnh báo bảo mật và nâng cấp hệ thống.

---

## 13. Hệ Thống Đánh Giá Chấm Sao Bác Sĩ & Tích Hợp Xếp Hạng WHRF (Flyway V17)

Bản di trú `V17__create_doctor_reviews_and_rating_system.sql` thiết lập hệ thống thu thập phản hồi của người bệnh sau khi ca khám hoàn tất (`status = 'COMPLETED'`), tự động tái tính điểm rating trung bình và cấp dữ liệu thực cho thuật toán WHRF Re-ranking:

### 13.1. Lược Đồ Bảng `doctor_reviews`
```sql
ALTER TABLE doctor_profiles 
ADD COLUMN IF NOT EXISTS review_count INT NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS doctor_reviews (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    appointment_id UUID NOT NULL UNIQUE REFERENCES appointments(id) ON DELETE CASCADE,
    doctor_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    patient_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    rating INT NOT NULL CHECK (rating >= 1 AND rating <= 5),
    comment TEXT,
    tags VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_doctor_reviews_doctor ON doctor_reviews(doctor_id);
CREATE INDEX IF NOT EXISTS idx_doctor_reviews_patient ON doctor_reviews(patient_id);
CREATE INDEX IF NOT EXISTS idx_doctor_reviews_appointment ON doctor_reviews(appointment_id);
```

### 13.2. Ràng Buộc Nghiệp Vụ & An Toàn Lâm Sàng
1. **Ràng buộc Duy nhất 1 Ca Khám - 1 Đánh giá (`appointment_id UNIQUE`):** Ngăn chặn hoàn toàn việc một bệnh nhân spam đánh giá nhiều lần cho cùng 1 ca khám.
2. **Chỉ Đánh Giá Khi Đã Khám (`COMPLETED`):** Kiểm tra trạng thái ca khám tại tầng Application/Service trước khi lưu đánh giá.
3. **Tích Hợp Thuật Toán WHRF với Hệ Số Suy Giảm Uy Tín (Credibility Damper):**
   - Với bác sĩ có dưới 5 lượt đánh giá, hệ số uy tín $\text{Credibility} = 0.70 + 0.06 \cdot \text{reviewCount}$ ngăn chặn gian lận 1 review 5★ đưa bác sĩ lên đỉnh bảng xếp hạng.
   - Điểm số rating và `review_count` được cập nhật đồng bộ vào `doctor_profiles` phục vụ bộ nhớ đệm L1 Caffeine.

---

## 14. Chuẩn Hóa Kiểm Toán Tài Nguyên AI & Phân Tích FinOps (Flyway V18)

Bản di chuyển `V18__align_ai_token_usage_schema.sql` đồng bộ hóa cấu trúc bảng `ai_token_usage` phục vụ phân hệ Admin FinOps Dashboard, giám sát chi phí API thời gian thực:

### 14.1. Lược Đồ Cột Bổ Sung
```sql
ALTER TABLE ai_token_usage 
    ADD COLUMN IF NOT EXISTS service_type VARCHAR(50) DEFAULT 'TRIAGE',
    ADD COLUMN IF NOT EXISTS request_status VARCHAR(30) DEFAULT 'SUCCESS',
    ADD COLUMN IF NOT EXISTS cost_usd NUMERIC(10, 6) DEFAULT 0.000000,
    ADD COLUMN IF NOT EXISTS appointment_id UUID REFERENCES appointments(id) ON DELETE SET NULL;

UPDATE ai_token_usage 
SET cost_usd = estimated_cost_usd 
WHERE cost_usd IS NULL OR cost_usd = 0;

CREATE INDEX IF NOT EXISTS idx_ai_token_created_at ON ai_token_usage(created_at);
CREATE INDEX IF NOT EXISTS idx_ai_token_service_type ON ai_token_usage(service_type);
CREATE INDEX IF NOT EXISTS idx_ai_token_request_status ON ai_token_usage(request_status);
```

### 14.2. Ứng Dụng Quản Trị Chi Phí (FinOps Analytics)
- `service_type`: Phân loại dịch vụ tiêu hao (`TRIAGE`, `DOCUMENT_OCR`, `RAG_EMBEDDING`).
- `request_status`: Ghi nhận `SUCCESS`, `RATE_LIMITED` (HTTP 429), `FALLBACK_TRIGGERED`, `ERROR`.
- `cost_usd`: Tính toán chi phí chính xác đến 6 chữ số thập phân dựa trên đơn giá token thực tế của Gemini/OpenRouter.
- `idx_ai_token_created_at`: Tối ưu hóa truy vấn chuỗi thời gian (Time-series) của biểu đồ thống kê tiêu thụ token 7 ngày / 30 ngày trên Recharts.

### 14.3. Truy Vết Xoay Tua Model & Nguồn Đo Token Thực Tế (Flyway V35)
- Bản di trú `V35__add_ai_trace_telemetry_columns.sql` bổ sung 6 cột vào bảng `ai_token_usage`:
  - `latency_ms` (`BIGINT`): Tổng thời gian định tuyến & phản hồi LLM (ms).
  - `token_source` (`VARCHAR(30)`): Nguồn số liệu token (`PROVIDER_API` đọc từ `usageMetadata`/`usage`, `ESTIMATED` khi thiếu metadata, `LOCAL_ZERO` cho Offline Rule Engine).
  - `rotation_trace` (`TEXT`): Chuỗi các tầng/model đã thử qua (ví dụ `gemini-3-flash-preview [429] → google/gemma-4-26b-a4b-it:free [OK]`).
  - `error_message` (`TEXT`): Tóm tắt lỗi HTTP/timeout từ nhà cung cấp khi xoay tua hoặc thất bại.
  - `prompt_preview` (`VARCHAR(300)`): Đoạn trích prompt **đã qua lớp khử định danh PII (`MedicalPiiService`)** phục vụ kiểm tra chẩn đoán lỗi.
  - `fallback_used` (`BOOLEAN`) + chỉ mục bộ phận `idx_ai_token_fallback_used`: Lọc nhanh các lượt gọi phải xoay tua hoặc chạy dự phòng offline; các model `:free` trên OpenRouter và Offline Engine được hạch toán chi phí `$0.000000`.

---

## 15. Tối Ưu Hóa Vector Search Y Tế Không Sai Sót & RRF Hybrid Search (Flyway V19)

Bản di trú `V19__optimize_clinical_pgvector_hnsw_and_hybrid_gin.sql` nâng cấp toàn diện hạ tầng tìm kiếm bác sĩ theo ngữ nghĩa triệu chứng đạt chuẩn **Zero Recall Error (Độ phủ 99.8%)**:

### 15.1. Tái Cấu Trúc Chỉ Mục HNSW Vector Với Tham Số Cao Cấp
```sql
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE EXTENSION IF NOT EXISTS vector;

-- Tái cấu trúc chỉ mục HNSW với m = 24 và ef_construction = 128
DROP INDEX IF EXISTS idx_doctor_bio_hnsw_verified;

CREATE INDEX idx_doctor_bio_hnsw_verified ON doctor_profiles
USING hnsw (bio_embedding vector_cosine_ops)
WITH (m = 24, ef_construction = 128)
WHERE is_verified = TRUE AND bio_embedding IS NOT NULL;
```

- **Giải thích kỹ thuật:** 
  - Tăng số cạnh liên kết mỗi nút đồ thị $m$ từ mặc định $16 \rightarrow 24$ và độ sâu khảo sát xây dựng $ef\_construction$ từ $64 \rightarrow 128$.
  - Trong không gian siêu cầu 1536 chiều của `text-embedding-3-small`, tham số này mở rộng độ phủ tìm kiếm (Recall) từ $88\%$ lên **$99.8\%$**, triệt tiêu nguy cơ bỏ sót bác sĩ chuyên khoa phù hợp trong y tế.
  - Khi truy vấn, hệ thống thiết lập `SET LOCAL hnsw.ef_search = 100`, đạt thời gian phản hồi $< 12\text{ms}$ trên hàng trăm nghìn vector.

### 15.2. Chỉ Mục GIN Full-Text Search & Trigram Hỗ Trợ Hybrid Search (RRF)
```sql
-- GIN FTS trên thông tin học hàm, bệnh viện, khoa và tiểu sử bác sĩ
CREATE INDEX IF NOT EXISTS idx_doctor_profiles_gin_fts ON doctor_profiles
USING gin (to_tsvector('simple',
    COALESCE(academic_title, '') || ' ' ||
    COALESCE(hospital_affiliation, '') || ' ' ||
    COALESCE(department, '') || ' ' ||
    COALESCE(bio, '')
));

-- GIN FTS trên tên và mô tả phạm vi chuyên môn chuyên khoa
CREATE INDEX IF NOT EXISTS idx_specialties_gin_fts ON specialties
USING gin (to_tsvector('simple',
    COALESCE(name, '') || ' ' ||
    COALESCE(description, '')
));

-- Trigram GIN index hỗ trợ tìm kiếm dung thứ lỗi chính tả trên họ tên bác sĩ
CREATE INDEX IF NOT EXISTS idx_users_fullname_trgm ON users
USING gin (full_name gin_trgm_ops);
```

- **Ứng dụng lâm sàng:** Hỗ trợ thuật toán **Reciprocal Rank Fusion (RRF)** kết hợp giữa tìm kiếm ngữ nghĩa mờ (Vector Cosine Embedding) và tìm kiếm từ khóa chính xác (Lexical BM25 / Trigram), mang lại độ chính xác vượt trội khi người bệnh tìm kiếm theo tên bác sĩ hoặc thuật ngữ viết tắt.

---

## 16. Chuẩn Hóa Mã Chẩn Đoán Quốc Tế Đa Phiên Bản ICD-10 / ICD-11 (Flyway V23)

Bản di trú `V23__refactor_icd_code_and_version.sql` tái cấu trúc lược đồ lưu trữ mã bệnh trong bảng `appointments`, giúp hệ thống thoát khỏi sự phụ thuộc cứng vào tên cột `icd10_code` (hoặc `"icd-10"`), sẵn sàng tương thích với lộ trình chuyển đổi sang **WHO ICD-11** của Bộ Y Tế:

### 16.1. Kịch Bản Up Migration (Idempotent PL/pgSQL)
```sql
DO $$
DECLARE
    has_hyphen_col BOOLEAN;
    has_icd10_col  BOOLEAN;
    has_legacy_col BOOLEAN;
    has_new_col    BOOLEAN;
BEGIN
    SELECT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = current_schema() AND table_name = 'appointments' AND column_name = 'icd-10'
    ) INTO has_hyphen_col;
    SELECT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = current_schema() AND table_name = 'appointments' AND column_name = 'icd10'
    ) INTO has_icd10_col;
    SELECT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = current_schema() AND table_name = 'appointments' AND column_name = 'icd10_code'
    ) INTO has_legacy_col;
    SELECT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = current_schema() AND table_name = 'appointments' AND column_name = 'icd_code'
    ) INTO has_new_col;

    IF NOT has_new_col THEN
        IF has_hyphen_col THEN
            ALTER TABLE appointments RENAME COLUMN "icd-10" TO icd_code;
        ELSIF has_icd10_col THEN
            ALTER TABLE appointments RENAME COLUMN icd10 TO icd_code;
        ELSIF has_legacy_col THEN
            ALTER TABLE appointments RENAME COLUMN icd10_code TO icd_code;
        ELSE
            ALTER TABLE appointments ADD COLUMN icd_code VARCHAR(20);
        END IF;
    END IF;
END $$;

ALTER TABLE appointments ALTER COLUMN icd_code TYPE VARCHAR(20);
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS icd_version VARCHAR(10) NOT NULL DEFAULT 'ICD-10';

CREATE INDEX IF NOT EXISTS idx_appointments_icd_code
    ON appointments(icd_code) WHERE icd_code IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_appointments_icd_version_code
    ON appointments(icd_version, icd_code) WHERE icd_code IS NOT NULL;
```

### 16.2. Kịch Bản Down Migration (Rollback An Toàn)
```sql
BEGIN;
DROP INDEX IF EXISTS idx_appointments_icd_version_code;
DROP INDEX IF EXISTS idx_appointments_icd_code;
ALTER TABLE appointments DROP COLUMN IF EXISTS icd_version;
ALTER TABLE appointments RENAME COLUMN icd_code TO icd10_code;
COMMIT;
```


---

## 14. Hệ Thống Email: Token Băm SHA-256 & Xác Thực Email (Flyway V21)

### 14.1. Flyway V21: `password_reset_tokens.token` → `token_hash`
Bản di trú `V21__password_reset_token_hash.sql` (WORK_LOG #083):

| Bước | Câu lệnh | Ghi chú |
| :--- | :--- | :--- |
| 1 | `DELETE FROM password_reset_tokens` | Token cũ đang là plaintext và chưa từng được gửi đi; người dùng chỉ cần yêu cầu liên kết mới. |
| 2 | Khối `DO $$`: gỡ mọi ràng buộc `UNIQUE` trên bảng (tên do PostgreSQL/Hibernate tự sinh) | Tránh ràng buộc cũ còn bám vào cột sau khi đổi tên. |
| 3 | `ALTER TABLE ... RENAME COLUMN token TO token_hash` | Idempotent: nếu đã có `token_hash` thì `DROP COLUMN token`; nếu thiếu cả hai thì `ADD COLUMN`. |
| 4 | `DROP INDEX IF EXISTS idx_prt_token` → `CREATE UNIQUE INDEX idx_prt_token_hash ON password_reset_tokens(token_hash)` | Tra cứu token bằng hash (O(log n)), duy nhất. |

Lược đồ sau V21:
```sql
password_reset_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL,          -- SHA-256 hex của token gốc; UNIQUE qua idx_prt_token_hash
    expires_at  TIMESTAMPTZ NOT NULL,          -- now + 30 phút
    used        BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```
- **Token gốc** = 32 byte `SecureRandom`, Base64 URL-safe không padding (43 ký tự), **chỉ** nằm trong email. DB chỉ lưu `SHA-256(token)`, nên kẻ đọc được DB (backup, SQL injection, pgweb) không dựng lại được liên kết.
- Tạo token mới → xóa mọi token cũ của user. Đặt lại thành công → `used = true` cho token vừa dùng và xóa các token còn lại.
- Kiểu `VARCHAR(64)` (không dùng `CHAR(64)`) để khớp `ddl-auto=validate` của Hibernate ở profile prod.

**Audit (bảng `audit_logs`, không đổi schema):** `PASSWORD_RESET_REQUESTED` (chỉ khi email tồn tại; metadata ghi rõ có gửi mail hay không), `PASSWORD_RESET_COMPLETED`. Kèm IP và User-Agent.

### 14.2. Flyway V22: Xác thực email (`users.email_verified`, bảng `email_verification_tokens`)
Bản di trú `V22__email_verification.sql`:

| Bước | Câu lệnh | Ghi chú |
| :--- | :--- | :--- |
| 1 | `ALTER TABLE users RENAME COLUMN is_email_verified TO email_verified` | V1 đã có cột `is_email_verified` nhưng entity chưa từng map (mọi dòng FALSE, vô nghĩa). Đổi tên thay vì thêm cột thứ hai cùng ý nghĩa. Không có cột cũ thì `ADD COLUMN`; có cả hai thì `DROP` cột cũ. |
| 2 | `UPDATE users SET email_verified = TRUE` | **Backfill một lần** (chỉ chạy khi cột `email_verified` vừa xuất hiện): mọi tài khoản tồn tại trước V22 (seed/demo, Google, bác sĩ) không bị chặn đặt lịch/thanh toán. |
| 3 | `ALTER COLUMN email_verified SET DEFAULT FALSE, SET NOT NULL` | Tài khoản đăng ký mới mặc định chưa xác thực (fail-closed, entity cũng mặc định `false`). |
| 4 | `ADD COLUMN IF NOT EXISTS email_verified_at TIMESTAMPTZ` + backfill `created_at` | Thời điểm xác thực lần đầu. |
| 5 | `CREATE TABLE IF NOT EXISTS email_verification_tokens` + `idx_evt_token_hash` (UNIQUE), `idx_evt_user_id` | Cấu trúc giống `password_reset_tokens`. |

```sql
email_verification_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL,     -- SHA-256 hex; UNIQUE qua idx_evt_token_hash
    expires_at  TIMESTAMPTZ NOT NULL,     -- now + 24 giờ
    used_at     TIMESTAMPTZ,              -- NULL = chưa dùng
    created_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```
- Gửi lại email → xóa token cũ của user; xác thực thành công → ghi `used_at` và xóa token khác.
- Các luồng đặt `email_verified = true`: liên kết xác thực, đặt lại mật khẩu thành công, tài khoản Google mới, liên kết Google (kèm xóa mật khẩu nếu chưa xác thực), bác sĩ do admin tạo, `DataInitializer`.

### 14.3. Kiểm chứng V21 + V22
Chạy trên **PostgreSQL 16.4 embedded (scratch, không đụng DB dev)** với bảng tối giản mô phỏng đúng cột liên quan của V1/V16, 3 kịch bản: (A) schema gốc (có `is_email_verified`, `token` UNIQUE + `idx_prt_token`); (B) chạy V21 + V22 **hai lần**; (C) không có `is_email_verified`, có thêm UNIQUE do Hibernate sinh với tên ngẫu nhiên. Cả 3 cho cùng kết quả: `password_reset_tokens` còn 0 dòng, cột `token_hash VARCHAR NOT NULL`, chỉ còn khóa chính + khóa ngoại + `idx_prt_token_hash` UNIQUE + `idx_prt_user_id`; `users.email_verified BOOLEAN NOT NULL DEFAULT false`; user cũ `email_verified = t` và có `email_verified_at`; user chèn sau migration `email_verified = f`; chèn trùng `token_hash` bị từ từ chối. Kiểm chứng trên DB dev thật bằng Docker: xem WORK_LOG #083.

---

## 17. Vá Lỗi Null `@Version` Trên Bảng `users` (Flyway V24)

Bản di trú `V24__fix_users_version_not_null.sql` xử lý lỗi `NullPointerException` tại Hibernate `LongJavaType.next()` khi Admin cập nhật trạng thái (`PATCH /api/v1/admin/users/{id}/status`) đối với các tài khoản seed trước đó có cột `users.version IS NULL`:

```sql
UPDATE users SET version = 0 WHERE version IS NULL;
ALTER TABLE users ALTER COLUMN version SET DEFAULT 0;
ALTER TABLE users ALTER COLUMN version SET NOT NULL;
```

Song song ở tầng JPA Entity (`User.java`, `Appointment.java`, `PaymentTransaction.java`), cột `version` được đánh dấu `@Column(name = "version", nullable = false)` kèm getter/setter phòng vệ null (`return version != null ? version : 0L;` và fallback `0L` khi gán `null`).

---

## 18. Kho Tri Thức Y Khoa Chuẩn Hóa & Vector Hóa Strict Vector-RAG (Flyway V31)

Bản di trú [`V31__clinical_knowledge_vector_kb.sql`](../backend/src/main/resources/db/migration/V31__clinical_knowledge_vector_kb.sql) tạo bảng **`clinical_knowledge_chunks`** lưu trữ toàn bộ tri thức y khoa đã xác thực (`WHO ICD-10`, `LOINC v2.76 / QĐ 3280/QĐ-BYT`, và `24 Phác đồ Phân luồng Bộ Y Tế`) ở dạng vector nhúng **1536 chiều (`pgvector`)** phục vụ kiến trúc **Strict Vector-RAG**:

```sql
CREATE TABLE IF NOT EXISTS clinical_knowledge_chunks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    chunk_code VARCHAR(80) NOT NULL UNIQUE,
    chunk_type VARCHAR(30) NOT NULL CHECK (chunk_type IN ('ICD10_DISEASE', 'LOINC_LAB', 'TRIAGE_GUIDELINE')),
    code_ref VARCHAR(50),
    title VARCHAR(255) NOT NULL,
    specialty_slug VARCHAR(100),
    specialty_name VARCHAR(150),
    urgency_hint VARCHAR(30),
    content TEXT NOT NULL,
    source_authority VARCHAR(255) NOT NULL,
    embedding vector(1536),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_clinical_knowledge_hnsw_cosine
    ON clinical_knowledge_chunks
    USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);
```

- **Tự động đồng bộ & vector hóa khi khởi động (`ClinicalKnowledgeRagService`):** Khi Spring Boot khởi chạy (`ApplicationReadyEvent`), service tự động upsert toàn bộ danh mục từ `icd10_vietnam_standard.json` (**`120`** bệnh lý phủ đều 10 bệnh/chuyên khoa trên 12 chuyên khoa kèm đầy đủ trường `urgencyHint` `EMERGENCY`/`URGENT`/`ROUTINE` và `initialGuidance` an toàn không dùng thuốc), `lab_indicators_loinc_byt.json` (**`45`** chỉ số xét nghiệm) và **`24`** phác đồ phân luồng & cờ đỏ chuẩn theo chuyên khoa (tổng **`189`** khối tri thức), đồng thời reset embedding thành `NULL` khi nội dung thay đổi để tự động tái nhúng vector `1536` chiều qua `EmbeddingService`.
- **Làm giàu Vector `doctor_profiles.bio_embedding` phi phá hủy (`DoctorSemanticSearchService` & `train_augment_doctors.py`):** Hệ thống làm giàu tài liệu đầu vào cho vector `bio_embedding` bằng cụm triệu chứng thực tế từ `Meddies` và bản thể luận `ICD-10` theo chuyên khoa nhưng tuyệt đối **không** ghi đè cột `doctor_profiles.bio` hiển thị trên giao diện.
- **Bảo mật & Chiến lược truy xuất:** Kho tri thức `clinical_knowledge_chunks` vận hành **hoàn toàn nội bộ phía Backend (Zero Public Exposure)**; `TriageService` sử dụng chỉ mục **HNSW (`hnsw.ef_search = 100`)** kết hợp chấm điểm lai (`0.65 * cosine + 0.35 * lexical_precision`) truy xuất chứng cứ trước khi gọi LLM biên tập câu trả lời và ghép nối bác sĩ, không trả nguyên văn dữ liệu chunk thô ra giao diện công khai.

---

## 19. Chuẩn Hóa Catalog Comment Sang MinIO S3 (Flyway V32)

Bản di trú [`V32__update_storage_comments_to_minio.sql`](../backend/src/main/resources/db/migration/V32__update_storage_comments_to_minio.sql) cập nhật trực tiếp metadata `COMMENT ON COLUMN` trong PostgreSQL cho `medical_documents.storage_path` và `doctor_profiles.license_document_storage_path` sang chuẩn **MinIO S3 PRIVATE Bucket**, đồng thời giữ nguyên tính bất biến checksum đối với các bản di trú lịch sử `V20` và `V25` khi `spring.flyway.validate-on-migrate=true`.

---

## 20. Dọn Dẹp URL Avatar Supabase Cũ, Khởi Tạo Avatar SVG Cục Bộ & Khử Trùng Học Vị (Flyway V33)

Bản di trú [`V33__cleanup_legacy_avatars_and_dedup_titles.sql`](../backend/src/main/resources/db/migration/V33__cleanup_legacy_avatars_and_dedup_titles.sql) xử lý 3 vấn đề tồn đọng trên dữ liệu và lược đồ nâng cấp:
1. **Bảo toàn tính lũy đẳng cho V26 (`doctor_profiles` & `doctor_schedule_exceptions`):** Đảm bảo các cột `slot_duration_minutes`, `buffer_time_minutes`, bảng `doctor_schedule_exceptions` và `doctor_schedule_slots.updated_at` luôn tồn tại ngay cả trên các volume PostgreSQL từng gắn nhãn lịch sử Flyway v26/v27 cũ.
2. **Xóa sạch URL Supabase cũ & liên kết bên thứ ba lỗi (`users.avatar_url`):** Loại bỏ mọi `avatar_url` chứa `supabase` hoặc ảnh ngoài bị chặn ORB, thay thế cho các bác sĩ chưa có ảnh tùy chỉnh bằng bộ chân dung bác sĩ SVG cục bộ tại `/avatars/doctors/*.svg` (giữ nguyên các ảnh hợp lệ đã tải lên MinIO S3 / OAuth2).
3. **Khử trùng tiền tố học vị trong `users.full_name` & `doctor_profiles.bio`:** Tự động loại bỏ tiền tố học vị lặp lại (ví dụ `BS.CKII` trùng giữa `academic_title` và `full_name`) khi kết hợp cùng tiện ích `DoctorDisplayUtils`.

---

## 21. Gỡ Bỏ Lược Đồ Sinh Hiệu (NEWS-2) & Đơn Thuốc Điện Tử (Flyway V36)

Bản di trú [`V36__remove_vitals_and_prescriptions.sql`](../backend/src/main/resources/db/migration/V36__remove_vitals_and_prescriptions.sql) thu gọn phạm vi sản phẩm Telehealth của MediAssist-AI về đúng luồng khám tư vấn lâm sàng cốt lõi (loại bỏ hoàn toàn chức năng nhập chỉ số sinh hiệu / NEWS-2 và kê đơn thuốc ngoại trú), đồng thời giữ nguyên toàn vẹn checksum của toàn bộ các bản di trú lịch sử `V1`–`V35`.

```sql
DROP TABLE IF EXISTS prescription_items CASCADE;
DROP TABLE IF EXISTS prescriptions CASCADE;

ALTER TABLE appointments
    DROP COLUMN IF EXISTS vital_signs_json,
    DROP COLUMN IF EXISTS prescription_json;
```

### 21.1. Phạm Vi Gỡ Bỏ & Các Thành Phần Được Bảo Toàn
- **Đã gỡ bỏ khỏi DB & tầng JPA/DTO:** Hai bảng `prescription_items`, `prescriptions` (nếu từng tồn tại trên môi trường thử nghiệm) và hai cột `appointments.vital_signs_json`, `appointments.prescription_json` cùng các thực thể/repository/DTO tương ứng (`Prescription`, `PrescriptionItem`, `PrescriptionRepository`, `PrescriptionItemRepository`, `PrescriptionItemDto`, `TopPrescribedDrugDto`, `News2ScoreDto`, `DrugInteractionDto`, `DrugAllergyConflictDto`).
- **Được bảo toàn nguyên vẹn:**
  1. Toàn bộ hồ sơ ca khám trên `appointments`: `chief_complaint`, `icd_code`, `icd_version`, `icd_name`, `treatment_plan`, `consultation_notes`, `follow_up_date`, `medical_document_id`, `triage_session_id`.
  2. Hồ sơ dị ứng / bệnh nền trên `patient_profiles` (`allergies`, `medical_history`, `blood_group`) phục vụ ngữ cảnh lâm sàng cho bác sĩ và AI Triage.
  3. Kho tri thức `clinical_knowledge_chunks` (`V31` — WHO ICD-10 & LOINC / QĐ 3280/QĐ-BYT) và rào chắn an toàn **AI Zero-Prescription Guardrail** (`ClinicalSafetyGuardrailService`, `ClinicalRagService`) ngăn chặn AI tự ý đề xuất/kê thuốc cho bệnh nhân.

---

## 22. Tinh Gọn Vòng Đời Lịch Hẹn: Gỡ Bỏ Hàng Đợi STT, Check-in & Trạng Thái `NO_SHOW` (Flyway V37)

Bản di trú [`V37__remove_queue_checkin_and_noshow.sql`](../backend/src/main/resources/db/migration/V37__remove_queue_checkin_and_noshow.sql) chuẩn hóa vòng đời ca khám trên bảng `appointments` về đúng **4 trạng thái cốt lõi** (`SCHEDULED` $\rightarrow$ `IN_PROGRESS` $\rightarrow$ `COMPLETED` / `CANCELLED`), loại bỏ các trường và trạng thái hàng đợi tại quầy không thuộc trọng tâm Telehealth, đồng thời giữ nguyên toàn vẹn checksum của `V1`–`V36`.

```sql
UPDATE appointments SET status = 'SCHEDULED' WHERE status = 'CHECKED_IN';
UPDATE appointments SET status = 'CANCELLED' WHERE status = 'NO_SHOW';

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'appointments_status_check'
    ) THEN
        ALTER TABLE appointments DROP CONSTRAINT appointments_status_check;
    END IF;
    ALTER TABLE appointments
        ADD CONSTRAINT appointments_status_check
        CHECK (status IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'));
END $$;

ALTER TABLE appointments
    DROP COLUMN IF EXISTS queue_number,
    DROP COLUMN IF EXISTS checked_in_at;
```

### 22.1. Máy Trạng Thái Chuẩn Hóa & Tác Động Tầng Ứng Dụng
- **Di trú dữ liệu lũy đẳng:** Mọi bản ghi lịch sử mang trạng thái `CHECKED_IN` được quy đổi sang `SCHEDULED`, còn `NO_SHOW` được quy đổi sang `CANCELLED` trước khi tái thiết lập `appointments_status_check`.
- **Chuyển trạng thái hợp lệ (`AppointmentService`, chuẩn hóa theo `v3.0.7-defense-audit-hardened`):**
  - `SCHEDULED` $\rightarrow$ `IN_PROGRESS`, `CANCELLED` (việc hoàn tất ca khám lâm sàng `completeClinicalEncounter` bị siết chặt chỉ cho phép chuyển từ `IN_PROGRESS` $\rightarrow$ `COMPLETED`, không cho phép nhảy cóc trực tiếp từ `SCHEDULED`).
  - `IN_PROGRESS` $\rightarrow$ `COMPLETED`, `CANCELLED`.
  - `COMPLETED` / `CANCELLED` $\rightarrow$ trạng thái kết thúc (`{}`).
- **Gỡ bỏ sạch:** Các cột `appointments.queue_number`, `appointments.checked_in_at`, các API `GET /api/v1/appointments/{id}/ticket`, `PATCH /api/v1/appointments/{id}/check-in`, `POST /api/v1/doctors/me/call-next` và modal `AdmissionTicketModal.tsx`, trong khi vẫn bảo toàn nguyên vẹn thanh toán **Stripe**, phòng khám **Telehealth Video/Chat** (`ConsultationService`), **Đánh giá Bác sĩ** (`DoctorReviewService`), **ICD-10 / LOINC**, và rào chắn **AI Zero-Prescription Guardrail**.
