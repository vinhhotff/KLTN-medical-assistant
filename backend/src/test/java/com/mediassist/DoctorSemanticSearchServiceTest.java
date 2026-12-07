package com.mediassist;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mediassist.dto.DoctorMatchDto;
import com.mediassist.model.entity.DoctorProfile;
import com.mediassist.model.entity.Specialty;
import com.mediassist.model.entity.User;
import com.mediassist.repository.DoctorProfileRepository;
import com.mediassist.service.ClinicalOntologyService;
import com.mediassist.service.DoctorSemanticSearchService;
import com.mediassist.service.EmbeddingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DoctorSemanticSearchServiceTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Mock
    private EmbeddingService embeddingService;

    @Mock
    private DoctorProfileRepository doctorProfileRepository;

    private DoctorSemanticSearchService searchService;

    @BeforeEach
    void setUp() {
        searchService = new DoctorSemanticSearchService(jdbcTemplate, embeddingService, doctorProfileRepository);
        lenient().when(embeddingService.generateEmbedding(anyString())).thenReturn(new float[1536]);
        lenient().when(embeddingService.toVectorSqlString(any())).thenReturn("[0.0,0.0]");
    }

    @Test
    @DisplayName("searchDoctors returns empty list on null or blank query")
    void testSearchDoctors_NullOrBlankQuery_ReturnsEmpty() {
        assertTrue(searchService.searchDoctors(null, 4).isEmpty());
        assertTrue(searchService.searchDoctors("", 4).isEmpty());
        assertTrue(searchService.searchDoctors("   ", 4).isEmpty());
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    @DisplayName("cleanseClinicalQuery strips conversational filler noise while preserving medical complaints")
    void testCleanseClinicalQuery_PreservesMedicalComplaints() {
        String noisyQuery = "Dạ thưa bác sĩ cho em hỏi dạo này em hay bị đau tức ngực khi tập thể dục nhờ bác sĩ tư vấn giúp em với ạ";
        String cleansed = searchService.cleanseClinicalQuery(noisyQuery);
        assertNotNull(cleansed);
        assertFalse(cleansed.toLowerCase().startsWith("dạ thưa bác sĩ cho em hỏi"));
        assertTrue(cleansed.contains("đau tức ngực"));

        String cleanQuery = "đau nửa đầu hoa mắt chóng mặt";
        assertEquals(cleanQuery, searchService.cleanseClinicalQuery(cleanQuery));
    }

    @Test
    @DisplayName("buildDoctorEmbeddingText constructs clinical text strictly from relational database fields")
    void testBuildDoctorEmbeddingText_FromDatabaseAttributes() {
        User user = new User();
        user.setFullName("GS.TS.BS Nguyễn Văn An");

        Specialty cardio = new Specialty();
        cardio.setName("Tim Mạch");
        cardio.setSlug("cardiology");
        cardio.setDescription("Chuyên khoa Tim mạch chẩn đoán và điều trị bệnh mạch vành, nhồi máu cơ tim và suy tim");

        DoctorProfile profile = new DoctorProfile();
        profile.setUser(user);
        profile.setAcademicTitle("GS.TS.BS");
        profile.setHospitalAffiliation("Bệnh viện Chợ Rẫy");
        profile.setDepartment("Khoa Tim Mạch Can Thiệp");
        profile.setYearsOfExperience(25);
        profile.setBio("Chuyên gia tim mạch hàng đầu");
        profile.setSpecialties(Set.of(cardio));

        String text = searchService.buildDoctorEmbeddingText(profile);
        assertNotNull(text);
        assertTrue(text.contains("Nguyễn Văn An"));
        assertTrue(text.contains("Tim Mạch"));
        assertTrue(text.contains("Chuyên khoa Tim mạch chẩn đoán và điều trị bệnh mạch vành"));
        assertTrue(text.contains("Bệnh viện Chợ Rẫy"));
    }

    @Test
    @DisplayName("buildDoctorEmbeddingText enriches vector text with specialty ICD-10 symptoms without mutating UI bio")
    void testBuildDoctorEmbeddingText_EnrichesWithOntologyWithoutMutatingBio() {
        ClinicalOntologyService ontologyService = new ClinicalOntologyService(new ObjectMapper());
        ontologyService.initOntologies();
        searchService.setClinicalOntologyService(ontologyService);

        User user = new User();
        user.setFullName("BS. Trần Minh");
        Specialty cardio = new Specialty();
        cardio.setName("Tim Mạch");
        cardio.setSlug("cardiology");

        DoctorProfile profile = new DoctorProfile();
        profile.setUser(user);
        profile.setBio("Hơn 12 năm kinh nghiệm nội tim mạch.");
        profile.setSpecialties(Set.of(cardio));

        String enrichedText = searchService.buildDoctorEmbeddingText(profile);
        assertTrue(enrichedText.contains("Danh mục bệnh lý ICD-10 tiếp nhận:"));
        assertTrue(enrichedText.contains("hồi hộp đánh trống ngực"));
        assertEquals("Hơn 12 năm kinh nghiệm nội tim mạch.", profile.getBio());
    }

    @Test
    @DisplayName("searchDoctors hits Caffeine L1 cache on repeated queries and skips DB execution")
    void testSearchDoctors_CaffeineCacheHit_SkipsDatabaseQuery() {
        UUID docId = UUID.randomUUID();
        DoctorMatchDto doctor = new DoctorMatchDto(
                docId, "BS. Nguyễn Văn A", "Bác sĩ tim mạch", "LIC123",
                15, BigDecimal.valueOf(300000), 0.92,
                List.of("Tim Mạch", "Huyết Áp"), "TS. BS.", "Bệnh viện Chợ Rẫy"
        );

        when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(), any(), any()))
                .thenReturn(List.of(doctor));

        // First call - should query database
        List<DoctorMatchDto> result1 = searchService.searchDoctors("đau thắt ngực tim mạch", 4);
        assertNotNull(result1);
        assertEquals(1, result1.size());
        assertEquals("BS. Nguyễn Văn A", result1.get(0).getFullName());

        // Second call with same query - should hit Caffeine L1 cache
        List<DoctorMatchDto> result2 = searchService.searchDoctors("đau thắt ngực tim mạch", 4);
        assertNotNull(result2);
        assertEquals(1, result2.size());
        assertSame(result1, result2); // Same cached instance

        // Verify jdbcTemplate.query was called EXACTLY ONCE
        verify(jdbcTemplate, times(1)).query(anyString(), any(RowMapper.class), any(), any(), any());
    }

    @Test
    @DisplayName("invalidateCache evicts cached items and forces re-querying database")
    void testInvalidateCache_EvictsCachedItems() {
        DoctorMatchDto doctor = new DoctorMatchDto(
                UUID.randomUUID(), "BS. Trần B", "Nội tiết", "LIC456",
                10, BigDecimal.valueOf(250000), 0.88,
                List.of("Nội Tiết"), "ThS. BS.", "Bệnh viện Bạch Mai"
        );

        when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(), any(), any()))
                .thenReturn(List.of(doctor));

        searchService.searchDoctors("glucose tiểu đường", 4);
        verify(jdbcTemplate, times(1)).query(anyString(), any(RowMapper.class), any(), any(), any());

        // Invalidate cache
        searchService.invalidateCache();

        // Query again - must re-query database
        searchService.searchDoctors("glucose tiểu đường", 4);
        verify(jdbcTemplate, times(2)).query(anyString(), any(RowMapper.class), any(), any(), any());
    }

    @Test
    @DisplayName("updateDoctorEmbedding invalidates cache so subsequent searches reflect updates")
    void testUpdateDoctorEmbedding_InvalidatesCache() {
        DoctorMatchDto doctor = new DoctorMatchDto(
                UUID.randomUUID(), "BS. Lê C", "Tiêu hóa", "LIC789",
                12, BigDecimal.valueOf(280000), 0.85,
                List.of("Tiêu Hóa"), "BS. CKII.", "Bệnh viện ĐHYD"
        );

        when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(), any(), any()))
                .thenReturn(List.of(doctor));

        searchService.searchDoctors("men gan cao", 4);
        verify(jdbcTemplate, times(1)).query(anyString(), any(RowMapper.class), any(), any(), any());

        // Update doctor embedding
        UUID targetProfileId = UUID.randomUUID();
        searchService.updateDoctorEmbedding(targetProfileId, "Thông tin bác sĩ tiêu hóa mới");
        verify(jdbcTemplate).update(anyString(), eq("[0.0,0.0]"), eq(targetProfileId));

        // Query again - cache was invalidated by update
        searchService.searchDoctors("men gan cao", 4);
        verify(jdbcTemplate, times(2)).query(anyString(), any(RowMapper.class), any(), any(), any());
    }

    @Test
    @DisplayName("RowMapper parses aggregated specialties and maps pgvector similarity score correctly")
    @SuppressWarnings("unchecked")
    void testRowMapper_ParsesAggregatedSpecialtiesStringCorrectly() throws Exception {
        UUID docUserId = UUID.randomUUID();
        UUID profileId = UUID.randomUUID();

        // Capture RowMapper passed to jdbcTemplate.query
        doAnswer(invocation -> {
            RowMapper<DoctorMatchDto> rowMapper = invocation.getArgument(1);

            ResultSet rs = mock(ResultSet.class);
            when(rs.getString("doctor_user_id")).thenReturn(docUserId.toString());
            when(rs.getString("doctor_profile_id")).thenReturn(profileId.toString());
            when(rs.getString("full_name")).thenReturn("BS. Hoàng D");
            when(rs.getString("bio")).thenReturn("Chuyên khoa Hô hấp");
            when(rs.getString("license_number")).thenReturn("LIC999");
            when(rs.getInt("years_of_experience")).thenReturn(8);
            when(rs.getBigDecimal("consultation_fee")).thenReturn(BigDecimal.valueOf(200000));
            when(rs.getString("academic_title")).thenReturn("BS.");
            when(rs.getString("hospital_affiliation")).thenReturn("Bệnh viện Phổi TW");
            when(rs.getDouble("similarity_score")).thenReturn(0.89);
            when(rs.getString("specialties_str")).thenReturn("Hô Hấp, Dị Ứng, Miễn Dịch");

            DoctorMatchDto mapped = rowMapper.mapRow(rs, 1);
            return List.of(mapped);
        }).when(jdbcTemplate).query(anyString(), any(RowMapper.class), any(), any(), any());

        List<DoctorMatchDto> doctors = searchService.searchDoctors("ho kéo dài khó thở", 4);
        assertNotNull(doctors);
        assertEquals(1, doctors.size());

        DoctorMatchDto doc = doctors.get(0);
        assertEquals("BS. Hoàng D", doc.getFullName());
        assertEquals(3, doc.getSpecialties().size());
        assertTrue(doc.getSpecialties().contains("Hô Hấp"));
    }

    @Test
    @DisplayName("searchDoctors flags Red-Flag emergency and attaches warning instructions to top recommendation")
    @SuppressWarnings("unchecked")
    void testSearchDoctors_EmergencyRedFlag_FlagsDoctorAndAddsWarning() {
        DoctorMatchDto doctor = new DoctorMatchDto(
                UUID.randomUUID(), "BS. Cấp Cứu", "Chuyên khoa Cấp cứu", "LIC115",
                12, BigDecimal.valueOf(350000), 0.95,
                List.of("Cấp Cứu"), "TS. BS.", "BV Chợ Rẫy"
        );
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(), any(), any()))
                .thenReturn(List.of(doctor));

        List<DoctorMatchDto> results = searchService.searchDoctors("bệnh nhân nôn ra máu và ngất xỉu", 4);
        assertNotNull(results);
        assertFalse(results.isEmpty());

        DoctorMatchDto top = results.get(0);
        assertTrue(top.isEmergencyRedFlag());
        assertNotNull(top.getEmergencyWarning());
        assertTrue(top.getEmergencyWarning().contains("115"));
        assertTrue(top.isAiRecommended());
        assertTrue(top.getAiRecommendationReason().contains("CẢNH BÁO CẤP CỨU"));
    }

    @Test
    @DisplayName("searchDoctors normalizes slang and handles Vietnamese NegEx in clinical search")
    @SuppressWarnings("unchecked")
    void testSearchDoctors_SlangAndNegEx_SanitizesQuery() {
        DoctorMatchDto doctor = new DoctorMatchDto(
                UUID.randomUUID(), "BS. Tiêu Hóa", "Chuyên khoa Tiêu Hóa", "LIC777",
                10, BigDecimal.valueOf(250000), 0.90,
                List.of("Tiêu Hóa"), "ThS. BS.", "BV Đại Học Y Dược"
        );
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(), any(), any()))
                .thenReturn(List.of(doctor));

        List<DoctorMatchDto> results = searchService.searchDoctors("bs oi em bi dau da day quan nhung khong sot", 4);
        assertNotNull(results);
        assertFalse(results.isEmpty());

        DoctorMatchDto top = results.get(0);
        assertNotNull(top.getNormalizedClinicalQuery());
        assertTrue(top.getNormalizedClinicalQuery().contains("đau dạ dày"));
        assertNotNull(top.getNegatedSymptoms());
        assertTrue(top.getNegatedSymptoms().stream().anyMatch(s -> s.contains("không sốt") || s.contains("khong sot")));
    }

    @Test
    @DisplayName("calculateCompositeScore enforces sharp contrastive separation between true specialty and unrelated specialties")
    void testContrastiveSpecialtyRanking_SharpSeparationBetweenNeurologyAndUnrelatedSpecialties() {
        String triageQuery = "Bác sĩ chuyên khoa Thần Kinh. neurology. Triệu chứng: Tôi thường xuyên bị đau đầu âm ỉ kèm chóng mặt và mất ngủ. Tư vấn chẩn đoán và điều trị chuyên khoa neurology.";

        DoctorMatchDto doctorNeuro = new DoctorMatchDto(
                UUID.randomUUID(), "BS. Lê Hoàng Long", "Chuyên khoa Thần kinh, điều trị đau đầu mạn tính, hội chứng tiền đình",
                "LIC-NEURO", 9, BigDecimal.valueOf(350000), 0.60,
                List.of("Neurology (Thần kinh)"), "BS. CKII", "Bệnh viện Chợ Rẫy", 4.88, 28
        );

        DoctorMatchDto doctorObGyn = new DoctorMatchDto(
                UUID.randomUUID(), "BS. Trịnh Hải Yến", "Hơn 20 năm kinh nghiệm quản lý thai kỳ nguy cơ cao, điều trị u xơ tử cung",
                "LIC-OBGYN", 20, BigDecimal.valueOf(400000), 0.40,
                List.of("Obstetrics & Gynecology (Sản Phụ Khoa)"), "TS. BS", "Bệnh viện Từ Dũ", 4.97, 48
        );

        DoctorMatchDto doctorGeneralInternal = new DoctorMatchDto(
                UUID.randomUUID(), "BS. Bùi Quang Huy", "Khám và tầm soát toàn diện các bệnh lý nội khoa, tăng huyết áp",
                "LIC-INTERNAL", 11, BigDecimal.valueOf(300000), 0.48,
                List.of("General Internal Medicine (Nội tổng quát)"), "ThS. BS", "Bệnh viện Nhân Dân 115", 4.88, 19
        );

        double scoreNeuro = searchService.calculateCompositeScore(doctorNeuro, triageQuery);
        double scoreObGyn = searchService.calculateCompositeScore(doctorObGyn, triageQuery);
        double scoreInternal = searchService.calculateCompositeScore(doctorGeneralInternal, triageQuery);

        // 1. Doctor in aligned specialty achieves high clinical match (>= 85%)
        assertTrue(scoreNeuro >= 0.85, "Neurology doctor score should be >= 0.85, got: " + scoreNeuro);

        // 2. Doctor in unrelated divergent specialty is severely penalized (< 25%)
        assertTrue(scoreObGyn < 0.25, "Ob/Gyn doctor score should be < 0.25 for neurology complaint, got: " + scoreObGyn);

        // 3. Clear contrastive gap of at least 60% between specialty match and divergent doctor
        assertTrue(scoreNeuro - scoreObGyn > 0.60, "Gap between Neuro and Ob/Gyn should be > 0.60, got: " + (scoreNeuro - scoreObGyn));

        // 4. General Internal Medicine acts as a reasonable secondary option (~40% - 65%)
        assertTrue(scoreInternal >= 0.40 && scoreInternal < scoreNeuro, "General internal should be a valid secondary option, got: " + scoreInternal);
    }

    @Test
    @DisplayName("calculateCompositeScore treats allied specialties (Cardiopulmonary) neutrally while penalizing divergent specialties")
    void testAlliedSpecialtyCardiopulmonaryAlignment_NeutralAlliedAndPenalizedDivergent() {
        String triageQuery = "Bác sĩ chuyên khoa Hô hấp & Phổi. pulmonology. Triệu chứng: ho kéo dài kèm tức ngực khó thở khi gắng sức. Tư vấn chẩn đoán và điều trị chuyên khoa pulmonology.";

        DoctorMatchDto doctorPulmo = new DoctorMatchDto(
                UUID.randomUUID(), "PGS.TS.BS Trần Thị Mai Hương", "Chuyên khoa Hô hấp & Bệnh phổi tắc nghẽn mạn tính COPD, hen suyễn",
                "LIC-PULMO", 18, BigDecimal.valueOf(400000), 0.62,
                List.of("Pulmonology (Hô hấp & Phổi)"), "PGS.TS. BS", "Bệnh viện Phổi Trung Ương", 4.95, 34
        );

        DoctorMatchDto doctorCardio = new DoctorMatchDto(
                UUID.randomUUID(), "GS.TS.BS Nguyễn Văn An", "Chuyên gia tim mạch hàng đầu, can thiệp mạch vành và suy tim",
                "LIC-CARDIO", 22, BigDecimal.valueOf(500000), 0.55,
                List.of("Cardiology (Tim mạch)"), "GS.TS. BS", "Bệnh viện Chợ Rẫy", 4.98, 65
        );

        DoctorMatchDto doctorObGyn = new DoctorMatchDto(
                UUID.randomUUID(), "PGS.TS.BS Trịnh Hải Yến", "Hơn 20 năm quản lý thai kỳ và phẫu thuật sản phụ khoa",
                "LIC-OBGYN", 20, BigDecimal.valueOf(400000), 0.38,
                List.of("Obstetrics & Gynecology (Sản Phụ Khoa)"), "PGS.TS. BS", "Bệnh viện Từ Dũ", 4.97, 48
        );

        double scorePulmo = searchService.calculateCompositeScore(doctorPulmo, triageQuery);
        double scoreCardio = searchService.calculateCompositeScore(doctorCardio, triageQuery);
        double scoreObGyn = searchService.calculateCompositeScore(doctorObGyn, triageQuery);

        // 1. Direct targeted specialist gets top score (>= 85%)
        assertTrue(scorePulmo >= 0.85, "Pulmonologist should score >= 0.85, got: " + scorePulmo);

        // 2. Allied specialist (Cardiology) is NOT penalized -0.35, remains a viable clinical neighbor (~40% - 60%)
        assertTrue(scoreCardio >= 0.40 && scoreCardio < scorePulmo, "Cardiologist should be allied without -0.35 penalty, got: " + scoreCardio);

        // 3. Completely divergent specialist (Ob/Gyn) is penalized (-0.35) and stays < 25%
        assertTrue(scoreObGyn < 0.25, "Ob/Gyn should be severely penalized for respiratory complaint, got: " + scoreObGyn);

        // 4. Distinction gap between true specialist and divergent doctor > 60%
        assertTrue(scorePulmo - scoreObGyn > 0.60, "Gap between Pulmonology and Ob/Gyn should exceed 0.60, got: " + (scorePulmo - scoreObGyn));
    }

    @Test
    @DisplayName("calculateCompositeScore infers correct specialty from raw symptom query without explicit target")
    void testRawSymptomMatching_InfersTopSpecialtyWithoutExplicitTarget() {
        String rawQuery = "tôi thường xuyên đau đầu âm ỉ kèm chóng mặt và mất ngủ";

        DoctorMatchDto doctorNeuro = new DoctorMatchDto(
                UUID.randomUUID(), "BS. Lê Hoàng Long", "Chuyên khoa Thần kinh, điều trị đau đầu mạn tính, rối loạn tiền đình",
                "LIC-NEURO", 9, BigDecimal.valueOf(350000), 0.58,
                List.of("Neurology (Thần kinh)"), "BS. CKII", "Bệnh viện Chợ Rẫy", 4.88, 28
        );

        DoctorMatchDto doctorObGyn = new DoctorMatchDto(
                UUID.randomUUID(), "PGS.TS.BS Trịnh Hải Yến", "Quản lý thai kỳ nguy cơ cao, phụ khoa",
                "LIC-OBGYN", 20, BigDecimal.valueOf(400000), 0.40,
                List.of("Obstetrics & Gynecology (Sản Phụ Khoa)"), "PGS.TS. BS", "Bệnh viện Từ Dũ", 4.97, 48
        );

        double scoreNeuro = searchService.calculateCompositeScore(doctorNeuro, rawQuery);
        double scoreObGyn = searchService.calculateCompositeScore(doctorObGyn, rawQuery);

        assertTrue(scoreNeuro >= 0.75, "Neuro doctor should score >= 0.75 for raw neurological symptoms, got: " + scoreNeuro);
        assertTrue(scoreObGyn < 0.30, "Ob/Gyn doctor should score < 0.30 for raw neurological symptoms, got: " + scoreObGyn);
        assertTrue(scoreNeuro - scoreObGyn > 0.45, "Gap should exceed 0.45, got: " + (scoreNeuro - scoreObGyn));
    }

    @Test
    @DisplayName("Clinical-First Proximity Ranking: nearby matching specialty ranks 1st, farther matching 2nd, nearby mismatch NEVER beats matching")
    void testClinicalFirstProximityRanking_NearbyMatchingFirst_FartherMatchingSecond_MismatchLast() {
        String query = "đau thắt ngực khó thở hồi hộp tim mạch";

        DoctorMatchDto farCardio = new DoctorMatchDto(
                UUID.randomUUID(), "GS.TS.BS Hà Nội Tim Mạch", "Chuyên khoa Tim mạch can thiệp",
                "LIC-HN-CARDIO", 20, BigDecimal.valueOf(500000), 0.88,
                List.of("Cardiology (Tim mạch)"), "GS.TS. BS", "Bệnh viện Bạch Mai", 4.98, 90
        );
        farCardio.setCity("Hà Nội");
        farCardio.setLatitude(21.0023);
        farCardio.setLongitude(105.8412);

        DoctorMatchDto nearCardio = new DoctorMatchDto(
                UUID.randomUUID(), "ThS.BS Sài Gòn Tim Mạch", "Chuyên khoa Tim mạch nội khoa",
                "LIC-HCM-CARDIO", 10, BigDecimal.valueOf(350000), 0.80,
                List.of("Cardiology (Tim mạch)"), "ThS. BS", "Bệnh viện Chợ Rẫy", 4.85, 30
        );
        nearCardio.setCity("TP. Hồ Chí Minh");
        nearCardio.setLatitude(10.7574);
        nearCardio.setLongitude(106.6596);

        DoctorMatchDto rightNextDoorDerm = new DoctorMatchDto(
                UUID.randomUUID(), "BS. Da Liễu Ngay Sát Nhà", "Chuyên khoa Da liễu thẩm mỹ",
                "LIC-HCM-DERM", 15, BigDecimal.valueOf(300000), 0.65,
                List.of("Dermatology (Da liễu)"), "BS. CKI", "Phòng khám Quận 1", 4.95, 50
        );
        rightNextDoorDerm.setCity("TP. Hồ Chí Minh");
        rightNextDoorDerm.setLatitude(10.7769);
        rightNextDoorDerm.setLongitude(106.7009);

        // Patient is in District 1, TP.HCM (10.7769, 106.7009)
        List<DoctorMatchDto> ranked = searchService.rankDoctors(
                List.of(farCardio, rightNextDoorDerm, nearCardio),
                query, 3, 10.7769, 106.7009, null
        );

        assertEquals(3, ranked.size());
        assertEquals("ThS.BS Sài Gòn Tim Mạch", ranked.get(0).getFullName(), "Nearby matching specialist must rank 1st");
        assertEquals("GS.TS.BS Hà Nội Tim Mạch", ranked.get(1).getFullName(), "Farther matching specialist must rank 2nd");
        assertEquals("BS. Da Liễu Ngay Sát Nhà", ranked.get(2).getFullName(), "Unrelated specialty right next door must rank last");
        assertTrue(ranked.get(0).getDistanceKm() < 10.0);
        assertTrue(ranked.get(1).getDistanceKm() > 1000.0);
        assertTrue(ranked.get(0).isAiRecommended());
    }

    @Test
    @DisplayName("Clinical-First Proximity Ranking infers coordinates from Vietnamese city name when GPS is omitted")
    void testClinicalFirstProximityRanking_InfersCityCoordinates() {
        String query = "đau đầu chóng mặt mất ngủ thần kinh";

        DoctorMatchDto hcmNeuro = new DoctorMatchDto(
                UUID.randomUUID(), "BS. Thần Kinh HCM", "Chuyên khoa Thần kinh",
                "LIC-HCM-NEURO", 14, BigDecimal.valueOf(350000), 0.85,
                List.of("Neurology (Thần kinh)"), "BS. CKII", "Bệnh viện Chợ Rẫy", 4.90, 40
        );
        hcmNeuro.setCity("TP. Hồ Chí Minh");
        hcmNeuro.setLatitude(10.7574);
        hcmNeuro.setLongitude(106.6596);

        DoctorMatchDto hnNeuro = new DoctorMatchDto(
                UUID.randomUUID(), "BS. Thần Kinh Hà Nội", "Chuyên khoa Thần kinh",
                "LIC-HN-NEURO", 10, BigDecimal.valueOf(350000), 0.80,
                List.of("Neurology (Thần kinh)"), "ThS. BS", "Bệnh viện Bạch Mai", 4.85, 25
        );
        hnNeuro.setCity("Hà Nội");
        hnNeuro.setLatitude(21.0023);
        hnNeuro.setLongitude(105.8412);

        List<DoctorMatchDto> ranked = searchService.rankDoctors(
                List.of(hcmNeuro, hnNeuro), query, 2, null, null, "Hà Nội"
        );

        assertEquals(2, ranked.size());
        assertEquals("BS. Thần Kinh Hà Nội", ranked.get(0).getFullName());
        assertNotNull(ranked.get(0).getDistanceKm());
        assertTrue(ranked.get(0).getDistanceKm() < 10.0);
    }

    @Test
    @DisplayName("syncMissingDoctorEmbeddings skips embedding generation when all doctors already have bio_embedding")
    void testSyncMissingDoctorEmbeddings_SkipsWhenNoneMissing() {
        when(jdbcTemplate.queryForList(contains("bio_embedding IS NULL"), eq(UUID.class)))
                .thenReturn(Collections.emptyList());

        int synced = searchService.syncMissingDoctorEmbeddings();

        assertEquals(0, synced);
        verify(doctorProfileRepository, never()).findAllWithUserAndSpecialties();
        verify(embeddingService, never()).generateEmbedding(anyString());
    }

    @Test
    @DisplayName("syncMissingDoctorEmbeddings computes vectors only for doctors missing bio_embedding")
    void testSyncMissingDoctorEmbeddings_SyncsOnlyMissingDoctors() {
        UUID missingId = UUID.randomUUID();
        UUID existingId = UUID.randomUUID();
        when(jdbcTemplate.queryForList(contains("bio_embedding IS NULL"), eq(UUID.class)))
                .thenReturn(List.of(missingId));

        User u1 = new User();
        u1.setFullName("BS. Nhi Khoa Mới");
        DoctorProfile missingDoc = new DoctorProfile();
        missingDoc.setId(missingId);
        missingDoc.setUser(u1);
        missingDoc.setSpecialties(Set.of());
        missingDoc.setBio("Chuyên khoa Nhi");

        User u2 = new User();
        u2.setFullName("BS. Tim Mạch Cũ");
        DoctorProfile existingDoc = new DoctorProfile();
        existingDoc.setId(existingId);
        existingDoc.setUser(u2);
        existingDoc.setSpecialties(Set.of());
        existingDoc.setBio("Chuyên khoa Tim mạch");

        when(doctorProfileRepository.findAllWithUserAndSpecialties()).thenReturn(List.of(missingDoc, existingDoc));

        int synced = searchService.syncMissingDoctorEmbeddings();

        assertEquals(1, synced);
        verify(jdbcTemplate, times(1)).update(contains("SET bio_embedding"), anyString(), eq(missingId));
        verify(jdbcTemplate, never()).update(contains("SET bio_embedding"), anyString(), eq(existingId));
    }

    @Test
    @DisplayName("Clinical-First Proximity Ranking safely leaves distanceKm null when patient GPS and city are both omitted")
    void testClinicalFirstProximityRanking_OmittedGpsLeavesDistanceNull() {
        DoctorMatchDto doc = new DoctorMatchDto(
                UUID.randomUUID(), "BS. Tim Mạch", "Tim mạch", "LIC-1", 10, BigDecimal.valueOf(300000), 0.90,
                List.of("Cardiology")
        );
        doc.setLatitude(10.77);
        doc.setLongitude(106.70);

        List<DoctorMatchDto> ranked = searchService.rankDoctors(
                List.of(doc), "đau ngực tim mạch", 3, null, null, null
        );

        assertEquals(1, ranked.size());
        assertNull(ranked.get(0).getDistanceKm());
    }

    @Test
    @DisplayName("rankDoctors returns empty list safely on null or empty candidate input")
    void testRankDoctors_NullAndEmptyListReturnsEmpty() {
        assertTrue(searchService.rankDoctors(null, "đau đầu", 3, null, null, null).isEmpty());
        assertTrue(searchService.rankDoctors(Collections.emptyList(), "đau đầu", 3, null, null, null).isEmpty());
    }

    @Test
    @DisplayName("updateDoctorEmbedding handles non-UUID or null doctor cleanly without crashing indexing")
    void testUpdateDoctorEmbedding_NullSafeNoThrow() {
        assertDoesNotThrow(() -> searchService.updateDoctorEmbedding(null, "Bác sĩ Nội tổng quát"));
    }

    @Test
    @DisplayName("WHRF ranking strictly orders Cardiology specialist > General Internal > Pulmonology and penalizes empty-bio doctors")
    void testRankDoctors_StrictClinicalTiering_CardiologyBeatsGeneralInternalAndBlankProfile() {
        String query = "Bác sĩ chuyên khoa Cardiology (Tim Mạch) đau thắt ngực";

        DoctorMatchDto cardioDoc = new DoctorMatchDto(
                UUID.randomUUID(), "Nguyễn Văn An", "Chuyên khoa Tim mạch can thiệp",
                "LIC-1", 16, BigDecimal.valueOf(320000), 0.76,
                List.of("Cardiology (Tim mạch)")
        );
        DoctorMatchDto generalDoc = new DoctorMatchDto(
                UUID.randomUUID(), "Bùi Quang Huy", "Khám nội tổng quát tăng huyết áp",
                "LIC-2", 11, BigDecimal.valueOf(250000), 0.78,
                List.of("General Internal Medicine (Nội tổng quát)")
        );
        DoctorMatchDto pulmDoc = new DoctorMatchDto(
                UUID.randomUUID(), "Trần Thị Mai Hương", "Chuyên khoa Hô hấp Phổi",
                "LIC-3", 18, BigDecimal.valueOf(400000), 0.80,
                List.of("Pulmonology (Hô hấp & Phổi)")
        );
        DoctorMatchDto blankDoc = new DoctorMatchDto(
                UUID.randomUUID(), "Blank Doctor", "",
                "LIC-4", 1, BigDecimal.valueOf(300000), 0.45,
                Collections.emptyList()
        );

        List<DoctorMatchDto> ranked = searchService.rankDoctors(
                List.of(pulmDoc, blankDoc, generalDoc, cardioDoc), query, 4, null, null, null
        );

        assertEquals("Nguyễn Văn An", ranked.get(0).getFullName());
        assertEquals("Bùi Quang Huy", ranked.get(1).getFullName());
        assertEquals("Trần Thị Mai Hương", ranked.get(2).getFullName());
        assertEquals("Blank Doctor", ranked.get(3).getFullName());
        assertTrue(ranked.get(3).getSimilarityScore() < 0.35, "Blank unconfigured profile must be penalized below 0.35 floor");
        assertTrue(ranked.get(0).isAiRecommended());
        assertFalse(ranked.get(1).isAiRecommended());
    }

    @Test
    @DisplayName("inferVietnamCityCoordinates resolves Quy Nhơn variants and expanded Vietnam cities accent-insensitively")
    void testInferVietnamCityCoordinates_QuyNhonAndExpandedVietnamCities() {
        double[] qn1 = invokeInferCoords("Quy Nhơn");
        double[] qn2 = invokeInferCoords("TP. Quy Nhon");
        double[] qn3 = invokeInferCoords("Quy Nhon, Binh Dinh");
        double[] qn4 = invokeInferCoords("108 Nguyễn Tất Thành, TP. Quy Nhơn");
        assertNotNull(qn1);
        assertArrayEquals(new double[]{13.7829, 109.2197}, qn1, 1e-4);
        assertArrayEquals(qn1, qn2, 1e-4);
        assertArrayEquals(qn1, qn3, 1e-4);
        assertArrayEquals(qn1, qn4, 1e-4);

        assertArrayEquals(new double[]{13.9833, 108.0000}, invokeInferCoords("Pleiku, Gia Lai"), 1e-4);
        assertArrayEquals(new double[]{12.2388, 109.1967}, invokeInferCoords("Nha Trang, Khanh Hoa"), 1e-4);
        assertArrayEquals(new double[]{16.4637, 107.5909}, invokeInferCoords("TP. Huế"), 1e-4);
        assertArrayEquals(new double[]{15.5736, 108.4740}, invokeInferCoords("Hội An, Quảng Nam"), 1e-4);
        assertArrayEquals(new double[]{16.0544, 108.2022}, invokeInferCoords("Da Nang"), 1e-4);
        assertArrayEquals(new double[]{10.7769, 106.7009}, invokeInferCoords("Sài Gòn"), 1e-4);
        assertArrayEquals(new double[]{21.0278, 105.8342}, invokeInferCoords("Ha Noi"), 1e-4);
        assertArrayEquals(new double[]{10.0452, 105.7469}, invokeInferCoords("Can Tho"), 1e-4);
        assertArrayEquals(new double[]{20.8449, 106.6881}, invokeInferCoords("Hai Phong"), 1e-4);
        assertArrayEquals(new double[]{10.9804, 106.6519}, invokeInferCoords("Thủ Dầu Một, Bình Dương"), 1e-4);
        assertArrayEquals(new double[]{10.9574, 106.8427}, invokeInferCoords("Biên Hòa, Đồng Nai"), 1e-4);
        assertArrayEquals(new double[]{10.4114, 107.1362}, invokeInferCoords("Vũng Tàu"), 1e-4);
        assertArrayEquals(new double[]{11.9404, 108.4583}, invokeInferCoords("Đà Lạt, Lâm Đồng"), 1e-4);
        assertArrayEquals(new double[]{19.8067, 105.7852}, invokeInferCoords("Thanh Hoa"), 1e-4);
        assertArrayEquals(new double[]{18.6796, 105.6813}, invokeInferCoords("TP. Vinh, Nghệ An"), 1e-4);
        assertArrayEquals(new double[]{20.9599, 107.0425}, invokeInferCoords("Hạ Long, Quảng Ninh"), 1e-4);

        // Hospital shortcuts still work
        assertArrayEquals(new double[]{21.0023, 105.8412}, invokeInferCoords("Bệnh viện Bạch Mai"), 1e-4);
        assertArrayEquals(new double[]{21.0185, 105.8602}, invokeInferCoords("Bệnh viện 108"), 1e-4);
        assertArrayEquals(new double[]{10.7564, 106.6615}, invokeInferCoords("Bệnh viện Chợ Rẫy"), 1e-4);
    }

    @Test
    @DisplayName("rankDoctors prioritizes Quy Nhơn doctor above TP.HCM doctor in same specialty when patient is in Quy Nhơn")
    void testRankDoctors_QuyNhonRanksAboveHoChiMinhInSameSpecialty() {
        String query = "đau thắt ngực khó thở tim mạch";

        DoctorMatchDto hcmCardio = new DoctorMatchDto(
                UUID.randomUUID(), "GS.TS.BS Sài Gòn Tim Mạch", "Chuyên khoa Tim mạch can thiệp",
                "LIC-HCM-CARDIO", 20, BigDecimal.valueOf(500000), 0.90,
                List.of("Cardiology (Tim mạch)"), "GS.TS. BS", "Bệnh viện Chợ Rẫy", 4.98, 90
        );
        hcmCardio.setCity("TP. Hồ Chí Minh");

        DoctorMatchDto quyNhonCardio = new DoctorMatchDto(
                UUID.randomUUID(), "BS.CKII Quy Nhơn Tim Mạch", "Chuyên khoa Tim mạch nội khoa",
                "LIC-QN-CARDIO", 12, BigDecimal.valueOf(300000), 0.80,
                List.of("Cardiology (Tim mạch)"), "BS. CKII", "Bệnh viện Đa khoa Tỉnh Bình Định", 4.85, 30
        );
        quyNhonCardio.setCity("TP. Quy Nhơn");

        List<DoctorMatchDto> ranked = searchService.rankDoctors(
                List.of(hcmCardio, quyNhonCardio), query, 2, null, null, "Quy Nhon, Binh Dinh"
        );

        assertEquals(2, ranked.size());
        assertEquals("BS.CKII Quy Nhơn Tim Mạch", ranked.get(0).getFullName());
        assertEquals("GS.TS.BS Sài Gòn Tim Mạch", ranked.get(1).getFullName());
        assertNotNull(ranked.get(0).getDistanceKm());
        assertEquals(0.0, ranked.get(0).getDistanceKm(), 0.1);
        assertTrue(ranked.get(1).getDistanceKm() > 400.0);
        assertTrue(ranked.get(0).isAiRecommended());
    }

    @Test
    @DisplayName("searchDoctors normalizes location cache key across 'Quy Nhơn' and 'TP. Quy Nhon'")
    @SuppressWarnings("unchecked")
    void testSearchDoctors_LocationCacheKeyNormalizedAcrossQuyNhonVariants() {
        DoctorMatchDto qnDoctor = new DoctorMatchDto(
                UUID.randomUUID(), "BS. Quy Nhơn", "Chuyên khoa Tim mạch",
                "LIC-QN-1", 10, BigDecimal.valueOf(300000), 0.88,
                List.of("Cardiology (Tim mạch)"), "ThS. BS", "BVĐK Bình Định", 4.9, 20
        );
        qnDoctor.setCity("Quy Nhơn");

        when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(), any(), any()))
                .thenReturn(List.of(qnDoctor));

        List<DoctorMatchDto> first = searchService.searchDoctors("đau tức ngực tim mạch", 4, null, null, "Quy Nhơn");
        List<DoctorMatchDto> second = searchService.searchDoctors("đau tức ngực tim mạch", 4, null, null, "TP. Quy Nhon");

        assertEquals(1, first.size());
        assertSame(first, second);
        verify(jdbcTemplate, times(1)).query(anyString(), any(RowMapper.class), any(), any(), any());
    }

    @Test
    @DisplayName("rankDoctors prioritizes AVAILABLE_TODAY over NEXT_DAY_AVAILABLE and FULLY_BOOKED_TODAY in same specialty")
    void testRankDoctors_AvailabilityPrioritizesOpenTodayOverFullDoctors() {
        String query = "Bác sĩ chuyên khoa Cardiology (Tim Mạch) đau thắt ngực";

        DoctorMatchDto fullDoc = new DoctorMatchDto(
                UUID.randomUUID(), "GS.TS.BS Kín Lịch", "Chuyên khoa Tim mạch can thiệp",
                "LIC-FULL", 22, BigDecimal.valueOf(500000), 0.94,
                List.of("Cardiology (Tim mạch)"), "GS.TS. BS", "BV Bạch Mai", 4.98, 80
        );
        fullDoc.setAvailabilityStatus("FULLY_BOOKED_TODAY");
        fullDoc.setFullyBookedToday(true);
        fullDoc.setAvailableSlotsToday(0);
        fullDoc.setAvailabilityWarning("Bác sĩ đã kín lịch hôm nay và 7 ngày tới.");

        DoctorMatchDto nextDayDoc = new DoctorMatchDto(
                UUID.randomUUID(), "ThS.BS Lịch Ngày Mai", "Chuyên khoa Tim mạch nội khoa",
                "LIC-NEXT", 14, BigDecimal.valueOf(350000), 0.88,
                List.of("Cardiology (Tim mạch)"), "ThS. BS", "BV Chợ Rẫy", 4.90, 40
        );
        nextDayDoc.setAvailabilityStatus("NEXT_DAY_AVAILABLE");
        nextDayDoc.setFullyBookedToday(true);
        nextDayDoc.setAvailableSlotsToday(0);
        nextDayDoc.setNextAvailableSlot(java.time.LocalDate.now().plusDays(1).atTime(8, 0)
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")));
        nextDayDoc.setNextAvailableSlotLabel("Ngày mai, 08:00");
        nextDayDoc.setAvailabilityWarning("Bác sĩ đã kín lịch hôm nay. Lịch trống sớm nhất: Ngày mai, 08:00.");

        DoctorMatchDto openTodayDoc = new DoctorMatchDto(
                UUID.randomUUID(), "BS. CKI Còn Lịch Hôm Nay", "Chuyên khoa Tim mạch tổng quát",
                "LIC-OPEN", 10, BigDecimal.valueOf(300000), 0.82,
                List.of("Cardiology (Tim mạch)"), "BS. CKI", "BV ĐHYD", 4.85, 25
        );
        openTodayDoc.setAvailabilityStatus("AVAILABLE_TODAY");
        openTodayDoc.setFullyBookedToday(false);
        openTodayDoc.setAvailableSlotsToday(3);
        openTodayDoc.setNextAvailableSlot(java.time.LocalDate.now().atTime(15, 0)
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")));
        openTodayDoc.setNextAvailableSlotLabel("Hôm nay, 15:00");

        List<DoctorMatchDto> ranked = searchService.rankDoctors(
                List.of(fullDoc, nextDayDoc, openTodayDoc), query, 3, null, null, null
        );

        assertEquals(3, ranked.size());
        assertEquals("BS. CKI Còn Lịch Hôm Nay", ranked.get(0).getFullName());
        assertFalse(ranked.get(0).isFullyBookedToday());
        assertNotNull(ranked.get(0).getNextAvailableSlot());
        assertTrue(ranked.get(0).isAiRecommended());
        assertEquals("ThS.BS Lịch Ngày Mai", ranked.get(1).getFullName());
        assertEquals("GS.TS.BS Kín Lịch", ranked.get(2).getFullName());
    }

    @Test
    @DisplayName("rankDoctors never lets an available unrelated specialist outrank a full direct specialist")
    void testRankDoctors_DivergentAvailableDoctorNeverBeatsMatchingFullSpecialist() {
        String query = "Bác sĩ chuyên khoa Cardiology (Tim Mạch) đau thắt ngực";

        DoctorMatchDto fullCardio = new DoctorMatchDto(
                UUID.randomUUID(), "BS. Tim Mạch Kín Lịch", "Chuyên khoa Tim mạch can thiệp",
                "LIC-CARDIO", 16, BigDecimal.valueOf(400000), 0.88,
                List.of("Cardiology (Tim mạch)"), "TS. BS", "BV Chợ Rẫy", 4.95, 50
        );
        fullCardio.setAvailabilityStatus("FULLY_BOOKED_TODAY");
        fullCardio.setFullyBookedToday(true);
        fullCardio.setAvailableSlotsToday(0);

        DoctorMatchDto openDerm = new DoctorMatchDto(
                UUID.randomUUID(), "BS. Da Liễu Rảnh Cả Ngày", "Chuyên khoa Da liễu thẩm mỹ",
                "LIC-DERM", 15, BigDecimal.valueOf(300000), 0.70,
                List.of("Dermatology (Da liễu)"), "BS. CKII", "BV Da Liễu", 4.95, 60
        );
        openDerm.setAvailabilityStatus("AVAILABLE_TODAY");
        openDerm.setFullyBookedToday(false);
        openDerm.setAvailableSlotsToday(8);

        List<DoctorMatchDto> ranked = searchService.rankDoctors(
                List.of(openDerm, fullCardio), query, 2, null, null, null
        );

        assertEquals(2, ranked.size());
        assertEquals("BS. Tim Mạch Kín Lịch", ranked.get(0).getFullName());
        assertNotNull(ranked.get(0).getAvailabilityWarning());
        assertTrue(ranked.get(0).getAiRecommendationReason().contains("Lưu ý lịch khám"));
    }

    @Test
    @DisplayName("searchDoctors hydrates live availability outside Caffeine cache so newly booked doctor drops immediately")
    @SuppressWarnings("unchecked")
    void testSearchDoctors_LiveAvailabilityRefreshesAcrossCacheHits() {
        com.mediassist.service.DoctorService mockDoctorService = mock(com.mediassist.service.DoctorService.class);
        searchService.setDoctorService(mockDoctorService);

        UUID docAId = UUID.randomUUID();
        UUID docBId = UUID.randomUUID();
        DoctorMatchDto docA = new DoctorMatchDto(
                docAId, "GS.TS.BS Nguyễn Văn A", "Chuyên khoa Tim mạch can thiệp",
                "LIC-A", 20, BigDecimal.valueOf(450000), 0.94,
                List.of("Cardiology (Tim mạch)"), "GS.TS. BS", "BV Bạch Mai", 4.98, 80
        );
        DoctorMatchDto docB = new DoctorMatchDto(
                docBId, "ThS.BS Trần Thị B", "Chuyên khoa Tim mạch nội khoa",
                "LIC-B", 12, BigDecimal.valueOf(350000), 0.86,
                List.of("Cardiology (Tim mạch)"), "ThS. BS", "BV Chợ Rẫy", 4.88, 30
        );

        when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(), any(), any()))
                .thenReturn(List.of(docA, docB));

        String todaySlotA = java.time.LocalDate.now().atTime(14, 0)
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));
        String todaySlotB = java.time.LocalDate.now().atTime(15, 0)
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));

        // Call 1: both doctors available today -> Doc A wins by higher clinical merit
        when(mockDoctorService.getDoctorAvailabilitySummary(docAId))
                .thenReturn(new com.mediassist.service.DoctorService.DoctorAvailabilitySummary(
                        todaySlotA, "Hôm nay, 14:00", "AVAILABLE_TODAY", 4, false, null));
        when(mockDoctorService.getDoctorAvailabilitySummary(docBId))
                .thenReturn(new com.mediassist.service.DoctorService.DoctorAvailabilitySummary(
                        todaySlotB, "Hôm nay, 15:00", "AVAILABLE_TODAY", 2, false, null));

        List<DoctorMatchDto> first = searchService.searchDoctors("đau thắt ngực tim mạch", 4);
        assertEquals(2, first.size());
        assertEquals(docAId, first.get(0).getDoctorId());
        assertEquals(todaySlotA, first.get(0).getNextAvailableSlot());
        assertFalse(first.get(0).isFullyBookedToday());

        // Now Doc A gets booked full while pgvector candidates remain cached
        when(mockDoctorService.getDoctorAvailabilitySummary(docAId))
                .thenReturn(new com.mediassist.service.DoctorService.DoctorAvailabilitySummary(
                        null, null, "FULLY_BOOKED_TODAY", 0, true,
                        "Bác sĩ đã kín lịch hôm nay và 7 ngày tới. Vui lòng chọn bác sĩ khác."));

        List<DoctorMatchDto> second = searchService.searchDoctors("đau thắt ngực tim mạch", 4);
        assertEquals(2, second.size());
        assertEquals(docBId, second.get(0).getDoctorId(), "Available doctor B must rank ahead after A becomes full");
        assertFalse(second.get(0).isFullyBookedToday());
        assertEquals(todaySlotB, second.get(0).getNextAvailableSlot());
        assertEquals(docAId, second.get(1).getDoctorId());
        assertTrue(second.get(1).isFullyBookedToday());
        assertNotNull(second.get(1).getAvailabilityWarning());

        // pgvector query executed only once due to L1 candidate cache
        verify(jdbcTemplate, times(1)).query(anyString(), any(RowMapper.class), any(), any(), any());
    }

    private static double[] invokeInferCoords(String text) {
        try {
            var method = DoctorSemanticSearchService.class.getDeclaredMethod("inferVietnamCityCoordinates", String.class);
            method.setAccessible(true);
            return (double[]) method.invoke(null, text);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
