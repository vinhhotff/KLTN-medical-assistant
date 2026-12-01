package com.mediassist.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("UT49 - DoctorDisplayUtils Unit Tests")
class DoctorDisplayUtilsTest {

    @Test
    @DisplayName("N - sanitizeAvatarUrl chan URL Supabase cu va gia tri rong, giu lai local SVG & MinIO")
    void shouldSanitizeLegacySupabaseAndBlankUrls() {
        assertNull(DoctorDisplayUtils.sanitizeAvatarUrl(null));
        assertNull(DoctorDisplayUtils.sanitizeAvatarUrl("   "));
        assertNull(DoctorDisplayUtils.sanitizeAvatarUrl(
                "https://wakgzrzchmqdqyrgxlaq.supabase.co/storage/v1/object/public/medical-documents/avatars/1.png"));
        assertNull(DoctorDisplayUtils.sanitizeAvatarUrl(
                "https://images.unsplash.com/photo-1594824813576-a4c330df3d85?w=400&auto=format&fit=crop&q=80"));

        assertEquals("/avatars/doctors/doc-01.svg",
                DoctorDisplayUtils.sanitizeAvatarUrl(" /avatars/doctors/doc-01.svg "));
        assertEquals("http://localhost:9000/medical-documents/avatars/doc.png",
                DoctorDisplayUtils.sanitizeAvatarUrl("http://localhost:9000/medical-documents/avatars/doc.png"));
    }

    @Test
    @DisplayName("N - stripDuplicateAcademicTitle loai bo tien to hoc vi trung lap ke ca khac khoang trang hoac dau cham")
    void shouldStripDuplicateLeadingTitle() {
        assertEquals("Le Hoang Quan",
                DoctorDisplayUtils.stripDuplicateAcademicTitle("BS.CKII Le Hoang Quan", "BS.CKII"));
        assertEquals("Le Hoang Quan",
                DoctorDisplayUtils.stripDuplicateAcademicTitle("BS.CKII Le Hoang Quan", "BS. CKII."));
        assertEquals("Le Hoang Quan",
                DoctorDisplayUtils.stripDuplicateAcademicTitle("BS.CKII BS.CKII Le Hoang Quan", "BS.CKII"));
        assertEquals("Nguyễn Văn An",
                DoctorDisplayUtils.stripDuplicateAcademicTitle("TS. BS. Nguyễn Văn An", "TS. BS."));
    }

    @Test
    @DisplayName("B - stripDuplicateAcademicTitle khong cat nham ho ten thuong bat dau bang B hoac C")
    void shouldNotStripRegularSurnameStartingWithTitleLetters() {
        assertEquals("Bùi Quang Huy",
                DoctorDisplayUtils.stripDuplicateAcademicTitle("Bùi Quang Huy", "BS"));
        assertEquals("BS.CKI Lê Hoàng Long",
                DoctorDisplayUtils.stripDuplicateAcademicTitle("BS.CKI Lê Hoàng Long", "BS"));
    }

    @Test
    @DisplayName("N - formatTitleAndName ghep hoc vi va ten sach se khong lap")
    void shouldFormatTitleAndNameWithoutDuplication() {
        assertEquals("BS.CKII Le Hoang Quan",
                DoctorDisplayUtils.formatTitleAndName("BS.CKII", "BS.CKII Le Hoang Quan"));
        assertEquals("BS. Nguyễn Văn Bình",
                DoctorDisplayUtils.formatTitleAndName(null, "Nguyễn Văn Bình", "BS."));
        assertEquals("PGS.TS. BS. Trần Thị Mai Hương",
                DoctorDisplayUtils.formatTitleAndName("PGS.TS. BS.", "Trần Thị Mai Hương"));
    }
}
