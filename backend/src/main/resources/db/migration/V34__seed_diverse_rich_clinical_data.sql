-- ===================================================================
-- MediAssist-AI Flyway Migration: V34__seed_diverse_rich_clinical_data.sql
-- Purpose:
--   Universal, idempotent, state-agnostic rich clinical data seeder that works
--   identically on BOTH fresh databases (V2+V9) AND populated dev/prod databases
--   (e.g., 37+ custom doctors & real patients):
--     1. Ensures 10 diverse patients across Vietnam (incl. Quy Nhon, VIP tiers,
--        free exhausted quota, and 1 suspended user) exist if not present.
--     2. Ensures Pending & Rejected doctor profiles exist for Admin Vetting UI;
--        and on fresh DBs (< 20 verified doctors), seeds 10 regional doctors.
--     3. Dynamically loops over EVERY verified doctor in doctor_profiles so
--        100% of verified doctors receive 5-8 realistic COMPLETED appointments,
--        PaymentTransactions, and varied 2★-5★ DoctorReviews + comments/tags.
--     4. Seeds today's live IN_PROGRESS / CHECKED_IN appointments, upcoming
--        SCHEDULED appointments, CANCELLED (100%/50%/0% refund), NO_SHOW,
--        doctor_schedule_exceptions, and Telehealth consultation_messages.
--     5. Seeds 16 AI Triage sessions (ROUTINE/URGENT/EMERGENCY), 12 EMR Medical
--        Documents & Analyses (incl. Critical Panic Troponin I), diverse
--        PaymentTransactions (incl. QUOTA_PURCHASE), Notifications, 28-day
--        ai_token_usage FinOps telemetry, and HIPAA/BYT AuditLogs.
--     6. Recalculates doctor_profiles.rating & review_count accurately from
--        actual doctor_reviews rows across ALL doctors.
-- ===================================================================

-- ===================================================================
-- 1. SEED 10 DIVERSE PATIENTS (NON-COLLIDING EMAIL/PHONE/CITIZEN_ID)
-- Password for all: Patient@SecurePass2026!
-- ===================================================================
INSERT INTO users (id, email, password_hash, full_name, phone, role, status, email_verified, email_verified_at, scan_quota, subscription_tier, vip_valid_until, version, created_at, updated_at) VALUES
    ('b0000000-0000-0000-0000-000000000201', 'patient.quynhon@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Nguyễn Văn Tùng', '0987654401', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 5, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000202', 'patient6@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Lê Thị Thu Trang', '0987654402', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 3, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000203', 'patient7@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Trần Quốc Bảo', '0987654403', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 50, 'VIP_MONTHLY', CURRENT_TIMESTAMP + INTERVAL '28 days', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000204', 'patient8@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Phạm Thị Hồng Nhung', '0987654404', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 2, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000205', 'patient9@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Đặng Minh Khôi', '0987654405', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 0, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000206', 'patient10@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Hoàng Thị Kim Liên', '0987654406', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 4, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000207', 'patient11@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Võ Đình Phúc', '0987654407', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 200, 'VIP_ENTERPRISE', CURRENT_TIMESTAMP + INTERVAL '180 days', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000208', 'patient12@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Bùi Thị Thanh Hằng', '0987654408', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 6, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000209', 'patient13@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Ngô Gia Hưng', '0987654409', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 2, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000210', 'patient14.suspended@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Trịnh Công Minh', '0987654410', 'PATIENT', 'SUSPENDED', TRUE, CURRENT_TIMESTAMP, 1, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT DO NOTHING;

INSERT INTO patient_profiles (
    id, user_id, patient_code, citizen_id, health_insurance_number,
    date_of_birth, gender, blood_group, address, allergies, medical_history,
    emergency_contact_name, emergency_contact_phone, emergency_contact_relationship,
    created_at, updated_at
)
SELECT
    v.pid, v.uid, v.pcode, v.cid, v.bhyt, v.dob, v.gender, v.blood, v.addr, v.allergy, v.hist, v.ecname, v.ecphone, v.ecrel, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM (VALUES
    ('d0000000-0000-0000-0000-000000000201'::uuid, 'b0000000-0000-0000-0000-000000000201'::uuid, 'BN-2026-10201', '052064001829', 'GD4521029384712', DATE '1964-06-18', 'MALE', 'A+', 'Số 72 Trần Phú, Phường Lê Hồng Phong, TP. Quy Nhơn, Bình Định', 'Dị ứng thuốc ức chế men chuyển (gây ho khan kéo dài)', 'Tăng huyết áp giai đoạn 2, Rối loạn lipid máu hỗn hợp, Thoái hóa đốt sống cổ C5-C6', 'Nguyễn Thị Mai', '0914111222', 'Vợ'),
    ('d0000000-0000-0000-0000-000000000202'::uuid, 'b0000000-0000-0000-0000-000000000202'::uuid, 'BN-2026-10202', '052196005412', 'DN4529182736451', DATE '1996-11-22', 'FEMALE', 'O+', 'Số 240 Tây Sơn, Phường Quang Trung, TP. Quy Nhơn, Bình Định', 'Dị ứng mỹ phẩm chứa hương liệu tổng hợp và niken', 'Viêm da tiếp xúc dị ứng vùng mặt và cổ tái phát, Viêm mũi dị ứng theo mùa', 'Lê Văn Hải', '0905222333', 'Cha ruột'),
    ('d0000000-0000-0000-0000-000000000203'::uuid, 'b0000000-0000-0000-0000-000000000203'::uuid, 'BN-2026-10203', '048079008312', 'HS4480192837462', DATE '1979-02-14', 'MALE', 'B+', 'Số 88 Nguyễn Văn Linh, Phường Nam Dương, Quận Hải Châu, Đà Nẵng', 'Không ghi nhận dị ứng thuốc', 'Rối loạn dung nạp glucose, Gan nhiễm mỡ độ 2, Đau đầu căng thẳng mạn tính', 'Trần Thị Thu', '0905333444', 'Vợ'),
    ('d0000000-0000-0000-0000-000000000204'::uuid, 'b0000000-0000-0000-0000-000000000204'::uuid, 'BN-2026-10204', '079193007654', 'DN4799876543210', DATE '1993-07-09', 'FEMALE', 'AB-', 'Số 52 Phan Xích Long, Phường 2, Quận Phú Nhuận, TP. Hồ Chí Minh', 'Dị ứng Sulfonamide (Co-trimoxazol gây phát ban)', 'Hội chứng buồng trứng đa nang (PCOS), Thiếu máu thiếu sắt nhẹ', 'Phạm Minh Tuấn', '0908444555', 'Chồng'),
    ('d0000000-0000-0000-0000-000000000205'::uuid, 'b0000000-0000-0000-0000-000000000205'::uuid, 'BN-2026-10205', '001089003214', 'GD4011234567899', DATE '1989-12-01', 'MALE', 'O+', 'Số 19 Trần Duy Hưng, Phường Trung Hòa, Quận Cầu Giấy, Hà Nội', 'Dị ứng bụi mịn và phấn hoa mùa xuân', 'Thoát vị đĩa đệm L4-L5 nhẹ, Viêm xoang sàng hai bên', 'Đặng Thu Phương', '0912555666', 'Vợ'),
    ('d0000000-0000-0000-0000-000000000206'::uuid, 'b0000000-0000-0000-0000-000000000206'::uuid, 'BN-2026-10206', '001159002481', 'HT4019876543211', DATE '1959-03-30', 'FEMALE', 'A-', 'Số 104 Bà Triệu, Phường Nguyễn Du, Quận Hai Bà Trưng, Hà Nội', 'Dị ứng thuốc cản quang chứa Iod', 'Suy giáp sau phẫu thuật bướu giáp năm 2016 (đang dùng Levothyroxine 50mcg), Loãng xương', 'Nguyễn Hoàng Long', '0983666777', 'Con trai'),
    ('d0000000-0000-0000-0000-000000000207'::uuid, 'b0000000-0000-0000-0000-000000000207'::uuid, 'BN-2026-10207', '092088005921', 'GD4928374651920', DATE '1988-05-11', 'MALE', 'B-', 'Số 64 Mậu Thân, Phường An Hòa, Quận Ninh Kiều, Cần Thơ', 'Dị ứng hải sản có vỏ (nghêu, sò)', 'Viêm gan siêu vi B mạn tính đang theo dõi định kỳ, Hội chứng ruột kích thích', 'Võ Thị Ngọc Lan', '0939777888', 'Chị gái'),
    ('d0000000-0000-0000-0000-000000000208'::uuid, 'b0000000-0000-0000-0000-000000000208'::uuid, 'BN-2026-10208', '056199004123', 'DN4561029384756', DATE '1999-09-28', 'FEMALE', 'O+', 'Số 35 Yersin, Phường Phương Sài, TP. Nha Trang, Khánh Hòa', 'Không ghi nhận dị ứng', 'Đau nửa đầu Migraine không có aura, Thiếu ngủ do stress công việc', 'Bùi Văn Dũng', '0905888999', 'Cha ruột'),
    ('d0000000-0000-0000-0000-000000000209'::uuid, 'b0000000-0000-0000-0000-000000000209'::uuid, 'BN-2026-10209', '031202006745', 'SV4310192837465', DATE '2002-01-19', 'MALE', 'A+', 'Số 12 Lạch Tray, Quận Ngô Quyền, Hải Phòng', 'Dị ứng Ibuprofen (nổi ban đỏ vùng mặt)', 'Viêm amidan hốc mủ tái phát nhiều lần trong năm', 'Ngô Thị Hạnh', '0913999000', 'Mẹ ruột'),
    ('d0000000-0000-0000-0000-000000000210'::uuid, 'b0000000-0000-0000-0000-000000000210'::uuid, 'BN-2026-10210', '079090009911', 'GD4791122334455', DATE '1990-08-05', 'MALE', 'O+', 'Số 220 Cách Mạng Tháng 8, Quận 3, TP. Hồ Chí Minh', 'Chưa ghi nhận', 'Khám sức khỏe định kỳ', 'Trịnh Thị Hoa', '0902000111', 'Em gái')
) AS v(pid, uid, pcode, cid, bhyt, dob, gender, blood, addr, allergy, hist, ecname, ecphone, ecrel)
WHERE EXISTS (SELECT 1 FROM users u WHERE u.id = v.uid)
  AND NOT EXISTS (SELECT 1 FROM patient_profiles p WHERE p.user_id = v.uid OR p.patient_code = v.pcode OR p.citizen_id = v.cid)
ON CONFLICT DO NOTHING;


-- ===================================================================
-- 2. SEED PENDING & REJECTED DOCTORS FOR ADMIN VETTING (+ REGIONAL DOCTORS IF FRESH DB)
-- ===================================================================
DO $$
DECLARE
    verified_cnt INT;
    doc_rec RECORD;
    d_day TEXT;
    t_start TIME;
    spec_ent UUID;
    spec_pulm UUID;
    spec_gen UUID;
    spec_card UUID;
    spec_derm UUID;
    spec_pedi UUID;
    spec_endo UUID;
    spec_neuro UUID;
    spec_gast UUID;
    spec_orth UUID;
    spec_neph UUID;
    spec_obgy UUID;
BEGIN
    SELECT id INTO spec_card  FROM specialties WHERE slug = 'cardiology' LIMIT 1;
    SELECT id INTO spec_neuro FROM specialties WHERE slug = 'neurology' LIMIT 1;
    SELECT id INTO spec_gast  FROM specialties WHERE slug = 'gastroenterology' LIMIT 1;
    SELECT id INTO spec_derm  FROM specialties WHERE slug = 'dermatology' LIMIT 1;
    SELECT id INTO spec_pedi  FROM specialties WHERE slug = 'pediatrics' LIMIT 1;
    SELECT id INTO spec_gen   FROM specialties WHERE slug = 'general-internal-medicine' LIMIT 1;
    SELECT id INTO spec_pulm  FROM specialties WHERE slug = 'pulmonology' LIMIT 1;
    SELECT id INTO spec_orth  FROM specialties WHERE slug = 'orthopedics' LIMIT 1;
    SELECT id INTO spec_neph  FROM specialties WHERE slug = 'nephrology' LIMIT 1;
    SELECT id INTO spec_obgy  FROM specialties WHERE slug = 'obstetrics-gynecology' LIMIT 1;
    SELECT id INTO spec_endo  FROM specialties WHERE slug = 'endocrinology' LIMIT 1;
    SELECT id INTO spec_ent   FROM specialties WHERE slug = 'ent' LIMIT 1;

    -- Always ensure 1 REJECTED & 1 PENDING doctor exist for Admin Vetting Queue diversity
    IF NOT EXISTS (SELECT 1 FROM doctor_profiles WHERE verification_status = 'REJECTED') THEN
        INSERT INTO users (id, email, password_hash, full_name, phone, avatar_url, role, status, email_verified, email_verified_at, version, created_at, updated_at)
        VALUES ('b0000000-0000-0000-0000-000000000111', 'dr.kiet.rejected@mediassist.local', '$2a$12$ErVkPe5iK.Gsvi8fMxrON.PDk1716j.PDTPQeI2JwWgOR3dTJJy1G', 'Ngô Văn Kiệt', '0914550111', '/avatars/doctors/doc-17.svg', 'DOCTOR', 'PENDING_VERIFICATION', TRUE, CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP)
        ON CONFLICT DO NOTHING;

        IF EXISTS (SELECT 1 FROM users WHERE id = 'b0000000-0000-0000-0000-000000000111') THEN
            INSERT INTO doctor_profiles (
                id, user_id, bio, license_number, consultation_fee, years_of_experience,
                academic_title, hospital_affiliation, department, license_issued_by, license_issued_date, scope_of_practice,
                city, district, clinic_address, latitude, longitude,
                rating, total_consultations, review_count, slot_duration_minutes, buffer_time_minutes,
                is_verified, verified_at, verification_status, rejection_reason, rejection_at, created_at, updated_at
            ) VALUES (
                'c0000000-0000-0000-0000-000000000111', 'b0000000-0000-0000-0000-000000000111',
                'Bác sĩ đa khoa có 4 năm kinh nghiệm khám chữa bệnh ban đầu tại phòng khám đa khoa khu vực.',
                'V34-011/SYT-CCHN', 200000.00, 4, 'BS.', 'Phòng Khám Đa Khoa Sài Gòn', 'Khoa Nội Tổng Quát', 'Sở Y Tế TP. Hồ Chí Minh', DATE '2023-08-11',
                'Khám chữa bệnh nội khoa thông thường.', 'TP. Hồ Chí Minh', 'Quận Bình Thạnh', '142 Xô Viết Nghệ Tĩnh, Bình Thạnh, TP. Hồ Chí Minh', 10.7985, 106.7114,
                NULL, 0, 0, 30, 0, FALSE, NULL, 'REJECTED',
                'Bản scan Chứng chỉ hành nghề bị mờ phần dấu mộc đỏ của Sở Y Tế và thiếu giấy xác nhận thời gian thực hành 18 tháng theo quy định hiện hành.',
                CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '2 days'
            ) ON CONFLICT DO NOTHING;

            IF spec_gen IS NOT NULL THEN
                INSERT INTO doctor_specialties (doctor_profile_id, specialty_id)
                VALUES ('c0000000-0000-0000-0000-000000000111', spec_gen) ON CONFLICT DO NOTHING;
            END IF;
        END IF;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM doctor_profiles WHERE verification_status = 'PENDING_VERIFICATION' OR is_verified = FALSE) THEN
        INSERT INTO users (id, email, password_hash, full_name, phone, avatar_url, role, status, email_verified, email_verified_at, version, created_at, updated_at)
        VALUES ('b0000000-0000-0000-0000-000000000112', 'dr.truc.pending@mediassist.local', '$2a$12$ErVkPe5iK.Gsvi8fMxrON.PDk1716j.PDTPQeI2JwWgOR3dTJJy1G', 'Cao Thị Thanh Trúc', '0914550112', '/avatars/doctors/doc-18.svg', 'DOCTOR', 'PENDING_VERIFICATION', TRUE, CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP)
        ON CONFLICT DO NOTHING;

        IF EXISTS (SELECT 1 FROM users WHERE id = 'b0000000-0000-0000-0000-000000000112') THEN
            INSERT INTO doctor_profiles (
                id, user_id, bio, license_number, consultation_fee, years_of_experience,
                academic_title, hospital_affiliation, department, license_issued_by, license_issued_date, scope_of_practice,
                city, district, clinic_address, latitude, longitude,
                rating, total_consultations, review_count, slot_duration_minutes, buffer_time_minutes,
                is_verified, verified_at, verification_status, created_at, updated_at
            ) VALUES (
                'c0000000-0000-0000-0000-000000000112', 'b0000000-0000-0000-0000-000000000112',
                'Thạc sĩ Bác sĩ chuyên khoa Hô hấp tại Bệnh viện Phạm Ngọc Thạch TP.HCM. Chuyên điều trị lao phổi, tràn dịch màng phổi và phục hồi chức năng hô hấp.',
                'V34-012/SYT-CCHN', 310000.00, 7, 'ThS. BS.', 'Bệnh viện Phạm Ngọc Thạch TP.HCM', 'Khoa Hô Hấp & Lao Phổi', 'Sở Y Tế TP. Hồ Chí Minh', DATE '2020-10-19',
                'Khám và điều trị các bệnh lý phổi - màng phổi, hen phế quản và bệnh phổi mạn tính.', 'TP. Hồ Chí Minh', 'Quận 5', '120 Hồng Bàng, Phường 12, Quận 5, TP. Hồ Chí Minh', 10.7549, 106.6608,
                NULL, 0, 0, 30, 5, FALSE, NULL, 'PENDING_VERIFICATION', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day'
            ) ON CONFLICT DO NOTHING;

            IF spec_pulm IS NOT NULL THEN
                INSERT INTO doctor_specialties (doctor_profile_id, specialty_id)
                VALUES ('c0000000-0000-0000-0000-000000000112', spec_pulm) ON CONFLICT DO NOTHING;
            END IF;
        END IF;
    END IF;

    -- On fresh DBs (V2+V9 only has 12 verified doctors), also add 10 regional verified doctors across Quy Nhon, Da Nang, Can Tho, Ha Noi, TP.HCM
    SELECT COUNT(*) INTO verified_cnt FROM doctor_profiles WHERE is_verified = TRUE;
    IF verified_cnt < 20 THEN
        INSERT INTO users (id, email, password_hash, full_name, phone, avatar_url, role, status, email_verified, email_verified_at, version, created_at, updated_at) VALUES
            ('b0000000-0000-0000-0000-000000000101', 'dr.nhan@mediassist.local', '$2a$12$ErVkPe5iK.Gsvi8fMxrON.PDk1716j.PDTPQeI2JwWgOR3dTJJy1G', 'Võ Thành Nhân', '0914550101', '/avatars/doctors/doc-02.svg', 'DOCTOR', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('b0000000-0000-0000-0000-000000000102', 'dr.oanh@mediassist.local', '$2a$12$ErVkPe5iK.Gsvi8fMxrON.PDk1716j.PDTPQeI2JwWgOR3dTJJy1G', 'Nguyễn Thị Kim Oanh', '0914550102', '/avatars/doctors/doc-04.svg', 'DOCTOR', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('b0000000-0000-0000-0000-000000000103', 'dr.quang@mediassist.local', '$2a$12$ErVkPe5iK.Gsvi8fMxrON.PDk1716j.PDTPQeI2JwWgOR3dTJJy1G', 'Trần Minh Quang', '0914550103', '/avatars/doctors/doc-06.svg', 'DOCTOR', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('b0000000-0000-0000-0000-000000000104', 'dr.ha@mediassist.local', '$2a$12$ErVkPe5iK.Gsvi8fMxrON.PDk1716j.PDTPQeI2JwWgOR3dTJJy1G', 'Lê Thị Thu Hà', '0914550104', '/avatars/doctors/doc-08.svg', 'DOCTOR', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('b0000000-0000-0000-0000-000000000105', 'dr.bao@mediassist.local', '$2a$12$ErVkPe5iK.Gsvi8fMxrON.PDk1716j.PDTPQeI2JwWgOR3dTJJy1G', 'Huỳnh Văn Bảo', '0914550105', '/avatars/doctors/doc-11.svg', 'DOCTOR', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('b0000000-0000-0000-0000-000000000106', 'dr.son@mediassist.local', '$2a$12$ErVkPe5iK.Gsvi8fMxrON.PDk1716j.PDTPQeI2JwWgOR3dTJJy1G', 'Đặng Ngọc Sơn', '0914550106', '/avatars/doctors/doc-12.svg', 'DOCTOR', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('b0000000-0000-0000-0000-000000000107', 'dr.thang@mediassist.local', '$2a$12$ErVkPe5iK.Gsvi8fMxrON.PDk1716j.PDTPQeI2JwWgOR3dTJJy1G', 'Nguyễn Hữu Thắng', '0914550107', '/avatars/doctors/doc-13.svg', 'DOCTOR', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('b0000000-0000-0000-0000-000000000108', 'dr.diep@mediassist.local', '$2a$12$ErVkPe5iK.Gsvi8fMxrON.PDk1716j.PDTPQeI2JwWgOR3dTJJy1G', 'Phạm Ngọc Diệp', '0914550108', '/avatars/doctors/doc-14.svg', 'DOCTOR', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('b0000000-0000-0000-0000-000000000109', 'dr.danh@mediassist.local', '$2a$12$ErVkPe5iK.Gsvi8fMxrON.PDk1716j.PDTPQeI2JwWgOR3dTJJy1G', 'Trương Công Danh', '0914550109', '/avatars/doctors/doc-15.svg', 'DOCTOR', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('b0000000-0000-0000-0000-000000000110', 'dr.linh@mediassist.local', '$2a$12$ErVkPe5iK.Gsvi8fMxrON.PDk1716j.PDTPQeI2JwWgOR3dTJJy1G', 'Đinh Thị Mỹ Linh', '0914550110', '/avatars/doctors/doc-16.svg', 'DOCTOR', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
        ON CONFLICT DO NOTHING;

        INSERT INTO doctor_profiles (
            id, user_id, bio, license_number, consultation_fee, years_of_experience,
            academic_title, hospital_affiliation, department, license_issued_by, license_issued_date, scope_of_practice,
            city, district, clinic_address, latitude, longitude,
            rating, total_consultations, review_count, slot_duration_minutes, buffer_time_minutes,
            is_verified, verified_at, verification_status, created_at, updated_at
        ) VALUES
            ('c0000000-0000-0000-0000-000000000101', 'b0000000-0000-0000-0000-000000000101', 'Trưởng khoa Tim mạch - Lão học tại Bệnh viện Đa Khoa Tỉnh Bình Định. Hơn 17 năm điều trị tăng huyết áp kháng trị, suy tim và bệnh mạch vành.', 'V34-001/SYT-BĐ-CCHN', 300000.00, 17, 'BS. CKII.', 'Bệnh viện Đa Khoa Tỉnh Bình Định', 'Khoa Tim mạch & Lão học', 'Sở Y Tế Bình Định', DATE '2015-04-10', 'Khám, siêu âm tim và điều trị tim mạch tại TP. Quy Nhơn.', 'TP. Quy Nhơn', 'Phường Lê Lợi', '106 Nguyễn Huệ, Phường Lê Lợi, TP. Quy Nhơn, Bình Định', 13.7746, 109.2301, 4.8, 2410, 0, 30, 5, TRUE, CURRENT_TIMESTAMP, 'APPROVED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('c0000000-0000-0000-0000-000000000102', 'b0000000-0000-0000-0000-000000000102', 'Bác sĩ điều trị chính tại Bệnh viện Phong - Da liễu TW Quy Hòa. Chuyên sâu viêm da dị ứng, mề đay mạn tính và vảy nến.', 'V34-002/BYT-CCHN', 250000.00, 11, 'ThS. BS.', 'Bệnh viện Phong - Da Liễu TW Quy Hòa', 'Khoa Da Liễu Thẩm Mỹ', 'Bộ Y Tế', DATE '2018-09-14', 'Khám và điều trị các bệnh lý da liễu dị ứng và liệu pháp ánh sáng.', 'TP. Quy Nhơn', 'Phường Ghềnh Ráng', '05A Chế Lan Viên, Ghềnh Ráng, TP. Quy Nhơn, Bình Định', 13.7429, 109.2118, 4.7, 1380, 0, 20, 5, TRUE, CURRENT_TIMESTAMP, 'APPROVED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('c0000000-0000-0000-0000-000000000103', 'b0000000-0000-0000-0000-000000000103', 'Bác sĩ CKI Nhi khoa tại BVĐK Tỉnh Bình Định. Tư vấn dinh dưỡng, hô hấp nhi và theo dõi phát triển trẻ em.', 'V34-003/SYT-BĐ-CCHN', 220000.00, 10, 'BS. CKI.', 'Bệnh viện Đa Khoa Tỉnh Bình Định', 'Khoa Nhi Tổng Quát', 'Sở Y Tế Bình Định', DATE '2019-07-05', 'Khám bệnh nhi từ sơ sinh đến 15 tuổi.', 'TP. Quy Nhơn', 'Phường Lê Lợi', '106 Nguyễn Huệ, Phường Lê Lợi, TP. Quy Nhơn, Bình Định', 13.7746, 109.2301, 4.8, 1620, 0, 20, 0, TRUE, CURRENT_TIMESTAMP, 'APPROVED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('c0000000-0000-0000-0000-000000000104', 'b0000000-0000-0000-0000-000000000104', 'Tiến sĩ Bác sĩ Nội tiết - Chuyển hóa tại Bệnh viện Đà Nẵng. Hơn 15 năm kinh nghiệm kiểm soát đái tháo đường và tuyến giáp.', 'V34-004/BYT-CCHN', 340000.00, 15, 'TS. BS.', 'Bệnh viện Đà Nẵng', 'Khoa Nội Tiết & Chuyển Hóa', 'Bộ Y Tế', DATE '2016-05-12', 'Điều trị đái tháo đường type 1/2 và rối loạn tuyến giáp.', 'Đà Nẵng', 'Quận Hải Châu', '124 Hải Phòng, Thạch Thang, Hải Châu, Đà Nẵng', 16.0721, 108.2156, 4.7, 2090, 0, 30, 5, TRUE, CURRENT_TIMESTAMP, 'APPROVED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('c0000000-0000-0000-0000-000000000105', 'b0000000-0000-0000-0000-000000000105', 'Thạc sĩ Bác sĩ chuyên khoa Thần kinh tại Bệnh viện Đà Nẵng. Điều trị rối loạn giấc ngủ, đau nửa đầu Migraine và đau thần kinh tọa.', 'V34-005/SYT-ĐN-CCHN', 290000.00, 9, 'ThS. BS.', 'Bệnh viện Đà Nẵng', 'Khoa Nội Thần Kinh', 'Sở Y Tế Đà Nẵng', DATE '2020-02-18', 'Chẩn đoán và điều trị bệnh lý thần kinh trung ương và ngoại vi.', 'Đà Nẵng', 'Quận Hải Châu', '124 Hải Phòng, Thạch Thang, Hải Châu, Đà Nẵng', 16.0721, 108.2156, 4.5, 1140, 0, 30, 5, TRUE, CURRENT_TIMESTAMP, 'APPROVED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('c0000000-0000-0000-0000-000000000106', 'b0000000-0000-0000-0000-000000000106', 'Bác sĩ CKII Nội Tiêu hóa - Gan mật tại BVĐK TW Cần Thơ. Kinh nghiệm 18 năm điều trị viêm gan siêu vi B/C, IBS và H. pylori.', 'V34-006/BYT-CCHN', 320000.00, 18, 'BS. CKII.', 'Bệnh viện Đa Khoa TW Cần Thơ', 'Khoa Nội Tiêu Hóa', 'Bộ Y Tế', DATE '2014-11-28', 'Khám và điều trị bệnh lý dạ dày, đại tràng, gan mật.', 'Cần Thơ', 'Quận Ninh Kiều', '315 Nguyễn Văn Linh, Ninh Kiều, Cần Thơ', 10.0258, 105.7568, 4.7, 2540, 0, 30, 5, TRUE, CURRENT_TIMESTAMP, 'APPROVED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('c0000000-0000-0000-0000-000000000107', 'b0000000-0000-0000-0000-000000000107', 'PGS.TS chuyên ngành Cơ Xương Khớp tại Bệnh viện TWQĐ 108. Điều trị thoái hóa khớp, loãng xương và viêm khớp dạng thấp.', 'V34-007/BYT-CCHN', 450000.00, 21, 'PGS.TS. BS.', 'Bệnh viện Trung Ương Quân Đội 108', 'Viện Chấn Thương Chỉnh Hình', 'Bộ Y Tế', DATE '2012-08-03', 'Khám, chẩn đoán và phẫu thuật chỉnh hình khớp.', 'Hà Nội', 'Quận Hai Bà Trưng', '1 Trần Hưng Đạo, Hai Bà Trưng, Hà Nội', 21.0185, 105.8602, 4.8, 3190, 0, 45, 10, TRUE, CURRENT_TIMESTAMP, 'APPROVED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('c0000000-0000-0000-0000-000000000108', 'b0000000-0000-0000-0000-000000000108', 'Thạc sĩ Bác sĩ Tai Mũi Họng tại BV ĐH Y Dược TP.HCM. Chuyên viêm mũi dị ứng, viêm xoang polyp và ù tai.', 'V34-008/SYT-CCHN', 300000.00, 9, 'ThS. BS.', 'Bệnh viện Đại Học Y Dược TP.HCM', 'Khoa Tai Mũi Họng', 'Sở Y Tế TP. Hồ Chí Minh', DATE '2019-12-01', 'Nội soi chẩn đoán và điều trị bệnh lý tai mũi họng.', 'TP. Hồ Chí Minh', 'Quận 5', '215 Hồng Bàng, Phường 11, Quận 5, TP. Hồ Chí Minh', 10.7553, 106.6634, 4.4, 980, 0, 20, 5, TRUE, CURRENT_TIMESTAMP, 'APPROVED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('c0000000-0000-0000-0000-000000000109', 'b0000000-0000-0000-0000-000000000109', 'Tiến sĩ Bác sĩ Khoa Nội Thận Bệnh viện Chợ Rẫy. Chuyên sâu bảo tồn chức năng thận và điều chỉnh điện giải.', 'V34-009/BYT-CCHN', 380000.00, 14, 'TS. BS.', 'Bệnh viện Chợ Rẫy TP.HCM', 'Khoa Nội Thận', 'Bộ Y Tế', DATE '2016-09-21', 'Chẩn đoán và điều trị bệnh thận mạn, hội chứng thận hư.', 'TP. Hồ Chí Minh', 'Quận 5', '201B Nguyễn Chí Thanh, Quận 5, TP. Hồ Chí Minh', 10.7574, 106.6596, 4.7, 1890, 0, 30, 5, TRUE, CURRENT_TIMESTAMP, 'APPROVED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
            ('c0000000-0000-0000-0000-000000000110', 'b0000000-0000-0000-0000-000000000110', 'Bác sĩ CKII Sản Phụ Khoa tại Bệnh viện Phụ Sản Trung Ương. Tư vấn hiếm muộn, PCOS và khám thai định kỳ.', 'V34-010/BYT-CCHN', 420000.00, 19, 'BS. CKII.', 'Bệnh viện Phụ Sản Trung Ương', 'Khoa Hỗ Trợ Sinh Sản', 'Bộ Y Tế', DATE '2013-05-16', 'Quản lý thai kỳ, điều trị phụ khoa và nội tiết sinh sản.', 'Hà Nội', 'Quận Hoàn Kiếm', '43 Tràng Thi, Hoàn Kiếm, Hà Nội', 21.0265, 105.8452, 4.9, 2760, 0, 30, 5, TRUE, CURRENT_TIMESTAMP, 'APPROVED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
        ON CONFLICT DO NOTHING;

        INSERT INTO doctor_specialties (doctor_profile_id, specialty_id) VALUES
            ('c0000000-0000-0000-0000-000000000101', spec_card),
            ('c0000000-0000-0000-0000-000000000101', spec_gen),
            ('c0000000-0000-0000-0000-000000000102', spec_derm),
            ('c0000000-0000-0000-0000-000000000103', spec_pedi),
            ('c0000000-0000-0000-0000-000000000104', spec_endo),
            ('c0000000-0000-0000-0000-000000000105', spec_neuro),
            ('c0000000-0000-0000-0000-000000000106', spec_gast),
            ('c0000000-0000-0000-0000-000000000107', spec_orth),
            ('c0000000-0000-0000-0000-000000000108', spec_ent),
            ('c0000000-0000-0000-0000-000000000109', spec_neph),
            ('c0000000-0000-0000-0000-000000000110', spec_obgy)
        ON CONFLICT DO NOTHING;

        -- Add weekly schedule slots for new regional verified doctors
        FOR doc_rec IN
            SELECT id, slot_duration_minutes FROM doctor_profiles
            WHERE id BETWEEN 'c0000000-0000-0000-0000-000000000101'::uuid AND 'c0000000-0000-0000-0000-000000000110'::uuid
        LOOP
            FOR d_day IN SELECT UNNEST(ARRAY['MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY']) LOOP
                t_start := '08:00'::time;
                WHILE t_start + (COALESCE(doc_rec.slot_duration_minutes, 30) || ' minutes')::interval <= '11:30'::time LOOP
                    INSERT INTO doctor_schedule_slots (id, doctor_profile_id, day_of_week, start_time, end_time, slot_duration_minutes, is_active, created_at, updated_at)
                    SELECT gen_random_uuid(), doc_rec.id, d_day, t_start, t_start + (COALESCE(doc_rec.slot_duration_minutes, 30) || ' minutes')::interval, COALESCE(doc_rec.slot_duration_minutes, 30), TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
                    WHERE NOT EXISTS (SELECT 1 FROM doctor_schedule_slots s WHERE s.doctor_profile_id = doc_rec.id AND s.day_of_week = d_day AND s.start_time = t_start);
                    t_start := t_start + (COALESCE(doc_rec.slot_duration_minutes, 30) || ' minutes')::interval;
                END LOOP;
                IF d_day <> 'SATURDAY' THEN
                    t_start := '13:30'::time;
                    WHILE t_start + (COALESCE(doc_rec.slot_duration_minutes, 30) || ' minutes')::interval <= '17:00'::time LOOP
                        INSERT INTO doctor_schedule_slots (id, doctor_profile_id, day_of_week, start_time, end_time, slot_duration_minutes, is_active, created_at, updated_at)
                        SELECT gen_random_uuid(), doc_rec.id, d_day, t_start, t_start + (COALESCE(doc_rec.slot_duration_minutes, 30) || ' minutes')::interval, COALESCE(doc_rec.slot_duration_minutes, 30), TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
                        WHERE NOT EXISTS (SELECT 1 FROM doctor_schedule_slots s WHERE s.doctor_profile_id = doc_rec.id AND s.day_of_week = d_day AND s.start_time = t_start);
                        t_start := t_start + (COALESCE(doc_rec.slot_duration_minutes, 30) || ' minutes')::interval;
                    END LOOP;
                END IF;
            END LOOP;
        END LOOP;
    END IF;
END $$;


-- ===================================================================
-- 3. DYNAMICALLY SEED RICH APPOINTMENTS, REVIEWS (2★-5★), PAYMENTS,
--    SCHEDULE EXCEPTIONS & TELEHEALTH CHATS FOR EVERY VERIFIED DOCTOR
-- ===================================================================
DO $$
DECLARE
    patient_ids UUID[];
    patient_names TEXT[];
    p_count INT;
    doc_rec RECORD;
    doc_idx INT := 0;
    cur_rev_cnt INT;
    target_rev_cnt INT;
    k INT;
    p_idx INT;
    pat_id UUID;
    appt_id UUID;
    appt_code VARCHAR(30);
    tx_code VARCHAR(64);
    slot_start TIMESTAMPTZ;
    slot_end TIMESTAMPTZ;
    c_type VARCHAR(20);
    room_code VARCHAR(100);
    m_url VARCHAR(500);
    c_room VARCHAR(100);
    fee NUMERIC(12, 2);
    star_val INT;
    rev_comment TEXT;
    rev_tags VARCHAR(255);
    complaint TEXT;
    icd_c VARCHAR(20);
    icd_n VARCHAR(255);
    rx_json TEXT;
    plan_txt TEXT;
    notes_txt TEXT;
    vitals_txt TEXT;
    pay_method VARCHAR(40);
    pay_gw VARCHAR(40);
    review_ts TIMESTAMPTZ;
    first_online_appt_id UUID;
    first_online_doc_id UUID;
    first_online_doc_name TEXT;
    first_online_pat_id UUID;
    first_online_pat_name TEXT;
    cxl_doc_id UUID;
    icd_name_col TEXT;

    -- Rich bank of 20 authentic Vietnamese review comments & tags
    comments_5 TEXT[] := ARRAY[
        'Bác sĩ thăm khám rất kỹ lưỡng, giải thích cặn kẽ từng chỉ số xét nghiệm và hướng dẫn chế độ sinh hoạt dễ áp dụng.',
        'Rất tận tâm và lắng nghe người bệnh. Kê đơn thuốc đúng trọng tâm, không lạm dụng thuốc, uống vài ngày thấy đỡ hẳn.',
        'Khám đúng giờ, tư vấn nhẹ nhàng giúp người bệnh giảm hẳn lo âu. Gia đình tôi hoàn toàn tin tưởng.',
        'Bác sĩ chuyên môn cao, để ý kỹ tiền sử dị ứng thuốc của tôi trước khi kê toa nên rất an tâm.',
        'Buổi tư vấn trực tuyến qua video rất rõ ràng, bác sĩ hỏi kỹ triệu chứng và gửi lời dặn tái khám chi tiết.',
        'Giải thích dễ hiểu kể cả với người lớn tuổi, hướng dẫn cách theo dõi huyết áp và dùng thuốc đúng giờ rất chu đáo.',
        'Chẩn đoán chính xác ngay lần đầu, phác đồ điều trị rõ ràng từng bước và có hiệu quả nhanh.',
        'Bác sĩ thân thiện, kiên nhẫn giải đáp mọi câu hỏi của người nhà và theo dõi tiến triển sát sao.'
    ];
    comments_4 TEXT[] := ARRAY[
        'Bác sĩ tư vấn chuyên nghiệp, đơn thuốc hiệu quả. Buổi sáng phòng khám hơi đông nên chờ thêm khoảng 10 phút.',
        'Giải thích bệnh lý rõ ràng và dễ hiểu. Quy trình đặt lịch và thanh toán VietQR trên hệ thống rất tiện lợi.',
        'Khám online đúng hẹn, âm thanh rõ, bác sĩ dặn dò kỹ chế độ ăn uống kiêng khem.',
        'Chuyên môn vững vàng, hướng dẫn tập phục hồi chức năng dễ làm theo tại nhà.',
        'Thái độ ân cần, tôn trọng người bệnh, có nhắc lịch tái khám cụ thể.'
    ];
    comments_3 TEXT[] := ARRAY[
        'Bác sĩ có chuyên môn tốt nhưng hôm tôi khám trực tiếp có ca phát sinh nên thời gian trao đổi hơi nhanh.',
        'Thuốc kê uống có cải thiện triệu chứng nhưng phòng chờ giờ cao điểm cuối buổi sáng hơi đông.'
    ];
    comments_2 TEXT[] := ARRAY[
        'Chất lượng chuyên môn ổn nhưng phải chờ đợi khá lâu hơn 35 phút so với giờ hẹn ban đầu.'
    ];
    tags_pool TEXT[] := ARRAY[
        'Tận tâm, Chuyên môn cao, Giải thích dễ hiểu',
        'Kê đơn hiệu quả, Lắng nghe người bệnh',
        'Đúng giờ, Thân thiện, Tận tâm',
        'Chuyên môn cao, Cơ sở vật chất tốt',
        'Giải thích dễ hiểu, Kê đơn hiệu quả',
        'Thân thiện, Lắng nghe người bệnh, Đúng giờ'
    ];
    pay_methods TEXT[] := ARRAY['VIETQR', 'VNPAY', 'MOMO', 'STRIPE'];
BEGIN
    -- Collect active patients
    SELECT array_agg(id ORDER BY created_at), array_agg(full_name ORDER BY created_at)
    INTO patient_ids, patient_names
    FROM users
    WHERE role = 'PATIENT' AND status = 'ACTIVE';

    p_count := COALESCE(array_length(patient_ids, 1), 0);
    IF p_count = 0 THEN
        RETURN;
    END IF;

    SELECT CASE
        WHEN EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = current_schema() AND table_name = 'appointments' AND column_name = 'icd10_name')
        THEN 'icd10_name'
        ELSE 'icd10name'
    END INTO icd_name_col;

    -- Ensure all verified doctors have weekly schedule slots (Mon-Fri) if missing
    FOR doc_rec IN SELECT id, slot_duration_minutes FROM doctor_profiles WHERE is_verified = TRUE LOOP
        IF NOT EXISTS (SELECT 1 FROM doctor_schedule_slots WHERE doctor_profile_id = doc_rec.id) THEN
            INSERT INTO doctor_schedule_slots (id, doctor_profile_id, day_of_week, start_time, end_time, slot_duration_minutes, is_active, created_at, updated_at)
            SELECT gen_random_uuid(), doc_rec.id, d_day, t_s, t_s + interval '30 minutes', 30, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
            FROM UNNEST(ARRAY['MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY']) AS d_day
            CROSS JOIN UNNEST(ARRAY['08:00'::time,'08:30'::time,'09:00'::time,'09:30'::time,'10:00'::time,'14:00'::time,'14:30'::time,'15:00'::time,'15:30'::time]) AS t_s;
        END IF;
    END LOOP;

    -- Loop through EVERY verified doctor in the database
    FOR doc_rec IN
        SELECT dp.id AS profile_id,
               dp.user_id,
               u.full_name AS doc_name,
               COALESCE(NULLIF(dp.consultation_fee, 0), 300000.00) AS fee_amt,
               COALESCE(dp.hospital_affiliation, 'Bệnh viện MediAssist') AS hospital,
               COALESCE(
                   (SELECT s.slug FROM doctor_specialties ds JOIN specialties s ON s.id = ds.specialty_id WHERE ds.doctor_profile_id = dp.id LIMIT 1),
                   'general-internal-medicine'
               ) AS spec_slug
        FROM doctor_profiles dp
        JOIN users u ON u.id = dp.user_id
        WHERE dp.is_verified = TRUE
        ORDER BY u.created_at, dp.id
    LOOP
        doc_idx := doc_idx + 1;
        fee := doc_rec.fee_amt;

        SELECT COUNT(*) INTO cur_rev_cnt FROM doctor_reviews WHERE doctor_id = doc_rec.user_id;
        -- Varied target count: 5, 6, 7, or 8 reviews per doctor
        target_rev_cnt := 5 + (doc_idx % 4);

        -- Specialty-tailored clinical payloads
        CASE doc_rec.spec_slug
            WHEN 'cardiology' THEN
                complaint := 'Đau tức ngực trái âm ỉ khi gắng sức, hồi hộp đánh trống ngực';
                icd_c := 'I10'; icd_n := 'Tăng huyết áp nguyên phát & theo dõi mạch vành';
                rx_json := '[{"drugName":"Betaloc ZOK 25mg","activeIngredient":"Metoprolol","dosage":"Uống 1 viên buổi sáng","quantity":30,"unit":"viên","days":30},{"drugName":"Lipitor 20mg","activeIngredient":"Atorvastatin","dosage":"Uống 1 viên buổi tối sau ăn","quantity":30,"unit":"viên","days":30}]';
                plan_txt := 'Kiểm soát huyết áp < 130/80 mmHg, giảm muối < 5g/ngày, đi bộ 30 phút mỗi ngày.';
                notes_txt := 'Tim đều, nhịp xoang ổn định, không có âm thổi bất thường. Tiếp tục duy trì phác đồ và theo dõi huyết áp tại nhà.';
            WHEN 'neurology' THEN
                complaint := 'Đau nửa đầu kèm chóng mặt khi thay đổi tư thế, khó ngủ kéo dài';
                icd_c := 'G43.0'; icd_n := 'Đau nửa đầu Migraine & rối loạn tiền đình';
                rx_json := '[{"drugName":"Betaserc 16mg","activeIngredient":"Betahistine","dosage":"Uống 1 viên x 2 lần/ngày sau ăn","quantity":28,"unit":"viên","days":14}]';
                plan_txt := 'Ngủ đủ 7-8 giờ mỗi đêm, hạn chế màn hình ánh sáng xanh trước ngủ 1 giờ.';
                notes_txt := 'Khám thần kinh không phát hiện dấu hiệu thần kinh khu trú, đáp ứng tốt điều trị nội khoa.';
            WHEN 'gastroenterology' THEN
                complaint := 'Nóng rát thượng vị, ợ chua sau ăn, đầy hơi khó tiêu';
                icd_c := 'K21.0'; icd_n := 'Bệnh trào ngược dạ dày - thực quản (GERD)';
                rx_json := '[{"drugName":"Nexium 40mg","activeIngredient":"Esomeprazole","dosage":"Uống 1 viên trước ăn sáng 30 phút","quantity":28,"unit":"viên","days":28}]';
                plan_txt := 'Không nằm ngay sau ăn trong 2 giờ, kiêng cà phê, bia rượu và đồ ăn cay nóng.';
                notes_txt := 'Bụng mềm, ấn tức nhẹ vùng thượng vị, không đề kháng thành bụng.';
            WHEN 'dermatology' THEN
                complaint := 'Nổi mẩn đỏ ngứa rát vùng cổ và mặt, bong vảy khô da theo thời tiết';
                icd_c := 'L20.9'; icd_n := 'Viêm da cơ địa / Viêm da tiếp xúc dị ứng';
                rx_json := '[{"drugName":"Xyzal 5mg","activeIngredient":"Levocetirizine","dosage":"Uống 1 viên buổi tối","quantity":14,"unit":"viên","days":14}]';
                plan_txt := 'Dưỡng ẩm phục hồi hàng rào da ngay sau tắm, tránh sữa rửa mặt chứa hương liệu mạnh.';
                notes_txt := 'Sang thương hồng ban rải rác, không bội nhiễm, tiên lượng đáp ứng nhanh.';
            WHEN 'pediatrics' THEN
                complaint := 'Trẻ sốt nhẹ 38.3 độ, ho húng hắng và sổ mũi trong 2 ngày';
                icd_c := 'J06.9'; icd_n := 'Nhiễm khuẩn hô hấp trên cấp tính ở trẻ em';
                rx_json := '[{"drugName":"Prospan Sirô","activeIngredient":"Cao lá thường xuân","dosage":"Uống 2.5ml x 3 lần/ngày","quantity":1,"unit":"chai","days":7}]';
                plan_txt := 'Rửa mũi nước muối sinh lý, bù nước đầy đủ, theo dõi sát nhiệt độ cơ thể.';
                notes_txt := 'Bé tỉnh táo, chơi ngoan, phổi trong không ran.';
            WHEN 'pulmonology' THEN
                complaint := 'Ho khan kéo dài về đêm kèm khò khè nhẹ khi trời trở lạnh';
                icd_c := 'J45.9'; icd_n := 'Hen phế quản / Viêm phế quản mạn';
                rx_json := '[{"drugName":"Symbicort 160/4.5mcg","activeIngredient":"Budesonide/Formoterol","dosage":"Hít 1 nhát sáng, 1 nhát tối, súc miệng sau hít","quantity":1,"unit":"bình","days":30}]';
                plan_txt := 'Tránh khói thuốc lá và bụi mịn, giữ ấm cổ ngực khi chuyển mùa.';
                notes_txt := 'Phổi thông khí đều, đã kiểm tra và hướng dẫn lại kỹ thuật sử dụng bình hít.';
            WHEN 'orthopedics' THEN
                complaint := 'Đau mỏi khớp gối khi lên xuống cầu thang, tê mỏi vùng thắt lưng';
                icd_c := 'M17.0'; icd_n := 'Thoái hóa khớp gối / Đau cột sống thắt lưng';
                rx_json := '[{"drugName":"Celebrex 200mg","activeIngredient":"Celecoxib","dosage":"Uống 1 viên buổi sáng sau ăn","quantity":14,"unit":"viên","days":14}]';
                plan_txt := 'Tập vật lý trị liệu tăng sức mạnh cơ tứ đầu đùi, tránh ngồi xổm và mang vác nặng.';
                notes_txt := 'Biên độ vận động khớp bảo tồn tốt, chưa cần can thiệp ngoại khoa.';
            WHEN 'nephrology' THEN
                complaint := 'Đau âm ỉ thắt lưng bên phải, tiểu buốt nhẹ và kiểm tra acid uric';
                icd_c := 'N20.0'; icd_n := 'Sỏi thận nhỏ & theo dõi chức năng thận';
                rx_json := '[{"drugName":"Rowatinex","activeIngredient":"Tinh dầu thảo dược","dosage":"Uống 2 viên x 3 lần/ngày trước ăn","quantity":60,"unit":"viên","days":10}]';
                plan_txt := 'Uống đủ 2.5 - 3 lít nước lọc/ngày, hạn chế nội tạng động vật và hải sản giàu purin.';
                notes_txt := 'Chức năng lọc cầu thận eGFR bình thường, sỏi nhỏ 4mm không gây ứ nước.';
            WHEN 'obstetrics-gynecology' THEN
                complaint := 'Khám phụ khoa định kỳ, tư vấn điều hòa kinh nguyệt và tiền mang thai';
                icd_c := 'Z31.6'; icd_n := 'Tư vấn sức khỏe sinh sản & phụ khoa định kỳ';
                rx_json := '[{"drugName":"Acid Folic 800mcg","activeIngredient":"Folic Acid","dosage":"Uống 1 viên buổi sáng sau ăn","quantity":30,"unit":"viên","days":30}]';
                plan_txt := 'Duy trì chế độ dinh dưỡng giàu sắt và acid folic, tầm soát định kỳ mỗi 6-12 tháng.';
                notes_txt := 'Siêu âm tử cung phần phụ bình thường, tư vấn đầy đủ quy trình sàng lọc tiền sản.';
            WHEN 'endocrinology' THEN
                complaint := 'Khát nước, mệt mỏi và kiểm tra chỉ số đường huyết HbA1c / tuyến giáp';
                icd_c := 'E11.9'; icd_n := 'Đái tháo đường type 2 / Theo dõi tuyến giáp';
                rx_json := '[{"drugName":"Glucophage XR 750mg","activeIngredient":"Metformin","dosage":"Uống 1 viên buổi tối sau ăn","quantity":30,"unit":"viên","days":30}]';
                plan_txt := 'Chia nhỏ tinh bột phức hợp, đi bộ 30 phút sau bữa ăn tối, tái khám kiểm tra HbA1c sau 3 tháng.';
                notes_txt := 'Đường huyết đói cải thiện tích cực, không ghi nhận hạ đường huyết.';
            WHEN 'ent' THEN
                complaint := 'Nghẹt mũi hai bên kéo dài, đau nhức vùng trán và rát họng';
                icd_c := 'J32.9'; icd_n := 'Viêm mũi xoang mạn tính / Viêm họng';
                rx_json := '[{"drugName":"Avamys Nasal Spray","activeIngredient":"Fluticasone furoate","dosage":"Xịt mỗi bên mũi 2 nhát buổi sáng","quantity":1,"unit":"lọ","days":30}]';
                plan_txt := 'Rửa mũi bằng nước muối sinh lý 0.9% ngày 2 lần, giữ ấm vùng cổ họng.';
                notes_txt := 'Nội soi tai mũi họng thấy niêm mạc cuốn mũi phù nề nhẹ, đáp ứng tốt thuốc xịt tại chỗ.';
            ELSE
                complaint := 'Khám sức khỏe nội khoa tổng quát, mệt mỏi nhẹ và tầm soát chuyển hóa';
                icd_c := 'Z00.0'; icd_n := 'Khám sức khỏe tổng quát & tầm soát định kỳ';
                rx_json := '[{"drugName":"Berocca Performance","activeIngredient":"Vitamin nhóm B + Kẽm","dosage":"Hòa 1 viên sủi uống buổi sáng","quantity":15,"unit":"viên","days":15}]';
                plan_txt := 'Ngủ đủ giấc, duy trì vận động 150 phút/tuần và khám tổng quát định kỳ.';
                notes_txt := 'Các chỉ số sinh hiệu và lâm sàng ổn định.';
        END CASE;

        vitals_txt := '{"bloodPressure":"124/78","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":165,"weight":59,"bmi":21.7,"spO2":98}';

        -- Seed missing completed appointments + reviews up to target_rev_cnt
        IF cur_rev_cnt < target_rev_cnt THEN
            FOR k IN (cur_rev_cnt + 1)..target_rev_cnt LOOP
                p_idx := 1 + ((doc_idx * 3 + k) % p_count);
                pat_id := patient_ids[p_idx];

                appt_id := gen_random_uuid();
                appt_code := 'AP-V34-' || lpad(doc_idx::text, 3, '0') || '-' || lpad(k::text, 2, '0');
                tx_code   := 'TX-V34-' || lpad(doc_idx::text, 3, '0') || '-' || lpad(k::text, 2, '0');

                -- Alternate IN_PERSON and ONLINE encounters
                IF (k % 3 = 0) THEN
                    c_type := 'ONLINE';
                    room_code := 'ROOM-V34-' || lpad(doc_idx::text, 3, '0') || lpad(k::text, 2, '0');
                    m_url := '/consultation/' || appt_id::text;
                    c_room := 'Phòng Khám Trực Tuyến (Online) - ' || room_code;
                ELSE
                    c_type := 'IN_PERSON';
                    room_code := NULL;
                    m_url := NULL;
                    c_room := 'Phòng Khám Chuyên Khoa - ' || left(doc_rec.hospital, 55);
                END IF;

                -- Find guaranteed non-colliding past timestamp
                slot_start := date_trunc('day', CURRENT_TIMESTAMP)
                              - (((k * 4) + (doc_idx % 5) + 1) || ' days')::interval
                              + ((8 + (k % 8)) || ' hours')::interval
                              + (((doc_idx + k) % 2) * 30 || ' minutes')::interval;
                WHILE EXISTS (
                    SELECT 1 FROM appointments a
                    WHERE a.doctor_id = doc_rec.user_id AND a.scheduled_start = slot_start AND a.status <> 'CANCELLED'
                ) LOOP
                    slot_start := slot_start + INTERVAL '15 minutes';
                END LOOP;
                slot_end := slot_start + INTERVAL '30 minutes';
                review_ts := slot_end + INTERVAL '2 hours';

                -- Insert COMPLETED + PAID appointment (if appointment_code not already present)
                IF NOT EXISTS (SELECT 1 FROM appointments WHERE appointment_code = appt_code) THEN
                    EXECUTE format(
                        'INSERT INTO appointments (
                            id, appointment_code, patient_id, doctor_id,
                            scheduled_start, scheduled_end, status, consultation_type, meeting_room_code, meeting_url,
                            payment_status, fee_amount, queue_number, clinic_room, chief_complaint, vital_signs_json,
                            icd_code, icd_version, %I, prescription_json, treatment_plan, follow_up_date,
                            consultation_notes, checked_in_at, created_at, updated_at, version
                        ) VALUES (
                            $1, $2, $3, $4,
                            $5, $6, ''COMPLETED'', $7, $8, $9,
                            ''PAID'', $10, $11, $12, $13, $14,
                            $15, ''ICD-10'', $16, $17, $18, $19,
                            $20, $21, $22, $23, 0
                        ) ON CONFLICT DO NOTHING',
                        icd_name_col
                    ) USING
                        appt_id, appt_code, pat_id, doc_rec.user_id,
                        slot_start, slot_end, c_type, room_code, m_url,
                        fee, 'STT ' || lpad(k::text, 2, '0'), c_room, complaint, vitals_txt,
                        icd_c, icd_n, rx_json, plan_txt, (CURRENT_DATE + 14 + k),
                        notes_txt, slot_start - INTERVAL '10 minutes', slot_start - INTERVAL '1 day', review_ts;

                    -- Insert PaymentTransaction
                    pay_method := pay_methods[1 + ((doc_idx + k) % 4)];
                    pay_gw := CASE WHEN pay_method = 'STRIPE' THEN 'STRIPE' ELSE 'LOCAL_MOCK' END;
                    INSERT INTO payment_transactions (
                        id, transaction_code, user_id, order_type, reference_id, amount, currency,
                        payment_method, payment_gateway, status, gateway_reference, metadata_json, created_at, updated_at, version
                    ) VALUES (
                        gen_random_uuid(), tx_code, pat_id, 'APPOINTMENT_FEE', appt_id::text, fee, 'VND',
                        pay_method, pay_gw, 'COMPLETED', 'ref_' || tx_code,
                        '{"appointmentCode":"' || appt_code || '"}',
                        (slot_start - INTERVAL '12 hours')::timestamp, (slot_start - INTERVAL '12 hours')::timestamp, 0
                    ) ON CONFLICT DO NOTHING;

                    -- Realistic varied star ratings (mostly 5★ and 4★, occasional 3★, rare 2★)
                    IF (k = 4 AND doc_idx % 8 = 0) THEN
                        star_val := 2;
                        rev_comment := comments_2[1];
                        rev_tags := 'Cơ sở vật chất tốt';
                    ELSIF (k = 3 AND doc_idx % 4 = 0) THEN
                        star_val := 3;
                        rev_comment := comments_3[1 + ((doc_idx + k) % array_length(comments_3, 1))];
                        rev_tags := 'Chuyên môn cao';
                    ELSIF ((doc_idx + k) % 3 = 0) THEN
                        star_val := 4;
                        rev_comment := comments_4[1 + ((doc_idx + k) % array_length(comments_4, 1))];
                        rev_tags := tags_pool[1 + ((doc_idx + k) % array_length(tags_pool, 1))];
                    ELSE
                        star_val := 5;
                        rev_comment := comments_5[1 + ((doc_idx + k) % array_length(comments_5, 1))];
                        rev_tags := tags_pool[1 + ((doc_idx + k) % array_length(tags_pool, 1))];
                    END IF;

                    -- Insert DoctorReview
                    INSERT INTO doctor_reviews (
                        id, appointment_id, doctor_id, patient_id, rating, comment, tags, created_at, updated_at
                    ) VALUES (
                        gen_random_uuid(), appt_id, doc_rec.user_id, pat_id, star_val, rev_comment, rev_tags, review_ts, review_ts
                    ) ON CONFLICT (appointment_id) DO NOTHING;

                    -- Capture first online encounter for consultation_messages seed
                    IF c_type = 'ONLINE' AND first_online_appt_id IS NULL THEN
                        first_online_appt_id := appt_id;
                        first_online_doc_id := doc_rec.user_id;
                        first_online_doc_name := doc_rec.doc_name;
                        first_online_pat_id := pat_id;
                        first_online_pat_name := patient_names[p_idx];
                    END IF;
                END IF;
            END LOOP;
        END IF;

        -- For first 6 verified doctors: seed 1 today live/checked-in + 1 upcoming + 1 schedule exception
        IF doc_idx <= 6 THEN
            p_idx := 1 + (doc_idx % p_count);
            pat_id := patient_ids[p_idx];

            -- Today live/checked-in appointment
            appt_code := 'AP-V34-LIVE-' || lpad(doc_idx::text, 2, '0');
            IF NOT EXISTS (SELECT 1 FROM appointments WHERE appointment_code = appt_code) THEN
                appt_id := gen_random_uuid();
                slot_start := date_trunc('day', CURRENT_TIMESTAMP) + ((8 + doc_idx) || ' hours')::interval;
                WHILE EXISTS (SELECT 1 FROM appointments WHERE doctor_id = doc_rec.user_id AND scheduled_start = slot_start AND status <> 'CANCELLED') LOOP
                    slot_start := slot_start + INTERVAL '15 minutes';
                END LOOP;
                INSERT INTO appointments (
                    id, appointment_code, patient_id, doctor_id,
                    scheduled_start, scheduled_end, status, consultation_type, meeting_room_code, meeting_url,
                    payment_status, fee_amount, queue_number, clinic_room, chief_complaint, vital_signs_json,
                    checked_in_at, created_at, updated_at, version
                ) VALUES (
                    appt_id, appt_code, pat_id, doc_rec.user_id,
                    slot_start, slot_start + INTERVAL '30 minutes',
                    CASE WHEN doc_idx % 2 = 1 THEN 'IN_PROGRESS' ELSE 'CHECKED_IN' END,
                    CASE WHEN doc_idx % 2 = 1 THEN 'ONLINE' ELSE 'IN_PERSON' END,
                    CASE WHEN doc_idx % 2 = 1 THEN 'ROOM-V34-LIVE-' || lpad(doc_idx::text, 2, '0') ELSE NULL END,
                    CASE WHEN doc_idx % 2 = 1 THEN '/consultation/' || appt_id::text ELSE NULL END,
                    'PAID', fee, 'STT 0' || doc_idx,
                    CASE WHEN doc_idx % 2 = 1 THEN 'Phòng Khám Trực Tuyến (Online)' ELSE 'Phòng Khám 20' || doc_idx END,
                    complaint, vitals_txt,
                    slot_start - INTERVAL '10 minutes', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP, 0
                ) ON CONFLICT DO NOTHING;

                IF doc_idx = 1 THEN
                    INSERT INTO consultation_messages (id, appointment_id, sender_id, sender_role, sender_name, message_type, content, created_at) VALUES
                        (gen_random_uuid(), appt_id, pat_id, 'PATIENT', patient_names[p_idx], 'TEXT', 'Chào bác sĩ, em đã đo huyết áp sáng nay là 126/80 mmHg và chuẩn bị sẵn phiếu xét nghiệm ạ.', CURRENT_TIMESTAMP - INTERVAL '15 minutes'),
                        (gen_random_uuid(), appt_id, doc_rec.user_id, 'DOCTOR', doc_rec.doc_name, 'TEXT', 'Chào bạn, chỉ số huyết áp hôm nay ổn định rồi. Mình bắt đầu trao đổi chi tiết về kết quả xét nghiệm nhé.', CURRENT_TIMESTAMP - INTERVAL '12 minutes'),
                        (gen_random_uuid(), appt_id, doc_rec.user_id, 'DOCTOR', doc_rec.doc_name, 'PRESCRIPTION_NOTE', 'Duy trì thuốc đúng giờ và theo dõi chỉ số sinh hiệu trong 14 ngày tới.', CURRENT_TIMESTAMP - INTERVAL '8 minutes')
                    ON CONFLICT DO NOTHING;
                END IF;
            END IF;

            -- Upcoming scheduled appointment
            appt_code := 'AP-V34-UP-' || lpad(doc_idx::text, 2, '0');
            IF NOT EXISTS (SELECT 1 FROM appointments WHERE appointment_code = appt_code) THEN
                appt_id := gen_random_uuid();
                slot_start := date_trunc('day', CURRENT_TIMESTAMP) + (doc_idx || ' days')::interval + INTERVAL '9 hours';
                WHILE EXISTS (SELECT 1 FROM appointments WHERE doctor_id = doc_rec.user_id AND scheduled_start = slot_start AND status <> 'CANCELLED') LOOP
                    slot_start := slot_start + INTERVAL '15 minutes';
                END LOOP;
                INSERT INTO appointments (
                    id, appointment_code, patient_id, doctor_id,
                    scheduled_start, scheduled_end, status, consultation_type,
                    payment_status, fee_amount, queue_number, clinic_room, chief_complaint,
                    created_at, updated_at, version
                ) VALUES (
                    appt_id, appt_code, patient_ids[1 + ((doc_idx + 2) % p_count)], doc_rec.user_id,
                    slot_start, slot_start + INTERVAL '30 minutes', 'SCHEDULED',
                    CASE WHEN doc_idx % 2 = 0 THEN 'ONLINE' ELSE 'IN_PERSON' END,
                    CASE WHEN doc_idx % 3 = 0 THEN 'UNPAID' ELSE 'PAID' END,
                    fee, 'STT 0' || (doc_idx + 2), 'Phòng Khám Chuyên Khoa', complaint,
                    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0
                ) ON CONFLICT DO NOTHING;
            END IF;

            -- Schedule exception (conference day-off or custom shift)
            INSERT INTO doctor_schedule_exceptions (id, doctor_profile_id, exception_date, is_day_off, custom_shifts_json, reason, created_at, updated_at)
            VALUES (
                gen_random_uuid(), doc_rec.profile_id, CURRENT_DATE + 8 + doc_idx,
                (doc_idx % 2 = 1),
                CASE WHEN doc_idx % 2 = 1 THEN '[]' ELSE '[{"startTime":"14:00","endTime":"17:00"}]' END,
                CASE WHEN doc_idx % 2 = 1 THEN 'Tham dự Hội nghị Khoa học Y khoa toàn quốc' ELSE 'Hội chẩn chuyên môn buổi sáng, chỉ mở khám buổi chiều' END,
                CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
            ) ON CONFLICT (doctor_profile_id, exception_date) DO NOTHING;
        END IF;
    END LOOP;

    -- Consultation chat messages for a completed online encounter if none inserted there yet
    IF first_online_appt_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM consultation_messages WHERE appointment_id = first_online_appt_id) THEN
        INSERT INTO consultation_messages (id, appointment_id, sender_id, sender_role, sender_name, message_type, content, created_at) VALUES
            (gen_random_uuid(), first_online_appt_id, first_online_pat_id, 'PATIENT', first_online_pat_name, 'TEXT', 'Chào bác sĩ, em muốn nhờ bác sĩ xem giúp triệu chứng mấy hôm nay và tư vấn hướng xử trí ạ.', CURRENT_TIMESTAMP - INTERVAL '5 days'),
            (gen_random_uuid(), first_online_appt_id, first_online_doc_id, 'DOCTOR', first_online_doc_name, 'PRESCRIPTION_NOTE', 'Bác sĩ đã xem kỹ thông tin lâm sàng và gửi kèm đơn thuốc điện tử cùng hướng dẫn theo dõi.', CURRENT_TIMESTAMP - INTERVAL '5 days' + INTERVAL '10 minutes')
        ON CONFLICT DO NOTHING;
    END IF;

    -- Seed 3 CANCELLED (100%, 50%, 0% refund tracking) & 2 NO_SHOW appointments on first doctor
    SELECT dp.user_id, COALESCE(NULLIF(dp.consultation_fee, 0), 350000.00)
    INTO cxl_doc_id, fee
    FROM doctor_profiles dp WHERE dp.is_verified = TRUE ORDER BY dp.created_at LIMIT 1;

    IF cxl_doc_id IS NOT NULL THEN
        IF NOT EXISTS (SELECT 1 FROM appointments WHERE appointment_code = 'AP-V34-CXL-100') THEN
            INSERT INTO appointments (id, appointment_code, patient_id, doctor_id, scheduled_start, scheduled_end, status, consultation_type, payment_status, fee_amount, queue_number, clinic_room, chief_complaint, cancellation_reason, refund_amount, refund_percentage, refunded_at, refund_policy_note, created_at, updated_at, version)
            VALUES (gen_random_uuid(), 'AP-V34-CXL-100', patient_ids[1], cxl_doc_id, date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '6 days' + INTERVAL '15 hours', date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '6 days' + INTERVAL '15 hours 30 minutes', 'CANCELLED', 'IN_PERSON', 'REFUNDED', fee, 'STT 10', 'Phòng Khám Chuyên Khoa', 'Khám tổng quát định kỳ', 'Bệnh nhân hủy trước giờ khám >= 24 giờ do đi công tác.', fee, 100, CURRENT_TIMESTAMP - INTERVAL '8 days', 'Hoàn 100% phí khám theo chính sách hủy trước >= 24 giờ.', CURRENT_TIMESTAMP - INTERVAL '9 days', CURRENT_TIMESTAMP - INTERVAL '8 days', 0)
            ON CONFLICT DO NOTHING;
        END IF;
        IF NOT EXISTS (SELECT 1 FROM appointments WHERE appointment_code = 'AP-V34-CXL-50') THEN
            INSERT INTO appointments (id, appointment_code, patient_id, doctor_id, scheduled_start, scheduled_end, status, consultation_type, payment_status, fee_amount, queue_number, clinic_room, chief_complaint, cancellation_reason, refund_amount, refund_percentage, refunded_at, refund_policy_note, created_at, updated_at, version)
            VALUES (gen_random_uuid(), 'AP-V34-CXL-50', patient_ids[1 + (1 % p_count)], cxl_doc_id, date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '16 hours', date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '16 hours 30 minutes', 'CANCELLED', 'ONLINE', 'REFUNDED', fee, 'STT 11', 'Phòng Khám Trực Tuyến', 'Tư vấn sức khỏe trực tuyến', 'Bệnh nhân hủy trước giờ khám 10 giờ do trùng lịch họp.', ROUND(fee * 0.5, 2), 50, CURRENT_TIMESTAMP - INTERVAL '5 days', 'Hoàn 50% phí khám theo chính sách hủy từ 2 giờ đến dưới 24 giờ.', CURRENT_TIMESTAMP - INTERVAL '6 days', CURRENT_TIMESTAMP - INTERVAL '5 days', 0)
            ON CONFLICT DO NOTHING;
        END IF;
        IF NOT EXISTS (SELECT 1 FROM appointments WHERE appointment_code = 'AP-V34-NOSHOW-01') THEN
            slot_start := date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '12 days' + INTERVAL '16 hours 45 minutes';
            IF NOT EXISTS (SELECT 1 FROM appointments WHERE doctor_id = cxl_doc_id AND scheduled_start = slot_start AND status <> 'CANCELLED') THEN
                INSERT INTO appointments (id, appointment_code, patient_id, doctor_id, scheduled_start, scheduled_end, status, consultation_type, payment_status, fee_amount, queue_number, clinic_room, chief_complaint, cancellation_reason, created_at, updated_at, version)
                VALUES (gen_random_uuid(), 'AP-V34-NOSHOW-01', patient_ids[1 + (2 % p_count)], cxl_doc_id, slot_start, slot_start + INTERVAL '30 minutes', 'NO_SHOW', 'IN_PERSON', 'PAID', fee, 'STT 14', 'Phòng Khám Chuyên Khoa', 'Tái khám định kỳ', 'Bệnh nhân vắng mặt quá thời gian chờ.', CURRENT_TIMESTAMP - INTERVAL '14 days', CURRENT_TIMESTAMP - INTERVAL '12 days', 0)
                ON CONFLICT DO NOTHING;
            END IF;
        END IF;
    END IF;
END $$;


-- ===================================================================
-- 4. RECALCULATE doctor_profiles.rating & review_count ACCURATELY
-- ===================================================================
UPDATE doctor_profiles dp
SET
    rating = COALESCE((
        SELECT ROUND(AVG(r.rating)::numeric, 2)::double precision
        FROM doctor_reviews r
        WHERE r.doctor_id = dp.user_id
    ), dp.rating),
    review_count = (
        SELECT COUNT(*)
        FROM doctor_reviews r
        WHERE r.doctor_id = dp.user_id
    ),
    total_consultations = GREATEST(
        COALESCE(dp.total_consultations, 0),
        (SELECT COUNT(*) * 120 FROM doctor_reviews r WHERE r.doctor_id = dp.user_id)
    ),
    updated_at = CURRENT_TIMESTAMP
WHERE dp.is_verified = TRUE;

UPDATE doctor_profiles
SET rating = NULL,
    review_count = 0,
    updated_at = CURRENT_TIMESTAMP
WHERE is_verified = FALSE;


-- ===================================================================
-- 5. SEED DIVERSE AI TRIAGE SESSIONS, MEDICAL DOCUMENTS, QUOTA TXS,
--    NOTIFICATIONS, AI FINOPS TELEMETRY & AUDIT LOGS
-- ===================================================================
INSERT INTO triage_sessions (
    id, user_id, patient_name, symptoms_text, is_emergency, urgency_level,
    primary_specialty, sbar_summary, ai_advice, conversation_history, created_at
) VALUES
    ('11000000-0000-0000-0000-000000000101', 'b0000000-0000-0000-0000-000000000201', 'Nguyễn Văn Tùng',
     'Đau nhói ngực dữ dội lan ra sau lưng và cánh tay trái, vã mồ hôi lạnh, khó thở.',
     TRUE, 'EMERGENCY', 'cardiology',
     E'S (Situation): CẢNH BÁO ĐỎ CẤP CỨU - Nam 62 tuổi đau thắt ngực dữ dội lan tay trái, vã mồ hôi lạnh.\nB (Background): Tăng huyết áp giai đoạn 2, rối loạn lipid máu.\nA (Assessment): Nghi ngờ Hội chứng mạch vành cấp (ACS) / Nhồi máu cơ tim cấp.\nR (Recommendation): Gọi cấp cứu 115 hoặc đưa tới Khoa Cấp cứu BV gần nhất NGAY LẬP TỨC.',
     'CẢNH BÁO KHẨN CẤP: Triệu chứng đau ngực lan tay trái kèm vã mồ hôi lạnh là dấu hiệu nguy kịch. Gọi ngay 115 hoặc đến ngay Khoa Cấp cứu gần nhất.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '6 days'),

    ('11000000-0000-0000-0000-000000000102', 'b0000000-0000-0000-0000-000000000202', 'Lê Thị Thu Trang',
     'Da mặt bị đỏ rát, bong vảy nhẹ hai bên má sau khi dùng sữa rửa mặt mới 3 ngày.',
     FALSE, 'ROUTINE', 'dermatology',
     E'S (Situation): Nữ 30 tuổi kích ứng da mặt đỏ rát, bong vảy 3 ngày.\nB (Background): Tiền sử viêm da tiếp xúc dị ứng với hương liệu mỹ phẩm.\nA (Assessment): Viêm da tiếp xúc kích ứng mức độ nhẹ.\nR (Recommendation): Ngưng ngay sản phẩm mới, khám Da liễu phục hồi hàng rào da.',
     'Ngưng ngay sản phẩm mới, rửa mặt bằng nước muối sinh lý và đặt lịch khám chuyên khoa Da liễu tại Quy Nhơn.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '7 days'),

    ('11000000-0000-0000-0000-000000000103', 'b0000000-0000-0000-0000-000000000203', 'Trần Quốc Bảo',
     'Khát nước nhiều về đêm, tiểu đêm 3-4 lần, sụt 3kg trong 1 tháng dù ăn uống bình thường.',
     FALSE, 'URGENT', 'endocrinology',
     E'S (Situation): Nam 47 tuổi có tam chứng uống nhiều, tiểu nhiều và sụt cân nhanh.\nB (Background): Tiền sử rối loạn dung nạp glucose và gan nhiễm mỡ.\nA (Assessment): Nguy cơ cao Đái tháo đường type 2 tăng đường huyết mất bù.\nR (Recommendation): Khám Nội tiết sớm xét nghiệm đường huyết đói và HbA1c.',
     'Cần khám chuyên khoa Nội tiết trong 24-48 giờ tới để làm xét nghiệm đường huyết và HbA1c.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '8 days'),

    ('11000000-0000-0000-0000-000000000104', 'b0000000-0000-0000-0000-000000000204', 'Phạm Thị Hồng Nhung',
     'Trễ kinh 3 tháng, rụng tóc và tăng cân vùng bụng dù ăn ít, da nổi mụn vùng hàm.',
     FALSE, 'ROUTINE', 'obstetrics-gynecology',
     E'S (Situation): Nữ 33 tuổi rối loạn kinh nguyệt kéo dài kèm cường androgen.\nB (Background): Tiền sử Hội chứng buồng trứng đa nang (PCOS).\nA (Assessment): Rối loạn nội tiết sinh sản liên quan PCOS.\nR (Recommendation): Khám Sản Phụ Khoa siêu âm buồng trứng và xét nghiệm hormone.',
     'Bạn nên đặt lịch khám Sản Phụ Khoa để siêu âm kiểm tra nang noãn và cân bằng nội tiết an toàn.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '9 days'),

    ('11000000-0000-0000-0000-000000000105', 'b0000000-0000-0000-0000-000000000205', 'Đặng Minh Khôi',
     'Đau thắt lưng lan xuống mặt sau đùi và bắp chân phải, tê ngón chân khi ngồi lâu.',
     FALSE, 'URGENT', 'orthopedics',
     E'S (Situation): Nam 37 tuổi đau lưng lan theo rễ thần kinh tọa phải kèm tê chân.\nB (Background): Tiền sử thoát vị đĩa đệm L4-L5.\nA (Assessment): Chèn ép rễ thần kinh tọa tiến triển.\nR (Recommendation): Khám Cơ Xương Khớp đánh giá mức độ chèn ép và chụp MRI.',
     'Đau lan xuống chân kèm tê bì là dấu hiệu rễ thần kinh bị chèn ép, cần khám Cơ Xương Khớp sớm.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '10 days'),

    ('11000000-0000-0000-0000-000000000106', 'b0000000-0000-0000-0000-000000000206', 'Hoàng Thị Kim Liên',
     'Gần đây hay mệt mỏi, sợ lạnh, nhịp tim chậm và tăng 2kg dù ăn kém.',
     FALSE, 'ROUTINE', 'endocrinology',
     E'S (Situation): Nữ 67 tuổi mệt mỏi, sợ lạnh, tăng cân.\nB (Background): Suy giáp sau phẫu thuật đang dùng Levothyroxine.\nA (Assessment): Nghi ngờ suy giáp chưa đạt ngưỡng kiểm soát.\nR (Recommendation): Khám Nội tiết xét nghiệm TSH và FT4 để chỉnh liều.',
     'Triệu chứng sợ lạnh và mệt mỏi gợi ý cần xét nghiệm lại TSH/FT4 tại chuyên khoa Nội tiết.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '11 days'),

    ('11000000-0000-0000-0000-000000000107', 'b0000000-0000-0000-0000-000000000207', 'Võ Đình Phúc',
     'Đau âm ỉ hạ sườn phải, chán ăn, nước tiểu hơi sẫm màu 4 ngày nay.',
     FALSE, 'URGENT', 'gastroenterology',
     E'S (Situation): Nam 38 tuổi đau hạ sườn phải, chán ăn và tiểu sẫm màu.\nB (Background): Tiền sử viêm gan siêu vi B mạn tính.\nA (Assessment): Nghi ngờ đợt bùng phát viêm gan B hoạt động.\nR (Recommendation): Khám Tiêu hóa - Gan mật xét nghiệm AST/ALT, Bilirubin và HBV-DNA.',
     'Trên nền viêm gan B mạn tính, cần xét nghiệm men gan khẩn trương tại chuyên khoa Tiêu hóa - Gan mật.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '12 days'),

    ('11000000-0000-0000-0000-000000000108', 'b0000000-0000-0000-0000-000000000208', 'Bùi Thị Thanh Hằng',
     'Đau nhói nửa đầu bên trái theo nhịp mạch đập, sợ ánh sáng và buồn nôn khi làm việc máy tính.',
     FALSE, 'ROUTINE', 'neurology',
     E'S (Situation): Nữ 27 tuổi đau nửa đầu kiểu mạch đập kèm sợ ánh sáng.\nB (Background): Tiền sử Migraine không aura.\nA (Assessment): Cơn đau nửa đầu Migraine tái phát.\nR (Recommendation): Khám Nội Thần kinh tối ưu phác đồ cắt cơn và dự phòng.',
     'Nghỉ ngơi trong phòng tối yên tĩnh và đặt lịch khám Thần kinh để tối ưu thuốc dự phòng.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '14 days'),

    ('11000000-0000-0000-0000-000000000109', 'b0000000-0000-0000-0000-000000000209', 'Ngô Gia Hưng',
     'Đau rát họng khi nuốt, sốt nhẹ 38.2 độ, nghẹt mũi hai bên 3 ngày nay.',
     FALSE, 'ROUTINE', 'ent',
     E'S (Situation): Nam 24 tuổi đau họng, sốt nhẹ và nghẹt mũi 3 ngày.\nB (Background): Tiền sử viêm amidan hốc mủ tái phát; dị ứng Ibuprofen.\nA (Assessment): Viêm amidan cấp / viêm mũi họng cấp.\nR (Recommendation): Khám Tai Mũi Họng nội soi đánh giá ổ mủ amidan.',
     'Tránh dùng Ibuprofen do tiền sử dị ứng. Súc họng nước muối ấm và khám Tai Mũi Họng.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '15 days'),

    ('11000000-0000-0000-0000-000000000110', 'b0000000-0000-0000-0000-000000000203', 'Trần Quốc Bảo',
     'Bỗng dưng méo miệng bên phải, nói ngọng và tê yếu tay phải cách đây 15 phút.',
     TRUE, 'EMERGENCY', 'neurology',
     E'S (Situation): CẢNH BÁO ĐỎ F.A.S.T - Khởi phát đột ngột méo miệng, nói ngọng, yếu tay phải.\nB (Background): Rối loạn dung nạp glucose.\nA (Assessment): Nghi ngờ Đột quỵ não cấp trong khung giờ vàng.\nR (Recommendation): Gọi cấp cứu 115 NGAY LẬP TỨC.',
     'CẢNH BÁO ĐỘT QUỴ CẤP (F.A.S.T): Gọi ngay 115 và đưa đến Trung tâm Đột quỵ gần nhất để kịp giờ vàng cấp cứu.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '17 days')
ON CONFLICT DO NOTHING;

INSERT INTO medical_documents (id, user_id, file_name, file_size_bytes, content_type, status, storage_path, file_hash, is_valid_medical, created_at) VALUES
    ('22000000-0000-0000-0000-000000000101', 'b0000000-0000-0000-0000-000000000201', 'Xet_Nghiem_Troponin_I_CapCuu_VanTung.pdf', 274100, 'application/pdf', 'PROCESSED', NULL, 'seed_v34_hash_0101_troponin_panic', TRUE, CURRENT_TIMESTAMP - INTERVAL '6 days'),
    ('22000000-0000-0000-0000-000000000102', 'b0000000-0000-0000-0000-000000000203', 'Tam_Soat_Duong_Huyet_HbA1c_QuocBao.pdf', 225900, 'application/pdf', 'PROCESSED', NULL, 'seed_v34_hash_0102_hba1c_endo', TRUE, CURRENT_TIMESTAMP - INTERVAL '8 days'),
    ('22000000-0000-0000-0000-000000000103', 'b0000000-0000-0000-0000-000000000204', 'Xet_Nghiem_Noi_Tiet_PCOS_HongNhung.pdf', 289300, 'application/pdf', 'PROCESSED', NULL, 'seed_v34_hash_0103_pcos_obgy', TRUE, CURRENT_TIMESTAMP - INTERVAL '9 days'),
    ('22000000-0000-0000-0000-000000000104', 'b0000000-0000-0000-0000-000000000206', 'Chuc_Nang_Tuyen_Giap_TSH_FT4_KimLien.pdf', 184200, 'application/pdf', 'PROCESSED', NULL, 'seed_v34_hash_0104_tsh_ft4', TRUE, CURRENT_TIMESTAMP - INTERVAL '11 days'),
    ('22000000-0000-0000-0000-000000000105', 'b0000000-0000-0000-0000-000000000207', 'Men_Gan_AST_ALT_HBV_DinhPhuc.pdf', 261000, 'application/pdf', 'PROCESSED', NULL, 'seed_v34_hash_0105_ast_alt_hbv', TRUE, CURRENT_TIMESTAMP - INTERVAL '12 days'),
    ('22000000-0000-0000-0000-000000000106', 'b0000000-0000-0000-0000-000000000202', 'Panel_Di_Ung_IgE_ThuTrang.pdf', 175000, 'application/pdf', 'PROCESSED', NULL, 'seed_v34_hash_0106_ige_derm', TRUE, CURRENT_TIMESTAMP - INTERVAL '7 days'),
    ('22000000-0000-0000-0000-000000000107', 'b0000000-0000-0000-0000-000000000205', 'MRI_Cot_Song_That_Lung_MinhKhoi.pdf', 540200, 'application/pdf', 'PROCESSED', NULL, 'seed_v34_hash_0107_mri_ortho', TRUE, CURRENT_TIMESTAMP - INTERVAL '10 days')
ON CONFLICT DO NOTHING;

INSERT INTO document_analyses (
    id, document_id, clinical_summary, plain_language_explanation,
    abnormal_indicators_json, recommended_specialty_slug, recommended_specialty_name,
    suggested_questions_json, metadata_json, created_at
) VALUES
    ('33000000-0000-0000-0000-000000000101', '22000000-0000-0000-0000-000000000101',
     'CẢNH BÁO NGUY KỊCH (CRITICAL PANIC): Troponin I siêu nhạy tăng vọt 1.48 ng/mL (ngưỡng < 0.04 ng/mL), Kali máu 5.4 mmol/L, gợi ý tổn thương cơ tim cấp.',
     'Chỉ số men tim Troponin I tăng rất cao vượt ngưỡng nguy hiểm, đây là dấu hiệu tổn thương tế bào cơ tim cấp tính cần xử trí cấp cứu tim mạch ngay lập tức.',
     '[{"name":"Troponin I (hs-cTnI)","value":"1.48","unit":"ng/mL","referenceRange":"< 0.04 ng/mL","status":"CRITICAL","clinicalSignificance":"PANIC VALUE: Tổn thương cơ tim cấp / Nghi ngờ nhồi máu cơ tim cấp.","loincCode":"10839-9","bytReferenceRange":"< 0.04 ng/mL","scientificBasis":"ESC ACS Guideline, LOINC 10839-9"},{"name":"Kali (K+)","value":"5.4","unit":"mmol/L","referenceRange":"3.5 - 5.1 mmol/L","status":"ELEVATED","clinicalSignificance":"Tăng kali máu nhẹ cần theo dõi điện tâm đồ.","loincCode":"2823-3","bytReferenceRange":"3.5 - 5.1 mmol/L","scientificBasis":"QĐ 3280/QĐ-BYT, LOINC 2823-3"}]',
     'cardiology', 'Cardiology (Tim mạch)',
     '["Bệnh nhân đã được đo ECG 12 chuyển đạo và hội chẩn can thiệp mạch vành chưa?"]',
     '{"hospitalName":"BV Đa Khoa Tỉnh Bình Định","departmentName":"Khoa Cấp Cứu & Tim Mạch","testDate":"2026-11-27","sidCode":"SID-BDH-261127-999","patientName":"Nguyễn Văn Tùng","patientAge":"62","patientGender":"Nam","deviceModel":"Abbott Architect i2000SR","isCriticalPanic":true,"modelUsed":"gemini-3-flash-preview"}',
     CURRENT_TIMESTAMP - INTERVAL '6 days'),

    ('33000000-0000-0000-0000-000000000102', '22000000-0000-0000-0000-000000000102',
     'Glucose máu đói 7.8 mmol/L, HbA1c 6.9%, Triglyceride 2.65 mmol/L phù hợp đái tháo đường type 2 mới khởi phát kèm rối loạn mỡ máu.',
     'Đường huyết đói và chỉ số HbA1c vượt ngưỡng chẩn đoán đái tháo đường type 2 mức nhẹ, cần điều chỉnh ăn uống và theo dõi đường huyết định kỳ.',
     '[{"name":"Glucose đói","value":"7.8","unit":"mmol/L","referenceRange":"3.9 - 6.1 mmol/L","status":"ELEVATED","clinicalSignificance":"Tăng đường huyết đói vượt ngưỡng 7.0 mmol/L.","loincCode":"1558-6","bytReferenceRange":"3.9 - 6.4 mmol/L","scientificBasis":"QĐ 5481/QĐ-BYT, LOINC 1558-6"},{"name":"HbA1c","value":"6.9","unit":"%","referenceRange":"4.0 - 5.6 %","status":"ELEVATED","clinicalSignificance":"Vượt ngưỡng chẩn đoán đái tháo đường (>= 6.5%).","loincCode":"4548-4","bytReferenceRange":"4.0 - 6.4 %","scientificBasis":"LOINC 4548-4"}]',
     'endocrinology', 'Endocrinology (Nội tiết & Đái tháo đường)',
     '["Tôi có thể kiểm soát đường huyết bằng thay đổi lối sống hay cần dùng thuốc ngay?"]',
     '{"hospitalName":"Bệnh viện Đà Nẵng","departmentName":"Khoa Sinh Hóa","testDate":"2026-11-25","sidCode":"SID-DN-261125-501","patientName":"Trần Quốc Bảo","patientAge":"47","patientGender":"Nam","deviceModel":"Siemens Atellica CH","isCriticalPanic":false,"modelUsed":"gemini-3-flash-preview"}',
     CURRENT_TIMESTAMP - INTERVAL '8 days'),

    ('33000000-0000-0000-0000-000000000103', '22000000-0000-0000-0000-000000000103',
     'Tỷ lệ LH/FSH tăng (2.6) gợi ý PCOS, kèm Hemoglobin 112 g/L giảm nhẹ (thiếu máu nhẹ).',
     'Tỷ lệ nội tiết tố LH/FSH tăng phù hợp hội chứng buồng trứng đa nang, đồng thời huyết sắc tố giảm nhẹ cho thấy thiếu máu nhẹ.',
     '[{"name":"LH / FSH Ratio","value":"2.6","unit":"ratio","referenceRange":"< 2.0","status":"ELEVATED","clinicalSignificance":"Đặc trưng thường gặp trong PCOS.","loincCode":"10501-5","bytReferenceRange":"< 2.0","scientificBasis":"Rotterdam PCOS Criteria"},{"name":"Hemoglobin (HGB)","value":"112","unit":"g/L","referenceRange":"120 - 155 g/L","status":"LOW","clinicalSignificance":"Thiếu máu mức độ nhẹ ở nữ giới.","loincCode":"718-7","bytReferenceRange":"120 - 155 g/L","scientificBasis":"QĐ 3280/QĐ-BYT, LOINC 718-7"}]',
     'obstetrics-gynecology', 'Obstetrics & Gynecology (Sản Phụ Khoa)',
     '["Tôi nên bổ sung sắt dạng nào để không gây táo bón?"]',
     '{"hospitalName":"Bệnh viện Từ Dũ TP.HCM","departmentName":"Khoa Xét Nghiệm Nội Tiết","testDate":"2026-11-24","sidCode":"SID-TD-261124-218","patientName":"Phạm Thị Hồng Nhung","patientAge":"33","patientGender":"Nữ","deviceModel":"Sysmex XN-1000","isCriticalPanic":false,"modelUsed":"gemini-3-flash-preview"}',
     CURRENT_TIMESTAMP - INTERVAL '9 days'),

    ('33000000-0000-0000-0000-000000000104', '22000000-0000-0000-0000-000000000104',
     'TSH tăng cao (9.45 mIU/L) và FT4 giảm nhẹ (9.2 pmol/L), cho thấy liều hormone thay thế hiện tại chưa đủ bù cho suy giáp.',
     'Hormone kích thích tuyến giáp TSH đang tăng cao trong khi FT4 hơi thấp, cần bác sĩ Nội tiết điều chỉnh liều Levothyroxine.',
     '[{"name":"TSH","value":"9.45","unit":"mIU/L","referenceRange":"0.4 - 4.0 mIU/L","status":"ELEVATED","clinicalSignificance":"Suy giáp chưa được bù đủ liều.","loincCode":"3016-3","bytReferenceRange":"0.27 - 4.2 mIU/L","scientificBasis":"ATA Guidelines, LOINC 3016-3"},{"name":"FT4","value":"9.2","unit":"pmol/L","referenceRange":"12.0 - 22.0 pmol/L","status":"LOW","clinicalSignificance":"Thyroxine tự do thấp hơn ngưỡng bình thường.","loincCode":"3024-7","bytReferenceRange":"12.0 - 22.0 pmol/L","scientificBasis":"LOINC 3024-7"}]',
     'endocrinology', 'Endocrinology (Nội tiết & Đái tháo đường)',
     '["Sau khi chỉnh liều thuốc bao lâu tôi cần xét nghiệm lại TSH?"]',
     '{"hospitalName":"Bệnh viện Nội Tiết Trung Ương","departmentName":"Khoa Xét Nghiệm","testDate":"2026-11-22","sidCode":"SID-NTTW-261122-607","patientName":"Hoàng Thị Kim Liên","patientAge":"67","patientGender":"Nữ","deviceModel":"Roche Cobas e601","isCriticalPanic":false,"modelUsed":"gemini-3-flash-preview"}',
     CURRENT_TIMESTAMP - INTERVAL '11 days'),

    ('33000000-0000-0000-0000-000000000105', '22000000-0000-0000-0000-000000000105',
     'Men gan AST 118 U/L và ALT 164 U/L tăng gấp 3-4 lần giới hạn trên; tải lượng HBV-DNA 4.2 x 10^5 IU/mL.',
     'Chỉ số men gan tăng cao rõ rệt kèm tải lượng virus viêm gan B hoạt động, cần bác sĩ Gan mật đánh giá điều trị kháng virus.',
     '[{"name":"ALT (GPT)","value":"164","unit":"U/L","referenceRange":"< 40 U/L","status":"ELEVATED","clinicalSignificance":"Tổn thương tế bào gan mức độ trung bình.","loincCode":"1742-6","bytReferenceRange":"< 40 U/L","scientificBasis":"QĐ 3310/QĐ-BYT, LOINC 1742-6"},{"name":"AST (GOT)","value":"118","unit":"U/L","referenceRange":"< 40 U/L","status":"ELEVATED","clinicalSignificance":"Men gan AST tăng kèm ALT.","loincCode":"1920-8","bytReferenceRange":"< 40 U/L","scientificBasis":"LOINC 1920-8"}]',
     'gastroenterology', 'Gastroenterology (Tiêu hóa - Gan mật)',
     '["Tôi có cần làm siêu âm đo độ đàn hồi gan FibroScan không?"]',
     '{"hospitalName":"BV Đa Khoa TW Cần Thơ","departmentName":"Khoa Sinh Hóa","testDate":"2026-11-21","sidCode":"SID-CT-261121-772","patientName":"Võ Đình Phúc","patientAge":"38","patientGender":"Nam","deviceModel":"Abbott Alinity c","isCriticalPanic":false,"modelUsed":"gemini-3-flash-preview"}',
     CURRENT_TIMESTAMP - INTERVAL '12 days'),

    ('33000000-0000-0000-0000-000000000106', '22000000-0000-0000-0000-000000000106',
     'IgE toàn phần huyết thanh tăng (312 IU/mL), bạch cầu ái toan (Eosinophil) 7.4%, gợi ý cơ địa dị ứng hoạt động.',
     'Nồng độ kháng thể dị ứng IgE và bạch cầu ái toan tăng cao xác nhận cơ địa đang có phản ứng dị ứng tiếp xúc.',
     '[{"name":"Total IgE","value":"312","unit":"IU/mL","referenceRange":"< 100 IU/mL","status":"ELEVATED","clinicalSignificance":"Tăng đáp ứng dị ứng type I.","loincCode":"19113-0","bytReferenceRange":"< 100 IU/mL","scientificBasis":"LOINC 19113-0"}]',
     'dermatology', 'Dermatology (Da liễu)',
     '["Tôi có nên làm test áp da (Patch test) để xác định dị nguyên không?"]',
     '{"hospitalName":"BV Phong - Da Liễu TW Quy Hòa","departmentName":"Khoa Miễn Dịch","testDate":"2026-11-26","sidCode":"SID-QH-261126-089","patientName":"Lê Thị Thu Trang","patientAge":"30","patientGender":"Nữ","deviceModel":"Phadia ImmunoCAP 250","isCriticalPanic":false,"modelUsed":"google/gemma-4-26b-a4b-it:free"}',
     CURRENT_TIMESTAMP - INTERVAL '7 days'),

    ('33000000-0000-0000-0000-000000000107', '22000000-0000-0000-0000-000000000107',
     'MRI cột sống thắt lưng: Thoát vị đĩa đệm L4-L5 thể trung tâm - lệch phải 5mm chèn ép nhẹ rễ L5 phải.',
     'Phim MRI cho thấy đĩa đệm L4-L5 lồi sang phải 5mm chạm vào rễ dây thần kinh, giải thích cơn đau lan xuống chân.',
     '[{"name":"Thoát vị L4-L5","value":"5.0","unit":"mm","referenceRange":"Không chèn ép rễ","status":"ELEVATED","clinicalSignificance":"Chèn ép rễ thần kinh L5 bên phải mức nhẹ - trung bình.","loincCode":"24627-2","bytReferenceRange":"Bình thường","scientificBasis":"NASS Guideline"}]',
     'orthopedics', 'Orthopedics (Cơ Xương Khớp)',
     '["Trường hợp của tôi có thể điều trị bảo tồn bằng vật lý trị liệu không?"]',
     '{"hospitalName":"Bệnh viện Hữu Nghị Việt Đức","departmentName":"Khoa Chẩn Đoán Hình Ảnh","testDate":"2026-11-23","sidCode":"SID-VD-261123-640","patientName":"Đặng Minh Khôi","patientAge":"37","patientGender":"Nam","deviceModel":"Siemens MAGNETOM Skyra 3.0T","isCriticalPanic":false,"modelUsed":"gemini-3-flash-preview"}',
     CURRENT_TIMESTAMP - INTERVAL '10 days')
ON CONFLICT DO NOTHING;

-- Quota purchases & failed/pending/refunded payment transactions
INSERT INTO payment_transactions (
    id, transaction_code, user_id, order_type, reference_id, amount, currency,
    payment_method, payment_gateway, status, gateway_reference, metadata_json, created_at, updated_at, version
) VALUES
    ('55000000-0000-0000-0000-000000000201', 'TX-V34-QUOTA-01', 'b0000000-0000-0000-0000-000000000203', 'QUOTA_PURCHASE', 'VIP_MONTHLY', 99000.00, 'VND', 'STRIPE', 'STRIPE', 'COMPLETED', 'cs_test_vip_0203', '{"package":"VIP_MONTHLY","scanQuotaAdded":50}', CURRENT_TIMESTAMP - INTERVAL '6 days', CURRENT_TIMESTAMP - INTERVAL '6 days', 0),
    ('55000000-0000-0000-0000-000000000202', 'TX-V34-QUOTA-02', 'b0000000-0000-0000-0000-000000000207', 'QUOTA_PURCHASE', 'VIP_ENTERPRISE', 149000.00, 'VND', 'VNPAY', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_vip_0207', '{"package":"VIP_ENTERPRISE","scanQuotaAdded":200}', CURRENT_TIMESTAMP - INTERVAL '14 days', CURRENT_TIMESTAMP - INTERVAL '14 days', 0),
    ('55000000-0000-0000-0000-000000000203', 'TX-V34-QUOTA-03', 'b0000000-0000-0000-0000-000000000201', 'QUOTA_PURCHASE', 'BASIC_5', 29000.00, 'VND', 'VIETQR', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_b5_0201', '{"package":"BASIC_5","scanQuotaAdded":5}', CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '5 days', 0),
    ('55000000-0000-0000-0000-000000000204', 'TX-V34-REF-100', 'b0000000-0000-0000-0000-000000000201', 'APPOINTMENT_FEE', 'AP-V34-CXL-100', 350000.00, 'VND', 'STRIPE', 'STRIPE', 'REFUNDED', 'cs_test_ref_100', '{"refundPercentage":100}', CURRENT_TIMESTAMP - INTERVAL '9 days', CURRENT_TIMESTAMP - INTERVAL '8 days', 0),
    ('55000000-0000-0000-0000-000000000205', 'TX-V34-FAIL-01', 'b0000000-0000-0000-0000-000000000205', 'QUOTA_PURCHASE', 'VIP_MONTHLY', 99000.00, 'VND', 'STRIPE', 'STRIPE', 'FAILED', 'cs_test_fail_0205', '{"reason":"Card declined"}', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days', 0)
ON CONFLICT DO NOTHING;

-- AI Token Usage telemetry over last 27 days (TRIAGE + DOCUMENT_ANALYSIS; SUCCESS / TIMEOUT / ERROR)
INSERT INTO ai_token_usage (
    id, user_id, service_type, model_name,
    prompt_tokens, completion_tokens, total_tokens, estimated_cost_usd, cost_usd, request_status, created_at
) VALUES
    ('77000000-0000-0000-0000-000000000201', 'b0000000-0000-0000-0000-000000000201', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 2410, 810, 3220, 0.007063, 0.007063, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '1 day'),
    ('77000000-0000-0000-0000-000000000202', 'b0000000-0000-0000-0000-000000000202', 'TRIAGE', 'gemini-3-flash-preview', 780, 390, 1170, 0.002925, 0.002925, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '2 days'),
    ('77000000-0000-0000-0000-000000000203', 'b0000000-0000-0000-0000-000000000203', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 2080, 710, 2790, 0.006150, 0.006150, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '3 days'),
    ('77000000-0000-0000-0000-000000000204', 'b0000000-0000-0000-0000-000000000204', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 2190, 690, 2880, 0.006188, 0.006188, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '5 days'),
    ('77000000-0000-0000-0000-000000000205', 'b0000000-0000-0000-0000-000000000205', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 2580, 840, 3420, 0.007425, 0.007425, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '7 days'),
    ('77000000-0000-0000-0000-000000000206', 'b0000000-0000-0000-0000-000000000206', 'DOCUMENT_ANALYSIS', 'gemini-2.5-flash', 1780, 560, 2340, 0.005025, 0.005025, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '9 days'),
    ('77000000-0000-0000-0000-000000000207', 'b0000000-0000-0000-0000-000000000207', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 2110, 640, 2750, 0.005838, 0.005838, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '11 days'),
    ('77000000-0000-0000-0000-000000000208', 'b0000000-0000-0000-0000-000000000208', 'TRIAGE', 'gemini-3-flash-preview', 760, 390, 1150, 0.002900, 0.002900, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '13 days'),
    ('77000000-0000-0000-0000-000000000209', 'b0000000-0000-0000-0000-000000000209', 'TRIAGE', 'openrouter/free', 710, 340, 1050, 0.002588, 0.002588, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '15 days'),
    ('77000000-0000-0000-0000-000000000210', 'b0000000-0000-0000-0000-000000000202', 'DOCUMENT_ANALYSIS', 'google/gemma-4-26b-a4b-it:free', 1650, 520, 2170, 0.004663, 0.004663, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '17 days'),
    ('77000000-0000-0000-0000-000000000211', 'b0000000-0000-0000-0000-000000000203', 'TRIAGE', 'gemini-3-flash-preview', 640, 290, 930, 0.002250, 0.002250, 'TIMEOUT', CURRENT_TIMESTAMP - INTERVAL '19 days'),
    ('77000000-0000-0000-0000-000000000212', 'b0000000-0000-0000-0000-000000000205', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 1400, 0, 1400, 0.001750, 0.001750, 'ERROR', CURRENT_TIMESTAMP - INTERVAL '21 days'),
    ('77000000-0000-0000-0000-000000000213', 'b0000000-0000-0000-0000-000000000201', 'TRIAGE', 'gemini-2.5-flash', 810, 420, 1230, 0.003113, 0.003113, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '24 days'),
    ('77000000-0000-0000-0000-000000000214', 'b0000000-0000-0000-0000-000000000207', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 2010, 670, 2680, 0.005863, 0.005863, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '27 days')
ON CONFLICT DO NOTHING;

-- Notifications & Audit Logs bound to real existing users
DO $$
DECLARE
    admin_uid UUID;
    doc_uid UUID;
    pat_uid UUID;
BEGIN
    SELECT id INTO admin_uid FROM users WHERE role = 'ADMIN' LIMIT 1;
    SELECT id INTO doc_uid FROM users WHERE role = 'DOCTOR' AND status = 'ACTIVE' ORDER BY created_at LIMIT 1;
    SELECT id INTO pat_uid FROM users WHERE role = 'PATIENT' AND status = 'ACTIVE' ORDER BY created_at LIMIT 1;

    IF admin_uid IS NOT NULL THEN
        INSERT INTO notifications (id, user_id, type, title, message, is_read, created_at) VALUES
            ('66000000-0000-0000-0000-000000000201', admin_uid, 'DOCTOR_PENDING_VETTING', 'Hồ sơ bác sĩ mới chờ duyệt 🛡️', 'ThS. BS. Cao Thị Thanh Trúc (BV Phạm Ngọc Thạch) vừa nộp hồ sơ CCHN chờ thẩm định.', FALSE, CURRENT_TIMESTAMP - INTERVAL '1 day'),
            ('66000000-0000-0000-0000-000000000202', admin_uid, 'CRITICAL_PANIC_OCR', 'Cảnh báo Giá trị Nguy kịch OCR ⚠️', 'Phiếu xét nghiệm Troponin I của bệnh nhân Nguyễn Văn Tùng vượt ngưỡng an toàn (1.48 ng/mL).', FALSE, CURRENT_TIMESTAMP - INTERVAL '6 days')
        ON CONFLICT DO NOTHING;

        INSERT INTO audit_logs (id, action, user_id, resource, metadata, ip_address, created_at) VALUES
            ('f0000000-0000-0000-0000-000000000201', 'VET_DOCTOR_REJECTED', admin_uid, 'doctor_profiles/c0000000-0000-0000-0000-000000000111', 'Từ chối hồ sơ BS. Ngô Văn Kiệt do bản scan CCHN mờ dấu mộc đỏ.', '10.0.0.10', CURRENT_TIMESTAMP - INTERVAL '2 days'),
            ('f0000000-0000-0000-0000-000000000202', 'UPDATE_USER_STATUS', admin_uid, 'users/b0000000-0000-0000-0000-000000000210', 'NewStatus: SUSPENDED, Reason: Vi phạm đặt lịch ảo nhiều lần không thanh toán.', '10.0.0.10', CURRENT_TIMESTAMP - INTERVAL '4 days'),
            ('f0000000-0000-0000-0000-000000000203', 'EMERGENCY_RED_FLAG_TRIGGERED', 'b0000000-0000-0000-0000-000000000201', 'triage_sessions/11000000-0000-0000-0000-000000000101', 'Kích hoạt Hard-Rule Red Flag: Đau ngực dữ dội lan tay trái.', '113.161.72.19', CURRENT_TIMESTAMP - INTERVAL '6 days')
        ON CONFLICT DO NOTHING;
    END IF;

    IF doc_uid IS NOT NULL THEN
        INSERT INTO notifications (id, user_id, type, title, message, is_read, created_at) VALUES
            ('66000000-0000-0000-0000-000000000203', doc_uid, 'APPOINTMENT_REVIEW', 'Đánh Giá Mới ⭐ 5/5 Sao', 'Bạn vừa nhận được đánh giá mới từ bệnh nhân đã hoàn tất ca khám.', FALSE, CURRENT_TIMESTAMP - INTERVAL '2 hours'),
            ('66000000-0000-0000-0000-000000000204', doc_uid, 'APPOINTMENT_CHECKIN', 'Bệnh nhân đã Check-in 🩺', 'Bệnh nhân vừa hoàn tất thủ tục check-in cho ca khám hôm nay.', FALSE, CURRENT_TIMESTAMP - INTERVAL '30 minutes')
        ON CONFLICT DO NOTHING;
    END IF;

    IF pat_uid IS NOT NULL THEN
        INSERT INTO notifications (id, user_id, type, title, message, is_read, created_at) VALUES
            ('66000000-0000-0000-0000-000000000205', pat_uid, 'APPOINTMENT_REMINDER', 'Nhắc lịch khám sắp tới ⏰', 'Bạn có lịch khám đã được xác nhận trong tuần này. Vui lòng chuẩn bị hồ sơ xét nghiệm liên quan.', FALSE, CURRENT_TIMESTAMP - INTERVAL '1 hour'),
            ('66000000-0000-0000-0000-000000000206', pat_uid, 'PAYMENT_SUCCESS', 'Thanh toán thành công ✅', 'Giao dịch thanh toán lịch khám của bạn đã được hệ thống ghi nhận.', TRUE, CURRENT_TIMESTAMP - INTERVAL '2 days')
        ON CONFLICT DO NOTHING;
    END IF;
END $$;
