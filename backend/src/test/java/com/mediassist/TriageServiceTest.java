package com.mediassist;

import com.mediassist.dto.DoctorMatchDto;
import com.mediassist.dto.TriageRequest;
import com.mediassist.dto.TriageResponse;
import com.mediassist.model.entity.TriageSession;
import com.mediassist.model.entity.TriageUrgencyLevel;
import com.mediassist.repository.SpecialtyRepository;
import com.mediassist.repository.TriageSessionRepository;
import com.mediassist.repository.UserRepository;
import com.mediassist.service.DoctorSemanticSearchService;
import com.mediassist.service.RedFlagService;
import com.mediassist.service.TriageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TriageServiceTest {

    @Mock
    private RedFlagService redFlagService;

    @Mock
    private DoctorSemanticSearchService doctorSemanticSearchService;

    @Mock
    private TriageSessionRepository triageSessionRepository;

    @Mock
    private SpecialtyRepository specialtyRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private com.mediassist.service.ClinicalRagService clinicalRagService;

    @Mock
    private com.mediassist.service.AiUsageAnalyticsService aiUsageAnalyticsService;

    @InjectMocks
    private TriageService triageService;

    @BeforeEach
    void setUp() {
        com.mediassist.ai.ClinicalAiResult mockResult = new com.mediassist.ai.ClinicalAiResult();
        mockResult.setModelUsed("google/gemini-2.0-flash-exp:free (OpenRouter)");
        mockResult.setRecommendedSpecialtySlug("cardiology");
        mockResult.setRecommendedSpecialtyName("Cardiology (Tim Mạch)");
        mockResult.setUrgencyLevel("ROUTINE");
        mockResult.setSbarSummary("SBAR RAG summary");
        mockResult.setAiAdvice("Clinical advice from AI");
        mockResult.setClarifyingQuestions(List.of("Cơn hồi hộp xuất hiện lúc gắng sức hay nghỉ ngơi?"));

        lenient().when(clinicalRagService.performTriageRagAnalysis(anyString(), anyList())).thenReturn(mockResult);
        lenient().when(clinicalRagService.performTriageRagAnalysis(anyString(), any(), anyList())).thenReturn(mockResult);

        lenient().when(triageSessionRepository.save(any(TriageSession.class)))
                .thenAnswer(inv -> {
                    TriageSession s = inv.getArgument(0);
                    s.setId(UUID.randomUUID());
                    return s;
                });
    }

    @Test
    @DisplayName("Should immediately trigger Emergency mode when red-flag detected")
    void testAssessSymptomsWithEmergency() {
        when(redFlagService.evaluateRedFlag(anyString()))
                .thenReturn(Optional.of("CẢNH BÁO Y TẾ KHẨN CẤP: Gọi ngay 115!"));

        TriageRequest request = new TriageRequest("Tôi bị đau thắt ngực dữ dội", null);
        TriageResponse response = triageService.assessSymptoms(request, null);

        assertTrue(response.isEmergency());
        assertEquals(TriageUrgencyLevel.EMERGENCY, response.getUrgencyLevel());
        assertNotNull(response.getEmergencyAlert());
        assertTrue(response.getMatchedDoctors().isEmpty());
        verify(doctorSemanticSearchService, never()).searchDoctors(anyString(), anyInt());
    }

    @Test
    @DisplayName("Should perform AI-first clinical triage and match doctors via pgvector")
    void testAssessSymptomsRoutine() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());

        DoctorMatchDto match = new DoctorMatchDto(
                UUID.randomUUID(), "TS. BS. Nguyễn Văn An", "Chuyên gia tim mạch",
                "008921/BYT-CCHN", 15, new BigDecimal("350000.00"), 0.92,
                List.of("Cardiology (Tim Mạch)")
        );
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4)))
                .thenReturn(List.of(match));

        TriageRequest request = new TriageRequest("Tôi thỉnh thoảng thấy hồi hộp và đánh trống ngực", null);
        TriageResponse response = triageService.assessSymptoms(request, null);

        assertFalse(response.isEmergency());
        assertEquals(TriageUrgencyLevel.ROUTINE, response.getUrgencyLevel());
        assertEquals("cardiology", response.getPrimarySpecialtySlug());
        assertEquals("Cardiology (Tim Mạch)", response.getPrimarySpecialtyName());
        assertNotNull(response.getSbarSummary());
        assertFalse(response.getMatchedDoctors().isEmpty());
        assertEquals("TS. BS. Nguyễn Văn An", response.getMatchedDoctors().get(0).getFullName());
        assertEquals(0.92, response.getMatchedDoctors().get(0).getSimilarityScore(), 0.001);
        assertFalse(response.getClarifyingQuestions().isEmpty());
    }

    @Test
    @DisplayName("Should safely fallback to General Internal Medicine when AI returns empty specialty without hardcoding")
    void testAssessSymptomsOfflineFallback() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());

        com.mediassist.ai.ClinicalAiResult offlineResult = new com.mediassist.ai.ClinicalAiResult();
        offlineResult.setModelUsed("local-deterministic-engine (Safe Offline Fallback)");
        offlineResult.setRecommendedSpecialtySlug(null);
        offlineResult.setUrgencyLevel("ROUTINE");
        offlineResult.setSbarSummary("SBAR Offline Fallback");
        offlineResult.setAiAdvice("Offline advice");

        when(clinicalRagService.performTriageRagAnalysis(anyString(), anyList())).thenReturn(offlineResult);
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(Collections.emptyList());

        TriageRequest request = new TriageRequest("Tôi bị mệt mỏi và chán ăn kéo dài", null);
        TriageResponse response = triageService.assessSymptoms(request, null);

        assertFalse(response.isEmergency());
        assertEquals("general-internal-medicine", response.getPrimarySpecialtySlug());
        assertEquals("General Internal Medicine (Nội Tổng Quát)", response.getPrimarySpecialtyName());
        assertEquals(TriageUrgencyLevel.ROUTINE, response.getUrgencyLevel());
        assertNotNull(response.getClarifyingQuestions());
    }

    @Test
    @DisplayName("Should throw BAD_REQUEST AppException when request or symptoms are null or blank")
    void testAssessSymptomsThrowsOnNullOrBlankRequest() {
        assertThrows(com.mediassist.common.AppException.class, () -> triageService.assessSymptoms(null, null));
        assertThrows(com.mediassist.common.AppException.class, () -> triageService.assessSymptoms(new TriageRequest(null, null), null));
        assertThrows(com.mediassist.common.AppException.class, () -> triageService.assessSymptoms(new TriageRequest("   ", null), null));
    }

    @Test
    @DisplayName("Should re-order matchedDoctors so that doctor recommended by AI is placed at index 0")
    void testAssessSymptomsReordersMatchedDoctorsWhenAiSelectsSpecificDoctor() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());

        UUID docAId = UUID.randomUUID();
        DoctorMatchDto docA = new DoctorMatchDto(
                docAId, "BS. CKII Lê Văn A", "Tim mạch", "CCHN-01", 10, new BigDecimal("300000"), 0.95, List.of("Cardiology")
        );

        UUID docBId = UUID.randomUUID();
        DoctorMatchDto docB = new DoctorMatchDto(
                docBId, "TS. BS. Nguyễn Văn B", "Tim mạch chuyên sâu", "CCHN-02", 18, new BigDecimal("450000"), 0.90, List.of("Cardiology")
        );

        // AI explicitly recommends Doctor B
        com.mediassist.ai.ClinicalAiResult mockResult = new com.mediassist.ai.ClinicalAiResult();
        mockResult.setRecommendedSpecialtySlug("cardiology");
        mockResult.setRecommendedSpecialtyName("Cardiology (Tim Mạch)");
        mockResult.setUrgencyLevel("ROUTINE");
        mockResult.setSbarSummary("SBAR RAG summary");
        mockResult.setAiAdvice("Clinical advice from AI");
        mockResult.setRecommendedDoctorId(docBId);
        mockResult.setDoctorRecommendationReason("Bác sĩ B có chuyên môn sâu về rối loạn nhịp tim");

        when(clinicalRagService.performTriageRagAnalysis(anyString(), anyList())).thenReturn(mockResult);
        // pgvector broad search and focused search returns docA at index 0, docB at index 1
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(new java.util.ArrayList<>(List.of(docA, docB)));

        TriageRequest request = new TriageRequest("Tôi hay bị đánh trống ngực hồi hộp", null);
        TriageResponse response = triageService.assessSymptoms(request, null);

        assertNotNull(response);
        assertEquals(2, response.getMatchedDoctors().size());
        // Verify Doc B was moved to index 0!
        assertEquals(docBId, response.getMatchedDoctors().get(0).getDoctorId());
        assertTrue(response.getMatchedDoctors().get(0).isAiRecommended());
        assertEquals("Bác sĩ B có chuyên môn sâu về rối loạn nhịp tim", response.getMatchedDoctors().get(0).getAiRecommendationReason());
        // Verify Doc A is at index 1 and not marked as top
        assertEquals(docAId, response.getMatchedDoctors().get(1).getDoctorId());
        assertFalse(response.getMatchedDoctors().get(1).isAiRecommended());
    }

    @Test
    @DisplayName("Should detect non-medical / off-topic input, set medicalRelated=false, and suppress doctor matching")
    void testAssessSymptomsOffTopicNonMedical() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());

        com.mediassist.ai.ClinicalAiResult offTopicResult = new com.mediassist.ai.ClinicalAiResult();
        offTopicResult.setModelUsed("google/gemini-2.5-flash");
        offTopicResult.setMedicalRelated(false);
        offTopicResult.setRecommendedSpecialtySlug(null);
        offTopicResult.setRecommendedSpecialtyName("Không thuộc phạm vi y tế");
        offTopicResult.setUrgencyLevel("ROUTINE");
        offTopicResult.setSbarSummary("• Situation: Yêu cầu không thuộc phạm vi triệu chứng lâm sàng.");
        offTopicResult.setAiAdvice("Chào bạn! Tôi là Trợ lý Phân luồng Lâm sàng MediAssist-AI. Câu hỏi của bạn không liên quan đến y tế.");

        when(clinicalRagService.performTriageRagAnalysis(anyString(), anyList())).thenReturn(offTopicResult);

        TriageRequest request = new TriageRequest("Thời tiết hôm nay thế nào, trời có mưa không?", null);
        TriageResponse response = triageService.assessSymptoms(request, null);

        assertNotNull(response);
        assertFalse(response.isEmergency());
        assertFalse(response.isMedicalRelated());
        assertNull(response.getPrimarySpecialtySlug());
        assertEquals("Không thuộc phạm vi y tế", response.getPrimarySpecialtyName());
        assertEquals(TriageUrgencyLevel.ROUTINE, response.getUrgencyLevel());
        assertNotNull(response.getMatchedDoctors());
        assertTrue(response.getMatchedDoctors().isEmpty(), "Matched doctors must be empty for off-topic query");
        assertNull(response.getDoctorRecommendationReason(), "Doctor recommendation reason must be null for off-topic query");
        assertNotNull(response.getAiAdvice());
        assertNotNull(response.getClarifyingQuestions());
    }

    @Test
    @DisplayName("Should pass pgvector evidence chunks into Strict Vector-RAG analysis and return citations + doctors")
    void testAssessSymptomsStrictVectorRagWithEvidenceSources() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());

        com.mediassist.service.ClinicalKnowledgeRagService kbService = mock(com.mediassist.service.ClinicalKnowledgeRagService.class);
        com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto chunk = new com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto(
                UUID.randomUUID(), "ICD10-K21.9", "ICD10_DISEASE", "K21.9",
                "Bệnh trào ngược dạ dày - thực quản không có viêm thực quản",
                "gastroenterology", "Gastroenterology (Tiêu Hóa - Gan Mật)", "ROUTINE",
                "Mã WHO ICD-10: K21.9 | Triệu chứng: ợ nóng, ợ chua, đau thượng vị.",
                "WHO ICD-10 & Danh mục Bệnh Bộ Y Tế Việt Nam", true, 0.91
        );
        when(kbService.retrieveRelevantKnowledge(anyString(), eq(5))).thenReturn(List.of(chunk));
        triageService.setClinicalKnowledgeRagService(kbService);

        DoctorMatchDto gastroDoc = new DoctorMatchDto(
                UUID.randomUUID(), "ThS. BS. Lê Thị Hoa", "Chuyên gia Tiêu hóa",
                "009911/BYT-CCHN", 12, new BigDecimal("300000"), 0.94,
                List.of("Gastroenterology (Tiêu Hóa - Gan Mật)")
        );
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(List.of(gastroDoc));

        com.mediassist.ai.ClinicalAiResult strictResult = new com.mediassist.ai.ClinicalAiResult();
        strictResult.setModelUsed("gemini-3-flash-preview");
        strictResult.setRecommendedSpecialtySlug("gastroenterology");
        strictResult.setRecommendedSpecialtyName("Gastroenterology (Tiêu Hóa - Gan Mật)");
        strictResult.setUrgencyLevel("ROUTINE");
        strictResult.setSbarSummary("SBAR grounded in ICD-10 K21.9");
        strictResult.setAiAdvice("Triệu chứng phù hợp định hướng Tiêu hóa - Gan Mật theo mã tham khảo ICD-10 K21.9.");
        strictResult.setEvidenceSources(List.of(chunk));
        when(clinicalRagService.performTriageRagAnalysis(anyString(), any(), anyList(), anyList()))
                .thenReturn(strictResult);

        TriageResponse response = triageService.assessSymptoms(new TriageRequest("Tôi bị đau thượng vị và ợ chua", null), null);

        assertFalse(response.isEmergency());
        assertEquals("gastroenterology", response.getPrimarySpecialtySlug());
        assertEquals("Gastroenterology (Tiêu Hóa - Gan Mật)", response.getPrimarySpecialtyName());
        assertFalse(response.getMatchedDoctors().isEmpty());
        verify(kbService).retrieveRelevantKnowledge("Tôi bị đau thượng vị và ợ chua", 5);
        verify(clinicalRagService).performTriageRagAnalysis(eq("Tôi bị đau thượng vị và ợ chua"), isNull(), anyList(), eq(List.of(chunk)));
    }

    @Test
    @DisplayName("Should reject symptom descriptions shorter than 3 chars or longer than 2000 chars")
    void testAssessSymptomsLengthBoundaries_TooShortAndTooLong() {
        com.mediassist.common.AppException tooShort = assertThrows(com.mediassist.common.AppException.class,
                () -> triageService.assessSymptoms(new TriageRequest("ho", null), null));
        assertEquals("INPUT_TOO_SHORT", tooShort.getCode());

        String over2000 = "đau đầu ".repeat(300);
        com.mediassist.common.AppException tooLong = assertThrows(com.mediassist.common.AppException.class,
                () -> triageService.assessSymptoms(new TriageRequest(over2000, null), null));
        assertEquals("INPUT_TOO_LONG", tooLong.getCode());
    }

    @Test
    @DisplayName("Should sanitize HTML tags before red-flag evaluation and RAG synthesis")
    void testAssessSymptomsStripsHtmlBeforeRedFlag() {
        when(redFlagService.evaluateRedFlag("Tôi bị ho nhẹ hai ngày")).thenReturn(Optional.empty());
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(Collections.emptyList());

        TriageRequest htmlReq = new TriageRequest("<b>Tôi bị <i>ho nhẹ</i> hai ngày</b>", null);
        triageService.assessSymptoms(htmlReq, null);

        verify(redFlagService).evaluateRedFlag("Tôi bị ho nhẹ hai ngày");
    }

    @Test
    @DisplayName("Should forward patient GPS coordinates and city to location-aware pgvector doctor search")
    void testAssessSymptomsPassesPatientGpsLocationToDoctorSearch() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());
        TriageRequest gpsReq = new TriageRequest("Đau đầu chóng mặt kéo dài", null);
        gpsReq.setLatitude(10.7769);
        gpsReq.setLongitude(106.7009);
        gpsReq.setLocation("TP. Hồ Chí Minh");

        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4), eq(10.7769), eq(106.7009), eq("TP. Hồ Chí Minh")))
                .thenReturn(Collections.emptyList());

        triageService.assessSymptoms(gpsReq, null);

        verify(doctorSemanticSearchService, atLeastOnce())
                .searchDoctors(anyString(), eq(4), eq(10.7769), eq(106.7009), eq("TP. Hồ Chí Minh"));
    }

    @Test
    @DisplayName("Offline safe engine must adopt Top-1 retrieved pgvector ICD-10 row (specialty, urgency, initial guidance)")
    void testAssessSymptomsOfflineFallbackUsesTop1VectorDbEvidence() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());

        com.mediassist.service.ClinicalKnowledgeRagService kbService = mock(com.mediassist.service.ClinicalKnowledgeRagService.class);
        com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto b084 = new com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto(
                UUID.randomUUID(), "ICD10-B08.4", "ICD10_DISEASE", "B08.4",
                "Bệnh tay chân miệng", "pediatrics", "Pediatrics (Nhi Khoa)", "URGENT",
                "Mã WHO ICD-10: B08.4 | Triệu chứng: sốt, loét miệng, mụn nước | Hướng dẫn xử trí ban đầu: Cách ly tại nhà, bù Oresol.",
                "WHO ICD-10 & Bộ Y Tế VN", true, 0.93
        );
        when(kbService.retrieveRelevantKnowledge(anyString(), eq(5))).thenReturn(List.of(b084));
        triageService.setClinicalKnowledgeRagService(kbService);

        com.mediassist.ai.ClinicalAiResult offlineResult = new com.mediassist.ai.ClinicalAiResult();
        offlineResult.setModelUsed("local-deterministic-engine (Offline DB Fallback)");
        offlineResult.setMedicalRelated(true);
        when(clinicalRagService.performTriageRagAnalysis(anyString(), any(), anyList(), eq(List.of(b084))))
                .thenReturn(offlineResult);
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(Collections.emptyList());

        TriageResponse resp = triageService.assessSymptoms(
                new TriageRequest("Bé bị sốt kèm mụn nước lòng bàn tay và loét miệng", null), null);

        assertEquals("pediatrics", resp.getPrimarySpecialtySlug());
        assertEquals(TriageUrgencyLevel.URGENT, resp.getUrgencyLevel());
        assertTrue(resp.getSbarSummary().contains("B08.4"));
        assertTrue(resp.getAiAdvice().contains("Cách ly tại nhà, bù Oresol."));
    }

    @Test
    @DisplayName("Zero-Prescription Guardrail must strip specific antibiotics/brand names from AI triage advice")
    void testAssessSymptomsZeroPrescriptionGuardrailSanitizesAdvice() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());
        com.mediassist.ai.ClinicalAiResult unsafeResult = new com.mediassist.ai.ClinicalAiResult();
        unsafeResult.setModelUsed("gemini-3-flash-preview");
        unsafeResult.setRecommendedSpecialtySlug("ent");
        unsafeResult.setUrgencyLevel("ROUTINE");
        unsafeResult.setSbarSummary("Đau họng cấp.");
        unsafeResult.setAiAdvice("Hãy uống Augmentin 1g và Paracetamol 500mg mỗi ngày. Uống nhiều nước ấm.");
        unsafeResult.setClarifyingQuestions(List.of("Bạn sốt bao nhiêu độ?", "Có muốn dùng Ibuprofen 400mg không?"));
        when(clinicalRagService.performTriageRagAnalysis(anyString(), anyList())).thenReturn(unsafeResult);
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(Collections.emptyList());

        TriageResponse resp = triageService.assessSymptoms(new TriageRequest("Tôi bị đau rát họng nuốt vướng", null), null);

        assertFalse(resp.getAiAdvice().toLowerCase().contains("augmentin"));
        assertFalse(resp.getAiAdvice().toLowerCase().contains("paracetamol"));
        assertEquals(1, resp.getClarifyingQuestions().size());
    }

    @Test
    @DisplayName("Emergency flow links authenticated patient, persists EMERGENCY TriageSession, and skips AI/doctor search")
    void testAssessSymptomsEmergencyPersistsSessionForAuthenticatedPatient() {
        com.mediassist.model.entity.User patient = new com.mediassist.model.entity.User();
        patient.setId(UUID.randomUUID());
        patient.setEmail("urgent.patient@mediassist.local");
        patient.setFullName("Nguyễn Văn Khẩn");
        when(userRepository.findByEmail("urgent.patient@mediassist.local")).thenReturn(Optional.of(patient));
        when(redFlagService.evaluateRedFlag(anyString()))
                .thenReturn(Optional.of("CẢNH BÁO ĐỘT QUỴ KHẨN CẤP (115)"));

        TriageResponse resp = triageService.assessSymptoms(
                new TriageRequest("Đột ngột méo miệng nói ngọng yếu nửa người", null),
                "urgent.patient@mediassist.local");

        assertTrue(resp.isEmergency());
        assertEquals(TriageUrgencyLevel.EMERGENCY, resp.getUrgencyLevel());
        verify(clinicalRagService, never()).performTriageRagAnalysis(anyString(), anyList());
        verify(triageSessionRepository).save(argThat(s ->
                patient.equals(s.getUser()) && s.getUrgencyLevel() == TriageUrgencyLevel.EMERGENCY));
    }

    @Test
    @DisplayName("Should reject cross-specialty AI doctor override and rebuild grounded recommendation reason")
    void testAssessSymptomsRejectsCrossSpecialtyAiDoctorOverrideAndRebuildsGroundedReason() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());

        UUID cardiacId = UUID.randomUUID();
        DoctorMatchDto cardiacDoc = new DoctorMatchDto(
                cardiacId, "BS. CKI. Nguyễn Văn An", "Bệnh viện ĐH Y Dược TP.HCM",
                "CCHN-CARD-01", 16, new BigDecimal("320000"), 1.0,
                List.of("Cardiology (Tim mạch)")
        );

        UUID pulmonologyId = UUID.randomUUID();
        DoctorMatchDto pulmonologyDoc = new DoctorMatchDto(
                pulmonologyId, "PGS.TS. BS. Trần Thị Mai Hương", "Bệnh viện Bạch Mai",
                "CCHN-PULM-01", 18, new BigDecimal("400000"), 0.66,
                List.of("Pulmonology (Hô hấp & Phổi)")
        );

        com.mediassist.ai.ClinicalAiResult aiCrossSpecialty = new com.mediassist.ai.ClinicalAiResult();
        aiCrossSpecialty.setModelUsed("gemini-3-flash-preview");
        aiCrossSpecialty.setMedicalRelated(true);
        aiCrossSpecialty.setRecommendedSpecialtySlug("cardiology");
        aiCrossSpecialty.setRecommendedSpecialtyName("Cardiology (Tim Mạch)");
        aiCrossSpecialty.setUrgencyLevel("URGENT");
        aiCrossSpecialty.setSbarSummary("SBAR tim mạch");
        aiCrossSpecialty.setAiAdvice("Hãy thăm khám chuyên khoa Tim mạch sớm.");
        aiCrossSpecialty.setRecommendedDoctorId(pulmonologyId);
        aiCrossSpecialty.setDoctorRecommendationReason("PGS.TS. BS. Trần Thị Mai Hương là chuyên gia đầu ngành tại Bệnh viện Bạch Mai về tim mạch.");

        when(clinicalRagService.performTriageRagAnalysis(anyString(), anyList())).thenReturn(aiCrossSpecialty);
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4)))
                .thenReturn(new java.util.ArrayList<>(List.of(cardiacDoc, pulmonologyDoc)));

        TriageResponse resp = triageService.assessSymptoms(
                new TriageRequest("Tôi hay bị hồi hộp, đánh trống ngực khi vận động mạnh", null), null);

        assertEquals(2, resp.getMatchedDoctors().size());
        assertEquals(cardiacId, resp.getMatchedDoctors().get(0).getDoctorId());
        assertTrue(resp.getMatchedDoctors().get(0).isAiRecommended());
        assertFalse(resp.getMatchedDoctors().get(1).isAiRecommended());
        assertNotNull(resp.getDoctorRecommendationReason());
        assertTrue(resp.getDoctorRecommendationReason().contains("Nguyễn Văn An"));
        assertFalse(resp.getDoctorRecommendationReason().contains("Mai Hương"));
    }

    @Test
    @DisplayName("Should enforce URGENT urgency floor when matching V31 clinical guideline requires URGENT")
    void testAssessSymptomsEnforcesUrgencyFloorFromMatchingClinicalGuideline() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());

        com.mediassist.service.ClinicalKnowledgeRagService kbService = mock(com.mediassist.service.ClinicalKnowledgeRagService.class);
        com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto cardiacGuideline = new com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto(
                UUID.randomUUID(), "CH-TIM-MACH", "CLINICAL_GUIDELINE", "CH-TIM-MACH",
                "Hướng dẫn Phân luồng Triệu chứng Tim Mạch",
                "cardiology", "Cardiology (Tim Mạch)", "URGENT",
                "Triệu chứng tim mạch gắng sức cần khám chuyên khoa sớm.",
                "WHO & Bộ Y Tế VN", true, 0.94
        );
        when(kbService.retrieveRelevantKnowledge(anyString(), eq(5))).thenReturn(List.of(cardiacGuideline));
        triageService.setClinicalKnowledgeRagService(kbService);

        DoctorMatchDto cardiacDoc = new DoctorMatchDto(
                UUID.randomUUID(), "BS. CKI. Nguyễn Văn An", "Tim mạch", "CCHN-01",
                16, new BigDecimal("320000"), 1.0, List.of("Cardiology (Tim mạch)")
        );
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(List.of(cardiacDoc));

        com.mediassist.ai.ClinicalAiResult onlineDowngraded = new com.mediassist.ai.ClinicalAiResult();
        onlineDowngraded.setModelUsed("gemini-3-flash-preview");
        onlineDowngraded.setMedicalRelated(true);
        onlineDowngraded.setRecommendedSpecialtySlug("cardiology");
        onlineDowngraded.setRecommendedSpecialtyName("Cardiology (Tim Mạch)");
        onlineDowngraded.setUrgencyLevel("ROUTINE");
        onlineDowngraded.setSbarSummary("SBAR tim mạch");
        onlineDowngraded.setAiAdvice("Hạn chế gắng sức và đặt lịch khám Tim mạch.");
        onlineDowngraded.setRecommendedDoctorId(cardiacDoc.getDoctorId());
        onlineDowngraded.setDoctorRecommendationReason("Đề xuất BS. CKI. Nguyễn Văn An chuyên khoa Tim mạch.");
        when(clinicalRagService.performTriageRagAnalysis(anyString(), any(), anyList(), eq(List.of(cardiacGuideline))))
                .thenReturn(onlineDowngraded);

        TriageResponse resp = triageService.assessSymptoms(
                new TriageRequest("Tôi hay bị hồi hộp, đánh trống ngực khi vận động mạnh", null), null);

        assertEquals("cardiology", resp.getPrimarySpecialtySlug());
        assertEquals(TriageUrgencyLevel.URGENT, resp.getUrgencyLevel());
        assertEquals("BS. CKI. Nguyễn Văn An", resp.getMatchedDoctors().get(0).getFullName());
    }

    @Test
    @DisplayName("Should inject PII-free patient clinical context + Quy Nhon address into RAG and doctor search")
    void testAssessSymptomsWithPatientProfileAndQuyNhonAddress() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());

        UUID userId = UUID.randomUUID();
        com.mediassist.model.entity.User patient = new com.mediassist.model.entity.User();
        patient.setId(userId);
        patient.setEmail("quynhon.patient@mediassist.local");
        patient.setFullName("Nguyễn Minh Anh");
        when(userRepository.findByEmail("quynhon.patient@mediassist.local")).thenReturn(Optional.of(patient));

        com.mediassist.model.entity.PatientProfile profile = new com.mediassist.model.entity.PatientProfile();
        profile.setUser(patient);
        profile.setDateOfBirth(java.time.LocalDate.of(1975, 5, 10));
        profile.setGender("MALE");
        profile.setBloodGroup("O+");
        profile.setAllergies("Dị ứng Penicillin");
        profile.setMedicalHistory("Tăng huyết áp 5 năm, Đái tháo đường type 2");
        profile.setAddress("12 Nguyễn Huệ, TP. Quy Nhơn, Bình Định");
        profile.setCitizenId("052075001234");
        profile.setHealthInsuranceNumber("DN4521234567890");
        profile.setEmergencyContactPhone("0905123456");

        com.mediassist.repository.PatientProfileRepository profileRepo = mock(com.mediassist.repository.PatientProfileRepository.class);
        when(profileRepo.findByUserId(userId)).thenReturn(Optional.of(profile));
        triageService.setPatientProfileRepository(profileRepo);

        DoctorMatchDto qnDoctor = new DoctorMatchDto(
                UUID.randomUUID(), "BS. CKII. Trần Quốc Bảo", "BVĐK Tỉnh Bình Định",
                "CCHN-QN-01", 14, new BigDecimal("280000"), 0.91,
                List.of("Cardiology (Tim Mạch)")
        );
        qnDoctor.setCity("TP. Quy Nhơn");
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4), isNull(), isNull(), eq("12 Nguyễn Huệ, TP. Quy Nhơn, Bình Định")))
                .thenReturn(List.of(qnDoctor));

        com.mediassist.ai.ClinicalAiResult ragResult = new com.mediassist.ai.ClinicalAiResult();
        ragResult.setModelUsed("gemini-3-flash-preview");
        ragResult.setMedicalRelated(true);
        ragResult.setRecommendedSpecialtySlug("cardiology");
        ragResult.setRecommendedSpecialtyName("Cardiology (Tim Mạch)");
        ragResult.setUrgencyLevel("URGENT");
        ragResult.setSbarSummary("SBAR đối soát tiền sử tăng huyết áp");
        ragResult.setAiAdvice("Lưu ý theo dõi huyết áp và dị ứng Penicillin.");
        ragResult.setRecommendedDoctorId(qnDoctor.getDoctorId());
        ragResult.setDoctorRecommendationReason("Đề xuất BS. CKII. Trần Quốc Bảo tại TP. Quy Nhơn.");

        org.mockito.ArgumentCaptor<String> contextCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        @SuppressWarnings("unchecked")
        org.mockito.ArgumentCaptor<List<String>> historyCaptor = org.mockito.ArgumentCaptor.forClass(List.class);

        when(clinicalRagService.performTriageRagAnalysis(
                eq("Tôi bị đau đầu và chóng mặt"),
                isNull(),
                anyList(),
                anyList(),
                contextCaptor.capture(),
                historyCaptor.capture()
        )).thenReturn(ragResult);

        TriageRequest req = new TriageRequest("Tôi bị đau đầu và chóng mặt", List.of("Tôi hay mệt buổi sáng"));
        TriageResponse resp = triageService.assessSymptoms(req, "quynhon.patient@mediassist.local");

        assertTrue(resp.isProfileContextUsed());
        assertEquals("Quy Nhơn", resp.getAppliedLocation());
        assertTrue(resp.getProfileContextItems().contains("Tiền sử bệnh"));
        assertTrue(resp.getProfileContextItems().contains("Dị ứng"));
        assertEquals(qnDoctor.getDoctorId(), resp.getMatchedDoctors().get(0).getDoctorId());

        String capturedContext = contextCaptor.getValue();
        assertTrue(capturedContext.contains("Tăng huyết áp 5 năm, Đái tháo đường type 2"));
        assertTrue(capturedContext.contains("Dị ứng Penicillin"));
        assertTrue(capturedContext.contains("Nam"));
        assertTrue(capturedContext.contains("O+"));
        assertFalse(capturedContext.contains("052075001234"));
        assertFalse(capturedContext.contains("DN4521234567890"));
        assertFalse(capturedContext.contains("0905123456"));
        assertFalse(capturedContext.contains("Nguyễn Huệ"));
        assertEquals(List.of("Tôi hay mệt buổi sáng"), historyCaptor.getValue());

        verify(doctorSemanticSearchService, times(2))
                .searchDoctors(anyString(), eq(4), isNull(), isNull(), eq("12 Nguyễn Huệ, TP. Quy Nhơn, Bình Định"));
    }

    @Test
    @DisplayName("GPS coordinates in TriageRequest should override profile address fallback")
    void testAssessSymptomsGpsOverridesProfileAddress() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());

        UUID userId = UUID.randomUUID();
        com.mediassist.model.entity.User patient = new com.mediassist.model.entity.User();
        patient.setId(userId);
        patient.setEmail("gps.override@mediassist.local");
        when(userRepository.findByEmail("gps.override@mediassist.local")).thenReturn(Optional.of(patient));

        com.mediassist.model.entity.PatientProfile profile = new com.mediassist.model.entity.PatientProfile();
        profile.setUser(patient);
        profile.setMedicalHistory("Hen phế quản");
        profile.setAddress("TP. Quy Nhơn, Bình Định");

        com.mediassist.repository.PatientProfileRepository profileRepo = mock(com.mediassist.repository.PatientProfileRepository.class);
        when(profileRepo.findByUserId(userId)).thenReturn(Optional.of(profile));
        triageService.setPatientProfileRepository(profileRepo);

        com.mediassist.ai.ClinicalAiResult ragResult = new com.mediassist.ai.ClinicalAiResult();
        ragResult.setModelUsed("gemini-3-flash-preview");
        ragResult.setMedicalRelated(true);
        ragResult.setRecommendedSpecialtySlug("pulmonology");
        ragResult.setUrgencyLevel("ROUTINE");
        when(clinicalRagService.performTriageRagAnalysis(anyString(), isNull(), anyList(), anyList(), anyString(), isNull()))
                .thenReturn(ragResult);
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4), eq(10.7769), eq(106.7009), isNull()))
                .thenReturn(Collections.emptyList());

        TriageRequest gpsReq = new TriageRequest("Tôi bị ho khan kéo dài", null);
        gpsReq.setLatitude(10.7769);
        gpsReq.setLongitude(106.7009);

        TriageResponse resp = triageService.assessSymptoms(gpsReq, "gps.override@mediassist.local");

        assertTrue(resp.isProfileContextUsed());
        assertEquals("Vị trí GPS", resp.getAppliedLocation());
        verify(doctorSemanticSearchService, times(2))
                .searchDoctors(anyString(), eq(4), eq(10.7769), eq(106.7009), isNull());
    }

    @Test
    @DisplayName("Offline fallback should embed patient clinical background into SBAR summary when profile context exists")
    void testAssessSymptomsOfflineFallbackIncludesPatientBackgroundInSbar() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());

        UUID userId = UUID.randomUUID();
        com.mediassist.model.entity.User patient = new com.mediassist.model.entity.User();
        patient.setId(userId);
        patient.setEmail("offline.profile@mediassist.local");
        when(userRepository.findByEmail("offline.profile@mediassist.local")).thenReturn(Optional.of(patient));

        com.mediassist.model.entity.PatientProfile profile = new com.mediassist.model.entity.PatientProfile();
        profile.setUser(patient);
        profile.setMedicalHistory("Tăng huyết áp");
        profile.setAllergies("Dị ứng hải sản");

        com.mediassist.repository.PatientProfileRepository profileRepo = mock(com.mediassist.repository.PatientProfileRepository.class);
        when(profileRepo.findByUserId(userId)).thenReturn(Optional.of(profile));
        triageService.setPatientProfileRepository(profileRepo);

        com.mediassist.service.ClinicalKnowledgeRagService kbService = mock(com.mediassist.service.ClinicalKnowledgeRagService.class);
        com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto chunk = new com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto(
                UUID.randomUUID(), "ICD10-I10", "ICD10_DISEASE", "I10",
                "Tăng huyết áp vô căn", "cardiology", "Cardiology (Tim Mạch)", "URGENT",
                "Hướng dẫn xử trí ban đầu: Nghỉ ngơi, đo huyết áp theo dõi.",
                "WHO ICD-10", true, 0.92
        );
        when(kbService.retrieveRelevantKnowledge(anyString(), eq(5))).thenReturn(List.of(chunk));
        triageService.setClinicalKnowledgeRagService(kbService);

        com.mediassist.ai.ClinicalAiResult offlineResult = new com.mediassist.ai.ClinicalAiResult();
        offlineResult.setModelUsed("local-deterministic-engine (Offline DB Fallback)");
        offlineResult.setMedicalRelated(true);
        when(clinicalRagService.performTriageRagAnalysis(anyString(), isNull(), anyList(), eq(List.of(chunk)), anyString(), isNull()))
                .thenReturn(offlineResult);
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(Collections.emptyList());

        TriageResponse resp = triageService.assessSymptoms(
                new TriageRequest("Tôi bị choáng váng nặng đầu", null), "offline.profile@mediassist.local");

        assertTrue(resp.isProfileContextUsed());
        assertTrue(resp.getSbarSummary().contains("Hồ sơ nền:"));
        assertTrue(resp.getSbarSummary().contains("Tăng huyết áp"));
        assertTrue(resp.getSbarSummary().contains("Dị ứng hải sản"));
    }

    @Test
    @DisplayName("Should rank available-today doctor ahead of fully-booked doctor and block AI override to full doctor")
    void testAssessSymptomsPrioritizesAvailableDoctorOverFullyBookedAiPick() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());

        UUID fullDocId = UUID.randomUUID();
        DoctorMatchDto fullDoc = new DoctorMatchDto(
                fullDocId, "GS.TS.BS Lê Văn Kín", "Chuyên khoa Tim mạch", "CCHN-FULL",
                20, new BigDecimal("500000"), 0.95, List.of("Cardiology (Tim Mạch)")
        );
        fullDoc.setAvailabilityStatus("FULLY_BOOKED_TODAY");
        fullDoc.setFullyBookedToday(true);
        fullDoc.setAvailableSlotsToday(0);
        fullDoc.setAvailabilityWarning("Bác sĩ đã kín lịch hôm nay và 7 ngày tới.");

        UUID openDocId = UUID.randomUUID();
        DoctorMatchDto openDoc = new DoctorMatchDto(
                openDocId, "ThS.BS Nguyễn Thị Rảnh", "Chuyên khoa Tim mạch", "CCHN-OPEN",
                12, new BigDecimal("350000"), 0.88, List.of("Cardiology (Tim Mạch)")
        );
        openDoc.setAvailabilityStatus("AVAILABLE_TODAY");
        openDoc.setFullyBookedToday(false);
        openDoc.setAvailableSlotsToday(4);
        openDoc.setNextAvailableSlot(java.time.LocalDate.now().atTime(15, 0)
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")));
        openDoc.setNextAvailableSlotLabel("Hôm nay, 15:00");

        com.mediassist.ai.ClinicalAiResult aiResult = new com.mediassist.ai.ClinicalAiResult();
        aiResult.setRecommendedSpecialtySlug("cardiology");
        aiResult.setRecommendedSpecialtyName("Cardiology (Tim Mạch)");
        aiResult.setUrgencyLevel("ROUTINE");
        aiResult.setSbarSummary("SBAR tim mạch");
        aiResult.setAiAdvice("Nên khám Tim mạch.");
        aiResult.setRecommendedDoctorId(fullDocId);
        aiResult.setDoctorRecommendationReason("GS.TS.BS Lê Văn Kín có kinh nghiệm 20 năm.");

        when(clinicalRagService.performTriageRagAnalysis(anyString(), anyList())).thenReturn(aiResult);
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4)))
                .thenReturn(new java.util.ArrayList<>(List.of(fullDoc, openDoc)));

        TriageResponse resp = triageService.assessSymptoms(new TriageRequest("Tôi bị hồi hộp đánh trống ngực", null), null);

        assertEquals(2, resp.getMatchedDoctors().size());
        assertEquals(openDocId, resp.getMatchedDoctors().get(0).getDoctorId());
        assertFalse(resp.getMatchedDoctors().get(0).isFullyBookedToday());
        assertNotNull(resp.getMatchedDoctors().get(0).getNextAvailableSlot());
        assertTrue(resp.getMatchedDoctors().get(0).isAiRecommended());
        assertEquals(fullDocId, resp.getMatchedDoctors().get(1).getDoctorId());
        assertTrue(resp.getMatchedDoctors().get(1).isFullyBookedToday());
        assertFalse(resp.getMatchedDoctors().get(1).isAiRecommended());
    }

    @Test
    @DisplayName("Should always attach clear Vietnamese availability warning when top matched doctor is fully booked")
    void testAssessSymptomsAttachesWarningWhenOnlyFullDoctorAvailable() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());

        UUID fullDocId = UUID.randomUUID();
        DoctorMatchDto fullDoc = new DoctorMatchDto(
                fullDocId, "BS. CKII Trần Văn Bận", "Chuyên khoa Tim mạch", "CCHN-BUSY",
                15, new BigDecimal("350000"), 0.92, List.of("Cardiology (Tim Mạch)")
        );
        fullDoc.setAvailabilityStatus("NEXT_DAY_AVAILABLE");
        fullDoc.setFullyBookedToday(true);
        fullDoc.setAvailableSlotsToday(0);
        fullDoc.setNextAvailableSlot(java.time.LocalDate.now().plusDays(1).atTime(8, 30)
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")));
        fullDoc.setNextAvailableSlotLabel("Ngày mai, 08:30");

        com.mediassist.ai.ClinicalAiResult aiResult = new com.mediassist.ai.ClinicalAiResult();
        aiResult.setRecommendedSpecialtySlug("cardiology");
        aiResult.setRecommendedSpecialtyName("Cardiology (Tim Mạch)");
        aiResult.setUrgencyLevel("ROUTINE");
        aiResult.setSbarSummary("SBAR tim mạch");
        aiResult.setAiAdvice("Nên đặt lịch khám Tim mạch.");
        aiResult.setRecommendedDoctorId(fullDocId);
        aiResult.setDoctorRecommendationReason("Đề xuất BS. CKII Trần Văn Bận chuyên khoa Tim mạch.");

        when(clinicalRagService.performTriageRagAnalysis(anyString(), anyList())).thenReturn(aiResult);
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4)))
                .thenReturn(new java.util.ArrayList<>(List.of(fullDoc)));

        TriageResponse resp = triageService.assessSymptoms(new TriageRequest("Tôi bị tức nhẹ vùng ngực", null), null);

        assertEquals(1, resp.getMatchedDoctors().size());
        DoctorMatchDto top = resp.getMatchedDoctors().get(0);
        assertTrue(top.isFullyBookedToday());
        assertNotNull(top.getAvailabilityWarning());
        assertTrue(top.getAvailabilityWarning().contains("Ngày mai, 08:30"));
        assertTrue(top.getAiRecommendationReason().contains("Lưu ý lịch khám"));
        assertTrue(resp.getDoctorRecommendationReason().contains("Ngày mai, 08:30"));
    }

    @Test
    @DisplayName("Should hydrate availability via DoctorService in TriageService when DoctorMatchDto lacks availability fields")
    void testAssessSymptomsHydratesAvailabilityWhenDoctorServiceProvided() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());
        com.mediassist.service.DoctorService mockDoctorService = mock(com.mediassist.service.DoctorService.class);
        triageService.setDoctorService(mockDoctorService);

        UUID fullId = UUID.randomUUID();
        UUID openId = UUID.randomUUID();
        DoctorMatchDto docFull = new DoctorMatchDto(fullId, "BS. Kín", "Tim mạch", "C1", 15, new BigDecimal("350000"), 0.93, List.of("Cardiology"));
        DoctorMatchDto docOpen = new DoctorMatchDto(openId, "BS. Mở", "Tim mạch", "C2", 10, new BigDecimal("300000"), 0.87, List.of("Cardiology"));

        when(mockDoctorService.getDoctorAvailabilitySummary(fullId))
                .thenReturn(new com.mediassist.service.DoctorService.DoctorAvailabilitySummary(
                        null, null, "FULLY_BOOKED_TODAY", 0, true, "Bác sĩ đã kín lịch hôm nay và 7 ngày tới."));
        when(mockDoctorService.getDoctorAvailabilitySummary(openId))
                .thenReturn(new com.mediassist.service.DoctorService.DoctorAvailabilitySummary(
                        "2026-12-06T16:00", "Hôm nay, 16:00", "AVAILABLE_TODAY", 2, false, null));

        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4)))
                .thenReturn(new java.util.ArrayList<>(List.of(docFull, docOpen)));

        TriageResponse resp = triageService.assessSymptoms(new TriageRequest("Tôi hay bị hồi hộp", null), null);

        assertEquals(2, resp.getMatchedDoctors().size());
        assertEquals(openId, resp.getMatchedDoctors().get(0).getDoctorId());
        assertEquals("AVAILABLE_TODAY", resp.getMatchedDoctors().get(0).getAvailabilityStatus());
        assertEquals("2026-12-06T16:00", resp.getMatchedDoctors().get(0).getNextAvailableSlot());
        assertFalse(resp.getMatchedDoctors().get(0).isFullyBookedToday());
        assertEquals(fullId, resp.getMatchedDoctors().get(1).getDoctorId());
        assertTrue(resp.getMatchedDoctors().get(1).isFullyBookedToday());
    }

    @Test
    @DisplayName("Should pass NegEx-sanitized affirmed symptoms to pgvector KB & doctor retrieval without negated red-flags")
    void testAssessSymptomsPassesNegExSanitizedQueryToVectorRetrieval() {
        when(redFlagService.evaluateRedFlag(anyString())).thenReturn(Optional.empty());

        com.mediassist.service.ClinicalKnowledgeRagService kbService = mock(com.mediassist.service.ClinicalKnowledgeRagService.class);
        com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto dermChunk = new com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto(
                UUID.randomUUID(), "GUIDE-DERM", "TRIAGE_GUIDELINE", "CH-DA-LIEU",
                "Hướng dẫn Phân luồng Da Liễu", "dermatology", "Dermatology (Da Liễu)", "ROUTINE",
                "Biểu hiện nổi mẩn đỏ ngứa ngoài da.", "WHO & Bộ Y Tế VN", true, 0.91
        );
        when(kbService.retrieveRelevantKnowledge(anyString(), eq(5))).thenReturn(List.of(dermChunk));
        triageService.setClinicalKnowledgeRagService(kbService);

        com.mediassist.ai.ClinicalAiResult offlineResult = new com.mediassist.ai.ClinicalAiResult();
        offlineResult.setModelUsed("local-deterministic-engine (Safe Offline Fallback)");
        offlineResult.setMedicalRelated(true);
        when(clinicalRagService.performTriageRagAnalysis(anyString(), isNull(), anyList(), eq(List.of(dermChunk))))
                .thenReturn(offlineResult);
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(Collections.emptyList());

        TriageResponse resp = triageService.assessSymptoms(
                new TriageRequest("không đau thắt ngực, không khó thở, chỉ bị nổi mẩn đỏ ngứa ngoài da hai cánh tay", null),
                null
        );

        assertFalse(resp.isEmergency());
        assertEquals("dermatology", resp.getPrimarySpecialtySlug());
        org.mockito.ArgumentCaptor<String> kbQueryCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(kbService).retrieveRelevantKnowledge(kbQueryCaptor.capture(), eq(5));
        assertFalse(kbQueryCaptor.getValue().contains("đau thắt ngực"),
                "Negated chest pain must not pollute pgvector retrieval: " + kbQueryCaptor.getValue());
        assertFalse(kbQueryCaptor.getValue().contains("khó thở"));
        assertTrue(kbQueryCaptor.getValue().contains("nổi mẩn đỏ"));

        // Verify End-to-End OCR -> Symptom Triage handoff attaches verified OCR context without breaking NegEx
        UUID ocrDocId = UUID.randomUUID();
        TriageRequest linkedReq = new TriageRequest("không đau thắt ngực, không khó thở, chỉ bị nổi mẩn đỏ ngứa ngoài da hai cánh tay", null);
        linkedReq.setMedicalDocumentId(ocrDocId);
        linkedReq.setOcrClinicalContext("Tệp: Xet_Nghiem_Di_Ung.pdf | Chỉ số bất thường: IgE: 420 IU/mL (Cao)");
        when(clinicalRagService.performTriageRagAnalysis(anyString(), isNull(), anyList(), anyList(), anyString(), isNull()))
                .thenReturn(offlineResult);

        TriageResponse linkedResp = triageService.assessSymptoms(linkedReq, null);
        assertEquals("dermatology", linkedResp.getPrimarySpecialtySlug());
        assertTrue(linkedResp.isProfileContextUsed());
        assertTrue(linkedResp.getProfileContextItems().contains("Kết quả OCR phiếu xét nghiệm"));
        assertEquals(ocrDocId, linkedResp.getLinkedDocumentId());
        verify(clinicalRagService).performTriageRagAnalysis(
                eq("không đau thắt ngực, không khó thở, chỉ bị nổi mẩn đỏ ngứa ngoài da hai cánh tay"),
                isNull(),
                anyList(),
                anyList(),
                org.mockito.ArgumentMatchers.contains("IgE: 420 IU/mL"),
                isNull()
        );
    }
}
