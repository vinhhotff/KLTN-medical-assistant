package com.mediassist.service;

import com.mediassist.ai.AiModelRouter;
import com.mediassist.ai.ClinicalAiResult;
import com.mediassist.dto.DoctorMatchDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClinicalRagServiceTest {

    @Mock
    private AiModelRouter aiModelRouter;

    private ClinicalRagService clinicalRagService;

    @BeforeEach
    void setUp() {
        clinicalRagService = new ClinicalRagService(aiModelRouter);
    }

    @Test
    @DisplayName("Should assemble RAG prompt with candidate doctors and tag matched doctor")
    void shouldPerformDocumentRagAnalysisAndTagDoctor() {
        UUID doc1Id = UUID.randomUUID();
        UUID doc2Id = UUID.randomUUID();

        DoctorMatchDto doc1 = new DoctorMatchDto(
                doc1Id, "Nguyen Van A", "BS CKII chuyen khoa Noi tiet", "012345/CCHN",
                15, BigDecimal.valueOf(350000), 0.92, List.of("Noi tiet"),
                "BS.CKII", "BV Cho Ray"
        );
        DoctorMatchDto doc2 = new DoctorMatchDto(
                doc2Id, "Tran Thi B", "Thac si bac si tim mach", "067890/CCHN",
                10, BigDecimal.valueOf(300000), 0.85, List.of("Tim mach"),
                "ThS.BS", "BV Dai hoc Y Duoc"
        );

        List<DoctorMatchDto> candidates = new ArrayList<>(List.of(doc1, doc2));

        ClinicalAiResult aiResult = new ClinicalAiResult();
        aiResult.setClinicalSummary("Benh nhan co chi so Glucose va HbA1c cao, nghi ngo Dai thao duong typ 2.");
        aiResult.setPlainLanguageExplanation("Luong duong trong mau cua ban dang cao hon binh thuong.");
        aiResult.setRecommendedDoctorId(doc1Id);
        aiResult.setDoctorRecommendationReason("Bac si A la chuyen gia dau nganh Noi tiet tai BV Cho Ray.");
        aiResult.setModelUsed("google/gemini-2.0-flash-exp:free (OpenRouter)");

        when(aiModelRouter.routeClinicalAnalysis(anyString(), anyString())).thenReturn(aiResult);

        ClinicalAiResult result = clinicalRagService.performDocumentRagAnalysis(
                "Ket qua xet nghiem: Glucose: 11.2 mmol/L, HbA1c: 8.5%", "xet-nghiem-mau.pdf", candidates
        );

        assertThat(result).isNotNull();
        assertThat(result.getModelUsed()).contains("gemini");
        assertThat(doc1.isAiRecommended()).isTrue();
        assertThat(doc1.getAiRecommendationReason()).contains("BV Cho Ray");
        assertThat(doc2.isAiRecommended()).isFalse();
    }

    @Test
    @DisplayName("Should perform Triage RAG Analysis")
    void shouldPerformTriageRagAnalysis() {
        ClinicalAiResult triageResult = new ClinicalAiResult();
        triageResult.setSbarSummary("SBAR Triage Result");
        triageResult.setAiAdvice("Can den co so y te de kiem tra");
        triageResult.setModelUsed("meta-llama/llama-3.3-70b-instruct:free (OpenRouter)");

        when(aiModelRouter.routeTriageAnalysis(anyString(), anyString())).thenReturn(triageResult);

        ClinicalAiResult result = clinicalRagService.performTriageRagAnalysis("Dau bung am i kem sot", "YELLOW", List.of());

        assertThat(result).isNotNull();
        assertThat(result.getSbarSummary()).isEqualTo("SBAR Triage Result");
        verify(aiModelRouter).routeTriageAnalysis(anyString(), anyString());
    }

    @Test
    @DisplayName("Should NOT recommend doctor when document has no indicators or is blank")
    void shouldNotRecommendDoctorWhenDocumentHasNoIndicatorsOrBlank() {
        UUID doc1Id = UUID.randomUUID();
        DoctorMatchDto doc1 = new DoctorMatchDto(
                doc1Id, "Bui Quang Huy", "BS CKI Noi tong quat", "099999/CCHN",
                12, BigDecimal.valueOf(300000), 0.75, List.of("Noi tong quat"),
                "BS.CKI", "BV Cho Ray"
        );
        List<DoctorMatchDto> candidates = new ArrayList<>(List.of(doc1));

        ClinicalAiResult blankResult = new ClinicalAiResult();
        blankResult.setClinicalSummary("Phieu xet nghiem trang, cot ket qua trong.");
        blankResult.setPlainLanguageExplanation("Phieu chua co ket qua.");
        blankResult.setRecommendedDoctorId(null);
        blankResult.setIndicators(List.of());

        when(aiModelRouter.routeClinicalAnalysis(anyString(), anyString())).thenReturn(blankResult);

        ClinicalAiResult result = clinicalRagService.performDocumentRagAnalysis(
                "Phieu chi dinh trang", "phieu-trang.pdf", candidates
        );

        assertThat(result).isNotNull();
        assertThat(result.getRecommendedDoctorId()).isNull();
        assertThat(doc1.isAiRecommended()).isFalse();
    }

    @Test
    @DisplayName("Should inject Strict Vector-RAG clinical knowledge chunks into document RAG prompt")
    void shouldInjectStrictVectorRagChunksIntoDocumentPrompt() {
        ClinicalAiResult ragAiResult = new ClinicalAiResult();
        ragAiResult.setClinicalSummary("Glucose huyet tuong tang cao theo LOINC 2345-7.");
        ragAiResult.setPlainLanguageExplanation("Chi so duong huyet cao hon nguong chuan BYT.");
        ragAiResult.setRecommendedSpecialtySlug("endocrinology");
        ragAiResult.setRecommendedSpecialtyName("Endocrinology & Diabetes (Nội Tiết & Đái Tháo Đường)");

        org.mockito.ArgumentCaptor<String> userPromptCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        when(aiModelRouter.routeClinicalAnalysis(anyString(), userPromptCaptor.capture())).thenReturn(ragAiResult);

        com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto chunk = new com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto(
                UUID.randomUUID(), "LOINC:2345-7", "LOINC_LAB", "2345-7",
                "Glucose máu lúc đói", "endocrinology", "Nội Tiết", "URGENT",
                "Ngưỡng chuẩn Bộ Y Tế: 3.9 - 5.6 mmol/L", "LOINC v2.76 & Quyết định 3280/QĐ-BYT Bộ Y Tế",
                true, 0.94
        );

        ClinicalAiResult result = clinicalRagService.performDocumentRagAnalysis(
                "Glucose: 10.8 mmol/L",
                "xet-nghiem-hba1c.pdf",
                List.of(),
                List.of(),
                List.of(chunk)
        );

        assertThat(userPromptCaptor.getValue()).contains("KHO TRI THỨC Y KHOA CHUẨN ĐÃ TRUY XUẤT TỪ PGVECTOR");
        assertThat(userPromptCaptor.getValue()).contains("LOINC_LAB | 2345-7");
        assertThat(userPromptCaptor.getValue()).contains("Glucose máu lúc đói");
        assertThat(result.getEvidenceSources()).hasSize(1);
    }

    @Test
    @DisplayName("Should include Strict Vector-RAG, Non-Medical Gate, and Zero-Prescription policy in Document Scan prompt")
    void shouldIncludeStrictVectorRagNonMedicalGateAndZeroPrescriptionInDocumentPrompt() {
        ClinicalAiResult ragAiResult = new ClinicalAiResult();
        ragAiResult.setClinicalSummary("Glucose mau luc doi tang.");
        ragAiResult.setPlainLanguageExplanation("Chi so duong huyet cao.");

        org.mockito.ArgumentCaptor<String> systemPromptCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        when(aiModelRouter.routeClinicalAnalysis(systemPromptCaptor.capture(), anyString())).thenReturn(ragAiResult);

        clinicalRagService.performDocumentRagAnalysis("Glucose: 8.1 mmol/L", "lab.pdf", List.of());

        String prompt = systemPromptCaptor.getValue();
        assertThat(prompt).contains("STRICT VECTOR-RAG");
        assertThat(prompt).contains("isMedicalRelated");
        assertThat(prompt).contains("ZERO-PRESCRIPTION POLICY");
    }

    @Test
    @DisplayName("Should suppress indicators, specialty, and candidate doctors when document is marked non-medical")
    void shouldSuppressIndicatorsAndDoctorsWhenDocumentMarkedNonMedical() {
        UUID doc1Id = UUID.randomUUID();
        DoctorMatchDto doc1 = new DoctorMatchDto(
                doc1Id, "Nguyen Van A", "BS CKII Noi tiet", "012345/CCHN",
                15, BigDecimal.valueOf(350000), 0.92, List.of("Noi tiet"),
                "BS.CKII", "BV Cho Ray"
        );
        doc1.setAiRecommended(true);
        List<DoctorMatchDto> candidates = new ArrayList<>(List.of(doc1));

        com.mediassist.dto.AbnormalIndicatorDto fakeIndicator = new com.mediassist.dto.AbnormalIndicatorDto();
        fakeIndicator.setName("Fake");
        fakeIndicator.setValue("10");

        ClinicalAiResult nonMedicalResult = new ClinicalAiResult();
        nonMedicalResult.setMedicalRelated(false);
        nonMedicalResult.setRecommendedSpecialtySlug("endocrinology");
        nonMedicalResult.setRecommendedDoctorId(doc1Id);
        nonMedicalResult.setIndicators(new ArrayList<>(List.of(fakeIndicator)));
        nonMedicalResult.setClinicalSummary("Day khong phai tai lieu y te.");

        when(aiModelRouter.routeClinicalAnalysis(anyString(), anyString())).thenReturn(nonMedicalResult);

        ClinicalAiResult result = clinicalRagService.performDocumentRagAnalysis(
                "Hoa don sieu thi mua nuoc ngot", "receipt.pdf", candidates
        );

        assertThat(result.isMedicalRelated()).isFalse();
        assertThat(result.getIndicators()).isEmpty();
        assertThat(result.getRecommendedSpecialtySlug()).isNull();
        assertThat(result.getRecommendedSpecialtyName()).isEqualTo("Không thuộc phạm vi y tế");
        assertThat(result.getRecommendedDoctorId()).isNull();
        assertThat(doc1.isAiRecommended()).isFalse();
    }

    @Test
    @DisplayName("Should ground offline document fallback with top-1 pgvector chunk while retaining offline cache invalidation marker")
    void shouldGroundOfflineDocumentFallbackWithTopKnowledgeChunk() {
        com.mediassist.dto.AbnormalIndicatorDto glucose = new com.mediassist.dto.AbnormalIndicatorDto();
        glucose.setName("Glucose");
        glucose.setValue("11.2");
        glucose.setUnit("mmol/L");
        glucose.setLoincCode("2345-7");

        com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto chunk = new com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto(
                UUID.randomUUID(), "LOINC:2345-7", "LOINC_LAB", "2345-7",
                "Glucose máu lúc đói", "endocrinology", "Endocrinology & Diabetes (Nội Tiết)", "URGENT",
                "Ngưỡng chuẩn Bộ Y Tế: 3.9 - 5.6 mmol/L", "LOINC v2.76 & Quyết định 3280/QĐ-BYT Bộ Y Tế",
                true, 0.95
        );

        ClinicalAiResult offlineResult = new ClinicalAiResult();
        offlineResult.setModelUsed("local-deterministic-engine (Safe Offline Fallback)");
        offlineResult.setRecommendedSpecialtySlug("general-internal-medicine");
        offlineResult.setMedicalRelated(true);

        when(aiModelRouter.routeClinicalAnalysis(anyString(), anyString())).thenReturn(offlineResult);

        ClinicalAiResult result = clinicalRagService.performDocumentRagAnalysis(
                "Glucose: 11.2 mmol/L",
                "xet-nghiem-duong-huyet.pdf",
                List.of(),
                List.of(glucose),
                List.of(chunk)
        );

        assertThat(result.getRecommendedSpecialtySlug()).isEqualTo("endocrinology");
        assertThat(result.getClinicalSummary()).contains("Chế độ Ngoại tuyến");
        assertThat(result.getClinicalSummary()).contains("2345-7");
        assertThat(result.getPlainLanguageExplanation()).contains("LOINC v2.76");
    }
}
