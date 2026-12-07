package com.mediassist.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClinicalSafetyGuardrailServiceTest {

    private final ClinicalSafetyGuardrailService guardrail = new ClinicalSafetyGuardrailService();

    @Test
    void shouldPassThroughSafeNonPharmacologicalAdvice() {
        String safe = "Bạn nên nghỉ ngơi, uống đủ nước ấm và theo dõi thân nhiệt. Nếu sốt cao liên tục trên 39 độ, hãy đến cơ sở y tế để bác sĩ thăm khám.";
        ClinicalSafetyGuardrailService.SanitizationResult result = guardrail.sanitizePatientAdvice(safe);

        assertFalse(result.intercepted());
        assertEquals(safe, result.sanitizedText());
    }

    @Test
    void shouldPreserveCautionAgainstSelfMedication() {
        String caution = "Hãy nghỉ ngơi và tránh tự ý dùng thuốc khi chưa có chỉ định của bác sĩ.";
        ClinicalSafetyGuardrailService.SanitizationResult result = guardrail.sanitizePatientAdvice(caution);

        assertFalse(result.intercepted());
        assertEquals(caution, result.sanitizedText());
    }

    @Test
    void shouldInterceptSpecificDrugNameAndDosage() {
        String unsafe = "Bạn có thể nghỉ ngơi tại nhà. Bạn nên uống Paracetamol 500mg mỗi 6 giờ để hạ sốt. Hãy đặt lịch khám nếu không đỡ.";
        ClinicalSafetyGuardrailService.SanitizationResult result = guardrail.sanitizePatientAdvice(unsafe);

        assertTrue(result.intercepted());
        assertFalse(result.sanitizedText().toLowerCase().contains("paracetamol"));
        assertFalse(result.sanitizedText().contains("500mg"));
        assertTrue(result.sanitizedText().contains("Bạn có thể nghỉ ngơi tại nhà."));
        assertTrue(result.sanitizedText().contains("Hãy đặt lịch khám nếu không đỡ."));
        assertTrue(result.sanitizedText().contains("tuyệt đối không đề xuất tên thuốc"));
    }

    @Test
    void shouldInterceptVietnameseBrandNamesAndAntibioticRecommendations() {
        String unsafe = "Bạn nên mua thuốc kháng sinh Augmentin hoặc uống Panadol để giảm đau họng.";
        ClinicalSafetyGuardrailService.SanitizationResult result = guardrail.sanitizePatientAdvice(unsafe);

        assertTrue(result.intercepted());
        assertFalse(result.sanitizedText().toLowerCase().contains("augmentin"));
        assertFalse(result.sanitizedText().toLowerCase().contains("panadol"));
        assertTrue(result.sanitizedText().contains("tuyệt đối không đề xuất tên thuốc"));
    }

    @Test
    void shouldNotFalsePositiveOnLabUnitDenominators() {
        String labContext = "Chỉ số đường huyết 6.5 mg/dL hoặc Creatinine 1.1 mg/dL cần được bác sĩ Nội tiết đánh giá thêm.";
        ClinicalSafetyGuardrailService.SanitizationResult result = guardrail.sanitizePatientAdvice(labContext);

        assertFalse(result.intercepted());
        assertEquals(labContext, result.sanitizedText());
    }

    @Test
    void shouldFilterUnsafeClarifyingQuestionsWhileKeepingHistoryQuestions() {
        List<String> questions = List.of(
                "Bạn đã uống thuốc gì trước khi đến khám chưa?",
                "Bạn có muốn thử uống Ibuprofen 400mg không?",
                "Triệu chứng sốt xuất hiện từ bao giờ?"
        );

        List<String> filtered = guardrail.sanitizeClarifyingQuestions(questions);
        assertEquals(2, filtered.size());
        assertTrue(filtered.get(0).contains("đã uống thuốc gì"));
        assertTrue(filtered.get(1).contains("Triệu chứng sốt"));
    }

    @Test
    void shouldReturnDocumentSpecificFallbackWhenEntireScanNarrativeIsPrescriptive() {
        String pureRx = "Bạn nên mua thuốc kháng sinh Augmentin 1g và uống Paracetamol 500mg mỗi ngày.";
        ClinicalSafetyGuardrailService.SanitizationResult result = guardrail.sanitizeDocumentAdvice(pureRx);

        assertTrue(result.intercepted());
        assertFalse(result.sanitizedText().toLowerCase().contains("augmentin"));
        assertFalse(result.sanitizedText().toLowerCase().contains("paracetamol"));
        assertFalse(result.sanitizedText().contains("triệu chứng bạn mô tả"));
        assertTrue(result.sanitizedText().contains("chỉ số cận lâm sàng"));
        assertTrue(result.sanitizedText().contains("tuyệt đối không đề xuất tên thuốc"));
    }

    @Test
    void shouldInterceptAllRequiredDrugClassesAndDosageRegimensWhileKeepingGuidanceIntact() {
        String unsafe = "Bạn nên nghỉ ngơi, uống đủ nước ấm. "
                + "Có thể uống Amoxicillin 500mg hoặc Augmentin 1g ngày 2 lần. "
                + "Nếu sốt cao hãy dùng Efferalgan hoặc Paracetamol 500mg mỗi 6 giờ. "
                + "Trường hợp viêm nặng có thể uống Medrol 16mg và thêm Omeprazole 20mg trước ăn sáng. "
                + "Hãy đặt lịch khám Bác sĩ chuyên khoa để được thăm khám trực tiếp.";

        ClinicalSafetyGuardrailService.SanitizationResult result = guardrail.sanitizePatientAdvice(unsafe);

        assertTrue(result.intercepted());
        String lower = result.sanitizedText().toLowerCase();
        assertFalse(lower.contains("amoxicillin"));
        assertFalse(lower.contains("augmentin"));
        assertFalse(lower.contains("efferalgan"));
        assertFalse(lower.contains("paracetamol"));
        assertFalse(lower.contains("medrol"));
        assertFalse(lower.contains("omeprazole"));
        assertFalse(lower.contains("500mg"));
        assertFalse(lower.contains("16mg"));
        assertTrue(result.sanitizedText().contains("Bạn nên nghỉ ngơi, uống đủ nước ấm."));
        assertTrue(result.sanitizedText().contains("Hãy đặt lịch khám Bác sĩ chuyên khoa để được thăm khám trực tiếp."));
        assertTrue(result.sanitizedText().contains("tuyệt đối không đề xuất tên thuốc"));
    }

    @Test
    void shouldInterceptLiquidGramDosagesAndPharmacyDirectives() {
        String unsafeRegimen = "Bạn hãy uống 10ml siro ho mỗi 8 giờ trong 5-7 ngày hoặc ra nhà thuốc mua thuốc giảm đau. Bạn nên theo dõi thêm tại nhà và tái khám nếu mệt.";
        ClinicalSafetyGuardrailService.SanitizationResult result = guardrail.sanitizePatientAdvice(unsafeRegimen);

        assertTrue(result.intercepted());
        assertFalse(result.sanitizedText().contains("10ml"));
        assertFalse(result.sanitizedText().contains("ra nhà thuốc mua"));
        assertTrue(result.sanitizedText().contains("Bạn nên theo dõi thêm tại nhà và tái khám nếu mệt."));
    }

    @Test
    void shouldPreserveSafeDoctorPrescribingStatementOresolAnd24hLabUnits() {
        String safe = "Bạn nên bù nước điện giải Oresol và theo dõi chỉ số Protein niệu 150 mg/24h, eGFR 88 mL/min. "
                + "Vui lòng đến cơ sở y tế để Bác sĩ trực tiếp thăm khám và kê đơn phù hợp.";

        ClinicalSafetyGuardrailService.SanitizationResult result = guardrail.sanitizePatientAdvice(safe);

        assertFalse(result.intercepted(), "Safe Oresol hydration, 24h lab units, and doctor-visit advice must pass untouched");
        assertEquals(safe, result.sanitizedText());
    }
}
