package com.mediassist.service;

import com.mediassist.model.entity.PatientProfile;
import com.mediassist.model.entity.User;
import com.mediassist.service.PatientClinicalContextBuilder.PatientClinicalContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PatientClinicalContextBuilderTest {

    @Test
    @DisplayName("fromProfile handles null profile gracefully")
    void testFromProfile_NullProfile() {
        PatientClinicalContext ctx = PatientClinicalContextBuilder.fromProfile(null);
        assertNotNull(ctx);
        assertEquals("", ctx.promptBlock());
        assertTrue(ctx.activeItems().isEmpty());
        assertNull(ctx.profileLocation());
        assertFalse(ctx.hasClinicalContext());
    }

    @Test
    @DisplayName("fromProfile builds strictly PII-free clinical context while preserving location separately")
    void testFromProfile_PiiFreeWithFullClinicalFields() {
        User user = new User();
        user.setFullName("Nguyễn Văn Minh");
        user.setPhone("0912345678");
        user.setEmail("minh.nguyen@example.com");

        LocalDate dob = LocalDate.of(1992, 3, 15);
        int expectedAge = Period.between(dob, LocalDate.now()).getYears();

        PatientProfile profile = new PatientProfile();
        profile.setUser(user);
        profile.setPatientCode("BN-2026-00099");
        profile.setCitizenId("052092001234");
        profile.setHealthInsuranceNumber("DN4791234567890");
        profile.setDateOfBirth(dob);
        profile.setGender("MALE");
        profile.setBloodGroup("O+");
        profile.setAddress("  128 An Dương Vương, TP. Quy Nhơn, Bình Định  ");
        profile.setAllergies("Penicillin, hải sản");
        profile.setMedicalHistory("Tăng huyết áp nhẹ, hen phế quản");
        profile.setEmergencyContactName("Trần Thị Lan");
        profile.setEmergencyContactPhone("0987654321");

        PatientClinicalContext ctx = PatientClinicalContextBuilder.fromProfile(profile);

        assertTrue(ctx.hasClinicalContext());
        assertEquals("128 An Dương Vương, TP. Quy Nhơn, Bình Định", ctx.profileLocation());
        assertEquals(List.of("Tuổi", "Giới tính", "Nhóm máu", "Dị ứng", "Tiền sử bệnh"), ctx.activeItems());

        String block = ctx.promptBlock();
        assertTrue(block.contains("Tuổi: " + expectedAge));
        assertTrue(block.contains("Giới tính: Nam"));
        assertTrue(block.contains("Nhóm máu: O+"));
        assertTrue(block.contains("Dị ứng: Penicillin, hải sản"));
        assertTrue(block.contains("Tiền sử bệnh lý: Tăng huyết áp nhẹ, hen phế quản"));

        // Strictly PII-free assertions on promptBlock and activeItems
        String combinedItems = String.join(" ", ctx.activeItems());
        for (String pii : List.of(
                "Nguyễn Văn Minh", "0912345678", "minh.nguyen@example.com",
                "BN-2026-00099", "052092001234", "DN4791234567890",
                "128 An Dương Vương", "Quy Nhơn", "Bình Định",
                "Trần Thị Lan", "0987654321")) {
            assertFalse(block.contains(pii), "promptBlock must NOT contain PII: " + pii);
            assertFalse(combinedItems.contains(pii), "activeItems must NOT contain PII: " + pii);
        }
    }

    @Test
    @DisplayName("fromProfile normalizes genders and ignores future dates of birth and placeholders")
    void testFromProfile_PlaceholderFilteringAndGenderNormalization() {
        PatientProfile female = new PatientProfile();
        female.setDateOfBirth(LocalDate.now().plusYears(2)); // Future DOB -> ignored
        female.setGender("female");
        female.setBloodGroup("Chưa xác định");
        female.setAllergies("Chưa ghi nhận");
        female.setMedicalHistory("Không");
        female.setAddress("   ");

        PatientClinicalContext ctxFemale = PatientClinicalContextBuilder.fromProfile(female);
        assertTrue(ctxFemale.hasClinicalContext());
        assertEquals("Giới tính: Nữ", ctxFemale.promptBlock());
        assertEquals(List.of("Giới tính"), ctxFemale.activeItems());
        assertNull(ctxFemale.profileLocation());

        PatientProfile otherAndPlaceholders = new PatientProfile();
        otherAndPlaceholders.setGender("OTHER");
        otherAndPlaceholders.setBloodGroup("chưa ghi nhận");
        otherAndPlaceholders.setAllergies("N/A");
        otherAndPlaceholders.setMedicalHistory("-");

        PatientClinicalContext ctxOther = PatientClinicalContextBuilder.fromProfile(otherAndPlaceholders);
        assertEquals("Giới tính: Khác", ctxOther.promptBlock());
        assertEquals(List.of("Giới tính"), ctxOther.activeItems());

        PatientProfile allEmpty = new PatientProfile();
        allEmpty.setAllergies("khong");
        allEmpty.setMedicalHistory("none");
        allEmpty.setBloodGroup("chưa xác định");
        PatientClinicalContext ctxEmpty = PatientClinicalContextBuilder.fromProfile(allEmpty);
        assertEquals("", ctxEmpty.promptBlock());
        assertTrue(ctxEmpty.activeItems().isEmpty());
        assertFalse(ctxEmpty.hasClinicalContext());
    }

    @Test
    @DisplayName("fromProfile filters 'chưa có' placeholder in allergies and medicalHistory")
    void testFromProfile_ChuaCoPlaceholderFiltered() {
        PatientProfile profile = new PatientProfile();
        profile.setAllergies("Chưa có");
        profile.setMedicalHistory("chua co");

        PatientClinicalContext ctx = PatientClinicalContextBuilder.fromProfile(profile);
        assertEquals("", ctx.promptBlock());
        assertTrue(ctx.activeItems().isEmpty());
        assertFalse(ctx.hasClinicalContext());
    }

    @Test
    @DisplayName("extractCityLabel normalizes accented and unaccented Vietnam cities/provinces")
    void testExtractCityLabel_CanonicalVietnamCities() {
        assertNull(PatientClinicalContextBuilder.extractCityLabel(null));
        assertNull(PatientClinicalContextBuilder.extractCityLabel("   "));

        assertEquals("Quy Nhơn", PatientClinicalContextBuilder.extractCityLabel("Quy Nhơn"));
        assertEquals("Quy Nhơn", PatientClinicalContextBuilder.extractCityLabel("123 Lê Lợi, TP. Quy Nhon, Binh Dinh"));
        assertEquals("TP. Hồ Chí Minh", PatientClinicalContextBuilder.extractCityLabel("Quận 1, TPHCM"));
        assertEquals("TP. Hồ Chí Minh", PatientClinicalContextBuilder.extractCityLabel("Sai Gon"));
        assertEquals("Hà Nội", PatientClinicalContextBuilder.extractCityLabel("Đống Đa, Ha Noi"));
        assertEquals("Đà Nẵng", PatientClinicalContextBuilder.extractCityLabel("Hải Châu, Da Nang"));
        assertEquals("Cần Thơ", PatientClinicalContextBuilder.extractCityLabel("Ninh Kiều, Can Tho"));
        assertEquals("Hải Phòng", PatientClinicalContextBuilder.extractCityLabel("Lê Chân, Hai Phong"));
        assertEquals("Nha Trang", PatientClinicalContextBuilder.extractCityLabel("TP Nha Trang, Khánh Hòa"));
        assertEquals("Huế", PatientClinicalContextBuilder.extractCityLabel("TP. Hue, Thừa Thiên Huế"));
        assertEquals("Đà Lạt", PatientClinicalContextBuilder.extractCityLabel("Phường 1, Da Lat, Lâm Đồng"));
        assertEquals("Bình Dương", PatientClinicalContextBuilder.extractCityLabel("Thủ Dầu Một, Binh Duong"));
        assertEquals("Unrecognized Village", PatientClinicalContextBuilder.extractCityLabel("  Unrecognized Village  "));
    }
}
