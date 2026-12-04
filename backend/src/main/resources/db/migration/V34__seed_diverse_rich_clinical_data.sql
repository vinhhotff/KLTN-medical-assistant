-- ===================================================================
-- MediAssist-AI Flyway Migration: V34__seed_diverse_rich_clinical_data.sql
-- Purpose:
--   Populate rich, regionally diverse, clinically authentic hospital data
--   across ALL modules so no feature/dashboard has sparse or empty state:
--     1. Backfill missing coordinates/addresses/licenses on existing doctors.
--     2. Seed 12 additional doctors (10 Verified across Quy Nhon, Da Nang,
--        Can Tho, Ha Noi, TP.HCM; 1 Pending; 1 Rejected for Vetting UI).
--     3. Seed weekly schedule slots (incl. Saturday morning) + 6 schedule exceptions.
--     4. Seed 10 additional diverse patients (15 total, incl. VIP & Quy Nhon).
--     5. Seed 16 AI Triage sessions (ROUTINE, URGENT, EMERGENCY).
--     6. Seed 12 Medical Documents & Document Analyses (incl. Critical Panic).
--     7. Seed 86 diverse Appointments (COMPLETED, IN_PROGRESS, CHECKED_IN,
--        SCHEDULED, CANCELLED w/ Refund tracking, NO_SHOW; IN_PERSON & ONLINE).
--     8. Seed 71 Doctor Reviews (5★ down to 2★) covering ALL 22 verified
--        doctors + recalculate doctor_profiles.rating & review_count accurately.
--     9. Seed Telehealth consultation_messages for ONLINE encounters.
--    10. Seed 26 payment_transactions (APPOINTMENT_FEE & QUOTA_PURCHASE).
--    11. Seed 16 notifications (read & unread across roles).
--    12. Seed 24 ai_token_usage records over 27 days for FinOps charts.
--    13. Seed 10 audit_logs entries for HIPAA / TT 46/2018 compliance.
-- Idempotency: Safe to run on fresh or existing databases (ON CONFLICT DO NOTHING).
-- ===================================================================

-- ===================================================================
-- 1. BACKFILL EXISTING DOCTORS (V25/V26/V27/V30 METADATA COMPLETENESS)
-- ===================================================================
UPDATE doctor_profiles
SET license_issued_date = COALESCE(license_issued_date, DATE '2014-05-20'),
    scope_of_practice = COALESCE(scope_of_practice, 'Khám, chẩn đoán và điều trị chuyên khoa Tim mạch can thiệp, suy tim, rối loạn nhịp tim và tăng huyết áp.'),
    clinic_address = COALESCE(clinic_address, '215 Hồng Bàng, Phường 11, Quận 5, TP. Hồ Chí Minh'),
    city = COALESCE(city, 'TP. Hồ Chí Minh'),
    district = COALESCE(district, 'Quận 5'),
    latitude = COALESCE(latitude, 10.7553),
    longitude = COALESCE(longitude, 106.6634),
    slot_duration_minutes = 30,
    buffer_time_minutes = 5,
    verification_status = 'APPROVED'
WHERE id = 'c0000000-0000-0000-0000-000000000010';

UPDATE doctor_profiles
SET license_issued_date = COALESCE(license_issued_date, DATE '2015-08-12'),
    scope_of_practice = COALESCE(scope_of_practice, 'Khám và điều trị bệnh phổi tắc nghẽn mạn tính (COPD), hen phế quản, viêm phổi và nội soi phế quản.'),
    clinic_address = COALESCE(clinic_address, '78 Giải Phóng, Phương Mai, Đống Đa, Hà Nội'),
    city = COALESCE(city, 'Hà Nội'),
    district = COALESCE(district, 'Quận Đống Đa'),
    latitude = COALESCE(latitude, 21.0023),
    longitude = COALESCE(longitude, 105.8412),
    slot_duration_minutes = 30,
    buffer_time_minutes = 5,
    verification_status = 'APPROVED'
WHERE id = 'c0000000-0000-0000-0000-000000000011';

UPDATE doctor_profiles
SET license_issued_date = COALESCE(license_issued_date, DATE '2016-03-18'),
    scope_of_practice = COALESCE(scope_of_practice, 'Nội soi tiêu hóa can thiệp, điều trị viêm loét dạ dày - tá tràng, trào ngược GERD và bệnh lý gan mật.'),
    clinic_address = COALESCE(clinic_address, '201B Nguyễn Chí Thanh, Phường 12, Quận 5, TP. Hồ Chí Minh'),
    city = COALESCE(city, 'TP. Hồ Chí Minh'),
    district = COALESCE(district, 'Quận 5'),
    latitude = COALESCE(latitude, 10.7574),
    longitude = COALESCE(longitude, 106.6596),
    slot_duration_minutes = 30,
    buffer_time_minutes = 5,
    verification_status = 'APPROVED'
WHERE id = 'c0000000-0000-0000-0000-000000000012';

UPDATE doctor_profiles
SET license_issued_date = COALESCE(license_issued_date, DATE '2017-01-10'),
    scope_of_practice = COALESCE(scope_of_practice, 'Chẩn đoán và điều trị viêm da cơ địa, vảy nến, mụn trứng cá nặng, bệnh da tự miễn và laser thẩm mỹ da.'),
    clinic_address = '15A Phương Mai, Đống Đa, Hà Nội',
    city = 'Hà Nội',
    district = 'Quận Đống Đa',
    latitude = 21.0018,
    longitude = 105.8398,
    slot_duration_minutes = 20,
    buffer_time_minutes = 5,
    verification_status = 'APPROVED'
WHERE id = 'c0000000-0000-0000-0000-000000000013';

UPDATE doctor_profiles
SET license_issued_date = COALESCE(license_issued_date, DATE '2018-06-25'),
    scope_of_practice = COALESCE(scope_of_practice, 'Phẫu thuật nội soi khớp gối, điều trị thoái hóa cột sống, thoát vị đĩa đệm và phục hồi chức năng chấn thương thể thao.'),
    clinic_address = COALESCE(clinic_address, '40 Tràng Thi, Hàng Bông, Hoàn Kiếm, Hà Nội'),
    city = COALESCE(city, 'Hà Nội'),
    district = COALESCE(district, 'Quận Hoàn Kiếm'),
    latitude = COALESCE(latitude, 21.0268),
    longitude = COALESCE(longitude, 105.8467),
    slot_duration_minutes = 30,
    buffer_time_minutes = 10,
    verification_status = 'APPROVED'
WHERE id = 'c0000000-0000-0000-0000-000000000014';

UPDATE doctor_profiles
SET license_issued_date = COALESCE(license_issued_date, DATE '2016-11-04'),
    scope_of_practice = COALESCE(scope_of_practice, 'Điều trị sỏi tiết niệu, tán sỏi ngoài cơ thể, bệnh thận mạn, hội chứng thận hư và nhiễm khuẩn tiết niệu.'),
    clinic_address = '371 Điện Biên Phủ, Phường 4, Quận 3, TP. Hồ Chí Minh',
    city = 'TP. Hồ Chí Minh',
    district = 'Quận 3',
    latitude = 10.7745,
    longitude = 106.6812,
    slot_duration_minutes = 30,
    buffer_time_minutes = 5,
    verification_status = 'APPROVED'
WHERE id = 'c0000000-0000-0000-0000-000000000015';

UPDATE doctor_profiles
SET license_issued_date = COALESCE(license_issued_date, DATE '2019-04-15'),
    scope_of_practice = COALESCE(scope_of_practice, 'Khám chữa bệnh nhi tổng quát, hô hấp nhi, dinh dưỡng trẻ nhỏ, sốt xuất huyết và tư vấn lịch tiêm chủng.'),
    clinic_address = COALESCE(clinic_address, '341 Sư Vạn Hạnh, Phường 10, Quận 10, TP. Hồ Chí Minh'),
    city = COALESCE(city, 'TP. Hồ Chí Minh'),
    district = COALESCE(district, 'Quận 10'),
    latitude = COALESCE(latitude, 10.7689),
    longitude = COALESCE(longitude, 106.6697),
    slot_duration_minutes = 20,
    buffer_time_minutes = 0,
    verification_status = 'APPROVED'
WHERE id = 'c0000000-0000-0000-0000-000000000016';

UPDATE doctor_profiles
SET license_issued_date = COALESCE(license_issued_date, DATE '2013-09-02'),
    scope_of_practice = COALESCE(scope_of_practice, 'Quản lý thai kỳ nguy cơ cao, sàng lọc tiền sản, điều trị rối loạn kinh nguyệt, u xơ tử cung và tư vấn tiền hôn nhân.'),
    clinic_address = COALESCE(clinic_address, '284 Cống Quỳnh, Phường Phạm Ngũ Lão, Quận 1, TP. Hồ Chí Minh'),
    city = COALESCE(city, 'TP. Hồ Chí Minh'),
    district = COALESCE(district, 'Quận 1'),
    latitude = COALESCE(latitude, 10.7675),
    longitude = COALESCE(longitude, 106.6836),
    slot_duration_minutes = 30,
    buffer_time_minutes = 5,
    verification_status = 'APPROVED'
WHERE id = 'c0000000-0000-0000-0000-000000000017';

UPDATE doctor_profiles
SET license_issued_date = COALESCE(license_issued_date, DATE '2018-02-19'),
    scope_of_practice = COALESCE(scope_of_practice, 'Khám sức khỏe tổng quát, quản lý tăng huyết áp, rối loạn lipid máu và tầm soát bệnh lý mạn tính.'),
    clinic_address = '527 Sư Vạn Hạnh, Phường 12, Quận 10, TP. Hồ Chí Minh',
    city = 'TP. Hồ Chí Minh',
    district = 'Quận 10',
    latitude = 10.7736,
    longitude = 106.6656,
    slot_duration_minutes = 30,
    buffer_time_minutes = 0,
    verification_status = 'APPROVED'
WHERE id = 'c0000000-0000-0000-0000-000000000018';

UPDATE doctor_profiles
SET license_issued_date = COALESCE(license_issued_date, DATE '2017-07-22'),
    scope_of_practice = COALESCE(scope_of_practice, 'Khám và điều trị đau đầu mạn tính, migraine, rối loạn tiền đình, động kinh và dự phòng đột quỵ.'),
    clinic_address = COALESCE(clinic_address, '201B Nguyễn Chí Thanh, Phường 12, Quận 5, TP. Hồ Chí Minh'),
    city = COALESCE(city, 'TP. Hồ Chí Minh'),
    district = COALESCE(district, 'Quận 5'),
    latitude = COALESCE(latitude, 10.7574),
    longitude = COALESCE(longitude, 106.6596),
    slot_duration_minutes = 30,
    buffer_time_minutes = 5,
    verification_status = 'APPROVED'
WHERE id = 'c0000000-0000-0000-0000-000000000019';

UPDATE doctor_profiles
SET license_issued_date = COALESCE(license_issued_date, DATE '2019-10-11'),
    scope_of_practice = COALESCE(scope_of_practice, 'Nội soi tai mũi họng, điều trị viêm xoang mạn, viêm tai giữa, rối loạn giọng nói và phẫu thuật cắt amidan.'),
    clinic_address = '153-157 Trần Quốc Thảo, Phường 9, Quận 3, TP. Hồ Chí Minh',
    city = 'TP. Hồ Chí Minh',
    district = 'Quận 3',
    latitude = 10.7832,
    longitude = 106.6819,
    slot_duration_minutes = 20,
    buffer_time_minutes = 5,
    verification_status = 'APPROVED'
WHERE id = 'c0000000-0000-0000-0000-000000000020';

UPDATE doctor_profiles
SET license_issued_date = COALESCE(license_issued_date, DATE '2020-03-08'),
    scope_of_practice = COALESCE(scope_of_practice, 'Chẩn đoán và điều trị đái tháo đường type 1/type 2, đái tháo đường thai kỳ, suy giáp, cường giáp Basedow và bướu nhân tuyến giáp.'),
    clinic_address = 'Ngõ 215 Ngọc Hồi, Tứ Hiệp, Thanh Trì, Hà Nội',
    city = 'Hà Nội',
    district = 'Huyện Thanh Trì',
    latitude = 20.9522,
    longitude = 105.8442,
    slot_duration_minutes = 30,
    buffer_time_minutes = 5,
    verification_status = 'APPROVED'
WHERE id = 'c0000000-0000-0000-0000-000000000021';

UPDATE doctor_profiles
SET license_issued_date = COALESCE(license_issued_date, DATE '2021-06-14'),
    scope_of_practice = COALESCE(scope_of_practice, 'Phẫu thuật chấn thương chỉnh hình chi trên và phục hồi chức năng sau gãy xương.'),
    clinic_address = COALESCE(clinic_address, '40 Tràng Thi, Hàng Bông, Hoàn Kiếm, Hà Nội'),
    city = COALESCE(city, 'Hà Nội'),
    district = COALESCE(district, 'Quận Hoàn Kiếm'),
    latitude = COALESCE(latitude, 21.0268),
    longitude = COALESCE(longitude, 105.8467),
    verification_status = 'PENDING_VERIFICATION'
WHERE id = 'c0000000-0000-0000-0000-000000000022';

UPDATE doctor_profiles
SET license_issued_date = COALESCE(license_issued_date, DATE '2022-01-20'),
    scope_of_practice = COALESCE(scope_of_practice, 'Khám và điều trị các bệnh truyền nhiễm nhi khoa, sốt xuất huyết Dengue, tay chân miệng.'),
    clinic_address = '18/879 La Thành, Láng Thượng, Đống Đa, Hà Nội',
    city = 'Hà Nội',
    district = 'Quận Đống Đa',
    latitude = 21.0249,
    longitude = 105.8087,
    verification_status = 'PENDING_VERIFICATION'
WHERE id = 'c0000000-0000-0000-0000-000000000023';


-- ===================================================================
-- 2. SEED 12 ADDITIONAL DIVERSE DOCTORS (QUY NHON, DA NANG, CAN THO, HA NOI, TP.HCM)
-- Password for all: Doctor@SecurePass2026!
-- ===================================================================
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
    ('b0000000-0000-0000-0000-000000000110', 'dr.linh@mediassist.local', '$2a$12$ErVkPe5iK.Gsvi8fMxrON.PDk1716j.PDTPQeI2JwWgOR3dTJJy1G', 'Đinh Thị Mỹ Linh', '0914550110', '/avatars/doctors/doc-16.svg', 'DOCTOR', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000111', 'dr.kiet.rejected@mediassist.local', '$2a$12$ErVkPe5iK.Gsvi8fMxrON.PDk1716j.PDTPQeI2JwWgOR3dTJJy1G', 'Ngô Văn Kiệt', '0914550111', '/avatars/doctors/doc-17.svg', 'DOCTOR', 'PENDING_VERIFICATION', TRUE, CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000112', 'dr.truc.pending@mediassist.local', '$2a$12$ErVkPe5iK.Gsvi8fMxrON.PDk1716j.PDTPQeI2JwWgOR3dTJJy1G', 'Cao Thị Thanh Trúc', '0914550112', '/avatars/doctors/doc-18.svg', 'DOCTOR', 'PENDING_VERIFICATION', TRUE, CURRENT_TIMESTAMP, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT DO NOTHING;

INSERT INTO doctor_profiles (
    id, user_id, bio, license_number, consultation_fee, years_of_experience,
    academic_title, hospital_affiliation, department, license_issued_by, license_issued_date, scope_of_practice,
    city, district, clinic_address, latitude, longitude,
    rating, total_consultations, review_count, slot_duration_minutes, buffer_time_minutes,
    is_verified, verified_at, verification_status, rejection_reason, rejection_at, created_at, updated_at
) VALUES
    ('c0000000-0000-0000-0000-000000000101', 'b0000000-0000-0000-0000-000000000101',
     'Trưởng khoa Tim mạch - Lão học tại Bệnh viện Đa Khoa Tỉnh Bình Định. Hơn 17 năm điều trị tăng huyết áp kháng trị, suy tim, rối loạn mỡ máu và bệnh mạch vành mạn tại khu vực Nam Trung Bộ.',
     '005128/SYT-BĐ-CCHN', 300000.00, 17, 'BS. CKII.', 'Bệnh viện Đa Khoa Tỉnh Bình Định', 'Khoa Tim mạch & Lão học', 'Sở Y Tế Bình Định', DATE '2015-04-10',
     'Khám, siêu âm tim, điều trị tăng huyết áp, rối loạn nhịp tim và tầm soát tim mạch tại TP. Quy Nhơn.',
     'TP. Quy Nhơn', 'Phường Lê Lợi', '106 Nguyễn Huệ, Phường Lê Lợi, TP. Quy Nhơn, Bình Định', 13.7746, 109.2301,
     4.75, 2410, 0, 30, 5, TRUE, CURRENT_TIMESTAMP, 'APPROVED', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('c0000000-0000-0000-0000-000000000102', 'b0000000-0000-0000-0000-000000000102',
     'Bác sĩ điều trị chính tại Bệnh viện Phong - Da liễu Trung ương Quy Hòa. Chuyên sâu điều trị viêm da tiếp xúc, mề đay mạn tính, nấm da, vảy nến và chăm sóc phục hồi da chuyên sâu.',
     '014820/BYT-CCHN', 250000.00, 11, 'ThS. BS.', 'Bệnh viện Phong - Da Liễu TW Quy Hòa', 'Khoa Khám Bệnh & Da Liễu Thẩm Mỹ', 'Bộ Y Tế', DATE '2018-09-14',
     'Khám và điều trị các bệnh lý da liễu dị ứng, nhiễm trùng da, vảy nến và liệu pháp ánh sáng.',
     'TP. Quy Nhơn', 'Phường Ghềnh Ráng', '05A Chế Lan Viên, Ghềnh Ráng, TP. Quy Nhơn, Bình Định', 13.7429, 109.2118,
     4.67, 1380, 0, 20, 5, TRUE, CURRENT_TIMESTAMP, 'APPROVED', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('c0000000-0000-0000-0000-000000000103', 'b0000000-0000-0000-0000-000000000103',
     'Bác sĩ Chuyên khoa I Nhi khoa với 10 năm công tác tại Khoa Nhi - Bệnh viện Đa Khoa Tỉnh Bình Định. Tận tâm tư vấn dinh dưỡng, hô hấp nhi, dị ứng sữa và theo dõi phát triển trẻ em.',
     '017452/SYT-BĐ-CCHN', 220000.00, 10, 'BS. CKI.', 'Bệnh viện Đa Khoa Tỉnh Bình Định', 'Khoa Nhi Tổng Quát', 'Sở Y Tế Bình Định', DATE '2019-07-05',
     'Khám bệnh nhi từ sơ sinh đến 15 tuổi, xử trí sốt cao, viêm phế quản, tiêu chảy cấp và suy dinh dưỡng.',
     'TP. Quy Nhơn', 'Phường Lê Lợi', '106 Nguyễn Huệ, Phường Lê Lợi, TP. Quy Nhơn, Bình Định', 13.7746, 109.2301,
     4.67, 1620, 0, 20, 0, TRUE, CURRENT_TIMESTAMP, 'APPROVED', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('c0000000-0000-0000-0000-000000000104', 'b0000000-0000-0000-0000-000000000104',
     'Tiến sĩ Bác sĩ chuyên ngành Nội tiết - Chuyển hóa tại Bệnh viện Đà Nẵng. Hơn 15 năm kinh nghiệm kiểm soát đường huyết cá thể hóa, biến chứng bàn chân đái tháo đường và bệnh lý tuyến giáp.',
     '009184/BYT-CCHN', 340000.00, 15, 'TS. BS.', 'Bệnh viện Đà Nẵng', 'Khoa Nội Tiết & Chuyển Hóa', 'Bộ Y Tế', DATE '2016-05-12',
     'Điều trị đái tháo đường type 1, type 2, rối loạn tuyến giáp, suy thượng thận và rối loạn chuyển hóa.',
     'Đà Nẵng', 'Quận Hải Châu', '124 Hải Phòng, Thạch Thang, Hải Châu, Đà Nẵng', 16.0721, 108.2156,
     4.67, 2090, 0, 30, 5, TRUE, CURRENT_TIMESTAMP, 'APPROVED', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('c0000000-0000-0000-0000-000000000105', 'b0000000-0000-0000-0000-000000000105',
     'Thạc sĩ Bác sĩ chuyên khoa Thần kinh tại Bệnh viện Đà Nẵng. Chuyên sâu điều trị đau dây thần kinh tọa, rối loạn giấc ngủ, tê bì tay chân, đau nửa đầu Migraine và phục hồi sau đột quỵ.',
     '016039/SYT-ĐN-CCHN', 290000.00, 9, 'ThS. BS.', 'Bệnh viện Đà Nẵng', 'Khoa Nội Thần Kinh', 'Sở Y Tế Đà Nẵng', DATE '2020-02-18',
     'Chẩn đoán và điều trị bệnh lý thần kinh trung ương, ngoại vi, rối loạn tiền đình và giấc ngủ.',
     'Đà Nẵng', 'Quận Hải Châu', '124 Hải Phòng, Thạch Thang, Hải Châu, Đà Nẵng', 16.0721, 108.2156,
     4.00, 1140, 0, 30, 5, TRUE, CURRENT_TIMESTAMP, 'APPROVED', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('c0000000-0000-0000-0000-000000000106', 'b0000000-0000-0000-0000-000000000106',
     'Bác sĩ CKII Nội Tiêu hóa - Gan mật tại Bệnh viện Đa Khoa Trung Ương Cần Thơ. Kinh nghiệm 18 năm điều trị viêm gan siêu vi B/C, xơ gan còn bù, hội chứng ruột kích thích (IBS) và nhiễm H. pylori.',
     '006841/BYT-CCHN', 320000.00, 18, 'BS. CKII.', 'Bệnh viện Đa Khoa TW Cần Thơ', 'Khoa Nội Tiêu Hóa - Huyết Học', 'Bộ Y Tế', DATE '2014-11-28',
     'Khám, điều trị bệnh lý dạ dày, đại tràng, viêm gan virus, gan nhiễm mỡ và nội soi tiêu hóa.',
     'Cần Thơ', 'Quận Ninh Kiều', '315 Nguyễn Văn Linh, An Khánh, Ninh Kiều, Cần Thơ', 10.0258, 105.7568,
     4.67, 2540, 0, 30, 5, TRUE, CURRENT_TIMESTAMP, 'APPROVED', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('c0000000-0000-0000-0000-000000000107', 'b0000000-0000-0000-0000-000000000107',
     'Phó Giáo sư, Tiến sĩ chuyên ngành Chấn thương Chỉnh hình & Cơ Xương Khớp tại Bệnh viện TWQĐ 108. Hơn 21 năm kinh nghiệm điều trị thoái hóa khớp, loãng xương, viêm khớp dạng thấp và thay khớp nhân tạo.',
     '002914/BYT-CCHN', 450000.00, 21, 'PGS.TS. BS.', 'Bệnh viện Trung Ương Quân Đội 108', 'Viện Chấn Thương Chỉnh Hình', 'Cục Quản Lý Khám Chữa Bệnh - Bộ Y Tế', DATE '2012-08-03',
     'Khám, chẩn đoán và phẫu thuật chỉnh hình khớp háng, khớp gối, cột sống và bệnh tự miễn khớp.',
     'Hà Nội', 'Quận Hai Bà Trưng', '1 Trần Hưng Đạo, Bạch Đằng, Hai Bà Trưng, Hà Nội', 21.0185, 105.8602,
     4.67, 3190, 0, 45, 10, TRUE, CURRENT_TIMESTAMP, 'APPROVED', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('c0000000-0000-0000-0000-000000000108', 'b0000000-0000-0000-0000-000000000108',
     'Thạc sĩ Bác sĩ Tai Mũi Họng tại Bệnh viện Đại Học Y Dược TP.HCM. Chuyên điều trị viêm mũi dị ứng thời tiết, viêm xoang polyp, ù tai điếc đột ngột và tầm soát ung thư vòm họng sớm.',
     '019204/SYT-CCHN', 300000.00, 9, 'ThS. BS.', 'Bệnh viện Đại Học Y Dược TP.HCM', 'Khoa Tai Mũi Họng', 'Sở Y Tế TP. Hồ Chí Minh', DATE '2019-12-01',
     'Nội soi chẩn đoán và điều trị bệnh lý tai mũi họng người lớn và trẻ em.',
     'TP. Hồ Chí Minh', 'Quận 5', '215 Hồng Bàng, Phường 11, Quận 5, TP. Hồ Chí Minh', 10.7553, 106.6634,
     3.67, 980, 0, 20, 5, TRUE, CURRENT_TIMESTAMP, 'APPROVED', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('c0000000-0000-0000-0000-000000000109', 'b0000000-0000-0000-0000-000000000109',
     'Tiến sĩ Bác sĩ Khoa Thận nhân tạo & Nội thận Bệnh viện Chợ Rẫy. Chuyên sâu bảo tồn chức năng thận ở bệnh nhân tiểu đường, tăng huyết áp, viêm cầu thận IgA và điều chỉnh điện giải.',
     '010567/BYT-CCHN', 380000.00, 14, 'TS. BS.', 'Bệnh viện Chợ Rẫy TP.HCM', 'Khoa Nội Thận', 'Bộ Y Tế', DATE '2016-09-21',
     'Chẩn đoán và điều trị bệnh thận mạn, hội chứng thận hư, rối loạn điện giải và theo dõi lọc máu.',
     'TP. Hồ Chí Minh', 'Quận 5', '201B Nguyễn Chí Thanh, Phường 12, Quận 5, TP. Hồ Chí Minh', 10.7574, 106.6596,
     4.67, 1890, 0, 30, 5, TRUE, CURRENT_TIMESTAMP, 'APPROVED', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('c0000000-0000-0000-0000-000000000110', 'b0000000-0000-0000-0000-000000000110',
     'Bác sĩ CKII Sản Phụ Khoa tại Bệnh viện Phụ Sản Trung Ương. Hơn 19 năm kinh nghiệm tư vấn vô sinh hiếm muộn, buồng trứng đa nang (PCOS), khám thai định kỳ và tầm soát ung thư cổ tử cung.',
     '004782/BYT-CCHN', 420000.00, 19, 'BS. CKII.', 'Bệnh viện Phụ Sản Trung Ương', 'Khoa Khám Bệnh & Hỗ Trợ Sinh Sản', 'Bộ Y Tế', DATE '2013-05-16',
     'Quản lý thai kỳ, điều trị bệnh lý phụ khoa, nội tiết sinh sản và sàng lọc ung thư phụ khoa.',
     'Hà Nội', 'Quận Hoàn Kiếm', '43 Tràng Thi, Hàng Bông, Hoàn Kiếm, Hà Nội', 21.0265, 105.8452,
     5.00, 2760, 0, 30, 5, TRUE, CURRENT_TIMESTAMP, 'APPROVED', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    -- REJECTED DOCTOR (Cho bộ lọc REJECTED trong Admin Vetting Portal)
    ('c0000000-0000-0000-0000-000000000111', 'b0000000-0000-0000-0000-000000000111',
     'Bác sĩ đa khoa có 4 năm kinh nghiệm khám chữa bệnh ban đầu tại phòng khám đa khoa khu vực.',
     '024991/SYT-CCHN', 200000.00, 4, 'BS.', 'Phòng Khám Đa Khoa Sài Gòn', 'Khoa Nội Tổng Quát', 'Sở Y Tế TP. Hồ Chí Minh', DATE '2023-08-11',
     'Khám chữa bệnh nội khoa thông thường.',
     'TP. Hồ Chí Minh', 'Quận Bình Thạnh', '142 Xô Viết Nghệ Tĩnh, Bình Thạnh, TP. Hồ Chí Minh', 10.7985, 106.7114,
     NULL, 0, 0, 30, 0, FALSE, NULL, 'REJECTED',
     'Bản scan Chứng chỉ hành nghề bị mờ phần dấu mộc đỏ của Sở Y Tế và thiếu giấy xác nhận thời gian thực hành 18 tháng theo quy định hiện hành.',
     CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '2 days'),

    -- PENDING DOCTOR (Bổ sung hồ sơ chờ duyệt mới)
    ('c0000000-0000-0000-0000-000000000112', 'b0000000-0000-0000-0000-000000000112',
     'Thạc sĩ Bác sĩ chuyên khoa Hô hấp tại Bệnh viện Phạm Ngọc Thạch TP.HCM. Chuyên điều trị lao phổi, tràn dịch màng phổi, giãn phế quản và phục hồi chức năng hô hấp hậu nhiễm trùng.',
     '021845/SYT-CCHN', 310000.00, 7, 'ThS. BS.', 'Bệnh viện Phạm Ngọc Thạch TP.HCM', 'Khoa Hô Hấp & Lao Phổi', 'Sở Y Tế TP. Hồ Chí Minh', DATE '2020-10-19',
     'Khám và điều trị các bệnh lý phổi - màng phổi, hen phế quản và bệnh phổi mạn tính.',
     'TP. Hồ Chí Minh', 'Quận 5', '120 Hồng Bàng, Phường 12, Quận 5, TP. Hồ Chí Minh', 10.7549, 106.6608,
     NULL, 0, 0, 30, 5, FALSE, NULL, 'PENDING_VERIFICATION', NULL, NULL, CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day')
ON CONFLICT DO NOTHING;

-- Link specialties for new doctors (0101 has dual specialty: Cardiology + General Internal Medicine)
INSERT INTO doctor_specialties (doctor_profile_id, specialty_id) VALUES
    ('c0000000-0000-0000-0000-000000000101', 'a0000000-0000-0000-0000-000000000001'), -- Nhân: Tim mạch
    ('c0000000-0000-0000-0000-000000000101', 'a0000000-0000-0000-0000-000000000006'), -- Nhân: Nội tổng quát
    ('c0000000-0000-0000-0000-000000000102', 'a0000000-0000-0000-0000-000000000004'), -- Oanh: Da liễu
    ('c0000000-0000-0000-0000-000000000103', 'a0000000-0000-0000-0000-000000000005'), -- Quang: Nhi khoa
    ('c0000000-0000-0000-0000-000000000104', 'a0000000-0000-0000-0000-000000000011'), -- Hà: Nội tiết
    ('c0000000-0000-0000-0000-000000000105', 'a0000000-0000-0000-0000-000000000002'), -- Bảo: Thần kinh
    ('c0000000-0000-0000-0000-000000000106', 'a0000000-0000-0000-0000-000000000003'), -- Sơn: Tiêu hóa
    ('c0000000-0000-0000-0000-000000000107', 'a0000000-0000-0000-0000-000000000008'), -- Thắng: Cơ Xương Khớp
    ('c0000000-0000-0000-0000-000000000108', 'a0000000-0000-0000-0000-000000000012'), -- Diệp: Tai Mũi Họng
    ('c0000000-0000-0000-0000-000000000109', 'a0000000-0000-0000-0000-000000000009'), -- Danh: Thận - Tiết niệu
    ('c0000000-0000-0000-0000-000000000110', 'a0000000-0000-0000-0000-000000000010'), -- Linh: Sản Phụ Khoa
    ('c0000000-0000-0000-0000-000000000111', 'a0000000-0000-0000-0000-000000000006'), -- Kiệt (Rejected): Nội tổng quát
    ('c0000000-0000-0000-0000-000000000112', 'a0000000-0000-0000-0000-000000000007')  -- Trúc (Pending): Hô hấp
ON CONFLICT DO NOTHING;


-- ===================================================================
-- 3. SEED WEEKLY SCHEDULE SLOTS (INCL. SATURDAY MORNING) & EXCEPTIONS
-- ===================================================================
DO $$
DECLARE
    doc_rec RECORD;
    d_day TEXT;
    t_start TIME;
    dur INT;
BEGIN
    FOR doc_rec IN
        SELECT id, slot_duration_minutes
        FROM doctor_profiles
        WHERE id IN (
            'c0000000-0000-0000-0000-000000000101'::uuid,
            'c0000000-0000-0000-0000-000000000102'::uuid,
            'c0000000-0000-0000-0000-000000000103'::uuid,
            'c0000000-0000-0000-0000-000000000104'::uuid,
            'c0000000-0000-0000-0000-000000000105'::uuid,
            'c0000000-0000-0000-0000-000000000106'::uuid,
            'c0000000-0000-0000-0000-000000000107'::uuid,
            'c0000000-0000-0000-0000-000000000108'::uuid,
            'c0000000-0000-0000-0000-000000000109'::uuid,
            'c0000000-0000-0000-0000-000000000110'::uuid
        )
    LOOP
        dur := COALESCE(doc_rec.slot_duration_minutes, 30);
        FOR d_day IN SELECT UNNEST(ARRAY['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY']) LOOP
            -- Ca sáng (08:00 - 11:30)
            t_start := '08:00'::time;
            WHILE t_start + (dur || ' minutes')::interval <= '11:30'::time LOOP
                INSERT INTO doctor_schedule_slots (id, doctor_profile_id, day_of_week, start_time, end_time, slot_duration_minutes, is_active, created_at, updated_at)
                SELECT gen_random_uuid(), doc_rec.id, d_day, t_start, t_start + (dur || ' minutes')::interval, dur, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
                WHERE NOT EXISTS (
                    SELECT 1 FROM doctor_schedule_slots s
                    WHERE s.doctor_profile_id = doc_rec.id AND s.day_of_week = d_day AND s.start_time = t_start
                );
                t_start := t_start + (dur || ' minutes')::interval;
            END LOOP;

            -- Ca chiều (13:30 - 17:00) từ Thứ 2 đến Thứ 6
            IF d_day <> 'SATURDAY' THEN
                t_start := '13:30'::time;
                WHILE t_start + (dur || ' minutes')::interval <= '17:00'::time LOOP
                    INSERT INTO doctor_schedule_slots (id, doctor_profile_id, day_of_week, start_time, end_time, slot_duration_minutes, is_active, created_at, updated_at)
                    SELECT gen_random_uuid(), doc_rec.id, d_day, t_start, t_start + (dur || ' minutes')::interval, dur, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
                    WHERE NOT EXISTS (
                        SELECT 1 FROM doctor_schedule_slots s
                        WHERE s.doctor_profile_id = doc_rec.id AND s.day_of_week = d_day AND s.start_time = t_start
                    );
                    t_start := t_start + (dur || ' minutes')::interval;
                END LOOP;
            END IF;
        END LOOP;
    END LOOP;
END $$;

-- Seed Saturday morning slots for existing primary doctors (An, Tâm, Huy, Yến) for weekend convenience
DO $$
DECLARE
    doc_id UUID;
    t_start TIME;
BEGIN
    FOR doc_id IN SELECT UNNEST(ARRAY[
        'c0000000-0000-0000-0000-000000000010'::uuid,
        'c0000000-0000-0000-0000-000000000016'::uuid,
        'c0000000-0000-0000-0000-000000000017'::uuid,
        'c0000000-0000-0000-0000-000000000018'::uuid
    ]) LOOP
        FOR t_start IN SELECT UNNEST(ARRAY['08:00'::time, '08:30'::time, '09:00'::time, '09:30'::time, '10:00'::time, '10:30'::time, '11:00'::time]) LOOP
            INSERT INTO doctor_schedule_slots (id, doctor_profile_id, day_of_week, start_time, end_time, slot_duration_minutes, is_active, created_at, updated_at)
            SELECT gen_random_uuid(), doc_id, 'SATURDAY', t_start, t_start + interval '30 minutes', 30, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
            WHERE NOT EXISTS (
                SELECT 1 FROM doctor_schedule_slots s
                WHERE s.doctor_profile_id = doc_id AND s.day_of_week = 'SATURDAY' AND s.start_time = t_start
            );
        END LOOP;
    END LOOP;
END $$;

-- Seed Doctor Schedule Exceptions (Day-off conferences + Custom half-day overrides)
INSERT INTO doctor_schedule_exceptions (id, doctor_profile_id, exception_date, is_day_off, custom_shifts_json, reason, created_at, updated_at) VALUES
    ('78000000-0000-0000-0000-000000000001', 'c0000000-0000-0000-0000-000000000010', CURRENT_DATE + 10, TRUE, '[]', 'Tham dự Hội nghị Tim mạch Quốc gia Việt Nam', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('78000000-0000-0000-0000-000000000002', 'c0000000-0000-0000-0000-000000000010', CURRENT_DATE + 12, FALSE, '[{"startTime":"14:00","endTime":"17:00"}]', 'Hội chẩn chuyên môn buổi sáng, chỉ nhận khám chiều', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('78000000-0000-0000-0000-000000000003', 'c0000000-0000-0000-0000-000000000011', CURRENT_DATE + 8, TRUE, '[]', 'Công tác đào tạo tuyến dưới tại BV Đa khoa Hải Dương', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('78000000-0000-0000-0000-000000000004', 'c0000000-0000-0000-0000-000000000012', CURRENT_DATE + 9, FALSE, '[{"startTime":"08:00","endTime":"11:30"}]', 'Thực hiện ca nội soi can thiệp buổi chiều', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('78000000-0000-0000-0000-000000000101', 'c0000000-0000-0000-0000-000000000101', CURRENT_DATE + 11, TRUE, '[]', 'Nghỉ phép gia đình định kỳ', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('78000000-0000-0000-0000-000000000104', 'c0000000-0000-0000-0000-000000000104', CURRENT_DATE + 7, FALSE, '[{"startTime":"08:30","endTime":"11:30"},{"startTime":"15:00","endTime":"17:00"}]', 'Lịch khám linh hoạt ngày tập huấn đái tháo đường', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (doctor_profile_id, exception_date) DO NOTHING;


-- ===================================================================
-- 4. SEED 10 ADDITIONAL DIVERSE PATIENTS (TOTAL 15 PATIENTS)
-- Password for all: Patient@SecurePass2026!
-- ===================================================================
-- Upgrade patient2 to VIP_MONTHLY and patient4 to VIP_ENTERPRISE for subscription diversity
UPDATE users
SET subscription_tier = 'VIP_MONTHLY',
    scan_quota = 50,
    vip_valid_until = CURRENT_TIMESTAMP + INTERVAL '25 days'
WHERE id = 'b0000000-0000-0000-0000-000000000032'
  AND subscription_tier = 'FREE';

UPDATE users
SET subscription_tier = 'VIP_ENTERPRISE',
    scan_quota = 200,
    vip_valid_until = CURRENT_TIMESTAMP + INTERVAL '180 days'
WHERE id = 'b0000000-0000-0000-0000-000000000034'
  AND subscription_tier = 'FREE';

INSERT INTO users (id, email, password_hash, full_name, phone, role, status, email_verified, email_verified_at, scan_quota, subscription_tier, vip_valid_until, version, created_at, updated_at) VALUES
    ('b0000000-0000-0000-0000-000000000201', 'patient.quynhon@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Nguyễn Văn Tùng', '0987654401', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 5, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000202', 'patient6@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Lê Thị Thu Trang', '0987654402', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 3, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000203', 'patient7@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Trần Quốc Bảo', '0987654403', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 50, 'VIP_MONTHLY', CURRENT_TIMESTAMP + INTERVAL '28 days', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000204', 'patient8@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Phạm Thị Hồng Nhung', '0987654404', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 2, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000205', 'patient9@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Đặng Minh Khôi', '0987654405', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 0, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000206', 'patient10@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Hoàng Thị Kim Liên', '0987654406', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 4, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000207', 'patient11@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Võ Đình Phúc', '0987654407', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 1, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000208', 'patient12@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Bùi Thị Thanh Hằng', '0987654408', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 6, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000209', 'patient13@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Ngô Gia Hưng', '0987654409', 'PATIENT', 'ACTIVE', TRUE, CURRENT_TIMESTAMP, 2, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('b0000000-0000-0000-0000-000000000210', 'patient14.suspended@mediassist.local', '$2a$12$PpuWvIoc6vc/0zJIEqLc5O2/0K50xj4Zqz1FbiaOBc/GLGimGfjdu', 'Trịnh Công Minh', '0987654410', 'PATIENT', 'SUSPENDED', TRUE, CURRENT_TIMESTAMP, 1, 'FREE', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT DO NOTHING;

INSERT INTO patient_profiles (
    id, user_id, patient_code, citizen_id, health_insurance_number,
    date_of_birth, gender, blood_group, address, allergies, medical_history,
    emergency_contact_name, emergency_contact_phone, emergency_contact_relationship,
    created_at, updated_at
) VALUES
    ('d0000000-0000-0000-0000-000000000201', 'b0000000-0000-0000-0000-000000000201',
     'BN-2026-10201', '052064001829', 'GD4521029384712',
     '1964-06-18', 'MALE', 'A+', 'Số 72 Trần Phú, Phường Lê Hồng Phong, TP. Quy Nhơn, Bình Định',
     'Dị ứng thuốc ức chế men chuyển (gây ho khan kéo dài)',
     'Tăng huyết áp giai đoạn 2, Rối loạn lipid máu hỗn hợp, Thoái hóa đốt sống cổ C5-C6',
     'Nguyễn Thị Mai', '0914111222', 'Vợ', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('d0000000-0000-0000-0000-000000000202', 'b0000000-0000-0000-0000-000000000202',
     'BN-2026-10202', '052196005412', 'DN4529182736451',
     '1996-11-22', 'FEMALE', 'O+', 'Số 240 Tây Sơn, Phường Quang Trung, TP. Quy Nhơn, Bình Định',
     'Dị ứng mỹ phẩm chứa hương liệu tổng hợp và niken',
     'Viêm da tiếp xúc dị ứng vùng mặt và cổ tái phát, Viêm mũi dị ứng theo mùa',
     'Lê Văn Hải', '0905222333', 'Cha ruột', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('d0000000-0000-0000-0000-000000000203', 'b0000000-0000-0000-0000-000000000203',
     'BN-2026-10203', '048079008312', 'HS4480192837462',
     '1979-02-14', 'MALE', 'B+', 'Số 88 Nguyễn Văn Linh, Phường Nam Dương, Quận Hải Châu, Đà Nẵng',
     'Không ghi nhận dị ứng thuốc',
     'Rối loạn dung nạp glucose, Gan nhiễm mỡ độ 2, Đau đầu căng thẳng mạn tính',
     'Trần Thị Thu', '0905333444', 'Vợ', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('d0000000-0000-0000-0000-000000000204', 'b0000000-0000-0000-0000-000000000204',
     'BN-2026-10204', '079193007654', 'DN4799876543210',
     '1993-07-09', 'FEMALE', 'AB-', 'Số 52 Phan Xích Long, Phường 2, Quận Phú Nhuận, TP. Hồ Chí Minh',
     'Dị ứng Sulfonamide (Co-trimoxazol gây phát ban)',
     'Hội chứng buồng trứng đa nang (PCOS), Thiếu máu thiếu sắt nhẹ',
     'Phạm Minh Tuấn', '0908444555', 'Chồng', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('d0000000-0000-0000-0000-000000000205', 'b0000000-0000-0000-0000-000000000205',
     'BN-2026-10205', '001089003214', 'GD4011234567899',
     '1989-12-01', 'MALE', 'O+', 'Số 19 Trần Duy Hưng, Phường Trung Hòa, Quận Cầu Giấy, Hà Nội',
     'Dị ứng bụi mịn và phấn hoa mùa xuân',
     'Thoát vị đĩa đệm L4-L5 nhẹ, Viêm xoang sàng hai bên',
     'Đặng Thu Phương', '0912555666', 'Vợ', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('d0000000-0000-0000-0000-000000000206', 'b0000000-0000-0000-0000-000000000206',
     'BN-2026-10206', '001159002481', 'HT4019876543211',
     '1959-03-30', 'FEMALE', 'A-', 'Số 104 Bà Triệu, Phường Nguyễn Du, Quận Hai Bà Trưng, Hà Nội',
     'Dị ứng thuốc cản quang chứa Iod',
     'Suy giáp sau phẫu thuật bướu giáp năm 2016 (đang dùng Levothyroxine 50mcg), Loãng xương',
     'Nguyễn Hoàng Long', '0983666777', 'Con trai', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('d0000000-0000-0000-0000-000000000207', 'b0000000-0000-0000-0000-000000000207',
     'BN-2026-10207', '092088005921', 'GD4928374651920',
     '1988-05-11', 'MALE', 'B-', 'Số 64 Mậu Thân, Phường An Hòa, Quận Ninh Kiều, Cần Thơ',
     'Dị ứng hải sản có vỏ (nghêu, sò)',
     'Viêm gan siêu vi B mạn tính đang theo dõi định kỳ, Hội chứng ruột kích thích',
     'Võ Thị Ngọc Lan', '0939777888', 'Chị gái', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('d0000000-0000-0000-0000-000000000208', 'b0000000-0000-0000-0000-000000000208',
     'BN-2026-10208', '056199004123', 'DN4561029384756',
     '1999-09-28', 'FEMALE', 'O+', 'Số 35 Yersin, Phường Phương Sài, TP. Nha Trang, Khánh Hòa',
     'Không ghi nhận dị ứng',
     'Đau nửa đầu Migraine không có aura, Thiếu ngủ do stress công việc',
     'Bùi Văn Dũng', '0905888999', 'Cha ruột', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('d0000000-0000-0000-0000-000000000209', 'b0000000-0000-0000-0000-000000000209',
     'BN-2026-10209', '031202006745', 'SV4310192837465',
     '2002-01-19', 'MALE', 'A+', 'Số 12 Lạch Tray, Quận Ngô Quyền, Hải Phòng',
     'Dị ứng Ibuprofen (nổi ban đỏ vùng mặt)',
     'Viêm amidan hốc mủ tái phát nhiều lần trong năm',
     'Ngô Thị Hạnh', '0913999000', 'Mẹ ruột', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    ('d0000000-0000-0000-0000-000000000210', 'b0000000-0000-0000-0000-000000000210',
     'BN-2026-10210', '079090009911', 'GD4791122334455',
     '1990-08-05', 'MALE', 'O+', 'Số 220 Cách Mạng Tháng 8, Quận 3, TP. Hồ Chí Minh',
     'Chưa ghi nhận',
     'Khám sức khỏe định kỳ',
     'Trịnh Thị Hoa', '0902000111', 'Em gái', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT DO NOTHING;


-- ===================================================================
-- 5. SEED 16 AI TRIAGE SESSIONS (ROUTINE, URGENT, EMERGENCY)
-- ===================================================================
INSERT INTO triage_sessions (
    id, user_id, patient_name, symptoms_text, is_emergency, urgency_level,
    primary_specialty, sbar_summary, ai_advice, conversation_history, created_at
) VALUES
    ('11000000-0000-0000-0000-000000000101', 'b0000000-0000-0000-0000-000000000031', 'Trần Thị Bình',
     'Tôi bị tức ngực trái âm ỉ khi leo cầu thang, kèm hồi hộp trống ngực 5 ngày nay.',
     FALSE, 'URGENT', 'cardiology',
     E'S (Situation): Bệnh nhân nữ 38 tuổi, đau tức ngực trái khi gắng sức và hồi hộp 5 ngày.\nB (Background): Tiền sử tăng huyết áp nguyên phát 3 năm; gia đình có bố đột quỵ não.\nA (Assessment): Cần loại trừ thiếu máu cơ tim cục bộ / rối loạn nhịp; phân độ URGENT.\nR (Recommendation): Khám chuyên khoa Tim mạch sớm để đo ECG và siêu âm tim.',
     'Với tiền sử tăng huyết áp và triệu chứng đau tức ngực khi gắng sức, bạn cần đặt lịch khám chuyên khoa Tim mạch trong 24 giờ tới. Hạn chế vận động mạnh và theo dõi huyết áp tại nhà.',
     '["Tôi bị tức ngực trái khi leo cầu thang 5 ngày nay","Có lan lên vai trái hay vã mồ hôi lạnh không?","Không vã mồ hôi, nghỉ ngơi khoảng 5 phút thì đỡ hơn."]',
     CURRENT_TIMESTAMP - INTERVAL '2 days'),

    ('11000000-0000-0000-0000-000000000102', 'b0000000-0000-0000-0000-000000000032', 'Lê Minh Trí',
     'Khó thở khò khè về đêm, ho khan kéo dài sau khi bị cảm lạnh 1 tuần trước.',
     FALSE, 'URGENT', 'pulmonology',
     E'S (Situation): Bệnh nhân nam 54 tuổi, khó thở về đêm kèm tiếng khò khè.\nB (Background): Hen phế quản độ 2 từ 2018, đái tháo đường type 2, dị ứng Aspirin/NSAIDs.\nA (Assessment): Đợt cấp hen phế quản nhẹ - trung bình khởi phát sau nhiễm siêu vi.\nR (Recommendation): Khám Hô hấp đo chức năng hô hấp và điều chỉnh phác đồ thuốc hít.',
     'Triệu chứng khò khè về đêm trên nền hen phế quản cho thấy đường thở đang co thắt. Bạn nên khám chuyên khoa Hô hấp sớm và tránh tuyệt đối thuốc giảm đau nhóm NSAIDs/Aspirin.',
     '["Tôi hay khò khè về đêm mấy hôm nay","Cơn khó thở có làm bạn phải ngồi dậy để thở không?","Có, khoảng 2-3 giờ sáng thường phải ngồi dậy."]',
     CURRENT_TIMESTAMP - INTERVAL '3 days'),

    ('11000000-0000-0000-0000-000000000103', 'b0000000-0000-0000-0000-000000000033', 'Phạm Thị Ngọc Ánh',
     'Nóng rát vùng thượng vị lan lên ngực sau ăn tối, hay ợ chua buổi sáng.',
     FALSE, 'ROUTINE', 'gastroenterology',
     E'S (Situation): Bệnh nhân nữ 29 tuổi, nóng rát thượng vị, ợ chua sau ăn.\nB (Background): Tiền sử viêm dạ dày trào ngược GERD.\nA (Assessment): Tái phát triệu chứng trào ngược dạ dày - thực quản không có dấu hiệu báo động.\nR (Recommendation): Khám Tiêu hóa theo lịch hẹn, điều chỉnh thói quen ăn uống.',
     'Đây là biểu hiện điển hình của trào ngược dạ dày - thực quản (GERD). Bạn nên ăn tối trước khi ngủ ít nhất 3 tiếng, tránh cà phê, đồ chua cay và tái khám Tiêu hóa.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '4 days'),

    ('11000000-0000-0000-0000-000000000104', 'b0000000-0000-0000-0000-000000000034', 'Nguyễn Hoàng Nam',
     'Đau thắt lưng bên phải âm ỉ, sáng nay đi tiểu thấy buốt nhẹ.',
     FALSE, 'URGENT', 'nephrology',
     E'S (Situation): Bệnh nhân nam 42 tuổi, đau thắt lưng phải và tiểu buốt.\nB (Background): Tiền sử tăng acid uric máu (Gout) và sỏi đài thận phải 4mm.\nA (Assessment): Nghi ngờ sỏi thận di chuyển hoặc nhiễm khuẩn tiết niệu kèm theo.\nR (Recommendation): Khám Thận - Tiết niệu siêu âm ổ bụng và tổng phân tích nước tiểu.',
     'Với tiền sử sỏi thận và Gout, bạn nên đi khám Thận - Tiết niệu sớm để siêu âm kiểm tra kích thước sỏi và loại trừ nhiễm trùng đường tiểu. Uống đủ 2.5 lít nước/ngày.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '5 days'),

    ('11000000-0000-0000-0000-000000000105', 'b0000000-0000-0000-0000-000000000031', 'Trần Thị Bình',
     'Nổi mẩn đỏ ngứa thành mảng ở vùng cổ và cẳng tay từ hôm qua khi trời trở lạnh.',
     FALSE, 'ROUTINE', 'dermatology',
     E'S (Situation): Nổi ban đỏ ngứa vùng da hở sau thay đổi thời tiết.\nB (Background): Tiền sử dị ứng hải sản và kháng sinh Beta-lactam.\nA (Assessment): Nghi ngờ mày đay / viêm da tiếp xúc dị ứng mức độ nhẹ.\nR (Recommendation): Khám Da liễu để xác định nguyên nhân và dưỡng ẩm phục hồi hàng rào da.',
     'Không có dấu hiệu sưng phù môi mắt hay khó thở kèm theo. Bạn có thể đặt lịch khám Da liễu, giữ ẩm da dịu nhẹ và tránh gãi gây trầy xước.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '1 day'),

    ('11000000-0000-0000-0000-000000000201', 'b0000000-0000-0000-0000-000000000201', 'Nguyễn Văn Tùng',
     'Đau nhói ngực dữ dội lan ra sau lưng và cánh tay trái, vã mồ hôi lạnh, khó thở.',
     TRUE, 'EMERGENCY', 'cardiology',
     E'S (Situation): CẢNH BÁO ĐỎ CẤP CỨU - Nam 62 tuổi đau thắt ngực dữ dội lan tay trái, vã mồ hôi lạnh.\nB (Background): Tăng huyết áp giai đoạn 2, rối loạn lipid máu.\nA (Assessment): Nghi ngờ Hội chứng mạch vành cấp (ACS) / Nhồi máu cơ tim cấp.\nR (Recommendation): Gọi cấp cứu 115 hoặc đưa tới Khoa Cấp cứu BV gần nhất NGAY LẬP TỨC.',
     'CẢNH BÁO KHẨN CẤP: Triệu chứng đau ngực lan tay trái kèm vã mồ hôi lạnh là dấu hiệu nguy kịch của nhồi máu cơ tim cấp. Hãy gọi ngay 115 hoặc đến cơ sở y tế có đơn vị can thiệp tim mạch gần nhất (BVĐK Tỉnh Bình Định), tuyệt đối không tự lái xe.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '6 days'),

    ('11000000-0000-0000-0000-000000000202', 'b0000000-0000-0000-0000-000000000202', 'Lê Thị Thu Trang',
     'Da mặt bị đỏ rát, bong vảy nhẹ hai bên má sau khi dùng sữa rửa mặt mới 3 ngày.',
     FALSE, 'ROUTINE', 'dermatology',
     E'S (Situation): Nữ 30 tuổi kích ứng da mặt đỏ rát, bong vảy 3 ngày.\nB (Background): Tiền sử viêm da tiếp xúc dị ứng với hương liệu mỹ phẩm.\nA (Assessment): Viêm da tiếp xúc kích ứng/dị ứng mức độ nhẹ.\nR (Recommendation): Ngưng ngay sản phẩm mới, khám Da liễu để được hướng dẫn phục hồi da.',
     'Bạn hãy ngưng ngay sản phẩm mới sử dụng, rửa mặt bằng nước muối sinh lý hoặc nước sạch mát và đặt lịch khám chuyên khoa Da liễu tại Quy Nhơn.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '7 days'),

    ('11000000-0000-0000-0000-000000000203', 'b0000000-0000-0000-0000-000000000203', 'Trần Quốc Bảo',
     'Khát nước nhiều về đêm, tiểu đêm 3-4 lần, sụt 3kg trong 1 tháng dù ăn uống bình thường.',
     FALSE, 'URGENT', 'endocrinology',
     E'S (Situation): Nam 47 tuổi có tam chứng uống nhiều, tiểu nhiều và sụt cân nhanh.\nB (Background): Tiền sử rối loạn dung nạp glucose và gan nhiễm mỡ độ 2.\nA (Assessment): Nguy cơ cao tiến triển Đái tháo đường type 2 mất bù tăng đường huyết.\nR (Recommendation): Khám Nội tiết ngay để xét nghiệm đường huyết đói và HbA1c.',
     'Các dấu hiệu uống nhiều, tiểu đêm và sụt cân nhanh trên nền tiền đái tháo đường cần được xét nghiệm đường huyết và HbA1c sớm tại chuyên khoa Nội tiết.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '8 days'),

    ('11000000-0000-0000-0000-000000000204', 'b0000000-0000-0000-0000-000000000204', 'Phạm Thị Hồng Nhung',
     'Trễ kinh 3 tháng, rụng tóc và tăng cân vùng bụng dù ăn ít, da nổi mụn vùng hàm.',
     FALSE, 'ROUTINE', 'obstetrics-gynecology',
     E'S (Situation): Nữ 33 tuổi rối loạn kinh nguyệt kéo dài kèm dấu hiệu cường androgen.\nB (Background): Tiền sử Hội chứng buồng trứng đa nang (PCOS).\nA (Assessment): Rối loạn nội tiết sinh sản liên quan PCOS.\nR (Recommendation): Khám Sản Phụ Khoa siêu âm buồng trứng và xét nghiệm bộ hormone sinh sản.',
     'Bạn nên đặt lịch khám Sản Phụ Khoa để siêu âm kiểm tra nang noãn và đánh giá nội tiết tố nhằm điều chỉnh chu kỳ kinh nguyệt an toàn.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '9 days'),

    ('11000000-0000-0000-0000-000000000205', 'b0000000-0000-0000-0000-000000000205', 'Đặng Minh Khôi',
     'Đau thắt lưng lan xuống mặt sau đùi và bắp chân phải, tê ngón chân khi ngồi lâu.',
     FALSE, 'URGENT', 'orthopedics',
     E'S (Situation): Nam 37 tuổi đau lưng lan theo rễ thần kinh tọa phải kèm tê chân.\nB (Background): Tiền sử thoát vị đĩa đệm L4-L5 nhẹ.\nA (Assessment): Chèn ép rễ thần kinh tọa tiến triển.\nR (Recommendation): Khám Cơ Xương Khớp đánh giá mức độ chèn ép và chỉ định chụp MRI cột sống thắt lưng.',
     'Đau lan xuống chân kèm tê bì là dấu hiệu rễ thần kinh bị chèn ép. Bạn nên khám Cơ Xương Khớp sớm, tránh mang vác nặng hoặc xoay vặn cột sống đột ngột.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '10 days'),

    ('11000000-0000-0000-0000-000000000206', 'b0000000-0000-0000-0000-000000000206', 'Hoàng Thị Kim Liên',
     'Gần đây hay mệt mỏi, sợ lạnh, nhịp tim chậm và tăng 2kg dù ăn kém.',
     FALSE, 'ROUTINE', 'endocrinology',
     E'S (Situation): Nữ 67 tuổi mệt mỏi, sợ lạnh, tăng cân.\nB (Background): Suy giáp sau phẫu thuật đang dùng Levothyroxine.\nA (Assessment): Nghi ngờ suy giáp chưa đạt ngưỡng kiểm soát (cần chỉnh liều).\nR (Recommendation): Khám Nội tiết xét nghiệm lại TSH và FT4.',
     'Các biểu hiện sợ lạnh, mệt mỏi và tăng cân cho thấy có thể liều hormone tuyến giáp cần được bác sĩ Nội tiết kiểm tra lại qua xét nghiệm TSH, FT4.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '11 days'),

    ('11000000-0000-0000-0000-000000000207', 'b0000000-0000-0000-0000-000000000207', 'Võ Đình Phúc',
     'Đau âm ỉ hạ sườn phải, chán ăn, nước tiểu hơi sẫm màu 4 ngày nay.',
     FALSE, 'URGENT', 'gastroenterology',
     E'S (Situation): Nam 38 tuổi đau hạ sườn phải, chán ăn và tiểu sẫm màu.\nB (Background): Tiền sử viêm gan siêu vi B mạn tính.\nA (Assessment): Nghi ngờ đợt bùng phát viêm gan B hoặc tổn thương tế bào gan cấp.\nR (Recommendation): Khám Tiêu hóa - Gan mật ngay để xét nghiệm men gan AST/ALT, Bilirubin và HBV-DNA.',
     'Trên nền viêm gan B mạn tính, triệu chứng tiểu sẫm màu và đau hạ sườn phải cần được kiểm tra men gan khẩn trương tại chuyên khoa Tiêu hóa - Gan mật.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '12 days'),

    ('11000000-0000-0000-0000-000000000208', 'b0000000-0000-0000-0000-000000000208', 'Bùi Thị Thanh Hằng',
     'Đau nhói nửa đầu bên trái theo nhịp mạch đập, sợ ánh sáng và buồn nôn khi làm việc máy tính.',
     FALSE, 'ROUTINE', 'neurology',
     E'S (Situation): Nữ 27 tuổi đau nửa đầu kiểu mạch đập kèm sợ ánh sáng.\nB (Background): Tiền sử Migraine không aura.\nA (Assessment): Cơn đau nửa đầu Migraine tái phát.\nR (Recommendation): Khám Nội Thần kinh để tối ưu phác đồ cắt cơn và dự phòng.',
     'Bạn nên nghỉ ngơi trong phòng tối yên tĩnh và đặt lịch khám chuyên khoa Thần kinh để được tư vấn phác đồ kiểm soát cơn Migraine hiệu quả.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '14 days'),

    ('11000000-0000-0000-0000-000000000209', 'b0000000-0000-0000-0000-000000000209', 'Ngô Gia Hưng',
     'Đau rát họng khi nuốt, sốt nhẹ 38.2 độ, nghẹt mũi hai bên 3 ngày nay.',
     FALSE, 'ROUTINE', 'ent',
     E'S (Situation): Nam 24 tuổi đau họng, sốt nhẹ và nghẹt mũi 3 ngày.\nB (Background): Tiền sử viêm amidan hốc mủ tái phát; dị ứng Ibuprofen.\nA (Assessment): Viêm amidan cấp / viêm mũi họng cấp.\nR (Recommendation): Khám Tai Mũi Họng nội soi đánh giá ổ mủ amidan.',
     'Lưu ý tránh sử dụng Ibuprofen do tiền sử dị ứng. Bạn nên súc họng nước muối ấm và đặt lịch khám Tai Mũi Họng để bác sĩ kiểm tra amidan.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '15 days'),

    ('11000000-0000-0000-0000-000000000210', 'b0000000-0000-0000-0000-000000000035', 'Vũ Thị Cẩm Tú',
     'Bé 2 tuổi nhà tôi sốt cao 39.5 độ từ sáng, hơi mệt nhưng vẫn uống nước được, không co giật.',
     FALSE, 'URGENT', 'pediatrics',
     E'S (Situation): Bệnh nhi 2 tuổi sốt cao 39.5°C khởi phát trong ngày.\nB (Background): Chưa ghi nhận co giật hay phát ban xuất huyết.\nA (Assessment): Sốt cao ở trẻ nhỏ cần theo dõi sát dấu hiệu mất nước và nguyên nhân nhiễm khuẩn.\nR (Recommendation): Khám Nhi khoa trong ngày; lau mát và bù nước Oresol.',
     'Trẻ 2 tuổi sốt 39.5°C cần được bác sĩ Nhi khoa thăm khám trực tiếp trong ngày. Theo dõi sát nếu trẻ lừ đừ, bỏ bú/uống, thở nhanh hoặc co giật thì đưa đi cấp cứu ngay.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '16 days'),

    ('11000000-0000-0000-0000-000000000211', 'b0000000-0000-0000-0000-000000000032', 'Lê Minh Trí',
     'Bỗng dưng bị méo miệng nhẹ bên phải, nói ngọng và yếu tay phải cách đây 20 phút.',
     TRUE, 'EMERGENCY', 'neurology',
     E'S (Situation): CẢNH BÁO ĐỎ F.A.S.T - Nam 54 tuổi khởi phát đột ngột méo miệng, nói ngọng, yếu tay phải.\nB (Background): Đái tháo đường type 2, hen phế quản.\nA (Assessment): Nghi ngờ cao Đột quỵ não cấp (Stroke) trong khung giờ vàng.\nR (Recommendation): Gọi cấp cứu 115 NGAY LẬP TỨC để chuyển tới trung tâm đột quỵ.',
     'CẢNH BÁO ĐỘT QUỴ CẤP (F.A.S.T): Méo miệng, nói ngọng và yếu tay đột ngột là tình huống cấp cứu tối khẩn cấp! Gọi ngay 115 và ghi nhớ chính xác thời điểm khởi phát triệu chứng để kịp giờ vàng tiêu sợi huyết.',
     NULL, CURRENT_TIMESTAMP - INTERVAL '18 days')
ON CONFLICT DO NOTHING;


-- ===================================================================
-- 6. SEED 12 MEDICAL DOCUMENTS & DOCUMENT ANALYSES (INCL. CRITICAL PANIC)
-- ===================================================================
INSERT INTO medical_documents (id, user_id, file_name, file_size_bytes, content_type, status, storage_path, file_hash, is_valid_medical, created_at) VALUES
    ('22000000-0000-0000-0000-000000000101', 'b0000000-0000-0000-0000-000000000031', 'Phieu_Xet_Nghiem_Lipid_ECG_TranThiBinh.pdf', 248320, 'application/pdf', 'PROCESSED', NULL, 'seed_hash_doc_0101_lipid_cardio_v34', TRUE, CURRENT_TIMESTAMP - INTERVAL '2 days'),
    ('22000000-0000-0000-0000-000000000102', 'b0000000-0000-0000-0000-000000000032', 'Ho_Ky_Va_Duong_Huyet_HbA1c_LeMinhTri.pdf', 312450, 'application/pdf', 'PROCESSED', NULL, 'seed_hash_doc_0102_hba1c_resp_v34', TRUE, CURRENT_TIMESTAMP - INTERVAL '3 days'),
    ('22000000-0000-0000-0000-000000000103', 'b0000000-0000-0000-0000-000000000033', 'Ket_Qua_Noi_Soi_Da_Day_HP_NgocAnh.pdf', 415800, 'application/pdf', 'PROCESSED', NULL, 'seed_hash_doc_0103_gastro_gerd_v34', TRUE, CURRENT_TIMESTAMP - INTERVAL '4 days'),
    ('22000000-0000-0000-0000-000000000104', 'b0000000-0000-0000-0000-000000000034', 'Sinh_Hoa_Than_Acid_Uric_HoangNam.pdf', 198600, 'application/pdf', 'PROCESSED', NULL, 'seed_hash_doc_0104_nephro_uric_v34', TRUE, CURRENT_TIMESTAMP - INTERVAL '5 days'),
    ('22000000-0000-0000-0000-000000000105', 'b0000000-0000-0000-0000-000000000201', 'Xet_Nghiem_Troponin_I_CapCuu_VanTung.pdf', 274100, 'application/pdf', 'PROCESSED', NULL, 'seed_hash_doc_0105_panic_troponin_v34', TRUE, CURRENT_TIMESTAMP - INTERVAL '6 days'),
    ('22000000-0000-0000-0000-000000000106', 'b0000000-0000-0000-0000-000000000203', 'Tam_Soat_Duong_Huyet_Mo_Mau_QuocBao.pdf', 225900, 'application/pdf', 'PROCESSED', NULL, 'seed_hash_doc_0106_endo_dm2_v34', TRUE, CURRENT_TIMESTAMP - INTERVAL '8 days'),
    ('22000000-0000-0000-0000-000000000107', 'b0000000-0000-0000-0000-000000000204', 'Xet_Nghiem_Noi_Tiet_Nu_Cong_Thuc_Mau_HongNhung.pdf', 289300, 'application/pdf', 'PROCESSED', NULL, 'seed_hash_doc_0107_obgy_pcos_v34', TRUE, CURRENT_TIMESTAMP - INTERVAL '9 days'),
    ('22000000-0000-0000-0000-000000000108', 'b0000000-0000-0000-0000-000000000206', 'Chuc_Nang_Tuyen_Giap_TSH_FT4_KimLien.pdf', 184200, 'application/pdf', 'PROCESSED', NULL, 'seed_hash_doc_0108_thyroid_tsh_v34', TRUE, CURRENT_TIMESTAMP - INTERVAL '11 days'),
    ('22000000-0000-0000-0000-000000000109', 'b0000000-0000-0000-0000-000000000207', 'Men_Gan_AST_ALT_HBV_DinhPhuc.pdf', 261000, 'application/pdf', 'PROCESSED', NULL, 'seed_hash_doc_0109_liver_ast_alt_v34', TRUE, CURRENT_TIMESTAMP - INTERVAL '12 days'),
    ('22000000-0000-0000-0000-000000000110', 'b0000000-0000-0000-0000-000000000035', 'Cong_Thuc_Mau_CRP_Nhi_CamTu.pdf', 193400, 'application/pdf', 'PROCESSED', NULL, 'seed_hash_doc_0110_cbc_crp_pedi_v34', TRUE, CURRENT_TIMESTAMP - INTERVAL '16 days'),
    ('22000000-0000-0000-0000-000000000111', 'b0000000-0000-0000-0000-000000000202', 'Panel_Di_Ung_IgE_ThuTrang.pdf', 175000, 'application/pdf', 'PROCESSED', NULL, 'seed_hash_doc_0111_derm_ige_v34', TRUE, CURRENT_TIMESTAMP - INTERVAL '7 days'),
    ('22000000-0000-0000-0000-000000000112', 'b0000000-0000-0000-0000-000000000205', 'MRI_Cot_Song_That_Lung_MinhKhoi.pdf', 540200, 'application/pdf', 'PROCESSED', NULL, 'seed_hash_doc_0112_ortho_mri_v34', TRUE, CURRENT_TIMESTAMP - INTERVAL '10 days')
ON CONFLICT DO NOTHING;

INSERT INTO document_analyses (
    id, document_id, clinical_summary, plain_language_explanation,
    abnormal_indicators_json, recommended_specialty_slug, recommended_specialty_name,
    suggested_questions_json, metadata_json, created_at
) VALUES
    ('33000000-0000-0000-0000-000000000101', '22000000-0000-0000-0000-000000000101',
     'Bệnh nhân có rối loạn lipid máu với LDL-Cholesterol tăng cao (4.15 mmol/L) và Triglyceride tăng nhẹ (2.42 mmol/L), kết hợp tiền sử tăng huyết áp.',
     'Chỉ số mỡ máu xấu (LDL-C) và chất béo trung tính (Triglyceride) đang cao hơn mức bình thường, làm tăng nguy cơ xơ vữa động mạch và đau thắt ngực.',
     '[{"name":"LDL-Cholesterol","value":"4.15","unit":"mmol/L","referenceRange":"< 3.4 mmol/L","status":"ELEVATED","clinicalSignificance":"Tăng mỡ máu xấu, cần kiểm soát tích cực ở bệnh nhân có nguy cơ tim mạch.","loincCode":"13457-7","bytReferenceRange":"< 3.4 mmol/L","scientificBasis":"QĐ 3280/QĐ-BYT, LOINC 13457-7"},{"name":"Triglyceride","value":"2.42","unit":"mmol/L","referenceRange":"< 1.7 mmol/L","status":"ELEVATED","clinicalSignificance":"Tăng nhẹ mỡ máu trung tính.","loincCode":"2571-8","bytReferenceRange":"0.46 - 1.88 mmol/L","scientificBasis":"QĐ 3280/QĐ-BYT, LOINC 2571-8"},{"name":"HDL-Cholesterol","value":"1.28","unit":"mmol/L","referenceRange":"> 1.0 mmol/L","status":"NORMAL","clinicalSignificance":"Mỡ máu tốt trong giới hạn bình thường.","loincCode":"2085-9","bytReferenceRange":"> 1.0 mmol/L","scientificBasis":"LOINC 2085-9"}]',
     'cardiology', 'Cardiology (Tim mạch)',
     '["Mục tiêu LDL-Cholesterol của tôi nên đưa về dưới bao nhiêu?","Tôi cần siêu âm Doppler động mạch cảnh hay trắc nghiệm gắng sức không?","Chế độ ăn DASH và vận động nào phù hợp với huyết áp hiện tại?"]',
     '{"hospitalName":"BV Đại Học Y Dược TP.HCM","departmentName":"Khoa Xét Nghiệm Sinh Hóa","orderingDoctor":"GS.TS. BS. Nguyễn Văn An","testDate":"2026-12-01","sidCode":"SID-UMC-261201-884","patientName":"Trần Thị Bình","patientAge":"38","patientGender":"Nữ","deviceModel":"Roche Cobas c702","isCriticalPanic":false,"modelUsed":"gemini-3-flash-preview","recommendedDoctorId":"b0000000-0000-0000-0000-000000000010","doctorRecommendationReason":"GS.TS. BS. Nguyễn Văn An là chuyên gia đầu ngành Tim mạch can thiệp và rối loạn lipid máu."}',
     CURRENT_TIMESTAMP - INTERVAL '2 days'),

    ('33000000-0000-0000-0000-000000000102', '22000000-0000-0000-0000-000000000102',
     'Hô hấp ký ghi nhận FEV1/FVC giảm (71%), đáp ứng test giãn phế quản dương tính; HbA1c ở mức 7.6% cho thấy đường huyết kiểm soát chưa tối ưu.',
     'Kết quả đo chức năng phổi cho thấy đường thở đang bị thu hẹp nhẹ phù hợp với bệnh hen suyễn. Chỉ số đường huyết trung bình 3 tháng (HbA1c) hơi cao hơn mục tiêu 7.0%.',
     '[{"name":"FEV1/FVC","value":"71","unit":"%","referenceRange":">= 75 %","status":"LOW","clinicalSignificance":"Rối loạn thông khí tắc nghẽn mức độ nhẹ, phù hợp đợt hen chưa kiểm soát.","loincCode":"19926-5","bytReferenceRange":">= 75 %","scientificBasis":"GINA 2025, LOINC 19926-5"},{"name":"HbA1c","value":"7.6","unit":"%","referenceRange":"4.0 - 5.6 %","status":"ELEVATED","clinicalSignificance":"Kiểm soát đường huyết 3 tháng qua cao hơn ngưỡng mục tiêu (< 7.0%).","loincCode":"4548-4","bytReferenceRange":"4.0 - 6.4 %","scientificBasis":"QĐ 5481/QĐ-BYT, LOINC 4548-4"}]',
     'pulmonology', 'Pulmonology (Hô hấp & Phổi)',
     '["Kỹ thuật hít thuốc Symbicort của tôi cần lưu ý gì để đạt hiệu quả tối đa?","Bệnh hen suyễn có ảnh hưởng đến việc điều chỉnh thuốc tiểu đường không?"]',
     '{"hospitalName":"Bệnh viện Bạch Mai Hà Nội","departmentName":"Trung Tâm Hô Hấp Quốc Gia","orderingDoctor":"PGS.TS. BS. Trần Thị Mai Hương","testDate":"2026-11-30","sidCode":"SID-BM-261130-412","patientName":"Lê Minh Trí","patientAge":"54","patientGender":"Nam","deviceModel":"Jaeger MasterScreen PFT","isCriticalPanic":false,"modelUsed":"gemini-3-flash-preview","recommendedDoctorId":"b0000000-0000-0000-0000-000000000011","doctorRecommendationReason":"PGS.TS. BS. Trần Thị Mai Hương chuyên sâu về hen phế quản khó trị và COPD."}',
     CURRENT_TIMESTAMP - INTERVAL '3 days'),

    ('33000000-0000-0000-0000-000000000103', '22000000-0000-0000-0000-000000000103',
     'Nội soi thực quản - dạ dày - tá tràng: Viêm trợt hang vị mức độ nhẹ, trào ngược thực quản độ A theo phân loại Los Angeles, Clo-test âm tính với H. pylori.',
     'Niêm mạc đoạn cuối thực quản và hang vị dạ dày bị viêm nhẹ do acid trào ngược, tin vui là xét nghiệm vi khuẩn H. pylori âm tính.',
     '[{"name":"CLO-test (H. pylori)","value":"Âm tính","unit":"Qualitative","referenceRange":"Âm tính","status":"NORMAL","clinicalSignificance":"Không phát hiện nhiễm vi khuẩn Helicobacter pylori.","loincCode":"17780-8","bytReferenceRange":"Âm tính","scientificBasis":"LOINC 17780-8"}]',
     'gastroenterology', 'Gastroenterology (Tiêu hóa - Gan mật)',
     '["Tôi cần dùng thuốc giảm tiết acid trong bao lâu thì ngưng được?","Tôi có cần nội soi kiểm tra lại sau đợt điều trị này không?"]',
     '{"hospitalName":"Bệnh viện Chợ Rẫy TP.HCM","departmentName":"Khoa Nội Soi Tiêu Hóa","orderingDoctor":"BS. CKII. Phạm Quốc Tuấn","testDate":"2026-11-29","sidCode":"SID-CR-261129-192","patientName":"Phạm Thị Ngọc Ánh","patientAge":"29","patientGender":"Nữ","deviceModel":"Olympus EVIS X1 CV-1500","isCriticalPanic":false,"modelUsed":"gemini-3-flash-preview","recommendedDoctorId":"b0000000-0000-0000-0000-000000000012","doctorRecommendationReason":"BS. CKII. Phạm Quốc Tuấn chuyên sâu nội soi tiêu hóa và điều trị GERD."}',
     CURRENT_TIMESTAMP - INTERVAL '4 days'),

    ('33000000-0000-0000-0000-000000000104', '22000000-0000-0000-0000-000000000104',
     'Acid uric máu tăng (485 µmol/L), Creatinine huyết thanh 96 µmol/L (eGFR 82 mL/phút/1.73m²), hồng cầu niệu vi thể (+).',
     'Chỉ số acid uric trong máu cao vượt ngưỡng bình thường, dễ lắng đọng tạo sỏi thận và khởi phát cơn đau khớp Gout. Chức năng lọc của thận hiện vẫn còn tốt.',
     '[{"name":"Acid Uric","value":"485","unit":"µmol/L","referenceRange":"208 - 428 µmol/L","status":"ELEVATED","clinicalSignificance":"Tăng acid uric máu, nguy cơ sỏi urat và đợt cấp Gout.","loincCode":"3084-1","bytReferenceRange":"208 - 428 µmol/L","scientificBasis":"QĐ 3280/QĐ-BYT, LOINC 3084-1"},{"name":"Creatinine","value":"96","unit":"µmol/L","referenceRange":"62 - 106 µmol/L","status":"NORMAL","clinicalSignificance":"Chức năng lọc cầu thận ổn định (eGFR ~82).","loincCode":"2160-0","bytReferenceRange":"62 - 106 µmol/L","scientificBasis":"LOINC 2160-0"}]',
     'nephrology', 'Nephrology (Thận & Tiết niệu)',
     '["Viên sỏi thận 4.2mm hiện tại có khả năng tự đào thải bằng thuốc không?","Những thực phẩm nào cần kiêng tuyệt đối để hạ acid uric?"]',
     '{"hospitalName":"Bệnh viện Bình Dân TP.HCM","departmentName":"Khoa Xét Nghiệm & Chẩn Đoán Hình Ảnh","orderingDoctor":"TS. BS. Hoàng Minh Đức","testDate":"2026-11-28","sidCode":"SID-BD-261128-305","patientName":"Nguyễn Hoàng Nam","patientAge":"42","patientGender":"Nam","deviceModel":"Beckman Coulter AU5800","isCriticalPanic":false,"modelUsed":"gemini-3-flash-preview","recommendedDoctorId":"b0000000-0000-0000-0000-000000000015","doctorRecommendationReason":"TS. BS. Hoàng Minh Đức chuyên gia sỏi tiết niệu và bảo tồn chức năng thận."}',
     CURRENT_TIMESTAMP - INTERVAL '5 days'),

    ('33000000-0000-0000-0000-000000000105', '22000000-0000-0000-0000-000000000105',
     'CẢNH BÁO NGUY KỊCH (CRITICAL PANIC): Troponin I siêu nhạy tăng vọt 1.48 ng/mL (ngưỡng < 0.04 ng/mL), Kali máu 5.4 mmol/L, gợi ý tổn thương cơ tim cấp.',
     'Chỉ số men tim Troponin I tăng rất cao vượt ngưỡng nguy hiểm, đây là dấu hiệu tổn thương tế bào cơ tim cấp tính cần được xử trí cấp cứu tim mạch ngay lập tức.',
     '[{"name":"Troponin I (hs-cTnI)","value":"1.48","unit":"ng/mL","referenceRange":"< 0.04 ng/mL","status":"CRITICAL","clinicalSignificance":"PANIC VALUE: Tổn thương cơ tim cấp / Nghi ngờ nhồi máu cơ tim cấp.","loincCode":"10839-9","bytReferenceRange":"< 0.04 ng/mL","scientificBasis":"ESC ACS Guideline, LOINC 10839-9"},{"name":"Kali (K+)","value":"5.4","unit":"mmol/L","referenceRange":"3.5 - 5.1 mmol/L","status":"ELEVATED","clinicalSignificance":"Tăng kali máu nhẹ cần theo dõi điện tâm đồ.","loincCode":"2823-3","bytReferenceRange":"3.5 - 5.1 mmol/L","scientificBasis":"QĐ 3280/QĐ-BYT, LOINC 2823-3"}]',
     'cardiology', 'Cardiology (Tim mạch)',
     '["Bệnh nhân đã được làm điện tâm đồ 12 chuyển đạo và hội chẩn can thiệp mạch vành chưa?"]',
     '{"hospitalName":"BV Đa Khoa Tỉnh Bình Định","departmentName":"Khoa Cấp Cứu & Tim Mạch","orderingDoctor":"BS. CKII. Võ Thành Nhân","testDate":"2026-11-27","sidCode":"SID-BDH-261127-999","patientName":"Nguyễn Văn Tùng","patientAge":"62","patientGender":"Nam","deviceModel":"Abbott Architect i2000SR","isCriticalPanic":true,"modelUsed":"gemini-3-flash-preview","recommendedDoctorId":"b0000000-0000-0000-0000-000000000101","doctorRecommendationReason":"BS. CKII. Võ Thành Nhân là Trưởng khoa Tim mạch tại BVĐK Tỉnh Bình Định gần vị trí bệnh nhân."}',
     CURRENT_TIMESTAMP - INTERVAL '6 days'),

    ('33000000-0000-0000-0000-000000000106', '22000000-0000-0000-0000-000000000106',
     'Glucose máu đói 7.8 mmol/L, HbA1c 6.9%, Triglyceride 2.65 mmol/L, men gan GGT tăng nhẹ 72 U/L phù hợp gan nhiễm mỡ.',
     'Đường huyết lúc đói và chỉ số HbA1c đã chạm ngưỡng chẩn đoán đái tháo đường type 2 mức độ mới khởi phát, kèm tăng mỡ máu và gan nhiễm mỡ.',
     '[{"name":"Glucose đói","value":"7.8","unit":"mmol/L","referenceRange":"3.9 - 6.1 mmol/L","status":"ELEVATED","clinicalSignificance":"Tăng đường huyết đói vượt ngưỡng 7.0 mmol/L.","loincCode":"1558-6","bytReferenceRange":"3.9 - 6.4 mmol/L","scientificBasis":"QĐ 5481/QĐ-BYT, LOINC 1558-6"},{"name":"HbA1c","value":"6.9","unit":"%","referenceRange":"4.0 - 5.6 %","status":"ELEVATED","clinicalSignificance":"Vượt ngưỡng chẩn đoán đái tháo đường (>= 6.5%).","loincCode":"4548-4","bytReferenceRange":"4.0 - 6.4 %","scientificBasis":"LOINC 4548-4"},{"name":"GGT","value":"72","unit":"U/L","referenceRange":"< 55 U/L","status":"ELEVATED","clinicalSignificance":"Tăng nhẹ men gan liên quan gan nhiễm mỡ.","loincCode":"2324-2","bytReferenceRange":"< 60 U/L","scientificBasis":"LOINC 2324-2"}]',
     'endocrinology', 'Endocrinology (Nội tiết & Đái tháo đường)',
     '["Tôi có thể kiểm soát đường huyết bằng thay đổi lối sống hay cần dùng thuốc ngay?","Tôi cần theo dõi đường huyết mao mạch tại nhà vào những thời điểm nào?"]',
     '{"hospitalName":"Bệnh viện Đà Nẵng","departmentName":"Khoa Sinh Hóa","orderingDoctor":"TS. BS. Lê Thị Thu Hà","testDate":"2026-11-25","sidCode":"SID-DN-261125-501","patientName":"Trần Quốc Bảo","patientAge":"47","patientGender":"Nam","deviceModel":"Siemens Atellica CH","isCriticalPanic":false,"modelUsed":"gemini-3-flash-preview","recommendedDoctorId":"b0000000-0000-0000-0000-000000000104","doctorRecommendationReason":"TS. BS. Lê Thị Thu Hà công tác tại BV Đà Nẵng chuyên sâu Nội tiết - Đái tháo đường."}',
     CURRENT_TIMESTAMP - INTERVAL '8 days'),

    ('33000000-0000-0000-0000-000000000107', '22000000-0000-0000-0000-000000000107',
     'Tỷ lệ LH/FSH tăng (2.6), Testosterone toàn phần tăng nhẹ (2.4 nmol/L), Hemoglobin 112 g/L giảm nhẹ (thiếu máu nhẹ).',
     'Tỷ lệ nội tiết tố LH/FSH tăng gợi ý hội chứng buồng trứng đa nang (PCOS), đồng thời chỉ số huyết sắc tố giảm nhẹ cho thấy tình trạng thiếu máu nhẹ.',
     '[{"name":"LH / FSH Ratio","value":"2.6","unit":"ratio","referenceRange":"< 2.0","status":"ELEVATED","clinicalSignificance":"Đặc trưng thường gặp trong Hội chứng buồng trứng đa nang.","loincCode":"10501-5","bytReferenceRange":"< 2.0","scientificBasis":"Rotterdam PCOS Criteria"},{"name":"Hemoglobin (HGB)","value":"112","unit":"g/L","referenceRange":"120 - 155 g/L","status":"LOW","clinicalSignificance":"Thiếu máu mức độ nhẹ ở nữ giới.","loincCode":"718-7","bytReferenceRange":"120 - 155 g/L","scientificBasis":"QĐ 3280/QĐ-BYT, LOINC 718-7"}]',
     'obstetrics-gynecology', 'Obstetrics & Gynecology (Sản Phụ Khoa)',
     '["Tôi có cần làm thêm nghiệm pháp dung nạp đường huyết để tầm soát kháng insulin không?","Tôi nên bổ sung sắt dạng nào để không gây táo bón?"]',
     '{"hospitalName":"Bệnh viện Từ Dũ TP.HCM","departmentName":"Khoa Xét Nghiệm Nội Tiết","orderingDoctor":"PGS.TS. BS. Trịnh Hải Yến","testDate":"2026-11-24","sidCode":"SID-TD-261124-218","patientName":"Phạm Thị Hồng Nhung","patientAge":"33","patientGender":"Nữ","deviceModel":"Sysmex XN-1000 & Cobas e801","isCriticalPanic":false,"modelUsed":"gemini-3-flash-preview","recommendedDoctorId":"b0000000-0000-0000-0000-000000000017","doctorRecommendationReason":"PGS.TS. BS. Trịnh Hải Yến giàu kinh nghiệm điều trị nội tiết phụ khoa và PCOS."}',
     CURRENT_TIMESTAMP - INTERVAL '9 days'),

    ('33000000-0000-0000-0000-000000000108', '22000000-0000-0000-0000-000000000108',
     'TSH tăng cao (9.45 mIU/L) và FT4 giảm nhẹ (9.2 pmol/L), cho thấy liều hormone thay thế hiện tại chưa đủ bù cho tình trạng suy giáp.',
     'Hormone kích thích tuyến giáp TSH đang tăng cao trong khi hormone tuyến giáp tự do FT4 hơi thấp, nghĩa là cơ thể đang thiếu hụt hormone giáp và cần bác sĩ điều chỉnh liều thuốc.',
     '[{"name":"TSH","value":"9.45","unit":"mIU/L","referenceRange":"0.4 - 4.0 mIU/L","status":"ELEVATED","clinicalSignificance":"Suy giáp chưa được bù đủ liều Levothyroxine.","loincCode":"3016-3","bytReferenceRange":"0.27 - 4.2 mIU/L","scientificBasis":"ATA Guidelines, LOINC 3016-3"},{"name":"FT4","value":"9.2","unit":"pmol/L","referenceRange":"12.0 - 22.0 pmol/L","status":"LOW","clinicalSignificance":"Nồng độ Thyroxine tự do thấp hơn ngưỡng bình thường.","loincCode":"3024-7","bytReferenceRange":"12.0 - 22.0 pmol/L","scientificBasis":"LOINC 3024-7"}]',
     'endocrinology', 'Endocrinology (Nội tiết & Đái tháo đường)',
     '["Tôi uống Levothyroxine vào buổi sáng trước ăn bao lâu thì hấp thu tốt nhất?","Sau khi chỉnh liều thuốc bao lâu tôi cần xét nghiệm lại TSH?"]',
     '{"hospitalName":"Bệnh viện Nội Tiết Trung Ương","departmentName":"Khoa Xét Nghiệm Trung Tâm","orderingDoctor":"TS. BS. Đỗ Phương Lan","testDate":"2026-11-22","sidCode":"SID-NTTW-261122-607","patientName":"Hoàng Thị Kim Liên","patientAge":"67","patientGender":"Nữ","deviceModel":"Roche Cobas e601","isCriticalPanic":false,"modelUsed":"gemini-3-flash-preview","recommendedDoctorId":"b0000000-0000-0000-0000-000000000021","doctorRecommendationReason":"TS. BS. Đỗ Phương Lan chuyên điều trị suy giáp và bệnh lý tuyến giáp tại BV Nội Tiết TW."}',
     CURRENT_TIMESTAMP - INTERVAL '11 days'),

    ('33000000-0000-0000-0000-000000000109', '22000000-0000-0000-0000-000000000109',
     'Men gan AST 118 U/L và ALT 164 U/L tăng gấp 3-4 lần giới hạn trên; Bilirubin toàn phần 24 µmol/L; tải lượng HBV-DNA 4.2 x 10^5 IU/mL.',
     'Chỉ số men gan tăng cao rõ rệt kèm tải lượng virus viêm gan B hoạt động, cho thấy tế bào gan đang bị viêm và cần được bác sĩ chuyên khoa Gan mật đánh giá chỉ định kháng virus.',
     '[{"name":"ALT (GPT)","value":"164","unit":"U/L","referenceRange":"< 40 U/L","status":"ELEVATED","clinicalSignificance":"Tổn thương hủy hoại tế bào gan mức độ trung bình.","loincCode":"1742-6","bytReferenceRange":"< 40 U/L","scientificBasis":"QĐ 3310/QĐ-BYT, LOINC 1742-6"},{"name":"AST (GOT)","value":"118","unit":"U/L","referenceRange":"< 40 U/L","status":"ELEVATED","clinicalSignificance":"Men gan AST tăng kèm ALT.","loincCode":"1920-8","bytReferenceRange":"< 40 U/L","scientificBasis":"LOINC 1920-8"}]',
     'gastroenterology', 'Gastroenterology (Tiêu hóa - Gan mật)',
     '["Với men gan và tải lượng virus hiện tại, tôi đã cần uống thuốc kháng virus hàng ngày chưa?","Tôi có cần làm siêu âm đo độ đàn hồi gan FibroScan không?"]',
     '{"hospitalName":"BV Đa Khoa TW Cần Thơ","departmentName":"Khoa Vi Sinh & Sinh Hóa","orderingDoctor":"BS. CKII. Đặng Ngọc Sơn","testDate":"2026-11-21","sidCode":"SID-CT-261121-772","patientName":"Võ Đình Phúc","patientAge":"38","patientGender":"Nam","deviceModel":"Abbott Alinity c","isCriticalPanic":false,"modelUsed":"gemini-3-flash-preview","recommendedDoctorId":"b0000000-0000-0000-0000-000000000106","doctorRecommendationReason":"BS. CKII. Đặng Ngọc Sơn chuyên khoa Tiêu hóa - Gan mật tại BVĐK TW Cần Thơ."}',
     CURRENT_TIMESTAMP - INTERVAL '12 days'),

    ('33000000-0000-0000-0000-000000000110', '22000000-0000-0000-0000-000000000110',
     'Bạch cầu (WBC) tăng nhẹ 13.4 G/L, tỷ lệ Neutrophil 68%, CRP định lượng 22.5 mg/L gợi ý tình trạng viêm nhiễm cấp tính mức độ nhẹ.',
     'Chỉ số bạch cầu và protein phản ứng C (CRP) tăng nhẹ cho thấy cơ thể bé đang có phản ứng viêm cấp, thường gặp trong nhiễm khuẩn hô hấp hoặc tai mũi họng ở trẻ em.',
     '[{"name":"CRP (C-Reactive Protein)","value":"22.5","unit":"mg/L","referenceRange":"< 5.0 mg/L","status":"ELEVATED","clinicalSignificance":"Dấu ấn viêm cấp tăng mức độ nhẹ.","loincCode":"1988-5","bytReferenceRange":"< 5.0 mg/L","scientificBasis":"QĐ 3280/QĐ-BYT, LOINC 1988-5"},{"name":"WBC (Bạch cầu)","value":"13.4","unit":"G/L","referenceRange":"5.0 - 12.0 G/L","status":"ELEVATED","clinicalSignificance":"Tăng bạch cầu phản ứng viêm.","loincCode":"6690-2","bytReferenceRange":"5.0 - 12.0 G/L","scientificBasis":"LOINC 6690-2"}]',
     'pediatrics', 'Pediatrics (Nhi khoa)',
     '["Chỉ số CRP như vậy bé có cần dùng kháng sinh hay tiếp tục theo dõi tại nhà?","Làm sao nhận biết dấu hiệu mất nước ở trẻ 2 tuổi khi sốt?"]',
     '{"hospitalName":"Bệnh viện Nhi Đồng 1 TP.HCM","departmentName":"Khoa Huyết Học - Sinh Hóa","orderingDoctor":"BS. CKI. Nguyễn Thanh Tâm","testDate":"2026-11-18","sidCode":"SID-ND1-261118-115","patientName":"Bé Vũ Gia Bảo (Mẹ: Vũ Thị Cẩm Tú)","patientAge":"2","patientGender":"Nam","deviceModel":"Sysmex XN-2000","isCriticalPanic":false,"modelUsed":"gemini-3-flash-preview","recommendedDoctorId":"b0000000-0000-0000-0000-000000000016","doctorRecommendationReason":"BS. CKI. Nguyễn Thanh Tâm chuyên điều trị sốt và nhiễm khuẩn nhi tại BV Nhi Đồng 1."}',
     CURRENT_TIMESTAMP - INTERVAL '16 days'),

    ('33000000-0000-0000-0000-000000000111', '22000000-0000-0000-0000-000000000111',
     'IgE toàn phần huyết thanh tăng (312 IU/mL), bạch cầu ái toan (Eosinophil) 7.4%, gợi ý cơ địa dị ứng hoạt động.',
     'Nồng độ kháng thể dị ứng IgE và bạch cầu ái toan tăng cao xác nhận cơ thể đang có phản ứng dị ứng với tác nhân tiếp xúc.',
     '[{"name":"Total IgE","value":"312","unit":"IU/mL","referenceRange":"< 100 IU/mL","status":"ELEVATED","clinicalSignificance":"Tăng đáp ứng dị ứng type I.","loincCode":"19113-0","bytReferenceRange":"< 100 IU/mL","scientificBasis":"LOINC 19113-0"}]',
     'dermatology', 'Dermatology (Da liễu)',
     '["Tôi có nên làm test áp da (Patch test) để xác định chính xác chất gây dị ứng không?"]',
     '{"hospitalName":"BV Phong - Da Liễu TW Quy Hòa","departmentName":"Khoa Miễn Dịch - Dị Ứng","orderingDoctor":"ThS. BS. Nguyễn Thị Kim Oanh","testDate":"2026-11-26","sidCode":"SID-QH-261126-089","patientName":"Lê Thị Thu Trang","patientAge":"30","patientGender":"Nữ","deviceModel":"Phadia ImmunoCAP 250","isCriticalPanic":false,"modelUsed":"google/gemma-4-26b-a4b-it:free","recommendedDoctorId":"b0000000-0000-0000-0000-000000000102","doctorRecommendationReason":"ThS. BS. Nguyễn Thị Kim Oanh chuyên Da liễu tại Quy Hòa, TP. Quy Nhơn."}',
     CURRENT_TIMESTAMP - INTERVAL '7 days'),

    ('33000000-0000-0000-0000-000000000112', '22000000-0000-0000-0000-000000000112',
     'MRI cột sống thắt lưng: Thoát vị đĩa đệm L4-L5 thể trung tâm - lệch phải 5mm chèn ép nhẹ rễ L5 phải, không hẹp ống sống nặng.',
     'Phim chụp cộng hưởng từ cho thấy đĩa đệm ở đốt sống lưng L4-L5 bị lồi sang phải 5mm và chạm vào rễ dây thần kinh, giải thích cho cơn đau lan từ thắt lưng xuống chân.',
     '[{"name":"Thoát vị L4-L5","value":"5.0","unit":"mm","referenceRange":"Không chèn ép rễ","status":"ELEVATED","clinicalSignificance":"Chèn ép rễ thần kinh L5 bên phải mức độ nhẹ - trung bình.","loincCode":"24627-2","bytReferenceRange":"Bình thường","scientificBasis":"NASS Lumbar Disc Herniation Guideline"}]',
     'orthopedics', 'Orthopedics (Cơ Xương Khớp)',
     '["Trường hợp của tôi có thể điều trị bảo tồn bằng vật lý trị liệu mà không cần mổ không?","Những bài tập kéo giãn cột sống nào an toàn tại nhà?"]',
     '{"hospitalName":"Bệnh viện Hữu Nghị Việt Đức","departmentName":"Khoa Chẩn Đoán Hình Ảnh","orderingDoctor":"ThS. BS. Vũ Đức Toàn","testDate":"2026-11-23","sidCode":"SID-VD-261123-640","patientName":"Đặng Minh Khôi","patientAge":"37","patientGender":"Nam","deviceModel":"Siemens MAGNETOM Skyra 3.0T","isCriticalPanic":false,"modelUsed":"gemini-3-flash-preview","recommendedDoctorId":"b0000000-0000-0000-0000-000000000014","doctorRecommendationReason":"ThS. BS. Vũ Đức Toàn chuyên sâu cột sống và chấn thương chỉnh hình tại BV Việt Đức."}',
     CURRENT_TIMESTAMP - INTERVAL '10 days')
ON CONFLICT DO NOTHING;


-- ===================================================================
-- 7. SEED 86 DIVERSE APPOINTMENTS (ALL 22 VERIFIED DOCTORS, ALL STATUSES)
-- Uses deterministic rounded day+hour timestamps so unique active slot index never collides with V2.
-- ===================================================================
INSERT INTO appointments (
    id, appointment_code, patient_id, doctor_id,
    scheduled_start, scheduled_end, status, consultation_type, meeting_room_code, meeting_url,
    payment_status, fee_amount, queue_number, clinic_room, chief_complaint, vital_signs_json,
    icd_code, icd_version, icd10_name, prescription_json, treatment_plan, follow_up_date,
    consultation_notes, medical_document_id, triage_session_id, checked_in_at,
    cancellation_reason, refund_amount, refund_percentage, refunded_at, refund_policy_note,
    created_at, updated_at, version
) VALUES
-- -------------------------------------------------------------------
-- A. COMPLETED APPOINTMENTS (71 NEW -> Covers ALL 22 Verified Doctors)
-- -------------------------------------------------------------------
-- Doctor 10 (GS An - Tim mạch): +4 completed (1 ONLINE, 3 IN_PERSON)
    ('e0000000-0000-0000-0000-000000000101', 'AP-20261110-AN01',
     'b0000000-0000-0000-0000-000000000032', 'b0000000-0000-0000-0000-000000000010',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '25 days' + INTERVAL '8 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '25 days' + INTERVAL '8 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 450000.00, 'STT 01', 'Phòng Khám 204 - Khoa Can Thiệp Tim Mạch',
     'Tức ngực nhẹ khi đi bộ nhanh, kiểm tra huyết áp định kỳ',
     '{"bloodPressure":"138/86","heartRate":76,"temperature":36.6,"respiratoryRate":18,"height":168,"weight":64,"bmi":22.7,"spO2":98}',
     'I10', 'ICD-10', 'Tăng huyết áp nguyên phát (Essential hypertension)',
     '[{"drugName":"Coversyl 5mg","activeIngredient":"Perindopril","dosage":"Uống 1 viên buổi sáng trước ăn","quantity":30,"unit":"viên","days":30}]',
     'Giảm muối dưới 5g/ngày, đo huyết áp mỗi sáng và ghi nhật ký.', CURRENT_DATE + 5,
     'Tim đều, T1 T2 rõ, không có âm thổi bệnh lý. Huyết áp cần theo dõi sát.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '25 days' + INTERVAL '7 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '25 days', CURRENT_TIMESTAMP - INTERVAL '25 days', 0),

    ('e0000000-0000-0000-0000-000000000102', 'AP-20261115-AN02',
     'b0000000-0000-0000-0000-000000000201', 'b0000000-0000-0000-0000-000000000010',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '20 days' + INTERVAL '9 hours 30 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '20 days' + INTERVAL '10 hours',
     'COMPLETED', 'ONLINE', 'ROOM-20261115-AN0002', '/consultation/e0000000-0000-0000-0000-000000000102',
     'PAID', 450000.00, 'STT 04', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261115-AN0002',
     'Tư vấn kết quả rối loạn mỡ máu và chỉnh thuốc huyết áp từ xa',
     '{"bloodPressure":"132/82","heartRate":74,"temperature":36.7,"respiratoryRate":17,"height":166,"weight":67,"bmi":24.3,"spO2":98}',
     'E78.5', 'ICD-10', 'Rối loạn lipid máu, không xác định',
     '[{"drugName":"Crestor 10mg","activeIngredient":"Rosuvastatin","dosage":"Uống 1 viên buổi tối","quantity":30,"unit":"viên","days":30},{"drugName":"Twynsta 40/5mg","activeIngredient":"Telmisartan/Amlodipine","dosage":"Uống 1 viên buổi sáng","quantity":30,"unit":"viên","days":30}]',
     'Thay đổi thuốc huyết áp sang nhóm chẹn thụ thể để tránh ho khan. Xét nghiệm lại mỡ máu sau 3 tháng.', CURRENT_DATE + 30,
     'Tư vấn Telehealth rõ ràng, bệnh nhân tuân thủ tốt.', '22000000-0000-0000-0000-000000000101', '11000000-0000-0000-0000-000000000101',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '20 days' + INTERVAL '9 hours 25 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '20 days', CURRENT_TIMESTAMP - INTERVAL '20 days', 0),

    ('e0000000-0000-0000-0000-000000000103', 'AP-20261120-AN03',
     'b0000000-0000-0000-0000-000000000203', 'b0000000-0000-0000-0000-000000000010',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '15 days' + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '15 days' + INTERVAL '14 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 450000.00, 'STT 09', 'Phòng Khám 204 - Khoa Can Thiệp Tim Mạch',
     'Hồi hộp đánh trống ngực sau uống cà phê và thức khuya',
     '{"bloodPressure":"126/80","heartRate":94,"temperature":36.6,"respiratoryRate":18,"height":171,"weight":72,"bmi":24.6,"spO2":99}',
     'I49.9', 'ICD-10', 'Loạn nhịp tim, không xác định',
     '[{"drugName":"Concor Cor 2.5mg","activeIngredient":"Bisoprolol","dosage":"Uống 1/2 viên buổi sáng","quantity":15,"unit":"viên","days":30}]',
     'Ngưng caffeine, ngủ đủ 7 giờ/đêm, đeo Holter ECG 24h nếu tái diễn.', CURRENT_DATE + 14,
     'ECG ghi nhận ngoại tâm thu nhĩ thưa lành tính, chưa có dấu hiệu thiếu máu cơ tim.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '15 days' + INTERVAL '13 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '15 days', CURRENT_TIMESTAMP - INTERVAL '15 days', 0),

    ('e0000000-0000-0000-0000-000000000104', 'AP-20261128-AN04',
     'b0000000-0000-0000-0000-000000000206', 'b0000000-0000-0000-0000-000000000010',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '7 days' + INTERVAL '10 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '7 days' + INTERVAL '10 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 450000.00, 'STT 05', 'Phòng Khám 204 - Khoa Can Thiệp Tim Mạch',
     'Kiểm tra huyết áp và nhịp tim chậm ở người cao tuổi',
     '{"bloodPressure":"130/78","heartRate":64,"temperature":36.5,"respiratoryRate":17,"height":156,"weight":55,"bmi":22.6,"spO2":98}',
     'I10', 'ICD-10', 'Tăng huyết áp nguyên phát',
     '[{"drugName":"Amlor 5mg","activeIngredient":"Amlodipine","dosage":"Uống 1 viên buổi sáng","quantity":30,"unit":"viên","days":30}]',
     'Tiếp tục phối hợp chỉnh liều tuyến giáp tại chuyên khoa Nội tiết.', CURRENT_DATE + 21,
     'Nhịp xoang ổn định 64 l/p, không block nhĩ thất.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '7 days' + INTERVAL '9 hours 45 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '7 days', CURRENT_TIMESTAMP - INTERVAL '7 days', 0),

-- Doctor 11 (PGS Hương - Hô hấp): +3 completed
    ('e0000000-0000-0000-0000-000000000105', 'AP-20261112-HU01',
     'b0000000-0000-0000-0000-000000000035', 'b0000000-0000-0000-0000-000000000011',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '23 days' + INTERVAL '8 hours 30 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '23 days' + INTERVAL '9 hours',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 400000.00, 'STT 02', 'Phòng Khám 108 - Trung Tâm Hô Hấp Quốc Gia',
     'Ho kéo dài 3 tuần sau cảm cúm, đờm trắng trong',
     '{"bloodPressure":"114/72","heartRate":78,"temperature":36.7,"respiratoryRate":18,"height":160,"weight":52,"bmi":20.3,"spO2":98}',
     'J20.9', 'ICD-10', 'Viêm phế quản cấp, không xác định',
     '[{"drugName":"Acc 200mg","activeIngredient":"Acetylcysteine","dosage":"Hòa 1 gói uống sáng chiều sau ăn","quantity":20,"unit":"gói","days":10}]',
     'Uống nhiều nước ấm, giữ ấm đường thở, tránh máy lạnh quá sâu.', CURRENT_DATE + 10,
     'Phổi thông khí đều hai bên, X-quang ngực thẳng bình thường.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '23 days' + INTERVAL '8 hours 20 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '23 days', CURRENT_TIMESTAMP - INTERVAL '23 days', 0),

    ('e0000000-0000-0000-0000-000000000106', 'AP-20261119-HU02',
     'b0000000-0000-0000-0000-000000000205', 'b0000000-0000-0000-0000-000000000011',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '16 days' + INTERVAL '14 hours 30 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '16 days' + INTERVAL '15 hours',
     'COMPLETED', 'ONLINE', 'ROOM-20261119-HU0002', '/consultation/e0000000-0000-0000-0000-000000000106',
     'PAID', 400000.00, 'STT 07', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261119-HU0002',
     'Tức ngực nhẹ khi hít sâu và ho khan khi tiếp xúc bụi mịn Hà Nội',
     '{"bloodPressure":"120/78","heartRate":76,"temperature":36.6,"respiratoryRate":18,"height":173,"weight":69,"bmi":23.1,"spO2":98}',
     'J30.4', 'ICD-10', 'Viêm mũi phế quản dị ứng',
     '[{"drugName":"Telfast HD 180mg","activeIngredient":"Fexofenadine","dosage":"Uống 1 viên buổi sáng","quantity":14,"unit":"viên","days":14}]',
     'Đeo khẩu trang N95 khi ra đường, dùng máy lọc không khí phòng ngủ.', CURRENT_DATE + 14,
     'Tư vấn Telehealth hiệu quả, hướng dẫn vệ sinh mũi họng.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '16 days' + INTERVAL '14 hours 25 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '16 days', CURRENT_TIMESTAMP - INTERVAL '16 days', 0),

    ('e0000000-0000-0000-0000-000000000107', 'AP-20261129-HU03',
     'b0000000-0000-0000-0000-000000000032', 'b0000000-0000-0000-0000-000000000011',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '6 days' + INTERVAL '9 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '6 days' + INTERVAL '9 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 400000.00, 'STT 03', 'Phòng Khám 108 - Trung Tâm Hô Hấp Quốc Gia',
     'Tái khám đánh giá kiểm soát hen phế quản và xem kết quả hô hấp ký',
     '{"bloodPressure":"126/78","heartRate":78,"temperature":36.6,"respiratoryRate":18,"height":168,"weight":64,"bmi":22.7,"spO2":98}',
     'J45.9', 'ICD-10', 'Hen suyễn kiểm soát một phần',
     '[{"drugName":"Symbicort 160/4.5mcg","activeIngredient":"Budesonide/Formoterol","dosage":"Hít 1 nhát sáng, 1 nhát tối","quantity":1,"unit":"bình","days":30}]',
     'Duy trì liều kiểm soát, tái khám sau 1 tháng.', CURRENT_DATE + 24,
     'Cải thiện rõ triệu chứng đêm, SpO2 ổn định 98%.', '22000000-0000-0000-0000-000000000102', '11000000-0000-0000-0000-000000000102',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '6 days' + INTERVAL '8 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '6 days', CURRENT_TIMESTAMP - INTERVAL '6 days', 0),

-- Doctor 12 (BS Tuấn - Tiêu hóa): +3 completed
    ('e0000000-0000-0000-0000-000000000108', 'AP-20261114-TU01',
     'b0000000-0000-0000-0000-000000000031', 'b0000000-0000-0000-0000-000000000012',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '21 days' + INTERVAL '10 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '21 days' + INTERVAL '10 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 350000.00, 'STT 06', 'Phòng Khám 312 - Khoa Nội Tiêu Hóa',
     'Đầy hơi chướng bụng sau ăn nhiều dầu mỡ, đi tiêu phân lỏng nhẹ',
     '{"bloodPressure":"124/78","heartRate":75,"temperature":36.7,"respiratoryRate":18,"height":165,"weight":58,"bmi":21.3,"spO2":99}',
     'K58.9', 'ICD-10', 'Hội chứng ruột kích thích (IBS)',
     '[{"drugName":"Duspatalin 200mg","activeIngredient":"Mebeverine","dosage":"Uống 1 viên x 2 lần/ngày trước ăn 20 phút","quantity":28,"unit":"viên","days":14}]',
     'Hạn chế thực phẩm nhiều FODMAP, ăn chín uống sôi.', CURRENT_DATE + 14,
     'Bụng mềm, không có điểm đau khu trú, siêu âm gan mật bình thường.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '21 days' + INTERVAL '9 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '21 days', CURRENT_TIMESTAMP - INTERVAL '21 days', 0),

    ('e0000000-0000-0000-0000-000000000109', 'AP-20261122-TU02',
     'b0000000-0000-0000-0000-000000000034', 'b0000000-0000-0000-0000-000000000012',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '13 days' + INTERVAL '15 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '13 days' + INTERVAL '15 hours 30 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261122-TU0002', '/consultation/e0000000-0000-0000-0000-000000000109',
     'PAID', 350000.00, 'STT 10', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261122-TU0002',
     'Đau âm ỉ vùng thượng vị khi đói, nghi ngờ tái phát viêm loét dạ dày',
     '{"bloodPressure":"128/80","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":172,"weight":73,"bmi":24.7,"spO2":98}',
     'K29.7', 'ICD-10', 'Viêm dạ dày, không xác định',
     '[{"drugName":"Pariet 20mg","activeIngredient":"Rabeprazole","dosage":"Uống 1 viên sáng trước ăn 30 phút","quantity":28,"unit":"viên","days":28}]',
     'Tránh thức khuya, bỏ rượu bia và tái khám nếu đau tăng hoặc đi ngoài phân đen.', CURRENT_DATE + 21,
     'Đã tư vấn chế độ bảo vệ niêm mạc dạ dày qua Telehealth.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '13 days' + INTERVAL '14 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '13 days', CURRENT_TIMESTAMP - INTERVAL '13 days', 0),

    ('e0000000-0000-0000-0000-000000000110', 'AP-20261130-TU03',
     'b0000000-0000-0000-0000-000000000033', 'b0000000-0000-0000-0000-000000000012',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '5 days' + INTERVAL '8 hours 30 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '5 days' + INTERVAL '9 hours',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 350000.00, 'STT 02', 'Phòng Khám 312 - Khoa Nội Tiêu Hóa',
     'Đọc kết quả nội soi dạ dày & Clo-test H. pylori',
     '{"bloodPressure":"112/72","heartRate":70,"temperature":36.6,"respiratoryRate":17,"height":158,"weight":48,"bmi":19.2,"spO2":99}',
     'K21.0', 'ICD-10', 'Trào ngược dạ dày - thực quản có viêm thực quản',
     '[{"drugName":"Nexium 40mg","activeIngredient":"Esomeprazole","dosage":"Uống 1 viên sáng trước ăn 30 phút","quantity":28,"unit":"viên","days":28}]',
     'Duy trì điều trị PPI đủ 8 tuần, kê cao đầu giường 15cm.', CURRENT_DATE + 28,
     'Clo-test âm tính, giải thích rõ lộ trình giảm liều PPI.', '22000000-0000-0000-0000-000000000103', '11000000-0000-0000-0000-000000000103',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '5 days' + INTERVAL '8 hours 20 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '5 days', 0),

-- Doctor 13 (TS Thảo - Da liễu): 4 completed
    ('e0000000-0000-0000-0000-000000000111', 'AP-20261111-TH01',
     'b0000000-0000-0000-0000-000000000035', 'b0000000-0000-0000-0000-000000000013',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '24 days' + INTERVAL '9 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '24 days' + INTERVAL '9 hours 20 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 350000.00, 'STT 03', 'Phòng Khám 102 - Khoa Laser & Thẩm Mỹ Da',
     'Khô da, ngứa đỏ vùng khuỷu tay và cổ vào mùa hanh khô',
     '{"bloodPressure":"114/72","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":160,"weight":52,"bmi":20.3,"spO2":99}',
     'L20.9', 'ICD-10', 'Viêm da cơ địa dị ứng',
     '[{"drugName":"Eumovate Cream","activeIngredient":"Clobetasone butyrate","dosage":"Thoa lớp mỏng vùng sang thương ngày 2 lần trong 7 ngày","quantity":1,"unit":"tuýp","days":7}]',
     'Dưỡng ẩm Ceramide ngay sau tắm 3 phút, tránh tắm nước quá nóng.', CURRENT_DATE + 14,
     'Mảng hồng ban khô bong vảy nhẹ nếp gấp khuỷu, không bội nhiễm.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '24 days' + INTERVAL '8 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '24 days', CURRENT_TIMESTAMP - INTERVAL '24 days', 0),

    ('e0000000-0000-0000-0000-000000000112', 'AP-20261117-TH02',
     'b0000000-0000-0000-0000-000000000208', 'b0000000-0000-0000-0000-000000000013',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '18 days' + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '18 days' + INTERVAL '14 hours 20 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261117-TH0002', '/consultation/e0000000-0000-0000-0000-000000000112',
     'PAID', 350000.00, 'STT 05', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261117-TH0002',
     'Mụn trứng cá viêm vùng cằm và trán kéo dài 4 tháng',
     '{"bloodPressure":"110/70","heartRate":72,"temperature":36.5,"respiratoryRate":17,"height":161,"weight":50,"bmi":19.3,"spO2":99}',
     'L70.0', 'ICD-10', 'Mụn trứng cá thông thường',
     '[{"drugName":"Epiduo Gel","activeIngredient":"Adapalene/Benzoyl peroxide","dosage":"Chấm điểm mụn buổi tối cách ngày tuần đầu","quantity":1,"unit":"tuýp","days":30}]',
     'Dùng kem chống nắng phổ rộng mỗi sáng, không tự ý nặn mụn viêm.', CURRENT_DATE + 30,
     'Đã xem ảnh tổn thương da qua phòng khám trực tuyến và kê đơn bôi.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '18 days' + INTERVAL '13 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '18 days', CURRENT_TIMESTAMP - INTERVAL '18 days', 0),

    ('e0000000-0000-0000-0000-000000000113', 'AP-20261124-TH03',
     'b0000000-0000-0000-0000-000000000204', 'b0000000-0000-0000-0000-000000000013',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '10 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '10 hours 20 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 350000.00, 'STT 04', 'Phòng Khám 102 - Khoa Laser & Thẩm Mỹ Da',
     'Rụng tóc nhiều sau rối loạn nội tiết và ngứa da đầu',
     '{"bloodPressure":"112/72","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":162,"weight":54,"bmi":20.6,"spO2":99}',
     'L65.9', 'ICD-10', 'Rụng tóc không sẹo, không xác định',
     '[{"drugName":"Minoxidil 2% Solution","activeIngredient":"Minoxidil","dosage":"Xịt 1ml vùng da đầu ngày 2 lần","quantity":1,"unit":"chai","days":30}]',
     'Bổ sung sắt, kẽm theo xét nghiệm và tái khám sau 6 tuần.', CURRENT_DATE + 42,
     'Test kéo tóc dương tính nhẹ, không sẹo da đầu.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '9 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '11 days', CURRENT_TIMESTAMP - INTERVAL '11 days', 0),

    ('e0000000-0000-0000-0000-000000000114', 'AP-20261201-TH04',
     'b0000000-0000-0000-0000-000000000033', 'b0000000-0000-0000-0000-000000000013',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '15 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '15 hours 20 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261201-TH0004', '/consultation/e0000000-0000-0000-0000-000000000114',
     'PAID', 350000.00, 'STT 08', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261201-TH0004',
     'Mày đay nổi sẩn ngứa về chiều tối trong 5 ngày qua',
     '{"bloodPressure":"114/74","heartRate":72,"temperature":36.6,"respiratoryRate":17,"height":158,"weight":48,"bmi":19.2,"spO2":99}',
     'L50.0', 'ICD-10', 'Mày đay dị ứng',
     '[{"drugName":"Xyzal 5mg","activeIngredient":"Levocetirizine","dosage":"Uống 1 viên buổi tối","quantity":14,"unit":"viên","days":14}]',
     'Ghi chú thực phẩm nghi ngờ khởi phát và theo dõi đáp ứng thuốc kháng histamin.', CURRENT_DATE + 14,
     'Mày đay cấp không phù mạch, đáp ứng tốt thuốc thế hệ 2.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '14 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '4 days', 0),

-- Doctor 14 (ThS Toàn - Cơ Xương Khớp): 3 completed
    ('e0000000-0000-0000-0000-000000000115', 'AP-20261113-TO01',
     'b0000000-0000-0000-0000-000000000205', 'b0000000-0000-0000-0000-000000000014',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '22 days' + INTERVAL '8 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '22 days' + INTERVAL '8 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 300000.00, 'STT 01', 'Phòng Khám 305 - Khoa Phẫu Thuật Khớp & Thể Thao',
     'Đau lưng lan xuống chân phải sau khi bê đồ nặng, xem MRI cột sống',
     '{"bloodPressure":"122/78","heartRate":76,"temperature":36.7,"respiratoryRate":18,"height":173,"weight":69,"bmi":23.1,"spO2":98}',
     'M51.1', 'ICD-10', 'Thoát vị đĩa đệm thắt lưng có bệnh lý rễ thần kinh',
     '[{"drugName":"Celebrex 200mg","activeIngredient":"Celecoxib","dosage":"Uống 1 viên buổi sáng sau ăn","quantity":14,"unit":"viên","days":14},{"drugName":"Myonal 50mg","activeIngredient":"Eperisone","dosage":"Uống 1 viên x 3 lần/ngày sau ăn","quantity":42,"unit":"viên","days":14}]',
     'Tập vật lý trị liệu kéo giãn cột sống 3 buổi/tuần, tránh ngồi liên tục quá 45 phút.', CURRENT_DATE + 14,
     'Nghiệm pháp Lasègue chân phải dương tính ở 50 độ, sức cơ chi dưới 5/5. Chỉ định điều trị bảo tồn.', '22000000-0000-0000-0000-000000000112', '11000000-0000-0000-0000-000000000205',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '22 days' + INTERVAL '7 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '22 days', CURRENT_TIMESTAMP - INTERVAL '22 days', 0),

    ('e0000000-0000-0000-0000-000000000116', 'AP-20261121-TO02',
     'b0000000-0000-0000-0000-000000000201', 'b0000000-0000-0000-0000-000000000014',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '14 days' + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '14 days' + INTERVAL '14 hours 30 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261121-TO0002', '/consultation/e0000000-0000-0000-0000-000000000116',
     'PAID', 300000.00, 'STT 06', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261121-TO0002',
     'Đau mỏi vai gáy lan lên chẩm khi quay cổ',
     '{"bloodPressure":"132/82","heartRate":72,"temperature":36.6,"respiratoryRate":17,"height":166,"weight":67,"bmi":24.3,"spO2":98}',
     'M47.8', 'ICD-10', 'Thoái hóa cột sống cổ',
     '[{"drugName":"Arcoxia 60mg","activeIngredient":"Etoricoxib","dosage":"Uống 1 viên buổi sáng sau ăn","quantity":10,"unit":"viên","days":10}]',
     'Chườm ấm vùng cổ vai gáy 15 phút mỗi tối, điều chỉnh gối ngủ.', CURRENT_DATE + 15,
     'Hạn chế vận động xoay cổ quá mức, hướng dẫn bài tập cơ cổ qua video.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '14 days' + INTERVAL '13 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '14 days', CURRENT_TIMESTAMP - INTERVAL '14 days', 0),

    ('e0000000-0000-0000-0000-000000000117', 'AP-20261128-TO03',
     'b0000000-0000-0000-0000-000000000034', 'b0000000-0000-0000-0000-000000000014',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '7 days' + INTERVAL '9 hours 30 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '7 days' + INTERVAL '10 hours',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 300000.00, 'STT 04', 'Phòng Khám 305 - Khoa Phẫu Thuật Khớp & Thể Thao',
     'Đau sưng nhẹ khớp bàn ngón chân cái bên phải buổi sáng',
     '{"bloodPressure":"130/82","heartRate":75,"temperature":36.7,"respiratoryRate":18,"height":172,"weight":73,"bmi":24.7,"spO2":98}',
     'M10.9', 'ICD-10', 'Bệnh Gout, không xác định',
     '[{"drugName":"Colchicine 1mg","activeIngredient":"Colchicine","dosage":"Uống 1 viên ngày đầu, sau đó 1/2 viên x 2 lần/ngày","quantity":10,"unit":"viên","days":7}]',
     'Kê cao chân khi nghỉ, duy trì thuốc hạ acid uric đúng phác đồ.', CURRENT_DATE + 14,
     'Khớp bàn ngón I phải sưng nhẹ, ấm, giới hạn gấp duỗi do cơn Gout bán cấp.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '7 days' + INTERVAL '9 hours 20 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '7 days', CURRENT_TIMESTAMP - INTERVAL '7 days', 0),

-- Doctor 15 (TS Đức - Thận Tiết Niệu): +2 completed (plus existing e0000000-...-0004 = 3 total)
    ('e0000000-0000-0000-0000-000000000118', 'AP-20261116-DU01',
     'b0000000-0000-0000-0000-000000000031', 'b0000000-0000-0000-0000-000000000015',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '19 days' + INTERVAL '10 hours 30 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '19 days' + INTERVAL '11 hours',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 380000.00, 'STT 07', 'Phòng Khám 405 - Khoa Niệu & Ghép Thận',
     'Tiểu rắt nhiều lần trong ngày, đau tức nhẹ vùng hạ vị 3 ngày',
     '{"bloodPressure":"126/80","heartRate":76,"temperature":36.9,"respiratoryRate":18,"height":165,"weight":58,"bmi":21.3,"spO2":98}',
     'N30.0', 'ICD-10', 'Viêm bàng quang cấp',
     '[{"drugName":"Monurol 3g","activeIngredient":"Fosfomycin trometamol","dosage":"Pha 1 gói uống liều duy nhất buổi tối trước ngủ","quantity":1,"unit":"gói","days":1}]',
     'Uống nhiều nước, không nhịn tiểu, vệ sinh đúng cách.', CURRENT_DATE + 7,
     'Tổng phân tích nước tiểu có Bạch cầu (+++), Nitrit (+). Lưu ý bệnh nhân dị ứng Beta-lactam nên chọn Fosfomycin.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '19 days' + INTERVAL '10 hours 20 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '19 days', CURRENT_TIMESTAMP - INTERVAL '19 days', 0),

    ('e0000000-0000-0000-0000-000000000119', 'AP-20261126-DU02',
     'b0000000-0000-0000-0000-000000000203', 'b0000000-0000-0000-0000-000000000015',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '9 days' + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '9 days' + INTERVAL '14 hours 30 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261126-DU0002', '/consultation/e0000000-0000-0000-0000-000000000119',
     'PAID', 380000.00, 'STT 04', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261126-DU0002',
     'Tư vấn tầm soát biến chứng thận do tiền đái tháo đường và sỏi thận nhỏ',
     '{"bloodPressure":"128/80","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":171,"weight":72,"bmi":24.6,"spO2":98}',
     'N20.0', 'ICD-10', 'Sỏi thận nhỏ không triệu chứng',
     '[{"drugName":"Kim Tiền Thảo OPC","activeIngredient":"Desmodium styracifolium","dosage":"Uống 3 viên x 3 lần/ngày sau ăn","quantity":60,"unit":"viên","days":10}]',
     'Xét nghiệm tỷ lệ Albumin/Creatinine niệu (ACR) mỗi 6 tháng.', CURRENT_DATE + 30,
     'Chức năng thận tốt, hướng dẫn phòng ngừa sỏi tái phát.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '9 days' + INTERVAL '13 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '9 days', CURRENT_TIMESTAMP - INTERVAL '9 days', 0),

-- Doctor 16 (BS Tâm - Nhi khoa): 4 completed
    ('e0000000-0000-0000-0000-000000000120', 'AP-20261110-TA01',
     'b0000000-0000-0000-0000-000000000035', 'b0000000-0000-0000-0000-000000000016',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '25 days' + INTERVAL '8 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '25 days' + INTERVAL '8 hours 20 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 250000.00, 'STT 01', 'Phòng Khám 201 - Khoa Nhi Tổng Quát',
     'Bé 2 tuổi sốt 39.2 độ, sổ mũi trong và ho húng hắng',
     '{"bloodPressure":"90/60","heartRate":118,"temperature":38.6,"respiratoryRate":28,"height":88,"weight":12.5,"bmi":16.1,"spO2":98}',
     'J06.9', 'ICD-10', 'Nhiễm khuẩn hô hấp trên cấp tính ở trẻ em',
     '[{"drugName":"Hapacol 150mg gói","activeIngredient":"Paracetamol","dosage":"Uống 1 gói mỗi 4-6 giờ khi sốt >= 38.5 độ","quantity":10,"unit":"gói","days":3}]',
     'Rửa mũi nước muối sinh lý trước ăn, cho bé bú/uống nhiều nước.', CURRENT_DATE + 3,
     'Họng đỏ nhẹ, không chấm xuất huyết, phổi trong, CRP tăng nhẹ.', '22000000-0000-0000-0000-000000000110', '11000000-0000-0000-0000-000000000210',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '25 days' + INTERVAL '7 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '25 days', CURRENT_TIMESTAMP - INTERVAL '25 days', 0),

    ('e0000000-0000-0000-0000-000000000121', 'AP-20261118-TA02',
     'b0000000-0000-0000-0000-000000000204', 'b0000000-0000-0000-0000-000000000016',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '17 days' + INTERVAL '9 hours 40 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '17 days' + INTERVAL '10 hours',
     'COMPLETED', 'ONLINE', 'ROOM-20261118-TA0002', '/consultation/e0000000-0000-0000-0000-000000000121',
     'PAID', 250000.00, 'STT 05', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261118-TA0002',
     'Tư vấn dinh dưỡng tăng cân và bổ sung Vitamin D3 cho bé 14 tháng tuổi',
     '{"bloodPressure":"88/58","heartRate":110,"temperature":36.7,"respiratoryRate":26,"height":77,"weight":9.4,"bmi":15.9,"spO2":99}',
     'R62.8', 'ICD-10', 'Chậm tăng trưởng cân nặng nhẹ ở trẻ nhỏ',
     '[{"drugName":"Lineabon D3+K2","activeIngredient":"Cholecalciferol + MK7","dosage":"Uống 6 giọt mỗi sáng","quantity":1,"unit":"lọ","days":30}]',
     'Tăng cường 3 bữa cháo đặc đầy đủ 4 nhóm chất, thêm dầu ăn dinh dưỡng.', CURRENT_DATE + 30,
     'Phát triển vận động bình thường, tư vấn thực đơn theo tuần cho mẹ.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '17 days' + INTERVAL '9 hours 35 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '17 days', CURRENT_TIMESTAMP - INTERVAL '17 days', 0),

    ('e0000000-0000-0000-0000-000000000122', 'AP-20261125-TA03',
     'b0000000-0000-0000-0000-000000000202', 'b0000000-0000-0000-0000-000000000016',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '10 days' + INTERVAL '14 hours 20 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '10 days' + INTERVAL '14 hours 40 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 250000.00, 'STT 09', 'Phòng Khám 201 - Khoa Nhi Tổng Quát',
     'Bé nổi ban đỏ nhẹ sau khi hết sốt 3 ngày (nghi sốt phát ban)',
     '{"bloodPressure":"92/60","heartRate":108,"temperature":36.8,"respiratoryRate":24,"height":92,"weight":13.6,"bmi":16.1,"spO2":99}',
     'B08.2', 'ICD-10', 'Ngoại ban đột ngột (Roseola infantum)',
     '[{"drugName":"Cetirizine Sirô","activeIngredient":"Cetirizine","dosage":"Uống 2.5ml buổi tối nếu bé ngứa","quantity":1,"unit":"chai","days":5}]',
     'Ban lành tính sẽ tự lặn sau 2-3 ngày, giữ vệ sinh da thoáng mát.', CURRENT_DATE + 7,
     'Bé tỉnh táo, chơi ngoan, ban hồng mịn lan từ thân mình, không dấu hiệu xuất huyết.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '10 days' + INTERVAL '14 hours 10 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '10 days', 0),

    ('e0000000-0000-0000-0000-000000000123', 'AP-20261201-TA04',
     'b0000000-0000-0000-0000-000000000031', 'b0000000-0000-0000-0000-000000000016',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '10 hours 20 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '10 hours 40 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261201-TA0004', '/consultation/e0000000-0000-0000-0000-000000000123',
     'PAID', 250000.00, 'STT 06', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261201-TA0004',
     'Tư vấn lịch tiêm chủng nhắc lại cho cháu 5 tuổi',
     '{"bloodPressure":"95/62","heartRate":98,"temperature":36.7,"respiratoryRate":22,"height":109,"weight":18.5,"bmi":15.6,"spO2":99}',
     'Z23', 'ICD-10', 'Tư vấn tiêm chủng phòng bệnh cho trẻ',
     '[]',
     'Tiêm nhắc mũi 4 trong 1 (Bạch hầu - Ho gà - Uốn ván - Bại liệt) và Sởi-Quai bị-Rubella.', CURRENT_DATE + 14,
     'Đã lập lịch tiêm chủng chuẩn Bộ Y Tế cho gia đình.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '10 hours 15 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '4 days', 0),

-- Doctor 17 (PGS Yến - Sản Phụ Khoa): 4 completed
    ('e0000000-0000-0000-0000-000000000124', 'AP-20261112-YE01',
     'b0000000-0000-0000-0000-000000000204', 'b0000000-0000-0000-0000-000000000017',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '23 days' + INTERVAL '9 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '23 days' + INTERVAL '9 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 450000.00, 'STT 02', 'Phòng Khám 208 - Khoa Sản Phụ Khoa',
     'Khám rối loạn kinh nguyệt và đọc xét nghiệm nội tiết PCOS',
     '{"bloodPressure":"112/72","heartRate":76,"temperature":36.6,"respiratoryRate":17,"height":162,"weight":54,"bmi":20.6,"spO2":99}',
     'E28.2', 'ICD-10', 'Hội chứng buồng trứng đa nang (PCOS)',
     '[{"drugName":"Diane-35","activeIngredient":"Cyproterone/Ethinylestradiol","dosage":"Uống 1 viên/ngày trong 21 ngày theo hướng dẫn","quantity":21,"unit":"viên","days":21},{"drugName":"Ferrovit","activeIngredient":"Sắt fumarate/Acid folic","dosage":"Uống 1 viên buổi trưa sau ăn","quantity":30,"unit":"viên","days":30}]',
     'Giảm tinh bột nhanh, tập cardio nhẹ 30 phút/ngày, tái khám sau 1 chu kỳ.', CURRENT_DATE + 28,
     'Siêu âm đầu dò ghi nhận hình ảnh buồng trứng đa nang hai bên, nội mạc tử cung 7mm.', '22000000-0000-0000-0000-000000000107', '11000000-0000-0000-0000-000000000204',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '23 days' + INTERVAL '8 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '23 days', CURRENT_TIMESTAMP - INTERVAL '23 days', 0),

    ('e0000000-0000-0000-0000-000000000125', 'AP-20261119-YE02',
     'b0000000-0000-0000-0000-000000000202', 'b0000000-0000-0000-0000-000000000017',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '16 days' + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '16 days' + INTERVAL '14 hours 30 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261119-YE0002', '/consultation/e0000000-0000-0000-0000-000000000125',
     'PAID', 450000.00, 'STT 07', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261119-YE0002',
     'Tư vấn khám tiền mang thai và bổ sung acid folic',
     '{"bloodPressure":"110/70","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":160,"weight":51,"bmi":19.9,"spO2":99}',
     'Z31.6', 'ICD-10', 'Tư vấn sức khỏe tiền mang thai',
     '[{"drugName":"Elevit","activeIngredient":"Multivitamin + Acid Folic 800mcg","dosage":"Uống 1 viên buổi sáng sau ăn","quantity":30,"unit":"viên","days":30}]',
     'Tiêm phòng Rubella, Thủy đậu, Cúm trước khi có thai ít nhất 1-3 tháng.', CURRENT_DATE + 30,
     'Đã tư vấn đầy đủ xét nghiệm sàng lọc tiền hôn nhân cho hai vợ chồng.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '16 days' + INTERVAL '13 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '16 days', CURRENT_TIMESTAMP - INTERVAL '16 days', 0),

    ('e0000000-0000-0000-0000-000000000126', 'AP-20261124-YE03',
     'b0000000-0000-0000-0000-000000000031', 'b0000000-0000-0000-0000-000000000017',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '10 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '10 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 450000.00, 'STT 05', 'Phòng Khám 208 - Khoa Sản Phụ Khoa',
     'Tầm soát ung thư cổ tử cung (ThinPrep Pap & HPV) định kỳ',
     '{"bloodPressure":"126/80","heartRate":76,"temperature":36.6,"respiratoryRate":17,"height":165,"weight":58,"bmi":21.3,"spO2":99}',
     'Z12.4', 'ICD-10', 'Khám sàng lọc cổ tử cung định kỳ',
     '[]',
     'Lặp lại sàng lọc mỗi 3 năm nếu kết quả âm tính.', CURRENT_DATE + 90,
     'Cổ tử cung trơn láng, không tổn thương nghi ngờ trên soi cổ tử cung.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '9 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '11 days', CURRENT_TIMESTAMP - INTERVAL '11 days', 0),

    ('e0000000-0000-0000-0000-000000000127', 'AP-20261130-YE04',
     'b0000000-0000-0000-0000-000000000208', 'b0000000-0000-0000-0000-000000000017',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '5 days' + INTERVAL '15 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '5 days' + INTERVAL '15 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 450000.00, 'STT 11', 'Phòng Khám 208 - Khoa Sản Phụ Khoa',
     'Khí hư bất thường và ngứa nhẹ vùng kín sau đợt dùng kháng sinh',
     '{"bloodPressure":"110/70","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":161,"weight":50,"bmi":19.3,"spO2":99}',
     'B37.3', 'ICD-10', 'Viêm âm đạo do nấm Candida',
     '[{"drugName":"Canesten 500mg viên đặt","activeIngredient":"Clotrimazole","dosage":"Đặt 1 viên duy nhất buổi tối trước ngủ","quantity":1,"unit":"viên","days":1}]',
     'Mặc đồ lót cotton thoáng khí, tránh thụt rửa sâu.', CURRENT_DATE + 10,
     'Soi tươi huyết trắng có sợi nấm giả (+), đáp ứng tốt điều trị tại chỗ.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '5 days' + INTERVAL '14 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '5 days', 0),

-- Doctor 18 (BS Huy - Nội Tổng Quát): 3 completed
    ('e0000000-0000-0000-0000-000000000128', 'AP-20261113-HY01',
     'b0000000-0000-0000-0000-000000000209', 'b0000000-0000-0000-0000-000000000018',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '22 days' + INTERVAL '8 hours 30 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '22 days' + INTERVAL '9 hours',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 250000.00, 'STT 02', 'Phòng Khám 105 - Khoa Khám Bệnh & Tầm Soát Đa Khoa',
     'Khám sức khỏe tổng quát định kỳ trước khi đi làm',
     '{"bloodPressure":"118/76","heartRate":72,"temperature":36.6,"respiratoryRate":17,"height":174,"weight":66,"bmi":21.8,"spO2":99}',
     'Z00.0', 'ICD-10', 'Khám sức khỏe tổng quát người lớn',
     '[]',
     'Các chỉ số sinh hóa cơ bản bình thường, duy trì tập thể thao đều đặn.', CURRENT_DATE + 180,
     'Thể trạng tốt, chức năng tim phổi gan thận bình thường.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '22 days' + INTERVAL '8 hours 20 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '22 days', CURRENT_TIMESTAMP - INTERVAL '22 days', 0),

    ('e0000000-0000-0000-0000-000000000129', 'AP-20261121-HY02',
     'b0000000-0000-0000-0000-000000000203', 'b0000000-0000-0000-0000-000000000018',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '14 days' + INTERVAL '15 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '14 days' + INTERVAL '15 hours 30 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261121-HY0002', '/consultation/e0000000-0000-0000-0000-000000000129',
     'PAID', 250000.00, 'STT 09', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261121-HY0002',
     'Mệt mỏi kéo dài, hay buồn ngủ sau ăn trưa',
     '{"bloodPressure":"126/82","heartRate":76,"temperature":36.6,"respiratoryRate":18,"height":171,"weight":72,"bmi":24.6,"spO2":98}',
     'R53', 'ICD-10', 'Mệt mỏi và suy nhược cơ thể',
     '[{"drugName":"Berocca Performance","activeIngredient":"Vitamin nhóm B + Kẽm + Magie","dosage":"Hòa 1 viên sủi uống buổi sáng sau ăn","quantity":15,"unit":"viên","days":15}]',
     'Kiểm tra đường huyết đói và giảm tinh bột tinh chế bữa trưa.', CURRENT_DATE + 14,
     'Đã hẹn xét nghiệm tầm soát rối loạn chuyển hóa.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '14 days' + INTERVAL '14 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '14 days', CURRENT_TIMESTAMP - INTERVAL '14 days', 0),

    ('e0000000-0000-0000-0000-000000000130', 'AP-20261129-HY03',
     'b0000000-0000-0000-0000-000000000033', 'b0000000-0000-0000-0000-000000000018',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '6 days' + INTERVAL '10 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '6 days' + INTERVAL '10 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 250000.00, 'STT 06', 'Phòng Khám 105 - Khoa Khám Bệnh & Tầm Soát Đa Khoa',
     'Chóng mặt nhẹ khi đứng lên ngồi xuống, nghi tụt huyết áp tư thế',
     '{"bloodPressure":"100/65","heartRate":78,"temperature":36.6,"respiratoryRate":17,"height":158,"weight":48,"bmi":19.2,"spO2":99}',
     'I95.1', 'ICD-10', 'Hạ huyết áp tư thế',
     '[{"drugName":"Tardyferon B9","activeIngredient":"Sắt + Acid folic","dosage":"Uống 1 viên sáng sau ăn","quantity":30,"unit":"viên","days":30}]',
     'Uống đủ nước 2 lít/ngày, ngồi dậy từ từ khi thức giấc.', CURRENT_DATE + 30,
     'Huyết áp tâm thu hơi thấp 100/65, không thiếu máu nặng.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '6 days' + INTERVAL '9 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '6 days', CURRENT_TIMESTAMP - INTERVAL '6 days', 0),

-- Doctor 19 (BS CKII Long - Thần Kinh): 3 completed
    ('e0000000-0000-0000-0000-000000000131', 'AP-20261115-LO01',
     'b0000000-0000-0000-0000-000000000208', 'b0000000-0000-0000-0000-000000000019',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '20 days' + INTERVAL '9 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '20 days' + INTERVAL '9 hours 30 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261115-LO0001', '/consultation/e0000000-0000-0000-0000-000000000131',
     'PAID', 300000.00, 'STT 03', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261115-LO0001',
     'Đau nửa đầu Migraine bên trái theo nhịp đập kèm sợ ánh sáng',
     '{"bloodPressure":"112/72","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":161,"weight":50,"bmi":19.3,"spO2":99}',
     'G43.0', 'ICD-10', 'Đau nửa đầu không có dấu hiệu báo trước (Migraine without aura)',
     '[{"drugName":"Sumatriptan 50mg","activeIngredient":"Sumatriptan","dosage":"Uống 1 viên ngay khi bắt đầu cơn đau","quantity":6,"unit":"viên","days":14},{"drugName":"Sibelium 5mg","activeIngredient":"Flunarizine","dosage":"Uống 1 viên buổi tối trước ngủ","quantity":30,"unit":"viên","days":30}]',
     'Ghi nhật ký cơn đau đầu, tránh thiếu ngủ và ánh sáng chói.', CURRENT_DATE + 30,
     'Khám thần kinh qua video không dấu hiệu thần kinh khu trú.', NULL, '11000000-0000-0000-0000-000000000208',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '20 days' + INTERVAL '8 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '20 days', CURRENT_TIMESTAMP - INTERVAL '20 days', 0),

    ('e0000000-0000-0000-0000-000000000132', 'AP-20261123-LO02',
     'b0000000-0000-0000-0000-000000000031', 'b0000000-0000-0000-0000-000000000019',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '12 days' + INTERVAL '14 hours 30 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '12 days' + INTERVAL '15 hours',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 300000.00, 'STT 07', 'Phòng Khám 210 - Khoa Thần Kinh & Đột Quỵ',
     'Chóng mặt xoay tròn khi trở mình trên giường vào buổi sáng',
     '{"bloodPressure":"126/80","heartRate":76,"temperature":36.6,"respiratoryRate":18,"height":165,"weight":58,"bmi":21.3,"spO2":98}',
     'H81.1', 'ICD-10', 'Chóng mặt kịch phát lành tính do tư thế (BPPV)',
     '[{"drugName":"Betaserc 16mg","activeIngredient":"Betahistine","dosage":"Uống 1 viên x 2 lần/ngày sau ăn","quantity":28,"unit":"viên","days":14}]',
     'Đã thực hiện nghiệm pháp tái định vị sỏi tai Epley tại phòng khám.', CURRENT_DATE + 14,
     'Nghiệm pháp Dix-Hallpike dương tính bên phải, cải thiện ngay sau thủ thuật Epley.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '12 days' + INTERVAL '14 hours 20 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '12 days', CURRENT_TIMESTAMP - INTERVAL '12 days', 0),

    ('e0000000-0000-0000-0000-000000000133', 'AP-20261201-LO03',
     'b0000000-0000-0000-0000-000000000205', 'b0000000-0000-0000-0000-000000000019',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '11 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '11 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 300000.00, 'STT 06', 'Phòng Khám 210 - Khoa Thần Kinh & Đột Quỵ',
     'Tê bì đầu các ngón tay hai bên và rối loạn giấc ngủ',
     '{"bloodPressure":"122/78","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":173,"weight":69,"bmi":23.1,"spO2":98}',
     'G56.0', 'ICD-10', 'Hội chứng ống cổ tay nhẹ hai bên',
     '[{"drugName":"Mecobalamin 500mcg","activeIngredient":"Methylcobalamin","dosage":"Uống 1 viên x 3 lần/ngày","quantity":45,"unit":"viên","days":15}]',
     'Mang nẹp cổ tay khi ngủ, đặt bàn phím công thái học khi gõ máy tính.', CURRENT_DATE + 21,
     'Dấu Tinel dương tính nhẹ cổ tay phải, đo điện cơ dẫn truyền thần kinh.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '10 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '4 days', 0),

-- Doctor 20 (ThS Khang - Tai Mũi Họng): 3 completed
    ('e0000000-0000-0000-0000-000000000134', 'AP-20261114-KH01',
     'b0000000-0000-0000-0000-000000000209', 'b0000000-0000-0000-0000-000000000020',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '21 days' + INTERVAL '8 hours 40 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '21 days' + INTERVAL '9 hours',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 300000.00, 'STT 03', 'Phòng Khám 104 - Khoa Mũi Xoang',
     'Đau họng nuốt vướng, amidan sưng có chấm trắng',
     '{"bloodPressure":"118/74","heartRate":82,"temperature":38.0,"respiratoryRate":18,"height":174,"weight":66,"bmi":21.8,"spO2":99}',
     'J03.9', 'ICD-10', 'Viêm amidan cấp có mủ',
     '[{"drugName":"Augmentin 1g","activeIngredient":"Amoxicillin/Clavulanate","dosage":"Uống 1 viên x 2 lần/ngày sau ăn","quantity":14,"unit":"viên","days":7},{"drugName":"Paracetamol 500mg","activeIngredient":"Paracetamol","dosage":"Uống 1 viên khi sốt >= 38.5 độ","quantity":10,"unit":"viên","days":5}]',
     'Tránh NSAIDs do dị ứng Ibuprofen. Súc họng Betadine loãng ngày 3 lần.', CURRENT_DATE + 7,
     'Amidan hai bên quá phát độ 2, có giả mạc mủ trắng khu trú.', NULL, '11000000-0000-0000-0000-000000000209',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '21 days' + INTERVAL '8 hours 30 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '21 days', CURRENT_TIMESTAMP - INTERVAL '21 days', 0),

    ('e0000000-0000-0000-0000-000000000135', 'AP-20261122-KH02',
     'b0000000-0000-0000-0000-000000000035', 'b0000000-0000-0000-0000-000000000020',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '13 days' + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '13 days' + INTERVAL '14 hours 20 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 300000.00, 'STT 08', 'Phòng Khám 104 - Khoa Mũi Xoang',
     'Nghẹt mũi kéo dài, chảy dịch mũi sau và đau nhức vùng trán',
     '{"bloodPressure":"114/72","heartRate":75,"temperature":36.8,"respiratoryRate":17,"height":160,"weight":52,"bmi":20.3,"spO2":99}',
     'J32.9', 'ICD-10', 'Viêm mũi xoang mạn tính',
     '[{"drugName":"Avamys Nasal Spray","activeIngredient":"Fluticasone furoate","dosage":"Xịt mỗi bên mũi 2 nhát buổi sáng","quantity":1,"unit":"lọ","days":30}]',
     'Rửa mũi bằng bình rửa chuyên dụng ngày 2 lần.', CURRENT_DATE + 21,
     'Nội soi mũi thấy niêm mạc cuốn mũi dưới phù nề, khe giữa có dịch nhầy.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '13 days' + INTERVAL '13 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '13 days', CURRENT_TIMESTAMP - INTERVAL '13 days', 0),

    ('e0000000-0000-0000-0000-000000000136', 'AP-20261129-KH03',
     'b0000000-0000-0000-0000-000000000203', 'b0000000-0000-0000-0000-000000000020',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '6 days' + INTERVAL '15 hours 20 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '6 days' + INTERVAL '15 hours 40 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261129-KH0003', '/consultation/e0000000-0000-0000-0000-000000000136',
     'PAID', 300000.00, 'STT 10', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261129-KH0003',
     'Khàn tiếng kéo dài 10 ngày sau nói nhiều',
     '{"bloodPressure":"126/80","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":171,"weight":72,"bmi":24.6,"spO2":98}',
     'J37.0', 'ICD-10', 'Viêm thanh quản mạn nhẹ',
     '[{"drugName":"Lysopaine viên ngậm","activeIngredient":"Lysozyme/Cetylpyridinium","dosage":"Ngậm 1 viên x 4 lần/ngày","quantity":24,"unit":"viên","days":6}]',
     'Hạn chế nói to, không uống nước đá lạnh, tái khám nội soi thanh quản nếu chưa giảm sau 2 tuần.', CURRENT_DATE + 14,
     'Hướng dẫn nghỉ giọng và bảo vệ dây thanh qua Telehealth.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '6 days' + INTERVAL '15 hours 15 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '6 days', CURRENT_TIMESTAMP - INTERVAL '6 days', 0),

-- Doctor 21 (TS Lan - Nội Tiết): 3 completed
    ('e0000000-0000-0000-0000-000000000137', 'AP-20261115-LA01',
     'b0000000-0000-0000-0000-000000000206', 'b0000000-0000-0000-0000-000000000021',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '20 days' + INTERVAL '9 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '20 days' + INTERVAL '9 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 280000.00, 'STT 04', 'Phòng Khám 203 - Khoa Đái Tháo Đường & Nội Tiết',
     'Đọc xét nghiệm TSH cao và chỉnh liều thuốc suy giáp',
     '{"bloodPressure":"124/76","heartRate":64,"temperature":36.5,"respiratoryRate":17,"height":156,"weight":55,"bmi":22.6,"spO2":98}',
     'E03.9', 'ICD-10', 'Suy giáp, không xác định',
     '[{"drugName":"Levothyrox 75mcg","activeIngredient":"Levothyroxine sodium","dosage":"Uống 1 viên buổi sáng lúc đói trước ăn sáng 45 phút","quantity":30,"unit":"viên","days":30}]',
     'Không uống chung với canxi hoặc sắt (cách ít nhất 4 giờ). Xét nghiệm lại TSH sau 6 tuần.', CURRENT_DATE + 42,
     'Tăng liều từ 50mcg lên 75mcg theo kết quả TSH 9.45 mIU/L.', '22000000-0000-0000-0000-000000000108', '11000000-0000-0000-0000-000000000206',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '20 days' + INTERVAL '8 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '20 days', CURRENT_TIMESTAMP - INTERVAL '20 days', 0),

    ('e0000000-0000-0000-0000-000000000138', 'AP-20261124-LA02',
     'b0000000-0000-0000-0000-000000000032', 'b0000000-0000-0000-0000-000000000021',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '14 hours 30 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261124-LA0002', '/consultation/e0000000-0000-0000-0000-000000000138',
     'PAID', 280000.00, 'STT 07', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261124-LA0002',
     'Điều chỉnh thuốc kiểm soát HbA1c từ 7.6% xuống mục tiêu dưới 7.0%',
     '{"bloodPressure":"128/80","heartRate":78,"temperature":36.6,"respiratoryRate":18,"height":168,"weight":64,"bmi":22.7,"spO2":98}',
     'E11.9', 'ICD-10', 'Đái tháo đường type 2 chưa có biến chứng',
     '[{"drugName":"Glucophage XR 750mg","activeIngredient":"Metformin","dosage":"Uống 1 viên buổi tối sau ăn","quantity":30,"unit":"viên","days":30}]',
     'Kết hợp đi bộ 30 phút sau bữa tối, giảm cơm trắng thay bằng gạo lứt.', CURRENT_DATE + 30,
     'Đã điều chỉnh Metformin dạng phóng thích kéo dài giúp dung nạp tiêu hóa tốt hơn.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '13 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '11 days', CURRENT_TIMESTAMP - INTERVAL '11 days', 0),

    ('e0000000-0000-0000-0000-000000000139', 'AP-20261202-LA03',
     'b0000000-0000-0000-0000-000000000204', 'b0000000-0000-0000-0000-000000000021',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '10 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '10 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 280000.00, 'STT 05', 'Phòng Khám 203 - Khoa Đái Tháo Đường & Nội Tiết',
     'Tầm soát kháng insulin và rối loạn chuyển hóa trên nền PCOS',
     '{"bloodPressure":"112/72","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":162,"weight":54,"bmi":20.6,"spO2":99}',
     'E88.8', 'ICD-10', 'Rối loạn chuyển hóa liên quan đề kháng insulin nhẹ',
     '[{"drugName":"Inositol 2000mg","activeIngredient":"Myo-inositol","dosage":"Uống 1 gói pha nước buổi sáng","quantity":30,"unit":"gói","days":30}]',
     'Duy trì cân nặng ổn định và tái khám sau 3 tháng.', CURRENT_DATE + 60,
     'Chỉ số HOMA-IR ở ngưỡng ranh giới, chưa cần dùng thuốc hạ đường huyết.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '9 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days', 0),

-- Doctor 101 (BS CKII Nhân - Tim mạch Quy Nhơn): 4 completed
    ('e0000000-0000-0000-0000-000000000140', 'AP-20261112-NH01',
     'b0000000-0000-0000-0000-000000000201', 'b0000000-0000-0000-0000-000000000101',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '23 days' + INTERVAL '8 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '23 days' + INTERVAL '8 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 300000.00, 'STT 01', 'Phòng Khám 101 - Khoa Tim Mạch BVĐK Bình Định',
     'Theo dõi sau cấp cứu đau ngực và siêu âm tim kiểm tra phân suất tống máu',
     '{"bloodPressure":"132/80","heartRate":70,"temperature":36.6,"respiratoryRate":17,"height":166,"weight":67,"bmi":24.3,"spO2":98}',
     'I25.1', 'ICD-10', 'Bệnh tim thiếu máu cục bộ mạn tính',
     '[{"drugName":"Plavix 75mg","activeIngredient":"Clopidogrel","dosage":"Uống 1 viên buổi sáng sau ăn","quantity":30,"unit":"viên","days":30}]',
     'Tuyệt đối không tự ý ngưng thuốc chống kết tập tiểu cầu.', CURRENT_DATE + 14,
     'EF 58%, không rối loạn vận động vùng mới. Lâm sàng ổn định.', '22000000-0000-0000-0000-000000000105', '11000000-0000-0000-0000-000000000201',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '23 days' + INTERVAL '7 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '23 days', CURRENT_TIMESTAMP - INTERVAL '23 days', 0),

    ('e0000000-0000-0000-0000-000000000141', 'AP-20261118-NH02',
     'b0000000-0000-0000-0000-000000000202', 'b0000000-0000-0000-0000-000000000101',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '17 days' + INTERVAL '9 hours 30 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '17 days' + INTERVAL '10 hours',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 300000.00, 'STT 04', 'Phòng Khám 101 - Khoa Tim Mạch BVĐK Bình Định',
     'Khám sức khỏe tổng quát định kỳ và tầm soát thiếu máu',
     '{"bloodPressure":"112/72","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":160,"weight":51,"bmi":19.9,"spO2":99}',
     'Z00.0', 'ICD-10', 'Khám sức khỏe định kỳ bình thường',
     '[]',
     'Duy trì chế độ dinh dưỡng cân bằng và tập yoga.', CURRENT_DATE + 180,
     'Chỉ số huyết học và sinh hóa bình thường.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '17 days' + INTERVAL '9 hours 20 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '17 days', CURRENT_TIMESTAMP - INTERVAL '17 days', 0),

    ('e0000000-0000-0000-0000-000000000142', 'AP-20261124-NH03',
     'b0000000-0000-0000-0000-000000000031', 'b0000000-0000-0000-0000-000000000101',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '14 hours 30 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261124-NH0003', '/consultation/e0000000-0000-0000-0000-000000000142',
     'PAID', 300000.00, 'STT 06', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261124-NH0003',
     'Xin ý kiến thứ hai về chỉ số huyết áp dao động buổi chiều',
     '{"bloodPressure":"134/84","heartRate":76,"temperature":36.7,"respiratoryRate":18,"height":165,"weight":58,"bmi":21.3,"spO2":98}',
     'I10', 'ICD-10', 'Tăng huyết áp nguyên phát',
     '[]',
     'Tiếp tục phác đồ Betaloc và Lipitor, đo huyết áp 2 lần/ngày.', CURRENT_DATE + 14,
     'Tư vấn điều chỉnh giờ uống thuốc hợp lý.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '13 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '11 days', CURRENT_TIMESTAMP - INTERVAL '11 days', 0),

    ('e0000000-0000-0000-0000-000000000143', 'AP-20261201-NH04',
     'b0000000-0000-0000-0000-000000000208', 'b0000000-0000-0000-0000-000000000101',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '15 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '15 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 300000.00, 'STT 08', 'Phòng Khám 101 - Khoa Tim Mạch BVĐK Bình Định',
     'Nhịp tim nhanh nhẹ khi căng thẳng thi cử',
     '{"bloodPressure":"110/70","heartRate":92,"temperature":36.6,"respiratoryRate":17,"height":161,"weight":50,"bmi":19.3,"spO2":99}',
     'R00.0', 'ICD-10', 'Nhịp nhanh xoang do lo âu',
     '[{"drugName":"Magne B6 Corbiere","activeIngredient":"Magnesium/Pyridoxine","dosage":"Uống 1 viên x 2 lần/ngày","quantity":20,"unit":"viên","days":10}]',
     'Tập hít thở sâu 4-7-8, ngủ đủ giấc.', CURRENT_DATE + 21,
     'Siêu âm tim bình thường, không bệnh lý thực thể.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '14 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '4 days', 0),

-- Doctor 102 (ThS Oanh - Da liễu Quy Nhơn): 3 completed
    ('e0000000-0000-0000-0000-000000000144', 'AP-20261114-OA01',
     'b0000000-0000-0000-0000-000000000202', 'b0000000-0000-0000-0000-000000000102',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '21 days' + INTERVAL '8 hours 20 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '21 days' + INTERVAL '8 hours 40 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 250000.00, 'STT 02', 'Phòng Khám 05 - BV Da Liễu TW Quy Hòa',
     'Viêm da tiếp xúc dị ứng hai bên má sau dùng mỹ phẩm mới',
     '{"bloodPressure":"110/70","heartRate":72,"temperature":36.6,"respiratoryRate":17,"height":160,"weight":51,"bmi":19.9,"spO2":99}',
     'L23.2', 'ICD-10', 'Viêm da tiếp xúc dị ứng do mỹ phẩm',
     '[{"drugName":"Desowen 0.05%","activeIngredient":"Desonide","dosage":"Thoa mỏng tối 1 lần trong 5 ngày","quantity":1,"unit":"tuýp","days":5},{"drugName":"Bioderma Cicabio","activeIngredient":"Centella/Zinc","dosage":"Thoa phục hồi sáng tối","quantity":1,"unit":"tuýp","days":30}]',
     'Ngưng toàn bộ mỹ phẩm hương liệu, dùng sữa rửa mặt pH 5.5.', CURRENT_DATE + 10,
     'Đỏ da nhẹ không mụn mủ, IgE toàn phần tăng.', '22000000-0000-0000-0000-000000000111', '11000000-0000-0000-0000-000000000202',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '21 days' + INTERVAL '8 hours 10 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '21 days', CURRENT_TIMESTAMP - INTERVAL '21 days', 0),

    ('e0000000-0000-0000-0000-000000000145', 'AP-20261123-OA02',
     'b0000000-0000-0000-0000-000000000201', 'b0000000-0000-0000-0000-000000000102',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '12 days' + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '12 days' + INTERVAL '14 hours 20 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261123-OA0002', '/consultation/e0000000-0000-0000-0000-000000000145',
     'PAID', 250000.00, 'STT 05', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261123-OA0002',
     'Nấm kẽ chân và ngứa vùng mu bàn chân sau mùa mưa',
     '{"bloodPressure":"132/82","heartRate":72,"temperature":36.6,"respiratoryRate":17,"height":166,"weight":67,"bmi":24.3,"spO2":98}',
     'B35.3', 'ICD-10', 'Nấm bàn chân (Tinea pedis)',
     '[{"drugName":"Lamisil 1% Cream","activeIngredient":"Terbinafine","dosage":"Thoa ngày 2 lần sau rửa sạch lau khô","quantity":1,"unit":"tuýp","days":14}]',
     'Giữ chân khô thoáng, giặt tất bằng nước ấm và phơi nắng.', CURRENT_DATE + 14,
     'Tư vấn điều trị kháng nấm tại chỗ và phòng ngừa tái phát.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '12 days' + INTERVAL '13 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '12 days', CURRENT_TIMESTAMP - INTERVAL '12 days', 0),

    ('e0000000-0000-0000-0000-000000000146', 'AP-20261202-OA03',
     'b0000000-0000-0000-0000-000000000035', 'b0000000-0000-0000-0000-000000000102',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '9 hours 20 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '9 hours 40 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 250000.00, 'STT 04', 'Phòng Khám 05 - BV Da Liễu TW Quy Hòa',
     'Nổi mảng vảy gàu dày vùng da đầu sau gáy',
     '{"bloodPressure":"114/72","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":160,"weight":52,"bmi":20.3,"spO2":99}',
     'L21.0', 'ICD-10', 'Viêm da tiết bã vùng đầu',
     '[{"drugName":"Nizoral Shampoo","activeIngredient":"Ketoconazole 2%","dosage":"Gội tuần 2 lần, ủ 5 phút rồi xả sạch","quantity":1,"unit":"chai","days":28}]',
     'Tránh gãi trầy xước da đầu, giảm thức ăn nhiều đường.', CURRENT_DATE + 28,
     'Đáp ứng tốt dầu gội kháng nấm và dịu nhẹ.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '9 hours 10 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days', 0),

-- Doctor 103 (BS Quang - Nhi khoa Quy Nhơn): 3 completed
    ('e0000000-0000-0000-0000-000000000147', 'AP-20261116-QU01',
     'b0000000-0000-0000-0000-000000000202', 'b0000000-0000-0000-0000-000000000103',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '19 days' + INTERVAL '8 hours 20 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '19 days' + INTERVAL '8 hours 40 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 220000.00, 'STT 02', 'Phòng Khám Nhi 02 - BVĐK Bình Định',
     'Bé tiêu chảy phân lỏng 4 lần/ngày, không có máu, không sốt',
     '{"bloodPressure":"90/58","heartRate":112,"temperature":37.1,"respiratoryRate":24,"height":92,"weight":13.4,"bmi":15.8,"spO2":99}',
     'A09', 'ICD-10', 'Tiêu chảy cấp không mất nước',
     '[{"drugName":"Oresol 245","activeIngredient":"Oral Rehydration Salts","dosage":"Pha đúng 200ml nước sôi nguội uống từng ngụm","quantity":10,"unit":"gói","days":5},{"drugName":"Enterogermina","activeIngredient":"Bacillus clausii","dosage":"Uống 1 ống x 2 lần/ngày","quantity":10,"unit":"ống","days":5}]',
     'Tiếp tục cho ăn cháo thịt nạc cà rốt, theo dõi nếu bé nôn liên tục.', CURRENT_DATE + 3,
     'Bé tỉnh táo, môi ẩm, dấu véo da mất nhanh.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '19 days' + INTERVAL '8 hours 10 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '19 days', CURRENT_TIMESTAMP - INTERVAL '19 days', 0),

    ('e0000000-0000-0000-0000-000000000148', 'AP-20261125-QU02',
     'b0000000-0000-0000-0000-000000000201', 'b0000000-0000-0000-0000-000000000103',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '10 days' + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '10 days' + INTERVAL '14 hours 20 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261125-QU0002', '/consultation/e0000000-0000-0000-0000-000000000148',
     'PAID', 220000.00, 'STT 06', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261125-QU0002',
     'Tư vấn dị ứng đạm sữa bò cho cháu nội 6 tháng tuổi',
     '{"bloodPressure":"85/55","heartRate":120,"temperature":36.8,"respiratoryRate":28,"height":67,"weight":7.6,"bmi":16.9,"spO2":99}',
     'K52.2', 'ICD-10', 'Dị ứng đạm sữa bò nhẹ ở nhũ nhi',
     '[]',
     'Chuyển sang sữa thủy phân toàn phần trong 4 tuần theo dõi đáp ứng.', CURRENT_DATE + 21,
     'Đã tư vấn kỹ cách đọc thành phần dinh dưỡng và ăn dặm an toàn.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '10 days' + INTERVAL '13 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '10 days', 0),

    ('e0000000-0000-0000-0000-000000000149', 'AP-20261202-QU03',
     'b0000000-0000-0000-0000-000000000035', 'b0000000-0000-0000-0000-000000000103',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '10 hours 40 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '11 hours',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 220000.00, 'STT 05', 'Phòng Khám Nhi 02 - BVĐK Bình Định',
     'Bé ho đờm nhẹ về sáng khi thời tiết chuyển mùa',
     '{"bloodPressure":"92/60","heartRate":104,"temperature":36.7,"respiratoryRate":24,"height":88,"weight":12.6,"bmi":16.3,"spO2":99}',
     'J00', 'ICD-10', 'Viêm mũi họng cấp thông thường',
     '[{"drugName":"Prospan Sirô","activeIngredient":"Cao lá thường xuân","dosage":"Uống 2.5ml x 3 lần/ngày","quantity":1,"unit":"chai","days":7}]',
     'Giữ ấm bàn chân khi ngủ, nhỏ mũi nước muối sinh lý.', CURRENT_DATE + 7,
     'Không sốt, phổi trong hoàn toàn, chỉ định điều trị triệu chứng nhẹ.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '10 hours 30 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days', 0),

-- Doctor 104 (TS Hà - Nội tiết Đà Nẵng): 3 completed
    ('e0000000-0000-0000-0000-000000000150', 'AP-20261117-HA01',
     'b0000000-0000-0000-0000-000000000203', 'b0000000-0000-0000-0000-000000000104',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '18 days' + INTERVAL '8 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '18 days' + INTERVAL '8 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 340000.00, 'STT 01', 'Phòng Khám 202 - Khoa Nội Tiết BV Đà Nẵng',
     'Khát nước, tiểu đêm nhiều, đọc kết quả đường huyết đói 7.8 và HbA1c 6.9%',
     '{"bloodPressure":"128/82","heartRate":76,"temperature":36.6,"respiratoryRate":17,"height":171,"weight":72,"bmi":24.6,"spO2":98}',
     'E11.9', 'ICD-10', 'Đái tháo đường type 2 mới chẩn đoán',
     '[{"drugName":"Glucophage 500mg","activeIngredient":"Metformin","dosage":"Uống 1 viên buổi tối ngay sau ăn","quantity":30,"unit":"viên","days":30}]',
     'Ăn theo quy tắc đĩa thức ăn, hạn chế nước ngọt và trái cây ngọt đậm.', CURRENT_DATE + 21,
     'Giải thích mục tiêu HbA1c < 6.5-7.0% và tầm soát biến chứng đáy mắt, vi đạm niệu.', '22000000-0000-0000-0000-000000000106', '11000000-0000-0000-0000-000000000203',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '18 days' + INTERVAL '7 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '18 days', CURRENT_TIMESTAMP - INTERVAL '18 days', 0),

    ('e0000000-0000-0000-0000-000000000151', 'AP-20261125-HA02',
     'b0000000-0000-0000-0000-000000000206', 'b0000000-0000-0000-0000-000000000104',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '10 days' + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '10 days' + INTERVAL '14 hours 30 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261125-HA0002', '/consultation/e0000000-0000-0000-0000-000000000151',
     'PAID', 340000.00, 'STT 05', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261125-HA0002',
     'Tái khám đánh giá triệu chứng suy giáp sau 2 tuần tăng liều Levothyroxine',
     '{"bloodPressure":"122/76","heartRate":68,"temperature":36.6,"respiratoryRate":17,"height":156,"weight":55,"bmi":22.6,"spO2":98}',
     'E03.9', 'ICD-10', 'Suy giáp đang đáp ứng điều trị',
     '[]',
     'Tiếp tục liều 75mcg và xét nghiệm TSH sau 4 tuần nữa.', CURRENT_DATE + 28,
     'Bệnh nhân đỡ mệt và bớt sợ lạnh rõ rệt.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '10 days' + INTERVAL '13 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '10 days', 0),

    ('e0000000-0000-0000-0000-000000000152', 'AP-20261202-HA03',
     'b0000000-0000-0000-0000-000000000202', 'b0000000-0000-0000-0000-000000000104',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '9 hours 30 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '10 hours',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 340000.00, 'STT 04', 'Phòng Khám 202 - Khoa Nội Tiết BV Đà Nẵng',
     'Siêu âm phát hiện nhân tuyến giáp nhỏ 6mm bên thùy phải',
     '{"bloodPressure":"110/70","heartRate":72,"temperature":36.6,"respiratoryRate":17,"height":160,"weight":51,"bmi":19.9,"spO2":99}',
     'E04.1', 'ICD-10', 'Nhân tuyến giáp đơn độc lành tính (TIRADS 2)',
     '[]',
     'Nhân nhỏ lành tính chưa cần chọc hút FNA, siêu âm theo dõi định kỳ 12 tháng.', CURRENT_DATE + 180,
     'Chức năng tuyến giáp TSH, FT4 bình thường.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '9 hours 20 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days', 0),

-- Doctor 105 (ThS Bảo - Thần kinh Đà Nẵng): 3 completed
    ('e0000000-0000-0000-0000-000000000153', 'AP-20261118-BA01',
     'b0000000-0000-0000-0000-000000000208', 'b0000000-0000-0000-0000-000000000105',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '17 days' + INTERVAL '10 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '17 days' + INTERVAL '10 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 290000.00, 'STT 04', 'Phòng Khám 301 - Khoa Nội Thần Kinh BV Đà Nẵng',
     'Đau đầu căng thẳng vùng thái dương hai bên cuối ngày làm việc',
     '{"bloodPressure":"112/72","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":161,"weight":50,"bmi":19.3,"spO2":99}',
     'G44.2', 'ICD-10', 'Đau đầu dạng căng thẳng (Tension-type headache)',
     '[{"drugName":"Efferalgan 500mg","activeIngredient":"Paracetamol","dosage":"Uống 1 viên khi đau nhiều (tối đa 3 viên/ngày)","quantity":10,"unit":"viên","days":5}]',
     'Nghỉ mắt mỗi 45 phút, thư giãn cơ cổ vai.', CURRENT_DATE + 14,
     'Cơ thang hai bên co cứng nhẹ, không dấu hiệu tăng áp lực nội sọ.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '17 days' + INTERVAL '9 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '17 days', CURRENT_TIMESTAMP - INTERVAL '17 days', 0),

    ('e0000000-0000-0000-0000-000000000154', 'AP-20261126-BA02',
     'b0000000-0000-0000-0000-000000000203', 'b0000000-0000-0000-0000-000000000105',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '9 days' + INTERVAL '14 hours 30 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '9 days' + INTERVAL '15 hours',
     'COMPLETED', 'ONLINE', 'ROOM-20261126-BA0002', '/consultation/e0000000-0000-0000-0000-000000000154',
     'PAID', 290000.00, 'STT 07', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261126-BA0002',
     'Khó vào giấc ngủ, hay tỉnh giấc giữa đêm suốt 3 tuần',
     '{"bloodPressure":"126/80","heartRate":76,"temperature":36.6,"respiratoryRate":17,"height":171,"weight":72,"bmi":24.6,"spO2":98}',
     'G47.0', 'ICD-10', 'Rối loạn khởi phát và duy trì giấc ngủ (Mất ngủ)',
     '[{"drugName":"Melatonin 3mg","activeIngredient":"Melatonin","dosage":"Uống 1 viên trước khi đi ngủ 30 phút","quantity":14,"unit":"viên","days":14}]',
     'Thực hành vệ sinh giấc ngủ, không dùng điện thoại trước ngủ 1 giờ.', CURRENT_DATE + 14,
     'Đánh giá thang điểm mất ngủ ISI mức độ nhẹ - trung bình.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '9 days' + INTERVAL '14 hours 25 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '9 days', CURRENT_TIMESTAMP - INTERVAL '9 days', 0),

    ('e0000000-0000-0000-0000-000000000155', 'AP-20261201-BA03',
     'b0000000-0000-0000-0000-000000000201', 'b0000000-0000-0000-0000-000000000105',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '8 hours 30 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '9 hours',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 290000.00, 'STT 02', 'Phòng Khám 301 - Khoa Nội Thần Kinh BV Đà Nẵng',
     'Tê râm ran đầu ngón chân hai bên về đêm',
     '{"bloodPressure":"132/80","heartRate":72,"temperature":36.6,"respiratoryRate":17,"height":166,"weight":67,"bmi":24.3,"spO2":98}',
     'G62.9', 'ICD-10', 'Bệnh đa dây thần kinh ngoại biên mức độ nhẹ',
     '[{"drugName":"Neurobion","activeIngredient":"Vitamin B1/B6/B12","dosage":"Uống 1 viên x 2 lần/ngày sau ăn","quantity":30,"unit":"viên","days":15}]',
     'Kiểm tra đường huyết định kỳ và giữ ấm bàn chân.', CURRENT_DATE + 30,
     'Phản xạ gân gót giảm nhẹ hai bên, cảm giác rung âm thoa còn bảo tồn.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '8 hours 20 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '4 days', 0),

-- Doctor 106 (BS CKII Sơn - Tiêu hóa Cần Thơ): 3 completed
    ('e0000000-0000-0000-0000-000000000156', 'AP-20261116-SO01',
     'b0000000-0000-0000-0000-000000000207', 'b0000000-0000-0000-0000-000000000106',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '19 days' + INTERVAL '9 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '19 days' + INTERVAL '9 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 320000.00, 'STT 03', 'Phòng Khám 206 - Khoa Nội Tiêu Hóa BVĐK TW Cần Thơ',
     'Đau hạ sườn phải, men gan AST/ALT tăng và tải lượng HBV-DNA cao',
     '{"bloodPressure":"120/78","heartRate":76,"temperature":36.8,"respiratoryRate":18,"height":170,"weight":66,"bmi":22.8,"spO2":98}',
     'B18.1', 'ICD-10', 'Viêm gan siêu vi B mạn tính hoạt động',
     '[{"drugName":"Baraclude 0.5mg","activeIngredient":"Entecavir","dosage":"Uống 1 viên mỗi ngày lúc đói (cách bữa ăn 2 giờ)","quantity":30,"unit":"viên","days":30}]',
     'Tuân thủ uống thuốc đúng giờ mỗi ngày, kiêng rượu bia tuyệt đối.', CURRENT_DATE + 30,
     'Chỉ định khởi trị kháng virus Entecavir theo hướng dẫn Bộ Y Tế.', '22000000-0000-0000-0000-000000000109', '11000000-0000-0000-0000-000000000207',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '19 days' + INTERVAL '8 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '19 days', CURRENT_TIMESTAMP - INTERVAL '19 days', 0),

    ('e0000000-0000-0000-0000-000000000157', 'AP-20261124-SO02',
     'b0000000-0000-0000-0000-000000000034', 'b0000000-0000-0000-0000-000000000106',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '14 hours 30 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261124-SO0002', '/consultation/e0000000-0000-0000-0000-000000000157',
     'PAID', 320000.00, 'STT 06', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261124-SO0002',
     'Tư vấn kết quả siêu âm gan nhiễm mỡ độ 1',
     '{"bloodPressure":"130/82","heartRate":75,"temperature":36.6,"respiratoryRate":17,"height":172,"weight":73,"bmi":24.7,"spO2":98}',
     'K76.0', 'ICD-10', 'Gan nhiễm mỡ không do rượu (MASLD)',
     '[{"drugName":"Legalon 140mg","activeIngredient":"Silymarin","dosage":"Uống 1 viên x 2 lần/ngày sau ăn","quantity":30,"unit":"viên","days":15}]',
     'Giảm 5-7% cân nặng trong 6 tháng, hạn chế đồ ngọt và nước có gas.', CURRENT_DATE + 60,
     'Men gan bình thường, hướng dẫn dinh dưỡng và vận động.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '13 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '11 days', CURRENT_TIMESTAMP - INTERVAL '11 days', 0),

    ('e0000000-0000-0000-0000-000000000158', 'AP-20261202-SO03',
     'b0000000-0000-0000-0000-000000000033', 'b0000000-0000-0000-0000-000000000106',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '10 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '10 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 320000.00, 'STT 04', 'Phòng Khám 206 - Khoa Nội Tiêu Hóa BVĐK TW Cần Thơ',
     'Đau quặn bụng vùng quanh rốn sau uống sữa tươi buổi sáng',
     '{"bloodPressure":"114/74","heartRate":72,"temperature":36.6,"respiratoryRate":17,"height":158,"weight":48,"bmi":19.2,"spO2":99}',
     'E73.9', 'ICD-10', 'Không dung nạp Lactose',
     '[{"drugName":"Smecta","activeIngredient":"Diosmectite","dosage":"Pha 1 gói uống khi tiêu lỏng","quantity":6,"unit":"gói","days":3}]',
     'Chuyển sang sữa không chứa Lactose hoặc sữa hạt.', CURRENT_DATE + 30,
     'Triệu chứng cải thiện nhanh khi ngưng sữa bò thông thường.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '9 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days', 0),

-- Doctor 107 (PGS Thắng - Cơ Xương Khớp Hà Nội 108): 3 completed
    ('e0000000-0000-0000-0000-000000000159', 'AP-20261115-THG1',
     'b0000000-0000-0000-0000-000000000206', 'b0000000-0000-0000-0000-000000000107',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '20 days' + INTERVAL '8 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '20 days' + INTERVAL '8 hours 45 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 450000.00, 'STT 01', 'Phòng Khám 101 - Viện CTCH BV TWQĐ 108',
     'Đau hai khớp gối khi leo cầu thang và đo mật độ xương kiểm tra loãng xương',
     '{"bloodPressure":"126/78","heartRate":68,"temperature":36.6,"respiratoryRate":17,"height":156,"weight":55,"bmi":22.6,"spO2":98}',
     'M17.0', 'ICD-10', 'Thoái hóa khớp gối nguyên phát hai bên',
     '[{"drugName":"Piascledine 300mg","activeIngredient":"Avocado/Soybean unsaponifiables","dosage":"Uống 1 viên buổi trưa trong bữa ăn","quantity":30,"unit":"viên","days":30},{"drugName":"Calcigen D3","activeIngredient":"Calcium/Cholecalciferol","dosage":"Uống 1 viên buổi trưa (cách giờ uống Levothyroxine >= 4h)","quantity":30,"unit":"viên","days":30}]',
     'Bơi lội hoặc đạp xe tại chỗ 20 phút/ngày, tránh ngồi xổm.', CURRENT_DATE + 30,
     'X-quang gối thoái hóa giai đoạn II Kellgren-Lawrence, DEXA T-score -2.1 (thiếu xương).', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '20 days' + INTERVAL '7 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '20 days', CURRENT_TIMESTAMP - INTERVAL '20 days', 0),

    ('e0000000-0000-0000-0000-000000000160', 'AP-20261124-THG2',
     'b0000000-0000-0000-0000-000000000205', 'b0000000-0000-0000-0000-000000000107',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '14 hours 45 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261124-TG0002', '/consultation/e0000000-0000-0000-0000-000000000160',
     'PAID', 450000.00, 'STT 05', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261124-TG0002',
     'Đánh giá tiến triển sau 2 tuần tập vật lý trị liệu thoát vị đĩa đệm L4-L5',
     '{"bloodPressure":"122/78","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":173,"weight":69,"bmi":23.1,"spO2":98}',
     'M51.1', 'ICD-10', 'Thoát vị đĩa đệm L4-L5 đáp ứng điều trị bảo tồn',
     '[]',
     'Giảm 70% cơn đau lan chân, tiếp tục bài tập McKenzie tăng cường cơ lõi.', CURRENT_DATE + 30,
     'Không cần can thiệp phẫu thuật, tiên lượng hồi phục tốt.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '11 days' + INTERVAL '13 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '11 days', CURRENT_TIMESTAMP - INTERVAL '11 days', 0),

    ('e0000000-0000-0000-0000-000000000161', 'AP-20261201-THG3',
     'b0000000-0000-0000-0000-000000000032', 'b0000000-0000-0000-0000-000000000107',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '9 hours 30 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '10 hours 15 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 450000.00, 'STT 03', 'Phòng Khám 101 - Viện CTCH BV TWQĐ 108',
     'Đau khớp vai phải khi giơ tay cao, hạn chế gài khuy áo sau lưng',
     '{"bloodPressure":"128/80","heartRate":78,"temperature":36.6,"respiratoryRate":18,"height":168,"weight":64,"bmi":22.7,"spO2":98}',
     'M75.1', 'ICD-10', 'Viêm gân chóp xoay vai phải',
     '[{"drugName":"Paracetamol 500mg","activeIngredient":"Paracetamol","dosage":"Uống 1 viên khi đau nhiều (tránh NSAIDs do dị ứng)","quantity":10,"unit":"viên","days":5}]',
     'Siêu âm khớp vai cho thấy viêm bao hoạt dịch dưới mỏm cùng vai, tập con lắc Codman.', CURRENT_DATE + 14,
     'Lưu ý tránh tuyệt đối NSAIDs do bệnh nhân có tiền sử co thắt phế quản với Aspirin/NSAIDs.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '4 days' + INTERVAL '9 hours 20 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '4 days', 0),

-- Doctor 108 (ThS Diệp - Tai Mũi Họng TP.HCM): 3 completed
    ('e0000000-0000-0000-0000-000000000162', 'AP-20261117-DI01',
     'b0000000-0000-0000-0000-000000000035', 'b0000000-0000-0000-0000-000000000108',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '18 days' + INTERVAL '8 hours 20 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '18 days' + INTERVAL '8 hours 40 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 300000.00, 'STT 02', 'Phòng Khám 215 - Khoa TMH BV ĐH Y Dược',
     'Hắt hơi liên tục buổi sáng, ngứa mũi và chảy nước mũi trong',
     '{"bloodPressure":"114/72","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":160,"weight":52,"bmi":20.3,"spO2":99}',
     'J30.4', 'ICD-10', 'Viêm mũi dị ứng quanh năm',
     '[{"drugName":"Dymista Nasal Spray","activeIngredient":"Azelastine/Fluticasone","dosage":"Xịt mỗi bên mũi 1 nhát sáng tối","quantity":1,"unit":"lọ","days":30}]',
     'Vệ sinh chăn ga gối hàng tuần bằng nước nóng, tránh gió lạnh trực tiếp.', CURRENT_DATE + 30,
     'Niêm mạc mũi nhợt màu, phù nề điển hình viêm mũi dị ứng.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '18 days' + INTERVAL '8 hours 10 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '18 days', CURRENT_TIMESTAMP - INTERVAL '18 days', 0),

    ('e0000000-0000-0000-0000-000000000163', 'AP-20261125-DI02',
     'b0000000-0000-0000-0000-000000000209', 'b0000000-0000-0000-0000-000000000108',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '10 days' + INTERVAL '14 hours 20 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '10 days' + INTERVAL '14 hours 40 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261125-DI0002', '/consultation/e0000000-0000-0000-0000-000000000163',
     'PAID', 300000.00, 'STT 07', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261125-DI0002',
     'Tái khám sau đợt viêm amidan cấp và tư vấn chỉ định cắt amidan',
     '{"bloodPressure":"118/76","heartRate":72,"temperature":36.6,"respiratoryRate":17,"height":174,"weight":66,"bmi":21.8,"spO2":99}',
     'J35.0', 'ICD-10', 'Viêm amidan mạn tính tái phát nhiều lần',
     '[]',
     'Đáp ứng tiêu chuẩn Paradise xem xét cắt amidan chủ động nếu tái phát thêm trong 6 tháng tới.', CURRENT_DATE + 30,
     'Hiện amidan hết mủ, không sốt.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '10 days' + INTERVAL '14 hours 15 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '10 days', 0),

    ('e0000000-0000-0000-0000-000000000164', 'AP-20261202-DI03',
     'b0000000-0000-0000-0000-000000000204', 'b0000000-0000-0000-0000-000000000108',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '15 hours 40 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '16 hours',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 300000.00, 'STT 12', 'Phòng Khám 215 - Khoa TMH BV ĐH Y Dược',
     'Ù tai phải và cảm giác đầy tai sau chuyến bay',
     '{"bloodPressure":"112/72","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":162,"weight":54,"bmi":20.6,"spO2":99}',
     'H68.0', 'ICD-10', 'Rối loạn thông khí vòi nhĩ (Viêm vòi nhĩ)',
     '[{"drugName":"Otrivin 0.05%","activeIngredient":"Xylometazoline","dosage":"Xịt mũi trước 5 phút rồi làm nghiệm pháp Valsalva nhẹ, tối đa 5 ngày","quantity":1,"unit":"lọ","days":5}]',
     'Nhai kẹo cao su khi máy bay hạ cánh, tái khám nếu ù tai không giảm sau 1 tuần.', CURRENT_DATE + 7,
     'Màng nhĩ phải hơi lõm, đo nhĩ lượng đồ type C.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '15 hours 30 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days', 0),

-- Doctor 109 (TS Danh - Thận Tiết Niệu Chợ Rẫy): 3 completed
    ('e0000000-0000-0000-0000-000000000165', 'AP-20261118-DA01',
     'b0000000-0000-0000-0000-000000000034', 'b0000000-0000-0000-0000-000000000109',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '17 days' + INTERVAL '9 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '17 days' + INTERVAL '9 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 380000.00, 'STT 03', 'Phòng Khám 302 - Khoa Nội Thận BV Chợ Rẫy',
     'Kiểm tra chức năng thận eGFR và đạm niệu định kỳ',
     '{"bloodPressure":"128/80","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":172,"weight":73,"bmi":24.7,"spO2":98}',
     'N18.1', 'ICD-10', 'Theo dõi bảo tồn chức năng thận giai đoạn sớm',
     '[]',
     'Duy trì uống nước đều, tránh dùng thuốc giảm đau tự mua gây độc thận.', CURRENT_DATE + 90,
     'Creatinine 94 µmol/L, eGFR 84, vi đạm niệu âm tính.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '17 days' + INTERVAL '8 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '17 days', CURRENT_TIMESTAMP - INTERVAL '17 days', 0),

    ('e0000000-0000-0000-0000-000000000166', 'AP-20261126-DA02',
     'b0000000-0000-0000-0000-000000000201', 'b0000000-0000-0000-0000-000000000109',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '9 days' + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '9 days' + INTERVAL '14 hours 30 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261126-DA0002', '/consultation/e0000000-0000-0000-0000-000000000166',
     'PAID', 380000.00, 'STT 06', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261126-DA0002',
     'Tư vấn tầm soát tổn thương thận ở bệnh nhân tăng huyết áp lâu năm',
     '{"bloodPressure":"132/82","heartRate":70,"temperature":36.6,"respiratoryRate":17,"height":166,"weight":67,"bmi":24.3,"spO2":98}',
     'I12.9', 'ICD-10', 'Theo dõi thận ở bệnh nhân tăng huyết áp',
     '[]',
     'Kiểm soát huyết áp < 130/80 mmHg là biện pháp bảo vệ thận tốt nhất.', CURRENT_DATE + 60,
     'Đã giải thích rõ ý nghĩa các chỉ số Creatinine, eGFR và Kali máu.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '9 days' + INTERVAL '13 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '9 days', CURRENT_TIMESTAMP - INTERVAL '9 days', 0),

    ('e0000000-0000-0000-0000-000000000167', 'AP-20261202-DA03',
     'b0000000-0000-0000-0000-000000000207', 'b0000000-0000-0000-0000-000000000109',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '10 hours 30 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '11 hours',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 380000.00, 'STT 05', 'Phòng Khám 302 - Khoa Nội Thận BV Chợ Rẫy',
     'Nước tiểu có bọt nhẹ buổi sáng, muốn kiểm tra protein niệu',
     '{"bloodPressure":"120/78","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":170,"weight":66,"bmi":22.8,"spO2":98}',
     'R80.9', 'ICD-10', 'Theo dõi tiểu đạm (Protein niệu âm tính trên xét nghiệm)',
     '[]',
     'Tổng phân tích nước tiểu 10 thông số và tỷ lệ PCR niệu hoàn toàn âm tính.', CURRENT_DATE + 180,
     'Trấn an bệnh nhân, giải thích hiện tượng bọt do tốc độ dòng tiểu.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '10 hours 20 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days', 0),

-- Doctor 110 (BS CKII Mỹ Linh - Sản Phụ Khoa Hà Nội): 3 completed
    ('e0000000-0000-0000-0000-000000000168', 'AP-20261119-LI01',
     'b0000000-0000-0000-0000-000000000204', 'b0000000-0000-0000-0000-000000000110',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '16 days' + INTERVAL '9 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '16 days' + INTERVAL '9 hours 30 minutes',
     'COMPLETED', 'ONLINE', 'ROOM-20261119-LI0001', '/consultation/e0000000-0000-0000-0000-000000000168',
     'PAID', 420000.00, 'STT 03', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261119-LI0001',
     'Tư vấn kích thích rụng trứng an toàn và chuẩn bị mang thai cho bệnh nhân PCOS',
     '{"bloodPressure":"112/72","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":162,"weight":54,"bmi":20.6,"spO2":99}',
     'N97.0', 'ICD-10', 'Tư vấn hỗ trợ sinh sản & rụng trứng (PCOS)',
     '[{"drugName":"Acid Folic 5mg","activeIngredient":"Folic Acid","dosage":"Uống 1 viên buổi sáng","quantity":30,"unit":"viên","days":30}]',
     'Theo dõi nang noãn vào ngày thứ 10 của chu kỳ kinh tiếp theo.', CURRENT_DATE + 21,
     'Giải thích rõ lộ trình hỗ trợ sinh sản nhẹ nhàng từng bước.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '16 days' + INTERVAL '8 hours 55 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '16 days', CURRENT_TIMESTAMP - INTERVAL '16 days', 0),

    ('e0000000-0000-0000-0000-000000000169', 'AP-20261127-LI02',
     'b0000000-0000-0000-0000-000000000206', 'b0000000-0000-0000-0000-000000000110',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '8 days' + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '8 days' + INTERVAL '14 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 420000.00, 'STT 05', 'Phòng Khám 201 - BV Phụ Sản Trung Ương',
     'Khám phụ khoa định kỳ và tư vấn chăm sóc sức khỏe tuổi mãn kinh',
     '{"bloodPressure":"126/78","heartRate":68,"temperature":36.6,"respiratoryRate":17,"height":156,"weight":55,"bmi":22.6,"spO2":98}',
     'N95.1', 'ICD-10', 'Khô âm đạo và rối loạn tiền/hậu mãn kinh',
     '[{"drugName":"Vagifem 10mcg","activeIngredient":"Estradiol đặt tại chỗ","dosage":"Đặt 1 viên tuần 2 lần theo hướng dẫn","quantity":8,"unit":"viên","days":28}]',
     'Siêu âm tử cung phần phụ bình thường, duy trì tập sàn chậu Kegel.', CURRENT_DATE + 60,
     'Tư vấn tận tình, giải tỏa lo lắng cho bệnh nhân lớn tuổi.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '8 days' + INTERVAL '13 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '8 days', CURRENT_TIMESTAMP - INTERVAL '8 days', 0),

    ('e0000000-0000-0000-0000-000000000170', 'AP-20261202-LI03',
     'b0000000-0000-0000-0000-000000000208', 'b0000000-0000-0000-0000-000000000110',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '10 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '10 hours 30 minutes',
     'COMPLETED', 'IN_PERSON', NULL, NULL, 'PAID', 420000.00, 'STT 04', 'Phòng Khám 201 - BV Phụ Sản Trung Ương',
     'Đau bụng kinh nhiều ngày đầu chu kỳ và tư vấn tiêm vaccine HPV',
     '{"bloodPressure":"110/70","heartRate":74,"temperature":36.6,"respiratoryRate":17,"height":161,"weight":50,"bmi":19.3,"spO2":99}',
     'N94.4', 'ICD-10', 'Đau bụng kinh nguyên phát',
     '[{"drugName":"Spasmaverine 40mg","activeIngredient":"Alverine citrate","dosage":"Uống 1 viên khi đau bụng kinh","quantity":10,"unit":"viên","days":5}]',
     'Chườm ấm vùng bụng dưới và tiêm đủ 3 mũi Gardasil 9.', CURRENT_DATE + 30,
     'Siêu âm không có u nang lạc nội mạc tử cung hay u xơ.', NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '9 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days', 0),

-- -------------------------------------------------------------------
-- B. TODAY LIVE APPOINTMENTS (CHECKED_IN & IN_PROGRESS for Doctor Workstation)
-- -------------------------------------------------------------------
    ('e0000000-0000-0000-0000-000000000171', 'AP-20261204-LIVE01',
     'b0000000-0000-0000-0000-000000000031', 'b0000000-0000-0000-0000-000000000010',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '9 hours',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '9 hours 30 minutes',
     'IN_PROGRESS', 'ONLINE', 'ROOM-20261204-LIVE01', '/consultation/e0000000-0000-0000-0000-000000000171',
     'PAID', 450000.00, 'STT 01', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261204-LIVE01',
     'Tái khám đánh giá đáp ứng thuốc Betaloc và Lipitor sau 1 tuần, mang kèm phiếu xét nghiệm lipid mới',
     '{"bloodPressure":"128/80","heartRate":72,"temperature":36.7,"respiratoryRate":17,"height":165,"weight":58,"bmi":21.3,"spO2":98}',
     NULL, 'ICD-10', NULL, NULL, NULL, NULL, NULL,
     '22000000-0000-0000-0000-000000000101', '11000000-0000-0000-0000-000000000101',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '8 hours 52 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP, 0),

    ('e0000000-0000-0000-0000-000000000172', 'AP-20261204-LIVE02',
     'b0000000-0000-0000-0000-000000000201', 'b0000000-0000-0000-0000-000000000010',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '9 hours 30 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '10 hours',
     'CHECKED_IN', 'IN_PERSON', NULL, NULL, 'PAID', 450000.00, 'STT 02', 'Phòng Khám 204 - Khoa Can Thiệp Tim Mạch',
     'Hội chẩn chuyên khoa Tim mạch về chỉ số Troponin cũ và chỉnh đơn thuốc',
     NULL, NULL, 'ICD-10', NULL, NULL, NULL, NULL, NULL,
     '22000000-0000-0000-0000-000000000105', '11000000-0000-0000-0000-000000000201',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '9 hours 15 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP, 0),

    ('e0000000-0000-0000-0000-000000000173', 'AP-20261204-LIVE03',
     'b0000000-0000-0000-0000-000000000032', 'b0000000-0000-0000-0000-000000000011',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '10 hours',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '10 hours 30 minutes',
     'IN_PROGRESS', 'ONLINE', 'ROOM-20261204-LIVE03', '/consultation/e0000000-0000-0000-0000-000000000173',
     'PAID', 400000.00, 'STT 01', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261204-LIVE03',
     'Theo dõi tình trạng khó thở về đêm sau tuần đầu đổi bình hít mới',
     '{"bloodPressure":"126/80","heartRate":78,"temperature":36.6,"respiratoryRate":18,"height":168,"weight":64,"bmi":22.7,"spO2":97}',
     NULL, 'ICD-10', NULL, NULL, NULL, NULL, NULL,
     '22000000-0000-0000-0000-000000000102', '11000000-0000-0000-0000-000000000102',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '9 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP, 0),

    ('e0000000-0000-0000-0000-000000000174', 'AP-20261204-LIVE04',
     'b0000000-0000-0000-0000-000000000207', 'b0000000-0000-0000-0000-000000000012',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '10 hours 30 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '11 hours',
     'CHECKED_IN', 'IN_PERSON', NULL, NULL, 'PAID', 350000.00, 'STT 03', 'Phòng Khám 312 - Khoa Nội Tiêu Hóa',
     'Kiểm tra men gan sau 2 tuần điều trị viêm gan B',
     NULL, NULL, 'ICD-10', NULL, NULL, NULL, NULL, NULL,
     '22000000-0000-0000-0000-000000000109', '11000000-0000-0000-0000-000000000207',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '10 hours 15 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP, 0),

    ('e0000000-0000-0000-0000-000000000175', 'AP-20261204-LIVE05',
     'b0000000-0000-0000-0000-000000000201', 'b0000000-0000-0000-0000-000000000101',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '14 hours 30 minutes',
     'IN_PROGRESS', 'IN_PERSON', NULL, NULL, 'PAID', 300000.00, 'STT 01', 'Phòng Khám 101 - Khoa Tim Mạch BVĐK Bình Định',
     'Đo huyết áp và kiểm tra điện tâm đồ định kỳ tại Quy Nhơn',
     '{"bloodPressure":"130/80","heartRate":70,"temperature":36.6,"respiratoryRate":17,"height":166,"weight":67,"bmi":24.3,"spO2":98}',
     NULL, 'ICD-10', NULL, NULL, NULL, NULL, NULL,
     NULL, NULL,
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '13 hours 50 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP, 0),

    ('e0000000-0000-0000-0000-000000000176', 'AP-20261204-LIVE06',
     'b0000000-0000-0000-0000-000000000202', 'b0000000-0000-0000-0000-000000000102',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '14 hours 20 minutes',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '14 hours 40 minutes',
     'CHECKED_IN', 'ONLINE', 'ROOM-20261204-LIVE06', '/consultation/e0000000-0000-0000-0000-000000000176',
     'PAID', 250000.00, 'STT 02', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261204-LIVE06',
     'Tái khám da mặt sau 10 ngày bôi kem phục hồi hàng rào da',
     NULL, NULL, 'ICD-10', NULL, NULL, NULL, NULL, NULL,
     '22000000-0000-0000-0000-000000000111', '11000000-0000-0000-0000-000000000202',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '14 hours 10 minutes', NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP, 0),

-- -------------------------------------------------------------------
-- C. UPCOMING SCHEDULED APPOINTMENTS (ONLINE & IN_PERSON, PAID & UNPAID)
-- -------------------------------------------------------------------
    ('e0000000-0000-0000-0000-000000000177', 'AP-20261205-UP01',
     'b0000000-0000-0000-0000-000000000031', 'b0000000-0000-0000-0000-000000000101',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '1 day 9 hours',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '1 day 9 hours 30 minutes',
     'SCHEDULED', 'ONLINE', 'ROOM-20261205-UP0001', '/consultation/e0000000-0000-0000-0000-000000000177',
     'PAID', 300000.00, 'STT 03', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261205-UP0001',
     'Tư vấn trực tuyến đọc chỉ số huyết áp theo dõi 14 ngày', NULL, NULL, 'ICD-10', NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),

    ('e0000000-0000-0000-0000-000000000178', 'AP-20261206-UP02',
     'b0000000-0000-0000-0000-000000000203', 'b0000000-0000-0000-0000-000000000104',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '2 days 10 hours',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '2 days 10 hours 30 minutes',
     'SCHEDULED', 'IN_PERSON', NULL, NULL, 'PAID', 340000.00, 'STT 04', 'Phòng Khám 202 - Khoa Nội Tiết BV Đà Nẵng',
     'Tái khám xét nghiệm đường huyết đói sau 3 tuần dùng Metformin', NULL, NULL, 'ICD-10', NULL, NULL, NULL, NULL, NULL,
     '22000000-0000-0000-0000-000000000106', NULL, NULL, NULL, NULL, NULL, NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),

    ('e0000000-0000-0000-0000-000000000179', 'AP-20261206-UP03',
     'b0000000-0000-0000-0000-000000000205', 'b0000000-0000-0000-0000-000000000107',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '2 days 14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '2 days 14 hours 45 minutes',
     'SCHEDULED', 'IN_PERSON', NULL, NULL, 'UNPAID', 450000.00, 'STT 05', 'Phòng Khám 101 - Viện CTCH BV TWQĐ 108',
     'Đánh giá phục hồi cột sống thắt lưng và tư vấn bài tập nâng cao', NULL, NULL, 'ICD-10', NULL, NULL, NULL, NULL, NULL,
     '22000000-0000-0000-0000-000000000112', NULL, NULL, NULL, NULL, NULL, NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),

    ('e0000000-0000-0000-0000-000000000180', 'AP-20261207-UP04',
     'b0000000-0000-0000-0000-000000000208', 'b0000000-0000-0000-0000-000000000019',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '3 days 9 hours',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '3 days 9 hours 30 minutes',
     'SCHEDULED', 'ONLINE', 'ROOM-20261207-UP0004', '/consultation/e0000000-0000-0000-0000-000000000180',
     'PAID', 300000.00, 'STT 02', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261207-UP0004',
     'Đánh giá nhật ký cơn đau đầu Migraine sau 3 tuần dùng thuốc dự phòng', NULL, NULL, 'ICD-10', NULL, NULL, NULL, NULL, NULL,
     NULL, '11000000-0000-0000-0000-000000000208', NULL, NULL, NULL, NULL, NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),

    ('e0000000-0000-0000-0000-000000000181', 'AP-20261208-UP05',
     'b0000000-0000-0000-0000-000000000209', 'b0000000-0000-0000-0000-000000000020',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '4 days 10 hours',
     date_trunc('day', CURRENT_TIMESTAMP) + INTERVAL '4 days 10 hours 20 minutes',
     'SCHEDULED', 'IN_PERSON', NULL, NULL, 'UNPAID', 300000.00, 'STT 06', 'Phòng Khám 104 - Khoa Mũi Xoang',
     'Nội soi kiểm tra họng thanh quản định kỳ', NULL, NULL, 'ICD-10', NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),

-- -------------------------------------------------------------------
-- D. CANCELLED (WITH REFUND POLICY METADATA) & NO_SHOW APPOINTMENTS
-- -------------------------------------------------------------------
    ('e0000000-0000-0000-0000-000000000182', 'AP-20261127-CXL1',
     'b0000000-0000-0000-0000-000000000031', 'b0000000-0000-0000-0000-000000000012',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '5 days' + INTERVAL '14 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '5 days' + INTERVAL '14 hours 30 minutes',
     'CANCELLED', 'IN_PERSON', NULL, NULL, 'REFUNDED', 350000.00, 'STT 10', 'Phòng Khám 312 - Khoa Nội Tiêu Hóa',
     'Đau bụng nhẹ vùng thượng vị', NULL, NULL, 'ICD-10', NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL,
     'Bệnh nhân chủ động hủy lịch trước giờ khám 48 giờ do đi công tác đột xuất.',
     350000.00, 100, CURRENT_TIMESTAMP - INTERVAL '7 days',
     'Hoàn 100% phí khám theo chính sách hủy trước >= 24 giờ.',
     CURRENT_TIMESTAMP - INTERVAL '8 days', CURRENT_TIMESTAMP - INTERVAL '7 days', 0),

    ('e0000000-0000-0000-0000-000000000183', 'AP-20261129-CXL2',
     'b0000000-0000-0000-0000-000000000203', 'b0000000-0000-0000-0000-000000000105',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '15 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '3 days' + INTERVAL '15 hours 30 minutes',
     'CANCELLED', 'ONLINE', 'ROOM-20261129-CXL2', '/consultation/e0000000-0000-0000-0000-000000000183',
     'REFUNDED', 290000.00, 'STT 08', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261129-CXL2',
     'Tư vấn rối loạn giấc ngủ', NULL, NULL, 'ICD-10', NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL,
     'Bệnh nhân hủy trước giờ khám 12 giờ do trùng lịch họp.',
     145000.00, 50, CURRENT_TIMESTAMP - INTERVAL '4 days',
     'Hoàn 50% phí khám theo chính sách hủy từ 2 giờ đến dưới 24 giờ trước giờ hẹn.',
     CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '4 days', 0),

    ('e0000000-0000-0000-0000-000000000184', 'AP-20261201-CXL3',
     'b0000000-0000-0000-0000-000000000204', 'b0000000-0000-0000-0000-000000000017',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '2 days' + INTERVAL '16 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '2 days' + INTERVAL '16 hours 30 minutes',
     'CANCELLED', 'IN_PERSON', NULL, NULL, 'PAID', 450000.00, 'STT 14', 'Phòng Khám 208 - Khoa Sản Phụ Khoa',
     'Khám phụ khoa định kỳ', NULL, NULL, 'ICD-10', NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL,
     'Bệnh nhân hủy sát giờ khám (còn dưới 2 giờ).',
     0.00, 0, CURRENT_TIMESTAMP - INTERVAL '2 days',
     'Không hoàn phí (0%) do hủy muộn dưới 2 giờ trước giờ khám.',
     CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '2 days', 0),

    ('e0000000-0000-0000-0000-000000000185', 'AP-20261126-NOS1',
     'b0000000-0000-0000-0000-000000000209', 'b0000000-0000-0000-0000-000000000018',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '8 days' + INTERVAL '16 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '8 days' + INTERVAL '16 hours 30 minutes',
     'NO_SHOW', 'IN_PERSON', NULL, NULL, 'PAID', 250000.00, 'STT 12', 'Phòng Khám 105 - Khoa Khám Bệnh & Tầm Soát Đa Khoa',
     'Khám tổng quát', NULL, NULL, 'ICD-10', NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, 'Bệnh nhân không đến làm thủ tục và không báo hủy.', NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '8 days', 0),

    ('e0000000-0000-0000-0000-000000000186', 'AP-20261130-NOS2',
     'b0000000-0000-0000-0000-000000000210', 'b0000000-0000-0000-0000-000000000108',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '5 days' + INTERVAL '16 hours',
     date_trunc('day', CURRENT_TIMESTAMP) - INTERVAL '5 days' + INTERVAL '16 hours 20 minutes',
     'NO_SHOW', 'ONLINE', 'ROOM-20261130-NOS2', '/consultation/e0000000-0000-0000-0000-000000000186',
     'UNPAID', 300000.00, 'STT 11', 'Phòng Khám Trực Tuyến (Online) - ROOM-20261130-NOS2',
     'Khám nghẹt mũi buổi sáng', NULL, NULL, 'ICD-10', NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, 'Bệnh nhân vắng mặt quá thời gian chờ.', NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '6 days', CURRENT_TIMESTAMP - INTERVAL '5 days', 0)
ON CONFLICT DO NOTHING;


-- ===================================================================
-- 8. SEED 71 DOCTOR REVIEWS (5★ DOWN TO 2★) FOR ALL 22 VERIFIED DOCTORS
--    & RECALCULATE doctor_profiles.rating & review_count ACCURATELY
-- ===================================================================
INSERT INTO doctor_reviews (
    id, appointment_id, doctor_id, patient_id, rating, comment, tags, created_at, updated_at
) VALUES
    -- Existing V2 appointment e0000000-...-0004 (BS Đức - Thận)
    ('a1000000-0000-0000-0000-000000000100', 'e0000000-0000-0000-0000-000000000004', 'b0000000-0000-0000-0000-000000000015', 'b0000000-0000-0000-0000-000000000034',
     5, 'Bác sĩ Đức xem siêu âm sỏi thận rất kỹ, giải thích cặn kẽ chế độ ăn kiêng purin giúp hạ acid uric.',
     'Chuyên môn cao, Giải thích dễ hiểu, Kê đơn hiệu quả', CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '4 days'),

    -- Doctor 10 (GS An): +4 reviews (5, 5, 4, 5) -> avg 4.80 (5 total w/ V17)
    ('a1000000-0000-0000-0000-000000000101', 'e0000000-0000-0000-0000-000000000101', 'b0000000-0000-0000-0000-000000000010', 'b0000000-0000-0000-0000-000000000032',
     5, 'Giáo sư An thăm khám rất kỹ, nhắc nhở rõ các loại thuốc cần tránh vì tôi có tiền sử hen phế quản.',
     'Chuyên môn cao, Tận tâm, Lắng nghe người bệnh', CURRENT_TIMESTAMP - INTERVAL '25 days', CURRENT_TIMESTAMP - INTERVAL '25 days'),
    ('a1000000-0000-0000-0000-000000000102', 'e0000000-0000-0000-0000-000000000102', 'b0000000-0000-0000-0000-000000000010', 'b0000000-0000-0000-0000-000000000201',
     5, 'Khám từ xa từ Quy Nhơn nhưng bác sĩ đọc kết quả xét nghiệm lipid máu cực kỳ chi tiết, đổi thuốc huyết áp hết ho hẳn.',
     'Tận tâm, Kê đơn hiệu quả, Giải thích dễ hiểu', CURRENT_TIMESTAMP - INTERVAL '20 days', CURRENT_TIMESTAMP - INTERVAL '20 days'),
    ('a1000000-0000-0000-0000-000000000103', 'e0000000-0000-0000-0000-000000000103', 'b0000000-0000-0000-0000-000000000010', 'b0000000-0000-0000-0000-000000000203',
     4, 'Bác sĩ tư vấn rất chuyên nghiệp và trấn an tâm lý tốt. Phòng chờ buổi chiều hơi đông nên trễ khoảng 10 phút.',
     'Chuyên môn cao, Thân thiện', CURRENT_TIMESTAMP - INTERVAL '15 days', CURRENT_TIMESTAMP - INTERVAL '15 days'),
    ('a1000000-0000-0000-0000-000000000104', 'e0000000-0000-0000-0000-000000000104', 'b0000000-0000-0000-0000-000000000010', 'b0000000-0000-0000-0000-000000000206',
     5, 'Mẹ tôi lớn tuổi đi khám bác sĩ ân cần dặn dò từng viên thuốc và liên kết phối hợp với khoa Nội tiết.',
     'Tận tâm, Đúng giờ, Lắng nghe người bệnh', CURRENT_TIMESTAMP - INTERVAL '7 days', CURRENT_TIMESTAMP - INTERVAL '7 days'),

    -- Doctor 11 (PGS Hương): +3 reviews (5, 4, 5) -> avg 4.75 (4 total w/ V17)
    ('a1000000-0000-0000-0000-000000000105', 'e0000000-0000-0000-0000-000000000105', 'b0000000-0000-0000-0000-000000000011', 'b0000000-0000-0000-0000-000000000035',
     5, 'Cô Hương khám nhẹ nhàng, không lạm dụng kháng sinh khi chưa cần thiết, uống thuốc long đờm vài ngày là khỏi.',
     'Chuyên môn cao, Kê đơn hiệu quả, Tận tâm', CURRENT_TIMESTAMP - INTERVAL '23 days', CURRENT_TIMESTAMP - INTERVAL '23 days'),
    ('a1000000-0000-0000-0000-000000000106', 'e0000000-0000-0000-0000-000000000106', 'b0000000-0000-0000-0000-000000000011', 'b0000000-0000-0000-0000-000000000205',
     4, 'Tư vấn online rõ ràng về phòng tránh dị ứng bụi mịn, âm thanh video ổn định.',
     'Giải thích dễ hiểu, Đúng giờ', CURRENT_TIMESTAMP - INTERVAL '16 days', CURRENT_TIMESTAMP - INTERVAL '16 days'),
    ('a1000000-0000-0000-0000-000000000107', 'e0000000-0000-0000-0000-000000000107', 'b0000000-0000-0000-0000-000000000011', 'b0000000-0000-0000-0000-000000000032',
     5, 'Tái khám kiểm soát hen rất ổn, bác sĩ chỉnh kỹ thuật hít giúp giảm hẳn cơn khó thở về đêm.',
     'Tận tâm, Chuyên môn cao, Kê đơn hiệu quả', CURRENT_TIMESTAMP - INTERVAL '6 days', CURRENT_TIMESTAMP - INTERVAL '6 days'),

    -- Doctor 12 (BS Tuấn): +3 reviews (5, 4, 3) -> avg 4.25 (4 total w/ V17)
    ('a1000000-0000-0000-0000-000000000108', 'e0000000-0000-0000-0000-000000000108', 'b0000000-0000-0000-0000-000000000012', 'b0000000-0000-0000-0000-000000000031',
     5, 'Bác sĩ Tuấn phân tích rất kỹ thực đơn FODMAP cho hội chứng ruột kích thích, cải thiện rất tốt.',
     'Giải thích dễ hiểu, Kê đơn hiệu quả', CURRENT_TIMESTAMP - INTERVAL '21 days', CURRENT_TIMESTAMP - INTERVAL '21 days'),
    ('a1000000-0000-0000-0000-000000000109', 'e0000000-0000-0000-0000-000000000109', 'b0000000-0000-0000-0000-000000000012', 'b0000000-0000-0000-0000-000000000034',
     4, 'Kê đơn thuốc dạ dày phù hợp, giải đáp đầy đủ thắc mắc qua video call.',
     'Thân thiện, Kê đơn hiệu quả', CURRENT_TIMESTAMP - INTERVAL '13 days', CURRENT_TIMESTAMP - INTERVAL '13 days'),
    ('a1000000-0000-0000-0000-000000000110', 'e0000000-0000-0000-0000-000000000110', 'b0000000-0000-0000-0000-000000000012', 'b0000000-0000-0000-0000-000000000033',
     3, 'Chuyên môn tốt nhưng hôm tôi khám trực tiếp có ca cấp cứu nội soi nên phải chờ thêm gần 30 phút.',
     'Chuyên môn cao', CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '5 days'),

    -- Doctor 13 (TS Thảo): 4 reviews (5, 5, 4, 5) -> avg 4.75
    ('a1000000-0000-0000-0000-000000000111', 'e0000000-0000-0000-0000-000000000111', 'b0000000-0000-0000-0000-000000000013', 'b0000000-0000-0000-0000-000000000035',
     5, 'Bác sĩ Thảo kê kem dưỡng phục hồi và bôi ngắn ngày giúp viêm da cơ địa dịu hẳn sau 4 ngày.',
     'Kê đơn hiệu quả, Tận tâm, Thân thiện', CURRENT_TIMESTAMP - INTERVAL '24 days', CURRENT_TIMESTAMP - INTERVAL '24 days'),
    ('a1000000-0000-0000-0000-000000000112', 'e0000000-0000-0000-0000-000000000112', 'b0000000-0000-0000-0000-000000000013', 'b0000000-0000-0000-0000-000000000208',
     5, 'Hướng dẫn routine chăm sóc da mụn khoa học, không bán mỹ phẩm kèm theo nên rất yên tâm.',
     'Giải thích dễ hiểu, Chuyên môn cao', CURRENT_TIMESTAMP - INTERVAL '18 days', CURRENT_TIMESTAMP - INTERVAL '18 days'),
    ('a1000000-0000-0000-0000-000000000113', 'e0000000-0000-0000-0000-000000000113', 'b0000000-0000-0000-0000-000000000013', 'b0000000-0000-0000-0000-000000000204',
     4, 'Bác sĩ tìm ra nguyên nhân rụng tóc liên quan thiếu sắt và nội tiết, tư vấn rất có tâm.',
     'Lắng nghe người bệnh, Chuyên môn cao', CURRENT_TIMESTAMP - INTERVAL '11 days', CURRENT_TIMESTAMP - INTERVAL '11 days'),
    ('a1000000-0000-0000-0000-000000000114', 'e0000000-0000-0000-0000-000000000114', 'b0000000-0000-0000-0000-000000000013', 'b0000000-0000-0000-0000-000000000033',
     5, 'Khám online rất nhanh gọn, đúng giờ, tối uống thuốc hết ngứa ngủ ngon hẳn.',
     'Đúng giờ, Kê đơn hiệu quả', CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '4 days'),

    -- Doctor 14 (ThS Toàn): 3 reviews (5, 4, 5) -> avg 4.67
    ('a1000000-0000-0000-0000-000000000115', 'e0000000-0000-0000-0000-000000000115', 'b0000000-0000-0000-0000-000000000014', 'b0000000-0000-0000-0000-000000000205',
     5, 'Bác sĩ Toàn đọc phim MRI rất kỹ, ưu tiên điều trị bảo tồn và tập vật lý trị liệu thay vì vội chỉ định mổ.',
     'Chuyên môn cao, Tận tâm, Giải thích dễ hiểu', CURRENT_TIMESTAMP - INTERVAL '22 days', CURRENT_TIMESTAMP - INTERVAL '22 days'),
    ('a1000000-0000-0000-0000-000000000116', 'e0000000-0000-0000-0000-000000000116', 'b0000000-0000-0000-0000-000000000014', 'b0000000-0000-0000-0000-000000000201',
     4, 'Thị phạm bài tập cổ vai gáy qua video rất dễ làm theo tại nhà.',
     'Thân thiện, Giải thích dễ hiểu', CURRENT_TIMESTAMP - INTERVAL '14 days', CURRENT_TIMESTAMP - INTERVAL '14 days'),
    ('a1000000-0000-0000-0000-000000000117', 'e0000000-0000-0000-0000-000000000117', 'b0000000-0000-0000-0000-000000000014', 'b0000000-0000-0000-0000-000000000034',
     5, 'Xử trí cơn đau ngón chân cái cấp rất nhanh, 2 ngày sau đi lại bình thường.',
     'Kê đơn hiệu quả, Đúng giờ', CURRENT_TIMESTAMP - INTERVAL '7 days', CURRENT_TIMESTAMP - INTERVAL '7 days'),

    -- Doctor 15 (TS Đức): +2 reviews (4, 5) -> avg 4.67 (3 total w/ 0100)
    ('a1000000-0000-0000-0000-000000000118', 'e0000000-0000-0000-0000-000000000118', 'b0000000-0000-0000-0000-000000000015', 'b0000000-0000-0000-0000-000000000031',
     4, 'Bác sĩ để ý rất kỹ hồ sơ dị ứng kháng sinh của tôi để chọn thuốc liều duy nhất an toàn.',
     'Tận tâm, Kê đơn hiệu quả', CURRENT_TIMESTAMP - INTERVAL '19 days', CURRENT_TIMESTAMP - INTERVAL '19 days'),
    ('a1000000-0000-0000-0000-000000000119', 'e0000000-0000-0000-0000-000000000119', 'b0000000-0000-0000-0000-000000000015', 'b0000000-0000-0000-0000-000000000203',
     5, 'Tư vấn tầm soát biến chứng thận rõ ràng, không gây hoang mang cho người bệnh.',
     'Giải thích dễ hiểu, Lắng nghe người bệnh', CURRENT_TIMESTAMP - INTERVAL '9 days', CURRENT_TIMESTAMP - INTERVAL '9 days'),

    -- Doctor 16 (BS Tâm): 4 reviews (5, 5, 5, 4) -> avg 4.75
    ('a1000000-0000-0000-0000-000000000120', 'e0000000-0000-0000-0000-000000000120', 'b0000000-0000-0000-0000-000000000016', 'b0000000-0000-0000-0000-000000000035',
     5, 'Bác sĩ Tâm rất mát tay và yêu trẻ, bé nhà mình hợp tác khám không khóc chút nào.',
     'Thân thiện, Tận tâm, Kê đơn hiệu quả', CURRENT_TIMESTAMP - INTERVAL '25 days', CURRENT_TIMESTAMP - INTERVAL '25 days'),
    ('a1000000-0000-0000-0000-000000000121', 'e0000000-0000-0000-0000-000000000121', 'b0000000-0000-0000-0000-000000000016', 'b0000000-0000-0000-0000-000000000204',
     5, 'Tư vấn thực đơn ăn dặm tăng cân cực kỳ chi tiết và thực tế cho mẹ bỉm.',
     'Giải thích dễ hiểu, Lắng nghe người bệnh', CURRENT_TIMESTAMP - INTERVAL '17 days', CURRENT_TIMESTAMP - INTERVAL '17 days'),
    ('a1000000-0000-0000-0000-000000000122', 'e0000000-0000-0000-0000-000000000122', 'b0000000-0000-0000-0000-000000000016', 'b0000000-0000-0000-0000-000000000202',
     5, 'Bác sĩ chẩn đoán chính xác sốt phát ban lành tính, giúp gia đình bớt lo lắng.',
     'Chuyên môn cao, Tận tâm', CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '10 days'),
    ('a1000000-0000-0000-0000-000000000123', 'e0000000-0000-0000-0000-000000000123', 'b0000000-0000-0000-0000-000000000016', 'b0000000-0000-0000-0000-000000000031',
     4, 'Lập lịch tiêm nhắc lại đầy đủ, rõ ràng, đúng giờ hẹn online.',
     'Đúng giờ, Thân thiện', CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '4 days'),

    -- Doctor 17 (PGS Yến): 4 reviews (5, 5, 4, 5) -> avg 4.75
    ('a1000000-0000-0000-0000-000000000124', 'e0000000-0000-0000-0000-000000000124', 'b0000000-0000-0000-0000-000000000017', 'b0000000-0000-0000-0000-000000000204',
     5, 'Cô Yến tư vấn điều trị PCOS rất nhẹ nhàng, không tạo áp lực tâm lý, theo dõi sát sao.',
     'Chuyên môn cao, Tận tâm, Lắng nghe người bệnh', CURRENT_TIMESTAMP - INTERVAL '23 days', CURRENT_TIMESTAMP - INTERVAL '23 days'),
    ('a1000000-0000-0000-0000-000000000125', 'e0000000-0000-0000-0000-000000000125', 'b0000000-0000-0000-0000-000000000017', 'b0000000-0000-0000-0000-000000000202',
     5, 'Rất hài lòng với buổi tư vấn tiền mang thai, mọi mũi tiêm và vi chất đều được ghi chú rõ.',
     'Giải thích dễ hiểu, Đúng giờ', CURRENT_TIMESTAMP - INTERVAL '16 days', CURRENT_TIMESTAMP - INTERVAL '16 days'),
    ('a1000000-0000-0000-0000-000000000126', 'e0000000-0000-0000-0000-000000000126', 'b0000000-0000-0000-0000-000000000017', 'b0000000-0000-0000-0000-000000000031',
     4, 'Thủ thuật tầm soát nhẹ nhàng, phòng khám sạch sẽ riêng tư.',
     'Cơ sở vật chất tốt, Thân thiện', CURRENT_TIMESTAMP - INTERVAL '11 days', CURRENT_TIMESTAMP - INTERVAL '11 days'),
    ('a1000000-0000-0000-0000-000000000127', 'e0000000-0000-0000-0000-000000000127', 'b0000000-0000-0000-0000-000000000017', 'b0000000-0000-0000-0000-000000000208',
     5, 'Bác sĩ giải thích nguyên nhân do kháng sinh và kê viên đặt dứt điểm chỉ sau 1 lần.',
     'Kê đơn hiệu quả, Tận tâm', CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '5 days'),

    -- Doctor 18 (BS Huy): 3 reviews (4, 5, 4) -> avg 4.33
    ('a1000000-0000-0000-0000-000000000128', 'e0000000-0000-0000-0000-000000000128', 'b0000000-0000-0000-0000-000000000018', 'b0000000-0000-0000-0000-000000000209',
     4, 'Khám tổng quát nhanh gọn, quy trình xét nghiệm và nhận kết quả trong buổi sáng.',
     'Đúng giờ, Cơ sở vật chất tốt', CURRENT_TIMESTAMP - INTERVAL '22 days', CURRENT_TIMESTAMP - INTERVAL '22 days'),
    ('a1000000-0000-0000-0000-000000000129', 'e0000000-0000-0000-0000-000000000129', 'b0000000-0000-0000-0000-000000000018', 'b0000000-0000-0000-0000-000000000203',
     5, 'Bác sĩ Huy chỉ ra thói quen ăn trưa nhiều tinh bột gây buồn ngủ và gợi ý tầm soát đường huyết kịp thời.',
     'Giải thích dễ hiểu, Tận tâm', CURRENT_TIMESTAMP - INTERVAL '14 days', CURRENT_TIMESTAMP - INTERVAL '14 days'),
    ('a1000000-0000-0000-0000-000000000130', 'e0000000-0000-0000-0000-000000000130', 'b0000000-0000-0000-0000-000000000018', 'b0000000-0000-0000-0000-000000000033',
     4, 'Hướng dẫn cách phòng tránh tụt huyết áp tư thế dễ hiểu, bác sĩ thân thiện.',
     'Thân thiện, Giải thích dễ hiểu', CURRENT_TIMESTAMP - INTERVAL '6 days', CURRENT_TIMESTAMP - INTERVAL '6 days'),

    -- Doctor 19 (BS CKII Long): 3 reviews (5, 4, 5) -> avg 4.67
    ('a1000000-0000-0000-0000-000000000131', 'e0000000-0000-0000-0000-000000000131', 'b0000000-0000-0000-0000-000000000019', 'b0000000-0000-0000-0000-000000000208',
     5, 'Bác sĩ Long tư vấn thuốc cắt cơn và dự phòng Migraine rất chuẩn, tháng này giảm hẳn số cơn đau đầu.',
     'Chuyên môn cao, Kê đơn hiệu quả', CURRENT_TIMESTAMP - INTERVAL '20 days', CURRENT_TIMESTAMP - INTERVAL '20 days'),
    ('a1000000-0000-0000-0000-000000000132', 'e0000000-0000-0000-0000-000000000132', 'b0000000-0000-0000-0000-000000000019', 'b0000000-0000-0000-0000-000000000031',
     4, 'Nghiệm pháp Epley tại phòng khám giúp tôi hết chóng mặt xoay tròn ngay hôm sau.',
     'Chuyên môn cao, Tận tâm', CURRENT_TIMESTAMP - INTERVAL '12 days', CURRENT_TIMESTAMP - INTERVAL '12 days'),
    ('a1000000-0000-0000-0000-000000000133', 'e0000000-0000-0000-0000-000000000133', 'b0000000-0000-0000-0000-000000000019', 'b0000000-0000-0000-0000-000000000205',
     5, 'Bác sĩ chẩn đoán hội chứng ống cổ tay và hướng dẫn đổi tư thế gõ máy tính cực kỳ hữu ích.',
     'Giải thích dễ hiểu, Đúng giờ', CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '4 days'),

    -- Doctor 20 (ThS Khang): 3 reviews (5, 3, 5) -> avg 4.33
    ('a1000000-0000-0000-0000-000000000134', 'e0000000-0000-0000-0000-000000000134', 'b0000000-0000-0000-0000-000000000020', 'b0000000-0000-0000-0000-000000000209',
     5, 'Bác sĩ kê kháng sinh đúng phổ và tránh được thuốc tôi dị ứng, hết đau họng nhanh.',
     'Kê đơn hiệu quả, Tận tâm', CURRENT_TIMESTAMP - INTERVAL '21 days', CURRENT_TIMESTAMP - INTERVAL '21 days'),
    ('a1000000-0000-0000-0000-000000000135', 'e0000000-0000-0000-0000-000000000135', 'b0000000-0000-0000-0000-000000000020', 'b0000000-0000-0000-0000-000000000035',
     3, 'Nội soi mũi hơi khó chịu nhẹ nhưng bác sĩ thao tác nhanh, thuốc xịt dùng có hiệu quả.',
     'Kê đơn hiệu quả', CURRENT_TIMESTAMP - INTERVAL '13 days', CURRENT_TIMESTAMP - INTERVAL '13 days'),
    ('a1000000-0000-0000-0000-000000000136', 'e0000000-0000-0000-0000-000000000136', 'b0000000-0000-0000-0000-000000000020', 'b0000000-0000-0000-0000-000000000203',
     5, 'Tư vấn online đúng giờ, hướng dẫn bảo vệ giọng nói rõ ràng.',
     'Đúng giờ, Giải thích dễ hiểu', CURRENT_TIMESTAMP - INTERVAL '6 days', CURRENT_TIMESTAMP - INTERVAL '6 days'),

    -- Doctor 21 (TS Lan): 3 reviews (5, 5, 4) -> avg 4.67
    ('a1000000-0000-0000-0000-000000000137', 'e0000000-0000-0000-0000-000000000137', 'b0000000-0000-0000-0000-000000000021', 'b0000000-0000-0000-0000-000000000206',
     5, 'Bác sĩ Lan dặn rất kỹ cách uống Levothyroxine lúc đói và tránh tương tác với viên canxi.',
     'Chuyên môn cao, Tận tâm, Giải thích dễ hiểu', CURRENT_TIMESTAMP - INTERVAL '20 days', CURRENT_TIMESTAMP - INTERVAL '20 days'),
    ('a1000000-0000-0000-0000-000000000138', 'e0000000-0000-0000-0000-000000000138', 'b0000000-0000-0000-0000-000000000021', 'b0000000-0000-0000-0000-000000000032',
     5, 'Đổi sang thuốc phóng thích chậm giúp tôi không còn bị đầy bụng như trước.',
     'Kê đơn hiệu quả, Lắng nghe người bệnh', CURRENT_TIMESTAMP - INTERVAL '11 days', CURRENT_TIMESTAMP - INTERVAL '11 days'),
    ('a1000000-0000-0000-0000-000000000139', 'e0000000-0000-0000-0000-000000000139', 'b0000000-0000-0000-0000-000000000021', 'b0000000-0000-0000-0000-000000000204',
     4, 'Giải thích rõ về đề kháng insulin và chế độ ăn phù hợp cho người bận rộn.',
     'Giải thích dễ hiểu, Thân thiện', CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days'),

    -- Doctor 101 (BS CKII Nhân - Quy Nhơn): 4 reviews (5, 5, 4, 5) -> avg 4.75
    ('a1000000-0000-0000-0000-000000000140', 'e0000000-0000-0000-0000-000000000140', 'b0000000-0000-0000-0000-000000000101', 'b0000000-0000-0000-0000-000000000201',
     5, 'Bác sĩ Nhân ở Quy Nhơn theo dõi sau cấp cứu tim mạch cho tôi cực kỳ sát sao và tận tình.',
     'Chuyên môn cao, Tận tâm, Lắng nghe người bệnh', CURRENT_TIMESTAMP - INTERVAL '23 days', CURRENT_TIMESTAMP - INTERVAL '23 days'),
    ('a1000000-0000-0000-0000-000000000141', 'e0000000-0000-0000-0000-000000000141', 'b0000000-0000-0000-0000-000000000101', 'b0000000-0000-0000-0000-000000000202',
     5, 'Khám tổng quát rất chu đáo, bác sĩ đọc từng chỉ số xét nghiệm cho bệnh nhân dễ hiểu.',
     'Giải thích dễ hiểu, Thân thiện, Đúng giờ', CURRENT_TIMESTAMP - INTERVAL '17 days', CURRENT_TIMESTAMP - INTERVAL '17 days'),
    ('a1000000-0000-0000-0000-000000000142', 'e0000000-0000-0000-0000-000000000142', 'b0000000-0000-0000-0000-000000000101', 'b0000000-0000-0000-0000-000000000031',
     4, 'Đặt lịch tư vấn online rất tiện, bác sĩ giải thích rõ thời điểm uống thuốc huyết áp.',
     'Giải thích dễ hiểu, Tận tâm', CURRENT_TIMESTAMP - INTERVAL '11 days', CURRENT_TIMESTAMP - INTERVAL '11 days'),
    ('a1000000-0000-0000-0000-000000000143', 'e0000000-0000-0000-0000-000000000143', 'b0000000-0000-0000-0000-000000000101', 'b0000000-0000-0000-0000-000000000208',
     5, 'Siêu âm tim kỹ lưỡng và hướng dẫn bài tập thở giảm lo âu rất hiệu quả.',
     'Thân thiện, Chuyên môn cao', CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '4 days'),

    -- Doctor 102 (ThS Oanh - Da liễu Quy Nhơn): 3 reviews (5, 4, 5) -> avg 4.67
    ('a1000000-0000-0000-0000-000000000144', 'e0000000-0000-0000-0000-000000000144', 'b0000000-0000-0000-0000-000000000102', 'b0000000-0000-0000-0000-000000000202',
     5, 'Bác sĩ Oanh ở Quy Hòa điều trị kích ứng da mặt rất mát tay, 5 ngày da đã dịu mịn lại.',
     'Kê đơn hiệu quả, Tận tâm, Thân thiện', CURRENT_TIMESTAMP - INTERVAL '21 days', CURRENT_TIMESTAMP - INTERVAL '21 days'),
    ('a1000000-0000-0000-0000-000000000145', 'e0000000-0000-0000-0000-000000000145', 'b0000000-0000-0000-0000-000000000102', 'b0000000-0000-0000-0000-000000000201',
     4, 'Khám online tiện lợi, đơn thuốc bôi nấm chân khỏi nhanh và tiết kiệm.',
     'Kê đơn hiệu quả, Đúng giờ', CURRENT_TIMESTAMP - INTERVAL '12 days', CURRENT_TIMESTAMP - INTERVAL '12 days'),
    ('a1000000-0000-0000-0000-000000000146', 'e0000000-0000-0000-0000-000000000146', 'b0000000-0000-0000-0000-000000000102', 'b0000000-0000-0000-0000-000000000035',
     5, 'Bác sĩ giải thích rõ sự khác nhau giữa gàu thường và viêm da tiết bã, dùng dầu gội đúng loại khỏi hẳn.',
     'Giải thích dễ hiểu, Chuyên môn cao', CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days'),

    -- Doctor 103 (BS Quang - Nhi khoa Quy Nhơn): 3 reviews (5, 5, 4) -> avg 4.67
    ('a1000000-0000-0000-0000-000000000147', 'e0000000-0000-0000-0000-000000000147', 'b0000000-0000-0000-0000-000000000103', 'b0000000-0000-0000-0000-000000000202',
     5, 'Bác sĩ Quang hướng dẫn pha Oresol và theo dõi bé tiêu chảy rất tỉ mỉ, không cho kháng sinh bừa bãi.',
     'Tận tâm, Giải thích dễ hiểu, Kê đơn hiệu quả', CURRENT_TIMESTAMP - INTERVAL '19 days', CURRENT_TIMESTAMP - INTERVAL '19 days'),
    ('a1000000-0000-0000-0000-000000000148', 'e0000000-0000-0000-0000-000000000148', 'b0000000-0000-0000-0000-000000000103', 'b0000000-0000-0000-0000-000000000201',
     5, 'Gia đình ở Quy Nhơn rất quý bác sĩ Quang vì hỏi gì cũng trả lời nhẹ nhàng, chi tiết.',
     'Thân thiện, Lắng nghe người bệnh', CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '10 days'),
    ('a1000000-0000-0000-0000-000000000149', 'e0000000-0000-0000-0000-000000000149', 'b0000000-0000-0000-0000-000000000103', 'b0000000-0000-0000-0000-000000000035',
     4, 'Khám nhanh, đúng hẹn, bé dùng sirô thảo dược vài hôm là hết ho.',
     'Đúng giờ, Kê đơn hiệu quả', CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days'),

    -- Doctor 104 (TS Hà - Nội tiết Đà Nẵng): 3 reviews (5, 4, 5) -> avg 4.67
    ('a1000000-0000-0000-0000-000000000150', 'e0000000-0000-0000-0000-000000000150', 'b0000000-0000-0000-0000-000000000104', 'b0000000-0000-0000-0000-000000000203',
     5, 'Cô Hà giải thích về chỉ số HbA1c và quy tắc đĩa thức ăn dễ áp dụng lắm, đường huyết của tôi đang giảm đều.',
     'Chuyên môn cao, Giải thích dễ hiểu, Tận tâm', CURRENT_TIMESTAMP - INTERVAL '18 days', CURRENT_TIMESTAMP - INTERVAL '18 days'),
    ('a1000000-0000-0000-0000-000000000151', 'e0000000-0000-0000-0000-000000000151', 'b0000000-0000-0000-0000-000000000104', 'b0000000-0000-0000-0000-000000000206',
     4, 'Tái khám online tiện cho người lớn tuổi không phải đi lại nhiều.',
     'Đúng giờ, Thân thiện', CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '10 days'),
    ('a1000000-0000-0000-0000-000000000152', 'e0000000-0000-0000-0000-000000000152', 'b0000000-0000-0000-0000-000000000104', 'b0000000-0000-0000-0000-000000000202',
     5, 'Nhân tuyến giáp nhỏ được bác sĩ giải thích rõ mức TIRADS 2 lành tính nên tôi yên tâm hoàn toàn.',
     'Giải thích dễ hiểu, Lắng nghe người bệnh', CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days'),

    -- Doctor 105 (ThS Bảo - Thần kinh Đà Nẵng): 3 reviews (4, 5, 3) -> avg 4.00
    ('a1000000-0000-0000-0000-000000000153', 'e0000000-0000-0000-0000-000000000153', 'b0000000-0000-0000-0000-000000000105', 'b0000000-0000-0000-0000-000000000208',
     4, 'Bác sĩ Bảo phân biệt rõ đau đầu căng thẳng và Migraine, đỡ lạm dụng thuốc giảm đau.',
     'Chuyên môn cao, Giải thích dễ hiểu', CURRENT_TIMESTAMP - INTERVAL '17 days', CURRENT_TIMESTAMP - INTERVAL '17 days'),
    ('a1000000-0000-0000-0000-000000000154', 'e0000000-0000-0000-0000-000000000154', 'b0000000-0000-0000-0000-000000000105', 'b0000000-0000-0000-0000-000000000203',
     5, 'Hướng dẫn vệ sinh giấc ngủ kết hợp Melatonin ngắn ngày giúp tôi ngủ sâu hơn hẳn.',
     'Kê đơn hiệu quả, Tận tâm', CURRENT_TIMESTAMP - INTERVAL '9 days', CURRENT_TIMESTAMP - INTERVAL '9 days'),
    ('a1000000-0000-0000-0000-000000000155', 'e0000000-0000-0000-0000-000000000155', 'b0000000-0000-0000-0000-000000000105', 'b0000000-0000-0000-0000-000000000201',
     3, 'Khám kỹ nhưng thời gian tư vấn hơi vội do lịch sáng đông bệnh nhân.',
     'Chuyên môn cao', CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '4 days'),

    -- Doctor 106 (BS CKII Sơn - Tiêu hóa Cần Thơ): 3 reviews (5, 4, 5) -> avg 4.67
    ('a1000000-0000-0000-0000-000000000156', 'e0000000-0000-0000-0000-000000000156', 'b0000000-0000-0000-0000-000000000106', 'b0000000-0000-0000-0000-000000000207',
     5, 'Bác sĩ Sơn chuyên khoa Gan mật ở Cần Thơ rất giỏi, chỉ định đúng thời điểm điều trị viêm gan B.',
     'Chuyên môn cao, Tận tâm, Kê đơn hiệu quả', CURRENT_TIMESTAMP - INTERVAL '19 days', CURRENT_TIMESTAMP - INTERVAL '19 days'),
    ('a1000000-0000-0000-0000-000000000157', 'e0000000-0000-0000-0000-000000000157', 'b0000000-0000-0000-0000-000000000106', 'b0000000-0000-0000-0000-000000000034',
     4, 'Tư vấn online rõ ràng về chế độ ăn giảm gan nhiễm mỡ.',
     'Giải thích dễ hiểu, Đúng giờ', CURRENT_TIMESTAMP - INTERVAL '11 days', CURRENT_TIMESTAMP - INTERVAL '11 days'),
    ('a1000000-0000-0000-0000-000000000158', 'e0000000-0000-0000-0000-000000000158', 'b0000000-0000-0000-0000-000000000106', 'b0000000-0000-0000-0000-000000000033',
     5, 'Bác sĩ phát hiện ngay tôi bị bất dung nạp lactose chứ không phải đau dạ dày thông thường.',
     'Chuyên môn cao, Lắng nghe người bệnh', CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days'),

    -- Doctor 107 (PGS Thắng - Cơ Xương Khớp 108): 3 reviews (5, 5, 4) -> avg 4.67
    ('a1000000-0000-0000-0000-000000000159', 'e0000000-0000-0000-0000-000000000159', 'b0000000-0000-0000-0000-000000000107', 'b0000000-0000-0000-0000-000000000206',
     5, 'Thầy Thắng dặn rất kỹ mẹ tôi uống canxi phải cách xa giờ uống thuốc tuyến giáp 4 tiếng, rất chu đáo.',
     'Chuyên môn cao, Tận tâm, Giải thích dễ hiểu', CURRENT_TIMESTAMP - INTERVAL '20 days', CURRENT_TIMESTAMP - INTERVAL '20 days'),
    ('a1000000-0000-0000-0000-000000000160', 'e0000000-0000-0000-0000-000000000160', 'b0000000-0000-0000-0000-000000000107', 'b0000000-0000-0000-0000-000000000205',
     5, 'Theo dõi tập phục hồi thoát vị đĩa đệm tiến triển rõ rệt, không phải phẫu thuật.',
     'Kê đơn hiệu quả, Tận tâm', CURRENT_TIMESTAMP - INTERVAL '11 days', CURRENT_TIMESTAMP - INTERVAL '11 days'),
    ('a1000000-0000-0000-0000-000000000161', 'e0000000-0000-0000-0000-000000000161', 'b0000000-0000-0000-0000-000000000107', 'b0000000-0000-0000-0000-000000000032',
     4, 'Bác sĩ có kinh nghiệm dày dặn, chỉ dẫn bài tập khớp vai dễ hiểu.',
     'Chuyên môn cao, Thân thiện', CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '4 days'),

    -- Doctor 108 (ThS Diệp - TMH TP.HCM): 3 reviews (5, 4, 2) -> avg 3.67 (Có phản hồi 2★ thực tế)
    ('a1000000-0000-0000-0000-000000000162', 'e0000000-0000-0000-0000-000000000162', 'b0000000-0000-0000-0000-000000000108', 'b0000000-0000-0000-0000-000000000035',
     5, 'Thuốc xịt mũi bác sĩ kê giúp giảm nghẹt mũi dị ứng rất nhanh ngay tuần đầu.',
     'Kê đơn hiệu quả, Thân thiện', CURRENT_TIMESTAMP - INTERVAL '18 days', CURRENT_TIMESTAMP - INTERVAL '18 days'),
    ('a1000000-0000-0000-0000-000000000163', 'e0000000-0000-0000-0000-000000000163', 'b0000000-0000-0000-0000-000000000108', 'b0000000-0000-0000-0000-000000000209',
     4, 'Giải thích rõ tiêu chuẩn khi nào cần cắt amidan, không ép làm thủ thuật.',
     'Giải thích dễ hiểu, Đúng giờ', CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '10 days'),
    ('a1000000-0000-0000-0000-000000000164', 'e0000000-0000-0000-0000-000000000164', 'b0000000-0000-0000-0000-000000000108', 'b0000000-0000-0000-0000-000000000204',
     2, 'Hôm khám cuối giờ chiều bị chờ khá lâu gần 40 phút và trao đổi hơi nhanh do đông bệnh nhân.',
     'Cơ sở vật chất tốt', CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days'),

    -- Doctor 109 (TS Danh - Thận Chợ Rẫy): 3 reviews (5, 4, 5) -> avg 4.67
    ('a1000000-0000-0000-0000-000000000165', 'e0000000-0000-0000-0000-000000000165', 'b0000000-0000-0000-0000-000000000109', 'b0000000-0000-0000-0000-000000000034',
     5, 'Bác sĩ Danh giải thích kỹ về chỉ số eGFR và các loại thuốc giảm đau cần tránh để bảo vệ thận.',
     'Chuyên môn cao, Tận tâm', CURRENT_TIMESTAMP - INTERVAL '17 days', CURRENT_TIMESTAMP - INTERVAL '17 days'),
    ('a1000000-0000-0000-0000-000000000166', 'e0000000-0000-0000-0000-000000000166', 'b0000000-0000-0000-0000-000000000109', 'b0000000-0000-0000-0000-000000000201',
     4, 'Tư vấn online rõ ràng, dễ hiểu cho người lớn tuổi.',
     'Giải thích dễ hiểu, Thân thiện', CURRENT_TIMESTAMP - INTERVAL '9 days', CURRENT_TIMESTAMP - INTERVAL '9 days'),
    ('a1000000-0000-0000-0000-000000000167', 'e0000000-0000-0000-0000-000000000167', 'b0000000-0000-0000-0000-000000000109', 'b0000000-0000-0000-0000-000000000207',
     5, 'Bác sĩ kiểm tra nước tiểu kỹ và giải thích tận tình giúp tôi hết lo lắng.',
     'Lắng nghe người bệnh, Đúng giờ', CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days'),

    -- Doctor 110 (BS CKII Linh - Sản Phụ Khoa Hà Nội): 3 reviews (5, 5, 5) -> avg 5.00
    ('a1000000-0000-0000-0000-000000000168', 'e0000000-0000-0000-0000-000000000168', 'b0000000-0000-0000-0000-000000000110', 'b0000000-0000-0000-0000-000000000204',
     5, 'Bác sĩ Linh cực kỳ tâm lý, giải thích lộ trình hỗ trợ sinh sản rõ ràng từng bước.',
     'Tận tâm, Chuyên môn cao, Lắng nghe người bệnh', CURRENT_TIMESTAMP - INTERVAL '16 days', CURRENT_TIMESTAMP - INTERVAL '16 days'),
    ('a1000000-0000-0000-0000-000000000169', 'e0000000-0000-0000-0000-000000000169', 'b0000000-0000-0000-0000-000000000110', 'b0000000-0000-0000-0000-000000000206',
     5, 'Mẹ tôi đi khám phụ khoa rất hài lòng vì bác sĩ nhẹ nhàng và tôn trọng người bệnh.',
     'Thân thiện, Tận tâm, Cơ sở vật chất tốt', CURRENT_TIMESTAMP - INTERVAL '8 days', CURRENT_TIMESTAMP - INTERVAL '8 days'),
    ('a1000000-0000-0000-0000-000000000170', 'e0000000-0000-0000-0000-000000000170', 'b0000000-0000-0000-0000-000000000110', 'b0000000-0000-0000-0000-000000000208',
     5, 'Khám đúng giờ, tư vấn vaccine HPV và xử trí đau bụng kinh rất hiệu quả.',
     'Đúng giờ, Kê đơn hiệu quả', CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days')
ON CONFLICT (appointment_id) DO NOTHING;

-- Synchronize doctor_profiles.rating & review_count 100% accurately with actual doctor_reviews rows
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
    updated_at = CURRENT_TIMESTAMP
WHERE dp.is_verified = TRUE;

UPDATE doctor_profiles
SET rating = NULL,
    review_count = 0,
    updated_at = CURRENT_TIMESTAMP
WHERE is_verified = FALSE;


-- ===================================================================
-- 9. SEED TELEHEALTH CONSULTATION MESSAGES (CHATS FOR ONLINE ENCOUNTERS)
-- ===================================================================
INSERT INTO consultation_messages (
    id, appointment_id, sender_id, sender_role, sender_name, message_type, content, attachment_url, created_at
) VALUES
    -- Live today online room (AP-20261204-LIVE01: Trần Thị Bình & GS.TS. BS. Nguyễn Văn An)
    ('44000000-0000-0000-0000-000000000101', 'e0000000-0000-0000-0000-000000000171',
     'b0000000-0000-0000-0000-000000000031', 'PATIENT', 'Trần Thị Bình', 'TEXT',
     'Dạ chào bác sĩ An, em đã đo huyết áp sáng nay trước khi uống thuốc là 128/80 mmHg, nhịp tim 72 lần/phút ạ.', NULL,
     CURRENT_TIMESTAMP - INTERVAL '25 minutes'),
    ('44000000-0000-0000-0000-000000000102', 'e0000000-0000-0000-0000-000000000171',
     'b0000000-0000-0000-0000-000000000010', 'DOCTOR', 'GS.TS. BS. Nguyễn Văn An', 'TEXT',
     'Chào chị Bình, huyết áp 128/80 và nhịp tim 72 là đáp ứng rất tốt với phác đồ hiện tại. Chị còn cảm giác tức ngực trái khi đi cầu thang không?', NULL,
     CURRENT_TIMESTAMP - INTERVAL '22 minutes'),
    ('44000000-0000-0000-0000-000000000103', 'e0000000-0000-0000-0000-000000000171',
     'b0000000-0000-0000-0000-000000000031', 'PATIENT', 'Trần Thị Bình', 'TEXT',
     'Dạ đỡ nhiều rồi ạ, chỉ hơi mệt nhẹ khi đi nhanh thôi ạ. Em có đính kèm phiếu xét nghiệm mỡ máu LDL 4.15 ở hồ sơ.', NULL,
     CURRENT_TIMESTAMP - INTERVAL '18 minutes'),
    ('44000000-0000-0000-0000-000000000104', 'e0000000-0000-0000-0000-000000000171',
     'b0000000-0000-0000-0000-000000000010', 'DOCTOR', 'GS.TS. BS. Nguyễn Văn An', 'PRESCRIPTION_NOTE',
     'Tiếp tục duy trì Lipitor 20mg mỗi tối sau ăn và Betaloc ZOK 25mg buổi sáng. Xét nghiệm lại Lipid panel sau 8 tuần để đánh giá mục tiêu LDL-C < 1.8 mmol/L.', NULL,
     CURRENT_TIMESTAMP - INTERVAL '14 minutes'),

    -- Live today online room (AP-20261204-LIVE03: Lê Minh Trí & PGS Hương)
    ('44000000-0000-0000-0000-000000000105', 'e0000000-0000-0000-0000-000000000173',
     'b0000000-0000-0000-0000-000000000032', 'PATIENT', 'Lê Minh Trí', 'TEXT',
     'Thưa bác sĩ Hương, tuần này tôi súc miệng ngay sau khi hít Symbicort thì hết bị khàn giọng, đêm ngủ thẳng giấc đến sáng.', NULL,
     CURRENT_TIMESTAMP - INTERVAL '12 minutes'),
    ('44000000-0000-0000-0000-000000000106', 'e0000000-0000-0000-0000-000000000173',
     'b0000000-0000-0000-0000-000000000011', 'DOCTOR', 'PGS.TS. BS. Trần Thị Mai Hương', 'TEXT',
     'Rất tốt chú Trí! Chú nhớ kiểm tra SpO2 nếu trời trở lạnh đột ngột và tuyệt đối không dùng Aspirin/Ibuprofen khi đau nhức nhé.', NULL,
     CURRENT_TIMESTAMP - INTERVAL '8 minutes'),

    -- Completed online room (AP-20261115-AN02: Nguyễn Văn Tùng & GS An)
    ('44000000-0000-0000-0000-000000000107', 'e0000000-0000-0000-0000-000000000102',
     'b0000000-0000-0000-0000-000000000201', 'PATIENT', 'Nguyễn Văn Tùng', 'TEXT',
     'Chào bác sĩ An, tôi ở Quy Nhơn mới đổi thuốc huyết áp trước đây nhưng bị ho khan về đêm.', NULL,
     CURRENT_TIMESTAMP - INTERVAL '20 days'),
    ('44000000-0000-0000-0000-000000000108', 'e0000000-0000-0000-0000-000000000102',
     'b0000000-0000-0000-0000-000000000010', 'DOCTOR', 'GS.TS. BS. Nguyễn Văn An', 'PRESCRIPTION_NOTE',
     'Đó là tác dụng phụ thường gặp của nhóm ức chế men chuyển. Tôi chuyển sang Twynsta 40/5mg (nhóm ARB + CCB) và Crestor 10mg cho chú nhé.', NULL,
     CURRENT_TIMESTAMP - INTERVAL '20 days' + INTERVAL '10 minutes'),

    -- Completed online room (AP-20261115-LO01: Bùi Thị Thanh Hằng & BS Long)
    ('44000000-0000-0000-0000-000000000109', 'e0000000-0000-0000-0000-000000000131',
     'b0000000-0000-0000-0000-000000000208', 'PATIENT', 'Bùi Thị Thanh Hằng', 'TEXT',
     'Bác sĩ ơi em hay đau nhói nửa đầu trái lúc nhìn màn hình lâu, kèm sợ ánh sáng.', NULL,
     CURRENT_TIMESTAMP - INTERVAL '20 days'),
    ('44000000-0000-0000-0000-000000000110', 'e0000000-0000-0000-0000-000000000131',
     'b0000000-0000-0000-0000-000000000019', 'DOCTOR', 'BS. CKII. Lê Hoàng Long', 'PRESCRIPTION_NOTE',
     'Triệu chứng điển hình của Migraine không aura. Dùng Sumatriptan 50mg ngay khi chớm đau và Sibelium 5mg buổi tối để dự phòng.', NULL,
     CURRENT_TIMESTAMP - INTERVAL '20 days' + INTERVAL '12 minutes')
ON CONFLICT DO NOTHING;


-- ===================================================================
-- 10. SEED 26 PAYMENT TRANSACTIONS (APPOINTMENT_FEE & QUOTA_PURCHASE)
-- ===================================================================
INSERT INTO payment_transactions (
    id, transaction_code, user_id, order_type, reference_id, amount, currency,
    payment_method, payment_gateway, status, gateway_reference, metadata_json, created_at, updated_at, version
) VALUES
    -- Appointment fee payments (COMPLETED)
    ('55000000-0000-0000-0000-000000000101', 'TX-20261203-A00101', 'b0000000-0000-0000-0000-000000000031', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000001', 450000.00, 'VND', 'VIETQR', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_vqr_0001', '{"appointmentCode":"AP-20260910-CLIN01"}', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day', 0),
    ('55000000-0000-0000-0000-000000000102', 'TX-20261202-A00102', 'b0000000-0000-0000-0000-000000000032', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000002', 400000.00, 'VND', 'VNPAY', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_vnp_0002', '{"appointmentCode":"AP-20260909-RESP02"}', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days', 0),
    ('55000000-0000-0000-0000-000000000103', 'TX-20261201-A00103', 'b0000000-0000-0000-0000-000000000033', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000003', 350000.00, 'VND', 'MOMO', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_momo_0003', '{"appointmentCode":"AP-20260908-GAST03"}', CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days', 0),
    ('55000000-0000-0000-0000-000000000104', 'TX-20261130-A00104', 'b0000000-0000-0000-0000-000000000034', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000004', 380000.00, 'VND', 'STRIPE', 'STRIPE', 'COMPLETED', 'cs_test_a1B2c3D4e5F60004', '{"appointmentCode":"AP-20260907-NEPH04"}', CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '4 days', 0),
    ('55000000-0000-0000-0000-000000000105', 'TX-20261110-A00105', 'b0000000-0000-0000-0000-000000000032', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000101', 450000.00, 'VND', 'VIETQR', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_vqr_0101', '{"appointmentCode":"AP-20261110-AN01"}', CURRENT_TIMESTAMP - INTERVAL '25 days', CURRENT_TIMESTAMP - INTERVAL '25 days', 0),
    ('55000000-0000-0000-0000-000000000106', 'TX-20261115-A00106', 'b0000000-0000-0000-0000-000000000201', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000102', 450000.00, 'VND', 'STRIPE', 'STRIPE', 'COMPLETED', 'cs_test_a1B2c3D4e5F60102', '{"appointmentCode":"AP-20261115-AN02"}', CURRENT_TIMESTAMP - INTERVAL '20 days', CURRENT_TIMESTAMP - INTERVAL '20 days', 0),
    ('55000000-0000-0000-0000-000000000107', 'TX-20261119-A00107', 'b0000000-0000-0000-0000-000000000205', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000106', 400000.00, 'VND', 'VNPAY', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_vnp_0106', '{"appointmentCode":"AP-20261119-HU02"}', CURRENT_TIMESTAMP - INTERVAL '16 days', CURRENT_TIMESTAMP - INTERVAL '16 days', 0),
    ('55000000-0000-0000-0000-000000000108', 'TX-20261113-A00108', 'b0000000-0000-0000-0000-000000000205', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000115', 300000.00, 'VND', 'MOMO', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_momo_0115', '{"appointmentCode":"AP-20261113-TO01"}', CURRENT_TIMESTAMP - INTERVAL '22 days', CURRENT_TIMESTAMP - INTERVAL '22 days', 0),
    ('55000000-0000-0000-0000-000000000109', 'TX-20261112-A00109', 'b0000000-0000-0000-0000-000000000204', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000124', 450000.00, 'VND', 'STRIPE', 'STRIPE', 'COMPLETED', 'cs_test_a1B2c3D4e5F60124', '{"appointmentCode":"AP-20261112-YE01"}', CURRENT_TIMESTAMP - INTERVAL '23 days', CURRENT_TIMESTAMP - INTERVAL '23 days', 0),
    ('55000000-0000-0000-0000-000000000110', 'TX-20261112-A00110', 'b0000000-0000-0000-0000-000000000201', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000140', 300000.00, 'VND', 'VIETQR', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_vqr_0140', '{"appointmentCode":"AP-20261112-NH01"}', CURRENT_TIMESTAMP - INTERVAL '23 days', CURRENT_TIMESTAMP - INTERVAL '23 days', 0),
    ('55000000-0000-0000-0000-000000000111', 'TX-20261117-A00111', 'b0000000-0000-0000-0000-000000000203', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000150', 340000.00, 'VND', 'VNPAY', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_vnp_0150', '{"appointmentCode":"AP-20261117-HA01"}', CURRENT_TIMESTAMP - INTERVAL '18 days', CURRENT_TIMESTAMP - INTERVAL '18 days', 0),
    ('55000000-0000-0000-0000-000000000112', 'TX-20261116-A00112', 'b0000000-0000-0000-0000-000000000207', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000156', 320000.00, 'VND', 'MOMO', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_momo_0156', '{"appointmentCode":"AP-20261116-SO01"}', CURRENT_TIMESTAMP - INTERVAL '19 days', CURRENT_TIMESTAMP - INTERVAL '19 days', 0),
    ('55000000-0000-0000-0000-000000000113', 'TX-20261115-A00113', 'b0000000-0000-0000-0000-000000000206', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000159', 450000.00, 'VND', 'VIETQR', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_vqr_0159', '{"appointmentCode":"AP-20261115-THG1"}', CURRENT_TIMESTAMP - INTERVAL '20 days', CURRENT_TIMESTAMP - INTERVAL '20 days', 0),
    ('55000000-0000-0000-0000-000000000114', 'TX-20261203-A00114', 'b0000000-0000-0000-0000-000000000031', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000171', 450000.00, 'VND', 'STRIPE', 'STRIPE', 'COMPLETED', 'cs_test_a1B2c3D4e5F60171', '{"appointmentCode":"AP-20261204-LIVE01"}', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day', 0),
    ('55000000-0000-0000-0000-000000000115', 'TX-20261203-A00115', 'b0000000-0000-0000-0000-000000000201', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000172', 450000.00, 'VND', 'VIETQR', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_vqr_0172', '{"appointmentCode":"AP-20261204-LIVE02"}', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day', 0),
    ('55000000-0000-0000-0000-000000000116', 'TX-20261203-A00116', 'b0000000-0000-0000-0000-000000000032', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000173', 400000.00, 'VND', 'VNPAY', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_vnp_0173', '{"appointmentCode":"AP-20261204-LIVE03"}', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day', 0),
    ('55000000-0000-0000-0000-000000000117', 'TX-20261204-A00117', 'b0000000-0000-0000-0000-000000000031', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000177', 300000.00, 'VND', 'VIETQR', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_vqr_0177', '{"appointmentCode":"AP-20261205-UP01"}', CURRENT_TIMESTAMP - INTERVAL '6 hours', CURRENT_TIMESTAMP - INTERVAL '6 hours', 0),

    -- Quota & VIP Subscription purchases
    ('55000000-0000-0000-0000-000000000118', 'TX-20261125-Q00118', 'b0000000-0000-0000-0000-000000000032', 'QUOTA_PURCHASE', 'VIP_MONTHLY', 99000.00, 'VND', 'STRIPE', 'STRIPE', 'COMPLETED', 'cs_test_vip_monthly_0032', '{"package":"VIP_MONTHLY","scanQuotaAdded":50}', CURRENT_TIMESTAMP - INTERVAL '9 days', CURRENT_TIMESTAMP - INTERVAL '9 days', 0),
    ('55000000-0000-0000-0000-000000000119', 'TX-20261120-Q00119', 'b0000000-0000-0000-0000-000000000034', 'QUOTA_PURCHASE', 'VIP_ENTERPRISE', 149000.00, 'VND', 'VNPAY', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_vip_ent_0034', '{"package":"VIP_ENTERPRISE","scanQuotaAdded":200}', CURRENT_TIMESTAMP - INTERVAL '14 days', CURRENT_TIMESTAMP - INTERVAL '14 days', 0),
    ('55000000-0000-0000-0000-000000000120', 'TX-20261128-Q00120', 'b0000000-0000-0000-0000-000000000203', 'QUOTA_PURCHASE', 'VIP_MONTHLY', 99000.00, 'VND', 'MOMO', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_vip_mon_0203', '{"package":"VIP_MONTHLY","scanQuotaAdded":50}', CURRENT_TIMESTAMP - INTERVAL '6 days', CURRENT_TIMESTAMP - INTERVAL '6 days', 0),
    ('55000000-0000-0000-0000-000000000121', 'TX-20261129-Q00121', 'b0000000-0000-0000-0000-000000000031', 'QUOTA_PURCHASE', 'BASIC_5', 29000.00, 'VND', 'VIETQR', 'LOCAL_MOCK', 'COMPLETED', 'mock_ref_basic5_0031', '{"package":"BASIC_5","scanQuotaAdded":5}', CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '5 days', 0),

    -- Refunded, Pending, Failed, Cancelled Transactions
    ('55000000-0000-0000-0000-000000000122', 'TX-20261127-R00122', 'b0000000-0000-0000-0000-000000000031', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000182', 350000.00, 'VND', 'STRIPE', 'STRIPE', 'REFUNDED', 'cs_test_refund_100_0182', '{"appointmentCode":"AP-20261127-CXL1","refundPercentage":100}', CURRENT_TIMESTAMP - INTERVAL '8 days', CURRENT_TIMESTAMP - INTERVAL '7 days', 0),
    ('55000000-0000-0000-0000-000000000123', 'TX-20261129-R00123', 'b0000000-0000-0000-0000-000000000203', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000183', 290000.00, 'VND', 'VNPAY', 'LOCAL_MOCK', 'REFUNDED', 'mock_ref_refund_50_0183', '{"appointmentCode":"AP-20261129-CXL2","refundPercentage":50}', CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '4 days', 0),
    ('55000000-0000-0000-0000-000000000124', 'TX-20261204-P00124', 'b0000000-0000-0000-0000-000000000035', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000006', 250000.00, 'VND', 'VIETQR', 'LOCAL_MOCK', 'PENDING', 'mock_ref_pending_0006', '{"appointmentCode":"AP-20260913-PEDI06"}', CURRENT_TIMESTAMP - INTERVAL '2 hours', CURRENT_TIMESTAMP - INTERVAL '2 hours', 0),
    ('55000000-0000-0000-0000-000000000125', 'TX-20261203-F00125', 'b0000000-0000-0000-0000-000000000205', 'APPOINTMENT_FEE', 'e0000000-0000-0000-0000-000000000179', 450000.00, 'VND', 'STRIPE', 'STRIPE', 'FAILED', 'cs_test_failed_0179', '{"appointmentCode":"AP-20261206-UP03","reason":"Card declined"}', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day', 0),
    ('55000000-0000-0000-0000-000000000126', 'TX-20261202-C00126', 'b0000000-0000-0000-0000-000000000209', 'QUOTA_PURCHASE', 'BASIC_5', 29000.00, 'VND', 'MOMO', 'LOCAL_MOCK', 'CANCELLED', 'mock_ref_cancelled_0209', '{"package":"BASIC_5"}', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days', 0)
ON CONFLICT DO NOTHING;


-- ===================================================================
-- 11. SEED 16 IN-APP NOTIFICATIONS (READ & UNREAD ACROSS ROLES)
-- ===================================================================
INSERT INTO notifications (id, user_id, type, title, message, is_read, metadata_json, created_at) VALUES
    -- Patient Trần Thị Bình (0031)
    ('66000000-0000-0000-0000-000000000101', 'b0000000-0000-0000-0000-000000000031', 'APPOINTMENT_REMINDER', 'Nhắc lịch khám trực tuyến hôm nay ⏰', 'Cuộc hẹn trực tuyến AP-20261204-LIVE01 với GS.TS. BS. Nguyễn Văn An đang diễn ra. Nhấn để vào phòng khám.', FALSE, '{"appointmentId":"e0000000-0000-0000-0000-000000000171"}', CURRENT_TIMESTAMP - INTERVAL '30 minutes'),
    ('66000000-0000-0000-0000-000000000102', 'b0000000-0000-0000-0000-000000000031', 'PAYMENT_SUCCESS', 'Thanh toán thành công ✅', 'Giao dịch TX-20261204-A00117 (300.000đ) cho lịch khám với BS. CKII. Võ Thành Nhân đã được xác nhận.', FALSE, '{"appointmentId":"e0000000-0000-0000-0000-000000000177"}', CURRENT_TIMESTAMP - INTERVAL '6 hours'),
    ('66000000-0000-0000-0000-000000000103', 'b0000000-0000-0000-0000-000000000031', 'REFUND_PROCESSED', 'Hoàn tiền thành công 💸', 'Lịch hẹn AP-20261127-CXL1 đã được hoàn 100% (350.000đ) về phương thức thanh toán ban đầu.', TRUE, '{"appointmentId":"e0000000-0000-0000-0000-000000000182"}', CURRENT_TIMESTAMP - INTERVAL '7 days'),
    ('66000000-0000-0000-0000-000000000104', 'b0000000-0000-0000-0000-000000000031', 'FOLLOW_UP_REMINDER', 'Lịch tái khám sắp tới 📅', 'Đừng quên lịch tái khám Tim mạch định kỳ cùng GS.TS. BS. Nguyễn Văn An sau 14 ngày.', TRUE, '{"appointmentId":"e0000000-0000-0000-0000-000000000001"}', CURRENT_TIMESTAMP - INTERVAL '1 day'),

    -- Doctor Nguyễn Văn An (0010)
    ('66000000-0000-0000-0000-000000000105', 'b0000000-0000-0000-0000-000000000010', 'APPOINTMENT_CHECKIN', 'Bệnh nhân đã Check-in 🩺', 'Bệnh nhân Nguyễn Văn Tùng (AP-20261204-LIVE02) đã hoàn tất check-in tại Phòng Khám 204.', FALSE, '{"appointmentId":"e0000000-0000-0000-0000-000000000172"}', CURRENT_TIMESTAMP - INTERVAL '15 minutes'),
    ('66000000-0000-0000-0000-000000000106', 'b0000000-0000-0000-0000-000000000010', 'APPOINTMENT_REVIEW', 'Đánh Giá Mới ⭐ 5/5 Sao', 'Bệnh nhân Hoàng Thị Kim Liên vừa đánh giá 5 sao cho ca khám AP-20261128-AN04.', FALSE, '{"appointmentId":"e0000000-0000-0000-0000-000000000104"}', CURRENT_TIMESTAMP - INTERVAL '7 days'),
    ('66000000-0000-0000-0000-000000000107', 'b0000000-0000-0000-0000-000000000010', 'APPOINTMENT_REVIEW', 'Đánh Giá Mới ⭐ 4/5 Sao', 'Bệnh nhân Trần Quốc Bảo vừa đánh giá 4 sao cho ca khám AP-20261120-AN03.', TRUE, '{"appointmentId":"e0000000-0000-0000-0000-000000000103"}', CURRENT_TIMESTAMP - INTERVAL '15 days'),

    -- Doctor PGS Hương (0011) & BS Nhân Quy Nhơn (0101)
    ('66000000-0000-0000-0000-000000000108', 'b0000000-0000-0000-0000-000000000011', 'APPOINTMENT_REMINDER', 'Phòng khám trực tuyến đang mở 🎥', 'Bệnh nhân Lê Minh Trí đang chờ trong phòng khám AP-20261204-LIVE03.', FALSE, '{"appointmentId":"e0000000-0000-0000-0000-000000000173"}', CURRENT_TIMESTAMP - INTERVAL '20 minutes'),
    ('66000000-0000-0000-0000-000000000109', 'b0000000-0000-0000-0000-000000000101', 'NEW_APPOINTMENT', 'Lịch hẹn trực tuyến mới 🗓️', 'Bệnh nhân Trần Thị Bình vừa đặt lịch khám trực tuyến ngày mai lúc 09:00.', FALSE, '{"appointmentId":"e0000000-0000-0000-0000-000000000177"}', CURRENT_TIMESTAMP - INTERVAL '5 hours'),
    ('66000000-0000-0000-0000-000000000110', 'b0000000-0000-0000-0000-000000000101', 'APPOINTMENT_REVIEW', 'Đánh Giá Mới ⭐ 5/5 Sao', 'Bệnh nhân Bùi Thị Thanh Hằng vừa đánh giá 5 sao cho ca khám AP-20261201-NH04.', TRUE, '{"appointmentId":"e0000000-0000-0000-0000-000000000143"}', CURRENT_TIMESTAMP - INTERVAL '4 days'),

    -- Admin (0001)
    ('66000000-0000-0000-0000-000000000111', 'b0000000-0000-0000-0000-000000000001', 'DOCTOR_PENDING_VETTING', 'Hồ sơ bác sĩ mới chờ duyệt 🛡️', 'ThS. BS. Cao Thị Thanh Trúc (BV Phạm Ngọc Thạch) vừa nộp hồ sơ CCHN chờ thẩm định.', FALSE, '{"doctorId":"b0000000-0000-0000-0000-000000000112"}', CURRENT_TIMESTAMP - INTERVAL '1 day'),
    ('66000000-0000-0000-0000-000000000112', 'b0000000-0000-0000-0000-000000000001', 'EMERGENCY_TRIAGE_ALERT', 'Cảnh báo Triage Khẩn cấp 🚨', 'Hệ thống ghi nhận 1 phiên sàng lọc dấu hiệu nguy kịch F.A.S.T (Đột quỵ) đã được điều hướng 115.', FALSE, '{"triageSessionId":"11000000-0000-0000-0000-000000000211"}', CURRENT_TIMESTAMP - INTERVAL '18 days'),
    ('66000000-0000-0000-0000-000000000113', 'b0000000-0000-0000-0000-000000000001', 'CRITICAL_PANIC_OCR', 'Cảnh báo Giá trị Nguy kịch OCR ⚠️', 'Phiếu xét nghiệm của bệnh nhân Nguyễn Văn Tùng phát hiện Troponin I = 1.48 ng/mL vượt ngưỡng an toàn.', TRUE, '{"documentId":"22000000-0000-0000-0000-000000000105"}', CURRENT_TIMESTAMP - INTERVAL '6 days'),

    -- Other Patients
    ('66000000-0000-0000-0000-000000000114', 'b0000000-0000-0000-0000-000000000032', 'VIP_ACTIVATED', 'Kích hoạt gói VIP Monthly ⭐', 'Tài khoản của bạn đã được nâng cấp lên VIP_MONTHLY với 50 lượt quét OCR trong 30 ngày.', TRUE, '{"tier":"VIP_MONTHLY"}', CURRENT_TIMESTAMP - INTERVAL '9 days'),
    ('66000000-0000-0000-0000-000000000115', 'b0000000-0000-0000-0000-000000000201', 'DOCUMENT_ANALYZED', 'Phân tích xét nghiệm hoàn tất 📄', 'Hệ thống AI đã giải nghĩa xong tệp Xet_Nghiem_Troponin_I_CapCuu_VanTung.pdf.', FALSE, '{"documentId":"22000000-0000-0000-0000-000000000105"}', CURRENT_TIMESTAMP - INTERVAL '6 days'),
    ('66000000-0000-0000-0000-000000000116', 'b0000000-0000-0000-0000-000000000111', 'VETTING_REJECTED', 'Hồ sơ CCHN cần bổ sung ⚠️', 'Hồ sơ của bạn tạm thời bị từ chối: Bản scan CCHN bị mờ phần dấu mộc đỏ. Vui lòng tải lại bản rõ nét.', FALSE, '{"reason":"Mờ dấu mộc đỏ"}', CURRENT_TIMESTAMP - INTERVAL '2 days')
ON CONFLICT DO NOTHING;


-- ===================================================================
-- 12. SEED 24 AI TOKEN USAGE RECORDS (OVER LAST 27 DAYS FOR FINOPS DASHBOARD)
-- ===================================================================
INSERT INTO ai_token_usage (
    id, user_id, appointment_id, service_type, model_name,
    prompt_tokens, completion_tokens, total_tokens, estimated_cost_usd, cost_usd, request_status, created_at
) VALUES
    ('77000000-0000-0000-0000-000000000101', 'b0000000-0000-0000-0000-000000000031', 'e0000000-0000-0000-0000-000000000001', 'TRIAGE', 'gemini-3-flash-preview', 820, 410, 1230, 0.003075, 0.003075, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '1 day'),
    ('77000000-0000-0000-0000-000000000102', 'b0000000-0000-0000-0000-000000000031', 'e0000000-0000-0000-0000-000000000171', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 1950, 680, 2630, 0.005838, 0.005838, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '2 days'),
    ('77000000-0000-0000-0000-000000000103', 'b0000000-0000-0000-0000-000000000032', 'e0000000-0000-0000-0000-000000000002', 'TRIAGE', 'gemini-3-flash-preview', 790, 385, 1175, 0.002913, 0.002913, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '3 days'),
    ('77000000-0000-0000-0000-000000000104', 'b0000000-0000-0000-0000-000000000032', 'e0000000-0000-0000-0000-000000000107', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 2240, 740, 2980, 0.006500, 0.006500, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '3 days' + INTERVAL '2 hours'),
    ('77000000-0000-0000-0000-000000000105', 'b0000000-0000-0000-0000-000000000033', 'e0000000-0000-0000-0000-000000000110', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 1840, 620, 2460, 0.005400, 0.005400, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '4 days'),
    ('77000000-0000-0000-0000-000000000106', 'b0000000-0000-0000-0000-000000000033', NULL, 'TRIAGE', 'gemini-3-flash-preview', 740, 360, 1100, 0.002725, 0.002725, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '4 days' + INTERVAL '3 hours'),
    ('77000000-0000-0000-0000-000000000107', 'b0000000-0000-0000-0000-000000000034', 'e0000000-0000-0000-0000-000000000004', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 1720, 590, 2310, 0.005100, 0.005100, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '5 days'),
    ('77000000-0000-0000-0000-000000000108', 'b0000000-0000-0000-0000-000000000201', 'e0000000-0000-0000-0000-000000000140', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 2410, 810, 3220, 0.007063, 0.007063, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '6 days'),
    ('77000000-0000-0000-0000-000000000109', 'b0000000-0000-0000-0000-000000000202', 'e0000000-0000-0000-0000-000000000144', 'DOCUMENT_ANALYSIS', 'google/gemma-4-26b-a4b-it:free', 1650, 520, 2170, 0.004663, 0.004663, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '7 days'),
    ('77000000-0000-0000-0000-000000000110', 'b0000000-0000-0000-0000-000000000202', NULL, 'TRIAGE', 'gemini-3-flash-preview', 680, 310, 990, 0.002400, 0.002400, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '7 days' + INTERVAL '1 hour'),
    ('77000000-0000-0000-0000-000000000111', 'b0000000-0000-0000-0000-000000000203', 'e0000000-0000-0000-0000-000000000150', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 2080, 710, 2790, 0.006150, 0.006150, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '8 days'),
    ('77000000-0000-0000-0000-000000000112', 'b0000000-0000-0000-0000-000000000204', 'e0000000-0000-0000-0000-000000000124', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 2190, 690, 2880, 0.006188, 0.006188, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '9 days'),
    ('77000000-0000-0000-0000-000000000113', 'b0000000-0000-0000-0000-000000000205', 'e0000000-0000-0000-0000-000000000115', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 2580, 840, 3420, 0.007425, 0.007425, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '10 days'),
    ('77000000-0000-0000-0000-000000000114', 'b0000000-0000-0000-0000-000000000206', 'e0000000-0000-0000-0000-000000000137', 'DOCUMENT_ANALYSIS', 'gemini-2.5-flash', 1780, 560, 2340, 0.005025, 0.005025, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '11 days'),
    ('77000000-0000-0000-0000-000000000115', 'b0000000-0000-0000-0000-000000000207', 'e0000000-0000-0000-0000-000000000156', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 2110, 640, 2750, 0.005838, 0.005838, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '12 days'),
    ('77000000-0000-0000-0000-000000000116', 'b0000000-0000-0000-0000-000000000208', 'e0000000-0000-0000-0000-000000000131', 'TRIAGE', 'gemini-3-flash-preview', 760, 390, 1150, 0.002900, 0.002900, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '14 days'),
    ('77000000-0000-0000-0000-000000000117', 'b0000000-0000-0000-0000-000000000209', 'e0000000-0000-0000-0000-000000000134', 'TRIAGE', 'openrouter/free', 710, 340, 1050, 0.002588, 0.002588, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '15 days'),
    ('77000000-0000-0000-0000-000000000118', 'b0000000-0000-0000-0000-000000000035', 'e0000000-0000-0000-0000-000000000120', 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 1920, 610, 2530, 0.005450, 0.005450, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '16 days'),
    ('77000000-0000-0000-0000-000000000119', 'b0000000-0000-0000-0000-000000000032', NULL, 'TRIAGE', 'gemini-3-flash-preview', 640, 290, 930, 0.002250, 0.002250, 'TIMEOUT', CURRENT_TIMESTAMP - INTERVAL '18 days'),
    ('77000000-0000-0000-0000-000000000120', 'b0000000-0000-0000-0000-000000000205', NULL, 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 1400, 0, 1400, 0.001750, 0.001750, 'ERROR', CURRENT_TIMESTAMP - INTERVAL '20 days'),
    ('77000000-0000-0000-0000-000000000121', 'b0000000-0000-0000-0000-000000000031', NULL, 'TRIAGE', 'gemini-3-flash-preview', 780, 405, 1185, 0.003000, 0.003000, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '22 days'),
    ('77000000-0000-0000-0000-000000000122', 'b0000000-0000-0000-0000-000000000201', NULL, 'TRIAGE', 'gemini-2.5-flash', 810, 420, 1230, 0.003113, 0.003113, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '24 days'),
    ('77000000-0000-0000-0000-000000000123', 'b0000000-0000-0000-0000-000000000203', NULL, 'DOCUMENT_ANALYSIS', 'gemini-3-flash-preview', 2010, 670, 2680, 0.005863, 0.005863, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '26 days'),
    ('77000000-0000-0000-0000-000000000124', 'b0000000-0000-0000-0000-000000000034', NULL, 'TRIAGE', 'gemini-3-flash-preview', 750, 380, 1130, 0.002838, 0.002838, 'SUCCESS', CURRENT_TIMESTAMP - INTERVAL '27 days')
ON CONFLICT DO NOTHING;


-- ===================================================================
-- 13. SEED 10 ENTERPRISE AUDIT LOGS (HIPAA & TT 46/2018/TT-BYT)
-- ===================================================================
INSERT INTO audit_logs (id, action, actor, user_id, resource, metadata, ip_address, created_at) VALUES
    ('f0000000-0000-0000-0000-000000000101', 'VET_DOCTOR_APPROVED', 'admin@mediassist.local', 'b0000000-0000-0000-0000-000000000001', 'doctor_profiles/c0000000-0000-0000-0000-000000000101', 'Phê duyệt hồ sơ BS. CKII. Võ Thành Nhân (005128/SYT-BĐ-CCHN - Quy Nhơn).', '10.0.0.10', CURRENT_TIMESTAMP - INTERVAL '10 days'),
    ('f0000000-0000-0000-0000-000000000102', 'VET_DOCTOR_REJECTED', 'admin@mediassist.local', 'b0000000-0000-0000-0000-000000000001', 'doctor_profiles/c0000000-0000-0000-0000-000000000111', 'Từ chối hồ sơ BS. Ngô Văn Kiệt do bản scan CCHN mờ dấu mộc.', '10.0.0.10', CURRENT_TIMESTAMP - INTERVAL '2 days'),
    ('f0000000-0000-0000-0000-000000000103', 'UPDATE_USER_STATUS', 'admin@mediassist.local', 'b0000000-0000-0000-0000-000000000001', 'users/b0000000-0000-0000-0000-000000000210', 'NewStatus: SUSPENDED, Reason: Vi phạm đặt lịch ảo nhiều lần không thanh toán.', '10.0.0.10', CURRENT_TIMESTAMP - INTERVAL '4 days'),
    ('f0000000-0000-0000-0000-000000000104', 'EMERGENCY_RED_FLAG_TRIGGERED', 'patient.quynhon@mediassist.local', 'b0000000-0000-0000-0000-000000000201', 'triage_sessions/11000000-0000-0000-0000-000000000201', 'Kích hoạt Hard-Rule Red Flag: Đau ngực dữ dội lan tay trái + vã mồ hôi.', '113.161.72.19', CURRENT_TIMESTAMP - INTERVAL '6 days'),
    ('f0000000-0000-0000-0000-000000000105', 'CRITICAL_PANIC_OCR_DETECTED', 'patient.quynhon@mediassist.local', 'b0000000-0000-0000-0000-000000000201', 'medical_documents/22000000-0000-0000-0000-000000000105', 'Troponin I = 1.48 ng/mL vượt ngưỡng an toàn (Critical Panic).', '113.161.72.19', CURRENT_TIMESTAMP - INTERVAL '6 days'),
    ('f0000000-0000-0000-0000-000000000106', 'VIEW_PATIENT_RECORD', 'doctor@mediassist.local', 'b0000000-0000-0000-0000-000000000010', 'patient_profiles/d0000000-0000-0000-0000-000000000031', 'Bác sĩ điều trị truy cập hồ sơ EMR của Trần Thị Bình trong ca khám AP-20261204-LIVE01.', '14.232.104.55', CURRENT_TIMESTAMP - INTERVAL '25 minutes'),
    ('f0000000-0000-0000-0000-000000000107', 'PAYMENT_COMPLETED', 'patient@mediassist.local', 'b0000000-0000-0000-0000-000000000031', 'payment_transactions/55000000-0000-0000-0000-000000000117', 'Thanh toán thành công 300.000đ qua VIETQR cho lịch hẹn AP-20261205-UP01.', '171.244.19.88', CURRENT_TIMESTAMP - INTERVAL '6 hours'),
    ('f0000000-0000-0000-0000-000000000108', 'APPOINTMENT_REFUNDED', 'patient@mediassist.local', 'b0000000-0000-0000-0000-000000000031', 'appointments/e0000000-0000-0000-0000-000000000182', 'Hoàn 100% (350.000đ) cho lịch hủy trước >= 24h.', '171.244.19.88', CURRENT_TIMESTAMP - INTERVAL '7 days'),
    ('f0000000-0000-0000-0000-000000000109', 'SUBMIT_DOCTOR_REVIEW', 'patient10@mediassist.local', 'b0000000-0000-0000-0000-000000000206', 'doctor_reviews/a1000000-0000-0000-0000-000000000104', '{"appointmentCode":"AP-20261128-AN04","rating":5}', '27.72.98.12', CURRENT_TIMESTAMP - INTERVAL '7 days'),
    ('f0000000-0000-0000-0000-000000000110', 'CLINICAL_ENCOUNTER_COMPLETED', 'dr.nhan@mediassist.local', 'b0000000-0000-0000-0000-000000000101', 'appointments/e0000000-0000-0000-0000-000000000140', 'Hoàn tất ca khám AP-20261112-NH01 (ICD-10 I25.1).', '113.161.72.20', CURRENT_TIMESTAMP - INTERVAL '23 days')
ON CONFLICT DO NOTHING;
