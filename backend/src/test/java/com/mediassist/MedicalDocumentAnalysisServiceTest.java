package com.mediassist;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mediassist.common.AppException;
import com.mediassist.dto.DoctorMatchDto;
import com.mediassist.dto.DocumentAnalysisResponse;
import com.mediassist.model.entity.DocumentAnalysis;
import com.mediassist.model.entity.MedicalDocument;
import com.mediassist.repository.DocumentAnalysisRepository;
import com.mediassist.repository.MedicalDocumentRepository;
import com.mediassist.repository.UserRepository;
import com.mediassist.service.DoctorSemanticSearchService;
import com.mediassist.service.MedicalDocumentAnalysisService;
import com.mediassist.service.MedicalDocumentValidator;
import com.mediassist.service.PdfExtractionService;
import com.mediassist.service.StorageService;
import com.mediassist.service.SecurityRateLimiterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MedicalDocumentAnalysisServiceTest {

    @Mock
    private PdfExtractionService pdfExtractionService;

    @Mock
    private DoctorSemanticSearchService doctorSemanticSearchService;

    @Mock
    private MedicalDocumentRepository medicalDocumentRepository;

    @Mock
    private DocumentAnalysisRepository documentAnalysisRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private MedicalDocumentValidator medicalDocumentValidator;

    @Mock
    private StorageService storageService;

    @Mock
    private com.mediassist.service.ClinicalRagService clinicalRagService;

    @Mock
    private SecurityRateLimiterService rateLimiterService;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private MedicalDocumentAnalysisService analysisService;

    private com.mediassist.model.entity.User testUser;

    @BeforeEach
    void setUp() {
        com.mediassist.ai.ClinicalAiResult mockResult = new com.mediassist.ai.ClinicalAiResult();
        mockResult.setModelUsed("google/gemini-2.0-flash-exp:free (OpenRouter)");
        mockResult.setClinicalSummary("Tóm tắt lâm sàng từ RAG OpenRouter");
        mockResult.setPlainLanguageExplanation("Giải thích bình dân từ AI");
        mockResult.setDoctorRecommendationReason("Bác sĩ có CCHN và chuyên môn phù hợp nhất");
        lenient().when(clinicalRagService.performDocumentRagAnalysis(any(), any(), any())).thenReturn(mockResult);

        testUser = new com.mediassist.model.entity.User();
        testUser.setId(UUID.randomUUID());
        testUser.setEmail("patient@mediassist.local");
        testUser.setScanQuota(1);
        testUser.setSubscriptionTier("FREE");

        lenient().when(userRepository.findByEmail(anyString())).thenReturn(java.util.Optional.of(testUser));
        lenient().when(userRepository.deductScanQuota(any())).thenAnswer(inv -> {
            if (testUser.getScanQuota() > 0) {
                testUser.setScanQuota(testUser.getScanQuota() - 1);
                return 1;
            }
            return 0;
        });
        lenient().when(userRepository.restoreScanQuota(any())).thenAnswer(inv -> {
            testUser.setScanQuota(testUser.getScanQuota() + 1);
            return 1;
        });
        lenient().when(storageService.uploadDocument(any(), any(), any(), any()))
                .thenReturn("patients/test-user/abcd1234_test.pdf");

        lenient().when(medicalDocumentRepository.save(any(MedicalDocument.class)))
                .thenAnswer(inv -> {
                    MedicalDocument doc = inv.getArgument(0);
                    doc.setId(UUID.randomUUID());
                    return doc;
                });
        lenient().when(medicalDocumentRepository.saveAndFlush(any(MedicalDocument.class)))
                .thenAnswer(inv -> {
                    MedicalDocument doc = inv.getArgument(0);
                    doc.setId(UUID.randomUUID());
                    return doc;
                });
        lenient().when(documentAnalysisRepository.save(any(DocumentAnalysis.class)))
                .thenAnswer(inv -> {
                    DocumentAnalysis da = inv.getArgument(0);
                    da.setId(UUID.randomUUID());
                    return da;
                });
    }

    @Test
    @DisplayName("Should extract lipid markers from blood test PDF and recommend cardiology doctor via pgvector")
    void testAnalyzeLipidPanelPdf() {
        String mockPdfContent = """
                BỆNH VIỆN ĐẠI HỌC Y DƯỢC TP.HCM - KHOA XÉT NGHIỆM
                PHIẾU KẾT QUẢ XÉT NGHIỆM SINH HÓA MÁU
                Bệnh nhân: Nguyễn Văn B - Tuổi: 48
                1. Cholesterol toàn phần: 6.8 mmol/L (Tham chiếu: 3.9 - 5.2) -> TĂNG
                2. Triglyceride: 2.6 mmol/L (Tham chiếu: 0.46 - 1.88) -> TĂNG
                3. Fasting Glucose: 5.2 mmol/L (Tham chiếu: 4.1 - 5.9) -> Bình thường
                Kết luận: Rối loạn lipid máu hỗn hợp, nguy cơ xơ vữa mạch vành.
                """;

        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(mockPdfContent);

        DoctorMatchDto cardioDoctor = new DoctorMatchDto(
                UUID.randomUUID(), "TS. BS. Nguyễn Văn An", "Chuyên gia tim mạch và mạch vành can thiệp",
                "008921/BYT-CCHN", 15, new BigDecimal("350000.00"), 0.98,
                List.of("Cardiology (Tim mạch)")
        );
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4)))
                .thenReturn(List.of(cardioDoctor));

        com.mediassist.ai.ClinicalAiResult cardioAiResult = new com.mediassist.ai.ClinicalAiResult();
        cardioAiResult.setModelUsed("google/gemini-2.0-flash-exp:free (OpenRouter)");
        cardioAiResult.setRecommendedSpecialtySlug("cardiology");
        cardioAiResult.setRecommendedSpecialtyName("Cardiology (Tim Mạch)");
        cardioAiResult.setClinicalSummary("Rối loạn lipid máu hỗn hợp, nguy cơ xơ vữa mạch vành.");
        when(clinicalRagService.performDocumentRagAnalysis(any(), any(), any())).thenReturn(cardioAiResult);

        MockMultipartFile file = new MockMultipartFile(
                "file", "Ket_Qua_Xet_Nghiem_Mo_Mau.pdf", "application/pdf", mockPdfContent.getBytes()
        );

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertEquals("Ket_Qua_Xet_Nghiem_Mo_Mau.pdf", response.getFileName());
        assertEquals("cardiology", response.getRecommendedSpecialtySlug());
        assertFalse(response.getIndicators().isEmpty());

        // Verify indicators parsed
        assertTrue(response.getIndicators().stream().anyMatch(i -> i.getName().contains("Cholesterol") && "ELEVATED".equals(i.getStatus())));
        assertTrue(response.getIndicators().stream().anyMatch(i -> i.getName().contains("Triglyceride") && "ELEVATED".equals(i.getStatus())));

        // Verify matched doctors via pgvector
        assertFalse(response.getMatchedDoctors().isEmpty());
        assertEquals("TS. BS. Nguyễn Văn An", response.getMatchedDoctors().get(0).getFullName());
        assertEquals(0.98, response.getMatchedDoctors().get(0).getSimilarityScore(), 0.001);
    }

    @Test
    @DisplayName("Should extract liver function markers and recommend gastroenterology doctor")
    void testAnalyzeLiverPanelDocument() {
        String mockReport = """
                PHIẾU XÉT NGHIỆM CHỨC NĂNG GAN MẬT
                Men gan ALT (GPT): 85 U/L (Bình thường: 0 - 41)
                Men gan AST (GOT): 78 U/L (Bình thường: 0 - 37)
                Bilirubin toàn phần: 14.5 µmol/L (Bình thường)
                Nghi ngờ viêm gan cấp hoặc gan nhiễm mỡ.
                """;

        MockMultipartFile file = new MockMultipartFile(
                "file", "Xet_Nghiem_Men_Gan.pdf", "application/pdf", mockReport.getBytes()
        );
        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(mockReport);

        com.mediassist.ai.ClinicalAiResult liverAiResult = new com.mediassist.ai.ClinicalAiResult();
        liverAiResult.setModelUsed("google/gemini-2.0-flash-exp:free (OpenRouter)");
        liverAiResult.setRecommendedSpecialtySlug("gastroenterology");
        liverAiResult.setRecommendedSpecialtyName("Gastroenterology (Tiêu Hóa - Gan Mật)");
        liverAiResult.setClinicalSummary("Tăng men gan ALT/AST");
        when(clinicalRagService.performDocumentRagAnalysis(any(), any(), any())).thenReturn(liverAiResult);

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertEquals("gastroenterology", response.getRecommendedSpecialtySlug());
        assertTrue(response.getIndicators().stream().anyMatch(i -> i.getName().contains("ALT") && "ELEVATED".equals(i.getStatus())));
    }

    @Test
    @DisplayName("Should throw HTTP 402 PAYMENT_REQUIRED when user scan quota is 0 and not VIP")
    void testQuotaExceededThrowsPaymentRequired() {
        testUser.setScanQuota(0);
        testUser.setSubscriptionTier("FREE");

        MockMultipartFile file = new MockMultipartFile(
                "file", "Lab.pdf", "application/pdf", "%PDF-1.4 sample content".getBytes()
        );

        AppException ex = assertThrows(AppException.class, () ->
                analysisService.analyzeDocument(file, "patient@mediassist.local")
        );

        assertEquals(HttpStatus.PAYMENT_REQUIRED, ex.getStatus());
        assertEquals("QUOTA_EXCEEDED", ex.getCode());
        // Verify no document saved and no storage upload attempted
        verify(medicalDocumentRepository, never()).save(any());
        verify(storageService, never()).uploadDocument(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Should return cached analysis result via SHA-256 deduplication without consuming token or quota")
    void testSha256DeduplicationReturnsCachedResultWithoutTokenCost() {
        testUser.setScanQuota(1);

        byte[] fileBytes = "%PDF-1.4 DEDUPLICATED CONTENT".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "Deduplicated.pdf", "application/pdf", fileBytes);

        UUID existingDocId = UUID.randomUUID();
        MedicalDocument existingDoc = new MedicalDocument();
        existingDoc.setId(existingDocId);
        existingDoc.setFileName("Deduplicated.pdf");
        existingDoc.setFileSizeBytes((long) fileBytes.length);
        existingDoc.setContentType("application/pdf");
        existingDoc.setStoragePath("patients/test-user/cached.pdf");

        DocumentAnalysis existingAnalysis = new DocumentAnalysis();
        existingAnalysis.setId(UUID.randomUUID());
        existingAnalysis.setClinicalSummary("Chỉ số mỡ máu tăng nhẹ");
        existingAnalysis.setPlainLanguageExplanation("Người bệnh có cholesterol hơi cao");
        existingAnalysis.setRecommendedSpecialtySlug("cardiology");
        existingAnalysis.setRecommendedSpecialtyName("Tim mạch");
        existingAnalysis.setAbnormalIndicatorsJson("[]");
        existingAnalysis.setSuggestedQuestionsJson("[\"Tôi nên ăn gì để hạ men gan?\"]");

        when(medicalDocumentRepository.findFirstByUserIdAndFileHashOrderByCreatedAtDesc(eq(testUser.getId()), anyString()))
                .thenReturn(Optional.of(existingDoc));
        when(documentAnalysisRepository.findByDocumentId(existingDocId))
                .thenReturn(Optional.of(existingAnalysis));

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertTrue(response.isCachedResult(), "Response must be marked as cachedResult");
        assertTrue(response.isHasFile(), "Cached response must expose hasFile=true without leaking the storage path");
        assertEquals("cardiology", response.getRecommendedSpecialtySlug());
        assertTrue(response.getModelUsed().contains("Deduplication"));

        // Verify storage upload was NOT triggered and quota was NOT deducted
        verify(storageService, never()).uploadDocument(any(), any(), any(), any());
        verify(medicalDocumentValidator, never()).validateDocument(any(), any(), any(), any());
        assertEquals(1, testUser.getScanQuota(), "Quota must remain untouched on deduplication cache hit");
    }

    @Test
    @DisplayName("Should handle verbose multi-page medical record, apply smart windowing and use focused doctor pgvector query")
    void testAnalyzeMultiPageVerboseDocumentWithSmartWindowing() {
        // Construct a simulated 10-page document (> 6,000 characters)
        StringBuilder multiPageText = new StringBuilder();
        multiPageText.append("BỆNH VIỆN ĐA KHOA QUỐC TẾ - HỒ SƠ TỔNG HỢP RA VIỆN\n");
        multiPageText.append("Họ và tên: Trần Văn D - Năm sinh: 1968 - Giới tính: Nam - Mã BN: BN-9988\n");
        multiPageText.append("Địa chỉ: 123 Nguyễn Trãi, Quận 5, TP. Hồ Chí Minh\n\n");

        // Add boilerplate hospital rules and insurance policies (> 5,000 chars)
        for (int p = 1; p <= 25; p++) {
            multiPageText.append(String.format("--- TRANG %d / 25: QUY ĐỊNH NỘI TRÚ VÀ VIỆN PHÍ ---\n", p));
            multiPageText.append("Quy định số tài khoản thanh toán viện phí và chính sách bảo hiểm y tế doanh nghiệp theo thông tư bộ y tế số 45/2024/TT-BYT. ")
                    .append("Người bệnh vui lòng giữ gìn vệ sinh chung, không hút thuốc lá trong khuôn viên phòng bệnh, chấp hành giờ thăm bệnh từ 16h đến 20h mỗi ngày. ")
                    .append("Mật khẩu wifi bệnh viện là bvquocte2026. Bệnh viện không chịu trách nhiệm về tư trang cá nhân của người bệnh. ")
                    .append("Xin chân thành cảm ơn quý khách đã tin tưởng và sử dụng dịch vụ y tế của bệnh viện đa khoa quốc tế.\n\n");
        }

        // Add laboratory test results
        multiPageText.append("--- KẾT QUẢ XÉT NGHIỆM SINH HÓA MÁU VÀ CHỨC NĂNG GAN ---\n");
        multiPageText.append("Men gan ALT (GPT): 88 U/L (Tham chiếu: 0 - 41) -> TĂNG CAO\n");
        multiPageText.append("Men gan AST (GOT): 76 U/L (Tham chiếu: 0 - 37) -> TĂNG CAO\n");
        multiPageText.append("Fasting Glucose: 7.2 mmol/L (Tham chiếu: 3.9 - 6.4) -> TĂNG\n");
        multiPageText.append("Bilirubin toàn phần: 15.2 µmol/L (Tham chiếu: 5.1 - 17.0) -> Bình thường\n\n");

        // Add diagnostic summary and doctor orders
        multiPageText.append("--- TÓM TẮT BỆNH ÁN VÀ ĐỀ NGHỊ ĐIỀU TRỊ ---\n");
        multiPageText.append("Chẩn đoán xuất viện: Viêm gan cấp tính kết hợp rối loạn đường huyết đói.\n");
        multiPageText.append("Đề nghị: Tái khám chuyên khoa Tiêu hóa - Gan mật sau 2 tuần để đánh giá lại men gan.\n");

        String fullDocumentText = multiPageText.toString();
        assertTrue(fullDocumentText.length() > 4600, "Simulated document should exceed 4600 chars to trigger windowing");

        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(fullDocumentText);

        DoctorMatchDto gastroDoc = new DoctorMatchDto(
                UUID.randomUUID(), "PGS. TS. Trần Minh Tuấn", "Chuyên gia gan mật tiêu hóa",
                "001928/BYT-CCHN", 22, new BigDecimal("400000.00"), 0.96,
                List.of("Gastroenterology (Tiêu Hóa - Gan Mật)")
        );
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4)))
                .thenReturn(List.of(gastroDoc));

        com.mediassist.ai.ClinicalAiResult multiPageAiResult = new com.mediassist.ai.ClinicalAiResult();
        multiPageAiResult.setModelUsed("google/gemini-2.0-flash-exp:free (OpenRouter)");
        multiPageAiResult.setRecommendedSpecialtySlug("gastroenterology");
        multiPageAiResult.setRecommendedSpecialtyName("Gastroenterology (Tiêu Hóa - Gan Mật)");
        multiPageAiResult.setClinicalSummary("Viêm gan cấp tính kết hợp rối loạn đường huyết đói.");
        when(clinicalRagService.performDocumentRagAnalysis(any(), any(), any())).thenReturn(multiPageAiResult);

        MockMultipartFile file = new MockMultipartFile(
                "file", "Ho_So_Benh_An_10_Trang.pdf", "application/pdf", fullDocumentText.getBytes()
        );

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertEquals("gastroenterology", response.getRecommendedSpecialtySlug());

        // Verify indicators parsed across pages
        assertTrue(response.getIndicators().stream().anyMatch(i -> i.getName().contains("ALT") && "ELEVATED".equals(i.getStatus())));
        assertTrue(response.getIndicators().stream().anyMatch(i -> i.getName().contains("AST") && "ELEVATED".equals(i.getStatus())));
        assertTrue(response.getIndicators().stream().anyMatch(i -> i.getName().contains("Glucose") && "ELEVATED".equals(i.getStatus())));

        // Verify doctor search query was focused, containing specialty and abnormal findings, NOT raw boilerplate
        org.mockito.ArgumentCaptor<String> queryCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(doctorSemanticSearchService, atLeastOnce()).searchDoctors(queryCaptor.capture(), eq(4));
        List<String> capturedQueries = queryCaptor.getAllValues();
        String capturedQuery = capturedQueries.get(capturedQueries.size() - 1);
        assertTrue(capturedQuery.contains("Gastroenterology"), "Query should specify target specialty");
        assertTrue(capturedQuery.contains("ALT") || capturedQuery.contains("AST"), "Query should mention abnormal findings");
        assertFalse(capturedQuery.contains("bvquocte2026"), "Query should not contain wifi or administrative boilerplate");

        // Verify Clinical RAG prompt received distilled context (shorter and filtered)
        org.mockito.ArgumentCaptor<String> ragPromptCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(clinicalRagService).performDocumentRagAnalysis(ragPromptCaptor.capture(), anyString(), any());
        String capturedRagText = ragPromptCaptor.getValue();
        assertTrue(capturedRagText.length() < fullDocumentText.length(), "RAG context should be distilled and shorter than full raw text");
        assertTrue(capturedRagText.contains("CÁC CHỈ SỐ CẬN LÂM SÀNG BẤT THƯỜNG GHI NHẬN"), "Should have prioritized lab indicators");
    }

    @Test
    @DisplayName("Should parse Thyroid hormone panel (TSH, FT4) and route dynamically to endocrinology")
    void testAnalyzeThyroidEndocrinologyPanel() {
        String mockThyroidReport = """
                TRUNG TÂM NỘI TIẾT & CHUYỂN HÓA - KẾT QUẢ XÉT NGHIỆM MIỄN DỊCH
                Bệnh nhân: Lê Thị H - Tuổi: 35
                1. TSH (Thyroid Stimulating Hormone): 8.5 µIU/mL (Tham chiếu: 0.27 - 4.2) -> TĂNG CAO
                2. FT4 (Free Thyroxine): 8.2 pmol/L (Tham chiếu: 12.0 - 22.0) -> GIẢM
                Chẩn đoán sơ bộ: Theo dõi suy giáp nguyên phát / viêm tuyến giáp Hashimoto.
                """;

        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(mockThyroidReport);

        com.mediassist.ai.ClinicalAiResult thyroidAiResult = new com.mediassist.ai.ClinicalAiResult();
        thyroidAiResult.setModelUsed("google/gemini-2.0-flash-exp:free (OpenRouter)");
        thyroidAiResult.setRecommendedSpecialtySlug("endocrinology");
        thyroidAiResult.setRecommendedSpecialtyName("Endocrinology & Diabetes (Nội Tiết & Đái Tháo Đường)");
        thyroidAiResult.setClinicalSummary("Theo dõi suy giáp nguyên phát");
        when(clinicalRagService.performDocumentRagAnalysis(any(), any(), any())).thenReturn(thyroidAiResult);

        MockMultipartFile file = new MockMultipartFile(
                "file", "Xet_Nghiem_Tuyen_Giap.pdf", "application/pdf", mockThyroidReport.getBytes()
        );

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertEquals("endocrinology", response.getRecommendedSpecialtySlug());
        assertTrue(response.getRecommendedSpecialtyName().contains("Nội Tiết"));

        // Verify indicators parsed
        assertTrue(response.getIndicators().stream().anyMatch(i -> i.getName().contains("TSH") && "ELEVATED".equals(i.getStatus())));
        assertTrue(response.getIndicators().stream().anyMatch(i -> i.getName().contains("FT4") && "LOW".equals(i.getStatus())));

        // Verify questions
        assertNotNull(response.getSuggestedQuestions());
        assertFalse(response.getSuggestedQuestions().isEmpty());
    }

    @Test
    @DisplayName("Should parse Renal impairment panel (Creatinine, eGFR, BUN) and route to nephrology")
    void testAnalyzeRenalNephrologyPanel() {
        String mockRenalReport = """
                KHOA THẬN - TIẾT NIỆU & LỌC MÁU
                PHIẾU ĐÁNH GIÁ CHỨC NĂNG THẬN
                Bệnh nhân: Hoàng Văn K - Tuổi: 62
                - Creatinine huyết thanh: 185 µmol/L (Tham chiếu: 62 - 106) -> TĂNG
                - eGFR (Mức lọc cầu thận ước tính): 35 mL/min/1.73m2 (Tham chiếu: > 90) -> GIẢM
                - Ure máu (BUN): 14.5 mmol/L (Tham chiếu: 2.5 - 7.5) -> TĂNG
                Kết luận: Tổn thương thận mạn giai đoạn 3b.
                """;

        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(mockRenalReport);

        com.mediassist.ai.ClinicalAiResult renalAiResult = new com.mediassist.ai.ClinicalAiResult();
        renalAiResult.setModelUsed("google/gemini-2.0-flash-exp:free (OpenRouter)");
        renalAiResult.setRecommendedSpecialtySlug("nephrology");
        renalAiResult.setRecommendedSpecialtyName("Nephrology & Urology (Thận - Tiết Niệu)");
        renalAiResult.setClinicalSummary("Tổn thương thận mạn");
        when(clinicalRagService.performDocumentRagAnalysis(any(), any(), any())).thenReturn(renalAiResult);

        MockMultipartFile file = new MockMultipartFile(
                "file", "Chuc_Nang_Than_Creatinine.pdf", "application/pdf", mockRenalReport.getBytes()
        );

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertEquals("nephrology", response.getRecommendedSpecialtySlug());
        assertTrue(response.getRecommendedSpecialtyName().contains("Thận - Tiết Niệu"));

        assertTrue(response.getIndicators().stream().anyMatch(i -> i.getName().contains("Creatinine") && "ELEVATED".equals(i.getStatus())));
        assertTrue(response.getIndicators().stream().anyMatch(i -> i.getName().contains("eGFR") && "LOW".equals(i.getStatus())));
        assertTrue(response.getIndicators().stream().anyMatch(i -> i.getName().contains("Ure") && "ELEVATED".equals(i.getStatus())));
    }

    @Test
    @DisplayName("Should dynamically extract arbitrary unlisted lab parameter using Generic Tabular Parser")
    void testUniversalGenericLabExtraction() {
        String mockUnlistedReport = """
                BỆNH VIỆN ĐA KHOA TRUNG ƯƠNG
                KẾT QUẢ XÉT NGHIỆM CHUYÊN SÂU
                1. Total Testosterone: 1.2 ng/mL (Reference: 2.8 - 8.0)
                2. Vitamin D3: 15 ng/mL (Tham chiếu: 30 - 100)
                Kết luận: Suy giảm nội tiết sinh dục và thiếu hụt vitamin D.
                """;

        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(mockUnlistedReport);

        MockMultipartFile file = new MockMultipartFile(
                "file", "Chuyen_Sau_Testosterone.pdf", "application/pdf", mockUnlistedReport.getBytes()
        );

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertFalse(response.getIndicators().isEmpty());

        // Generic tabular parser dynamically caught "Total Testosterone" or "Vitamin D3" with LOW status
        assertTrue(response.getIndicators().stream().anyMatch(i ->
                i.getName().toLowerCase().contains("testosterone") && "LOW".equals(i.getStatus())
        ));
        assertTrue(response.getIndicators().stream().anyMatch(i ->
                i.getName().toLowerCase().contains("vitamin") && "LOW".equals(i.getStatus())
        ));
    }

    @Test
    @DisplayName("Should transparently fall back to general internal medicine when AI is offline without fabricating diseases")
    void testOfflineFallbackDefaultsToGeneralInternalMedicineWithoutFabricatingDiseases() {
        com.mediassist.ai.ClinicalAiResult offlineResult = new com.mediassist.ai.ClinicalAiResult();
        offlineResult.setModelUsed("local-deterministic-engine (Safe Offline Fallback)");
        offlineResult.setProvider("LocalOfflineEngine");
        offlineResult.setRecommendedSpecialtySlug("general-internal-medicine");
        offlineResult.setRecommendedSpecialtyName("General Internal Medicine (Nội Tổng Quát - Tham Khảo Ngoại Tuyến)");
        when(clinicalRagService.performDocumentRagAnalysis(any(), any(), any())).thenReturn(offlineResult);

        String mockReport = """
                KẾT QUẢ XÉT NGHIỆM MÁU
                Glucose: 7.2 mmol/L (Tham chiếu: 3.9 - 6.4)
                """;
        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(mockReport);

        MockMultipartFile file = new MockMultipartFile("file", "General.pdf", "application/pdf", mockReport.getBytes());
        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertEquals("general-internal-medicine", response.getRecommendedSpecialtySlug());
        assertTrue(response.getModelUsed().contains("Offline"));
        assertFalse(response.getIndicators().isEmpty());
    }

    @Test
    @DisplayName("Should demonstrate Lazy Upload: Zero bytes uploaded to storage when AI analysis fails")
    void testLazyUploadDoesNotUploadToStorageWhenAiAnalysisFails() {
        testUser.setScanQuota(1);
        byte[] fileBytes = "%PDF-1.4 glucose cholesterol".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "lab_test.pdf", "application/pdf", fileBytes);

        when(clinicalRagService.performDocumentRagAnalysis(any(), any(), any()))
                .thenThrow(new RuntimeException("AI Model Down / Out of Memory"));

        assertThrows(RuntimeException.class, () ->
                analysisService.analyzeDocument(file, "patient@mediassist.local")
        );

        // Crucial: Storage upload must NEVER be invoked if AI analysis fails!
        verify(storageService, never()).uploadDocument(any(), any(), any(), any());
        verify(rateLimiterService).recordFailedUpload("patient@mediassist.local");
    }

    @Test
    @DisplayName("Should trigger Rollback Compensating Hook to delete orphan file if DB persistence fails")
    void testRollbackCompensatingHookDeletesStorageFileWhenDbSaveFails() {
        testUser.setScanQuota(1);
        byte[] fileBytes = "%PDF-1.4 glucose cholesterol".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "lab_test.pdf", "application/pdf", fileBytes);

        String uploadedUrl = "patients/test-user/abcd1234_test.pdf";
        when(storageService.uploadDocument(any(), any(), any(), any())).thenReturn(uploadedUrl);
        when(medicalDocumentRepository.save(any())).thenThrow(new RuntimeException("DB Disk Full / Connection Lost"));

        assertThrows(RuntimeException.class, () ->
                analysisService.analyzeDocument(file, "patient@mediassist.local")
        );

        // Crucial: deleteDocument must be invoked to eliminate orphan file on MinIO!
        verify(storageService).deleteDocument(eq(uploadedUrl));
        verify(rateLimiterService).recordFailedUpload("patient@mediassist.local");
    }

    @Test
    @DisplayName("Should extract dynamic hospital metadata and parse columnar table format without colons")
    void testMultiPatternParserAndDynamicMetadataExtraction() {
        testUser.setScanQuota(1);
        String hospitalReport = """
                BỆNH VIỆN ĐẠI HỌC Y DƯỢC TP.HCM
                Khoa Hóa Sinh Lâm Sàng
                Mã SID: 2026-DHYD-88219
                Bác sĩ chỉ định: PGS.TS Trần Minh Tuấn
                Họ và tên: Lê Thị Mai
                Tuổi: 52
                Giới tính: Nữ
                Ngày xét nghiệm: 12/09/2026 09:15
                Thiết bị: Cobas Pro Integrated Solutions
                
                Tên xét nghiệm          Kết quả     Khoảng tham chiếu    Đơn vị
                Glucose                 9.2         3.9 - 6.4            mmol/L
                Creatinine              115         44 - 88              umol/L
                Acid Uric               420         150 - 360            umol/L
                """;

        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(hospitalReport);

        DoctorMatchDto doctor = new DoctorMatchDto(
                UUID.randomUUID(), "PGS.TS Vũ Đình Hùng", "Chuyên khoa Nội tiết & Chuyển hóa",
                "001234/BYT-CCHN", 20, new BigDecimal("400000.00"), 0.95,
                List.of("Endocrinology (Nội tiết)")
        );
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(List.of(doctor));

        com.mediassist.ai.ClinicalAiResult customAiResult = new com.mediassist.ai.ClinicalAiResult();
        customAiResult.setModelUsed("gemini-1.5-flash (Google Direct)");
        customAiResult.setClinicalSummary("Đái tháo đường và suy giảm chức năng thận");
        when(clinicalRagService.performDocumentRagAnalysis(any(), any(), any())).thenReturn(customAiResult);

        MockMultipartFile file = new MockMultipartFile("file", "hospital_report.pdf", "application/pdf", hospitalReport.getBytes());

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertEquals("BỆNH VIỆN ĐẠI HỌC Y DƯỢC TP.HCM", response.getHospitalName());
        assertEquals("2026-DHYD-88219", response.getSidCode());
        assertEquals("PGS.TS Trần Minh Tuấn", response.getOrderingDoctor());
        assertEquals("Lê Thị Mai", response.getPatientName());
        assertEquals("Nữ", response.getPatientGender());
        assertEquals("52", response.getPatientAge());
        assertEquals("Cobas Pro Integrated Solutions", response.getDeviceModel());

        // Multi-pattern parser should extract Glucose, Creatinine, Acid Uric even without colons
        assertFalse(response.getIndicators().isEmpty());
        assertTrue(response.getIndicators().stream().anyMatch(i -> i.getName().equalsIgnoreCase("Glucose") && ("ELEVATED".equals(i.getStatus()) || "HIGH".equals(i.getStatus()))));
        assertTrue(response.getIndicators().stream().anyMatch(i -> i.getName().equalsIgnoreCase("Creatinine") && ("ELEVATED".equals(i.getStatus()) || "HIGH".equals(i.getStatus()))));

        // Clinical reason should mention the abnormal indicators
        assertNotNull(response.getDoctorRecommendationReason());
        assertTrue(response.getDoctorRecommendationReason().contains("Glucose") || response.getDoctorRecommendationReason().contains("chỉ số bất thường"));
    }

    @Test
    @DisplayName("Should deduct quota when VIP subscription has expired even if tier string contains VIP")
    void testExpiredVipUserHasQuotaDeducted() {
        testUser.setSubscriptionTier("VIP_MONTHLY");
        testUser.setVipValidUntil(java.time.LocalDateTime.now().minusDays(2)); // Expired 2 days ago
        testUser.setScanQuota(3);

        String mockDoc = "BỆNH VIỆN BẠCH MAI\nKHOA XÉT NGHIỆM\nGlucose: 8.5 mmol/L (3.9 - 6.4)\nKết luận: Đái tháo đường.";
        MockMultipartFile file = new MockMultipartFile("file", "expired_vip.pdf", "application/pdf", mockDoc.getBytes());

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");
        assertNotNull(response);

        // Expired VIP must have their quota atomically deducted
        assertEquals(2, testUser.getScanQuota(), "Expired VIP quota must be decremented from 3 to 2");
        verify(userRepository, atLeastOnce()).deductScanQuota(eq(testUser.getId()));
    }

    @Test
    @DisplayName("Should NOT deduct quota for active VIP subscribers")
    void testActiveVipUserNeverHasQuotaDeducted() {
        testUser.setSubscriptionTier("VIP_MONTHLY");
        testUser.setVipValidUntil(java.time.LocalDateTime.now().plusDays(28)); // Active VIP for 28 days
        testUser.setScanQuota(5);

        String mockDoc = "BỆNH VIỆN CHỢ RẪY\nKHOA SINH HÓA\nCholesterol: 7.2 mmol/L (3.9 - 5.2)\nKết luận: Tăng mỡ máu.";
        MockMultipartFile file = new MockMultipartFile("file", "active_vip.pdf", "application/pdf", mockDoc.getBytes());

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");
        assertNotNull(response);

        // Active VIP quota must NEVER be touched
        assertEquals(5, testUser.getScanQuota(), "Active VIP scan quota must remain 5");
        verify(userRepository, never()).deductScanQuota(any());
    }

    @Test
    @DisplayName("Should trigger compensating action to restore quota if document validation fails")
    void testQuotaRestoredWhenValidationFails() {
        testUser.setScanQuota(2);
        testUser.setSubscriptionTier("FREE");

        doThrow(new AppException(HttpStatus.BAD_REQUEST, "NON_MEDICAL_DOCUMENT", "Tài liệu phi y tế"))
                .when(medicalDocumentValidator).validateDocument(any(), any(), any(), any());

        String receiptText = "HÓA ĐƠN TIỀN ĐIỆN VÀ NƯỚC THÁNG 9 NĂM 2026";
        MockMultipartFile file = new MockMultipartFile("file", "receipt.pdf", "application/pdf", receiptText.getBytes());

        AppException ex = assertThrows(AppException.class, () ->
                analysisService.analyzeDocument(file, "patient@mediassist.local")
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());

        // Quota was deducted then restored by compensating rollback hook
        assertEquals(2, testUser.getScanQuota(), "User quota must be restored back to 2 after validation failure");
        verify(userRepository, times(1)).restoreScanQuota(eq(testUser.getId()));
        verify(rateLimiterService, times(1)).recordFailedUpload("patient@mediassist.local");
    }

    @Test
    @DisplayName("Should recover gracefully from concurrent deduplication race condition, restore extra quota, and return winning analysis")
    void testConcurrentDeduplicationRaceCondition_RecoversAndRestoresQuota() {
        testUser.setScanQuota(1);
        testUser.setSubscriptionTier("FREE");

        String mockDoc = "BỆNH VIỆN BẠCH MAI\nKHOA HUYẾT HỌC\nWBC: 12.5 G/L (4.0 - 10.0)\nBạch cầu tăng nhẹ.";
        MockMultipartFile file = new MockMultipartFile("file", "blood_race.pdf", "application/pdf", mockDoc.getBytes());

        UUID winnerDocId = UUID.randomUUID();
        MedicalDocument winnerDoc = new MedicalDocument();
        winnerDoc.setId(winnerDocId);
        winnerDoc.setUser(testUser);
        winnerDoc.setFileName("blood_race.pdf");
        winnerDoc.setFileSizeBytes(mockDoc.length());
        winnerDoc.setContentType("application/pdf");
        winnerDoc.setStoragePath("patients/test-user/winner.pdf");

        DocumentAnalysis winnerAnalysis = new DocumentAnalysis();
        winnerAnalysis.setId(UUID.randomUUID());
        winnerAnalysis.setDocument(winnerDoc);
        winnerAnalysis.setClinicalSummary("Chỉ số bạch cầu tăng nhẹ cảnh báo phản ứng viêm nhiễm.");
        winnerAnalysis.setPlainLanguageExplanation("Số lượng bạch cầu trong máu của bạn cao hơn bình thường.");
        winnerAnalysis.setRecommendedSpecialtySlug("infectious-diseases");
        winnerAnalysis.setRecommendedSpecialtyName("Truyền nhiễm - Huyết học");
        winnerAnalysis.setAbnormalIndicatorsJson("[]");
        winnerAnalysis.setSuggestedQuestionsJson("[]");

        // Simulate save throwing DataIntegrityViolationException due to concurrent duplicate
        when(medicalDocumentRepository.save(any(MedicalDocument.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("duplicate key violates idx_med_doc_user_hash_unique"));

        when(medicalDocumentRepository.findFirstByUserIdAndFileHashOrderByCreatedAtDesc(eq(testUser.getId()), anyString()))
                .thenReturn(Optional.empty()) // first check at beginning
                .thenReturn(Optional.of(winnerDoc)); // during race recovery

        when(documentAnalysisRepository.findByDocumentId(winnerDocId)).thenReturn(Optional.of(winnerAnalysis));

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertTrue(response.isCachedResult());
        assertEquals("Truyền nhiễm - Huyết học", response.getRecommendedSpecialtyName());
        // Quota was restored back to 1
        assertEquals(1, testUser.getScanQuota());
        verify(userRepository, times(1)).restoreScanQuota(eq(testUser.getId()));
        verify(storageService, times(1)).deleteDocument(anyString());
    }

    @Test
    @DisplayName("Should extract all 5 lab indicators from single-space table and ignore CCCD / administrative fields")
    void testParseIndicators_MeddiesSingleSpaceTableAndBlacklistAdministrative() {
        String meddiesDocText = """
                BENH VIEN BACH MAI
                Khoa Noi Tiet - Dai Thao Duong
                So CCCD: 042406641746 The BHYT: DN4123456789
                Ma BN: BN2612345 Bac si: TS.BS Nguyen Van An
                TEN CHI SO KET QUA DON VI THAM CHIEU DANH GIA
                Glucose huyet doi 9.6 mmol/L 3.9 - 6.4 [!] TANG CAO
                HbA1c 8.7 % 4.0 - 6.0 [!] TANG CAO
                Ure 7.4 mmol/L 2.5 - 7.5 BINH THUONG
                Creatinine 82.0 umol/L 44.0 - 88.0 BINH THUONG
                Acid Uric 340.0 umol/L 200.0 - 420.0 BINH THUONG
                GHI CHU LAM SANG:
                Cac chi so bat thuong can duoc doi chieu voi trieu chung lam sang.
                """;

        List<com.mediassist.dto.AbnormalIndicatorDto> indicators =
                analysisService.parseIndicators(meddiesDocText, "Phieu_Xet_Nghiem_Le_Thi_Lan.pdf");

        assertNotNull(indicators);
        assertEquals(5, indicators.size(), "Must extract exactly 5 clinical indicators, ignoring administrative CCCD/BHYT");

        // Verify none of the administrative fields were captured
        assertTrue(indicators.stream().noneMatch(i -> i.getName().toLowerCase().contains("cccd")));
        assertTrue(indicators.stream().noneMatch(i -> i.getName().toLowerCase().contains("bhyt")));
        assertTrue(indicators.stream().noneMatch(i -> i.getName().toLowerCase().contains("ma bn")));
        assertTrue(indicators.stream().noneMatch(i -> i.getName().toLowerCase().contains("chi so")));

        // Verify Glucose
        com.mediassist.dto.AbnormalIndicatorDto glucose = indicators.stream()
                .filter(i -> i.getName().equalsIgnoreCase("Glucose huyet doi"))
                .findFirst().orElse(null);
        assertNotNull(glucose);
        assertEquals("9.6", glucose.getValue());
        assertEquals("mmol/L", glucose.getUnit());
        assertEquals("3.9 - 6.4", glucose.getReferenceRange());
        assertEquals("ELEVATED", glucose.getStatus());

        // Verify HbA1c
        com.mediassist.dto.AbnormalIndicatorDto hba1c = indicators.stream()
                .filter(i -> i.getName().equalsIgnoreCase("HbA1c"))
                .findFirst().orElse(null);
        assertNotNull(hba1c);
        assertEquals("8.7", hba1c.getValue());
        assertEquals("%", hba1c.getUnit());
        assertEquals("ELEVATED", hba1c.getStatus());

        // Verify Creatinine normal
        com.mediassist.dto.AbnormalIndicatorDto creatinine = indicators.stream()
                .filter(i -> i.getName().equalsIgnoreCase("Creatinine"))
                .findFirst().orElse(null);
        assertNotNull(creatinine);
        assertEquals("82.0", creatinine.getValue());
        assertEquals("NORMAL", creatinine.getStatus());
    }

    @Test
    @DisplayName("Should invalidate stale offline cache, trigger live AI analysis, and not double-charge quota")
    void testAnalyzeDocument_InvalidatesStaleOfflineCacheAndUpserts() {
        testUser.setScanQuota(1);
        testUser.setSubscriptionTier("FREE");

        String docText = """
                BENH VIEN BACH MAI
                Glucose huyet doi 9.6 mmol/L 3.9 - 6.4 [!] TANG CAO
                HbA1c 8.7 % 4.0 - 6.0 [!] TANG CAO
                """;
        MockMultipartFile file = new MockMultipartFile("file", "Phieu_Xet_Nghiem_Le_Thi_Lan.pdf", "application/pdf", docText.getBytes());

        UUID existingDocId = UUID.randomUUID();
        MedicalDocument staleDoc = new MedicalDocument();
        staleDoc.setId(existingDocId);
        staleDoc.setUser(testUser);
        staleDoc.setFileName("Phieu_Xet_Nghiem_Le_Thi_Lan.pdf");
        staleDoc.setStoragePath("patients/test-user/stale.pdf");

        DocumentAnalysis staleAnalysis = new DocumentAnalysis();
        staleAnalysis.setId(UUID.randomUUID());
        staleAnalysis.setDocument(staleDoc);
        staleAnalysis.setClinicalSummary("Chế độ Ngoại tuyến: Hệ thống đã bóc tách các chỉ số xét nghiệm thô từ tài liệu. Chưa có suy luận chẩn đoán bệnh lý do chưa kết nối API Key.");
        staleAnalysis.setAbnormalIndicatorsJson("[]");

        when(medicalDocumentRepository.findFirstByUserIdAndFileHashOrderByCreatedAtDesc(eq(testUser.getId()), anyString()))
                .thenReturn(Optional.of(staleDoc));
        when(documentAnalysisRepository.findByDocumentId(existingDocId))
                .thenReturn(Optional.of(staleAnalysis));

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertFalse(response.isCachedResult(), "Stale offline cache must be invalidated and re-analyzed with live AI");
        // Quota should NOT be deducted when re-analyzing stale offline
        assertEquals(1, testUser.getScanQuota(), "Quota should not be deducted again for stale offline re-analysis");
        verify(documentAnalysisRepository, times(1)).save(any(DocumentAnalysis.class));
    }

    @Test
    @DisplayName("Should return 0 doctors and clinical warning on cached blank/unreadable document")
    void testBuildCachedResponseOnBlankDocument_ZeroFakeRecommendations() {
        MockMultipartFile file = new MockMultipartFile("file", "blank.pdf", "application/pdf", "blank test content".getBytes());

        UUID existingDocId = UUID.randomUUID();
        MedicalDocument blankDoc = new MedicalDocument();
        blankDoc.setId(existingDocId);
        blankDoc.setUser(testUser);
        blankDoc.setFileName("blank.pdf");
        blankDoc.setStoragePath("patients/test-user/blank.pdf");

        DocumentAnalysis blankAnalysis = new DocumentAnalysis();
        blankAnalysis.setId(UUID.randomUUID());
        blankAnalysis.setDocument(blankDoc);
        blankAnalysis.setClinicalSummary("Tài liệu y tế chưa ghi nhận kết quả đo lường cụ thể.");
        blankAnalysis.setPlainLanguageExplanation("Phiếu xét nghiệm của bạn chưa có kết quả đo lường.");
        blankAnalysis.setRecommendedSpecialtySlug(null); // null specialty!
        blankAnalysis.setRecommendedSpecialtyName("Chưa xác định (Cần bổ sung kết quả)");
        blankAnalysis.setAbnormalIndicatorsJson("[]");
        blankAnalysis.setSuggestedQuestionsJson("[]");

        when(medicalDocumentRepository.findFirstByUserIdAndFileHashOrderByCreatedAtDesc(eq(testUser.getId()), anyString()))
                .thenReturn(Optional.of(blankDoc));
        when(documentAnalysisRepository.findByDocumentId(existingDocId))
                .thenReturn(Optional.of(blankAnalysis));

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertTrue(response.isCachedResult());
        assertNull(response.getRecommendedSpecialtySlug());
        // Verify ZERO fake doctor recommendations on cached blank document!
        assertNotNull(response.getMatchedDoctors());
        assertTrue(response.getMatchedDoctors().isEmpty(), "Matched doctors must be empty on cached blank document");
        assertNotNull(response.getDoctorRecommendationReason());
        assertTrue(response.getDoctorRecommendationReason().contains("Không đủ cơ sở lâm sàng"),
                "Doctor recommendation reason must explain insufficient clinical evidence");
    }

    @Test
    @DisplayName("Should preserve clinical fungal tests, wet mounts, and 24-hour urine/glucose indicators")
    void testParseIndicators_PreservesFungalTestsAndWetMountAnd24HourTests() {
        String labText = """
                BỆNH VIỆN BẠCH MAI - KHOA VI SINH & SINH HÓA
                Họ và tên: Nguyễn Văn E - Tuổi: 35 - Giới tính: Nam
                Ngày lấy mẫu: 15/09/2026 - Giờ: 08:30
                
                Soi tươi tìm nấm: 2.0 CFU/ml (Tham chiếu: 0.0 - 0.0) -> TĂNG
                Nấm men: 10.5 CFU/ml (Tham chiếu: 0.0 - 0.0) -> TĂNG CAO
                Protein niệu 24 giờ: 0.85 g/24h (Tham chiếu: 0.0 - 0.15) -> TĂNG CAO
                Glucose 2 giờ: 11.2 mmol/L (Tham chiếu: 3.9 - 7.8) -> TĂNG CAO
                """;

        List<com.mediassist.dto.AbnormalIndicatorDto> indicators = analysisService.parseIndicators(labText, "test_microbiology.pdf");

        assertNotNull(indicators);
        assertFalse(indicators.isEmpty(), "Indicators must not be empty");

        boolean hasSoiTuoi = indicators.stream().anyMatch(i -> i.getName().toLowerCase().contains("soi") || i.getName().toLowerCase().contains("tươi"));
        boolean hasNamMen = indicators.stream().anyMatch(i -> i.getName().toLowerCase().contains("nấm") || i.getName().toLowerCase().contains("nam"));
        boolean hasProtein24h = indicators.stream().anyMatch(i -> i.getName().toLowerCase().contains("protein") || i.getName().toLowerCase().contains("24"));
        boolean hasGlucose2h = indicators.stream().anyMatch(i -> i.getName().toLowerCase().contains("glucose"));

        assertTrue(hasSoiTuoi, "Wet mount / fungal indicator must be preserved");
        assertTrue(hasNamMen, "Fungal indicator (Nấm men) must not be suppressed by 'nam' blacklist");
        assertTrue(hasProtein24h, "24-hour urine protein test must not be suppressed by 'gio' blacklist");
        assertTrue(hasGlucose2h, "2-hour glucose test must not be suppressed by 'gio' blacklist");
    }

    @Test
    @DisplayName("Should re-order matchedDoctors in analyzeDocument when AI explicitly selects specific candidate")
    void testAnalyzeDocument_ReordersMatchedDoctorsWhenAiSelectsSpecificCandidate() {
        String docText = """
                BỆNH VIỆN BẠCH MAI
                Glucose huyet doi: 9.6 mmol/L (Tham chiếu: 3.9 - 6.4) -> TĂNG CAO
                HbA1c: 8.7 % (Tham chiếu: 4.0 - 6.0) -> TĂNG CAO
                """;
        MockMultipartFile file = new MockMultipartFile("file", "xet_nghiem.pdf", "application/pdf", docText.getBytes());

        UUID docAId = UUID.randomUUID();
        DoctorMatchDto docA = new DoctorMatchDto(
                docAId, "BS. A", "Nội tiết", "CCHN-01", 10, new BigDecimal("300000"), 0.95, List.of("Endocrinology")
        );

        UUID docBId = UUID.randomUUID();
        DoctorMatchDto docB = new DoctorMatchDto(
                docBId, "TS. BS. B", "Đái tháo đường", "CCHN-02", 18, new BigDecimal("450000"), 0.90, List.of("Endocrinology")
        );

        com.mediassist.ai.ClinicalAiResult mockResult = new com.mediassist.ai.ClinicalAiResult();
        mockResult.setModelUsed("google/gemini-2.0-flash-exp:free (OpenRouter)");
        mockResult.setRecommendedSpecialtySlug("endocrinology");
        mockResult.setRecommendedSpecialtyName("Endocrinology & Diabetes");
        mockResult.setClinicalSummary("Bệnh nhân có tăng đường huyết mạn tính.");
        mockResult.setPlainLanguageExplanation("Đường huyết của bạn cao.");
        // AI explicitly recommends Doctor B
        mockResult.setRecommendedDoctorId(docBId);
        mockResult.setDoctorRecommendationReason("Bác sĩ B chuyên sâu về đái tháo đường type 2");

        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(docText);
        when(clinicalRagService.performDocumentRagAnalysis(any(), any(), any())).thenReturn(mockResult);
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(new java.util.ArrayList<>(List.of(docA, docB)));

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertNotNull(response.getMatchedDoctors());
        assertEquals(2, response.getMatchedDoctors().size());
        // Verify Doc B was promoted to index 0!
        assertEquals(docBId, response.getMatchedDoctors().get(0).getDoctorId());
        assertTrue(response.getMatchedDoctors().get(0).isAiRecommended());
        assertEquals(docAId, response.getMatchedDoctors().get(1).getDoctorId());
        assertFalse(response.getMatchedDoctors().get(1).isAiRecommended());
    }

    @Test
    @DisplayName("Should analyze multiple documents (PDF + Image) simultaneously in batch mode")
    void testAnalyzeDocuments_MultiFileBatchSimultaneousUpload() {
        byte[] pdfMagic = new byte[]{'%', 'P', 'D', 'F', '-', '1', '.', '4', '\n'};
        String pdfContent = "BỆNH VIỆN BẠCH MAI\nGlucose huyet doi: 8.5 mmol/L (Tham chiếu: 3.9 - 6.4) -> TĂNG CAO";
        byte[] pdfBytes = new byte[pdfMagic.length + pdfContent.getBytes().length];
        System.arraycopy(pdfMagic, 0, pdfBytes, 0, pdfMagic.length);
        System.arraycopy(pdfContent.getBytes(), 0, pdfBytes, pdfMagic.length, pdfContent.getBytes().length);

        // JPEG Magic bytes 0xFF 0xD8 0xFF
        byte[] jpegMagic = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F', 0, 1};
        String ocrContent = "PHÒNG XÉT NGHIỆM ĐA KHOA\nCreatinine: 145 umol/L (Tham chiếu: 62 - 106) -> TĂNG CAO";
        byte[] jpegBytes = new byte[jpegMagic.length + ocrContent.getBytes().length];
        System.arraycopy(jpegMagic, 0, jpegBytes, 0, jpegMagic.length);
        System.arraycopy(ocrContent.getBytes(), 0, jpegBytes, jpegMagic.length, ocrContent.getBytes().length);

        MockMultipartFile file1 = new MockMultipartFile("files", "blood_test.pdf", "application/pdf", pdfBytes);
        MockMultipartFile file2 = new MockMultipartFile("files", "kidney_scan.jpg", "image/jpeg", jpegBytes);

        com.mediassist.ai.ClinicalAiResult mockResult = new com.mediassist.ai.ClinicalAiResult();
        mockResult.setModelUsed("google/gemini-2.0-flash-exp:free (OpenRouter)");
        mockResult.setRecommendedSpecialtySlug("endocrinology");
        mockResult.setRecommendedSpecialtyName("Endocrinology & Diabetes");
        mockResult.setClinicalSummary("Bệnh nhân có tăng đường huyết và tăng Creatinine máu.");
        mockResult.setPlainLanguageExplanation("Chỉ số đường huyết và chức năng thận của bạn bất thường.");

        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(pdfContent);
        when(clinicalRagService.canProcessVision()).thenReturn(true);
        when(clinicalRagService.extractTextWithVision(any(byte[].class), anyString(), anyString())).thenReturn(ocrContent);
        when(clinicalRagService.performDocumentRagAnalysis(any(), any(), any())).thenReturn(mockResult);

        DocumentAnalysisResponse response = analysisService.analyzeDocuments(List.of(file1, file2), "patient@mediassist.local");

        assertNotNull(response);
        assertEquals(2, response.getFilesCount());
        assertNotNull(response.getFileNames());
        assertEquals(2, response.getFileNames().size());
        assertTrue(response.getFileNames().contains("blood_test.pdf"));
        assertTrue(response.getFileNames().contains("kidney_scan.jpg"));
        // Deducted exactly 1 quota for the entire multi-file batch
        assertEquals(0, testUser.getScanQuota());
    }

    @Test
    @DisplayName("Should truncate synthesized filename under 250 chars to avoid VARCHAR(255) database exception")
    void testAnalyzeDocuments_LongFilenamesTruncatedUnderVarchar255() {
        testUser.setScanQuota(1);

        byte[] pdfMagic = new byte[]{'%', 'P', 'D', 'F', '-'};
        String pdfContent = "HỒ SƠ BỆNH ÁN CHI TIẾT - PHIẾU XÉT NGHIỆM TỔNG QUÁT\nGlucose: 10.5 mmol/L";
        byte[] pdfBytes = new byte[pdfMagic.length + pdfContent.getBytes().length];
        System.arraycopy(pdfMagic, 0, pdfBytes, 0, pdfMagic.length);
        System.arraycopy(pdfContent.getBytes(), 0, pdfBytes, pdfMagic.length, pdfContent.getBytes().length);

        String longName1 = "Bao_cao_ket_qua_xet_nghiem_tong_quat_benh_vien_da_khoa_trung_uong_can_tho_ngay_15_09_2026_khoa_hoa_sinh_lam_sang_bac_si_le_van_tam.pdf";
        String longName2 = "Phieu_chup_x_quang_ky_thuat_so_tim_phoi_thang_chuan_doan_hinh_anh_benh_vien_cho_ray_thanh_pho_ho_chi_minh_20260915_001239.pdf";
        String longName3 = "Giay_ra_vien_va_don_thuoc_dien_tu_dieu_tri_ngoai_tru_benh_vien_dai_hoc_y_duoc_thanh_pho_ho_chi_minh_co_so_1_khoa_kham_benh.pdf";

        MockMultipartFile f1 = new MockMultipartFile("files", longName1, "application/pdf", pdfBytes);
        MockMultipartFile f2 = new MockMultipartFile("files", longName2, "application/pdf", pdfBytes);
        MockMultipartFile f3 = new MockMultipartFile("files", longName3, "application/pdf", pdfBytes);

        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(pdfContent);
        com.mediassist.ai.ClinicalAiResult mockResult = new com.mediassist.ai.ClinicalAiResult();
        mockResult.setModelUsed("mock-model");
        mockResult.setClinicalSummary("Summary");
        when(clinicalRagService.performDocumentRagAnalysis(any(), any(), any())).thenReturn(mockResult);

        DocumentAnalysisResponse response = analysisService.analyzeDocuments(List.of(f1, f2, f3), "patient@mediassist.local");

        assertNotNull(response);
        assertEquals(3, response.getFilesCount());
        // Verify document saved has fileName <= 250 characters
        verify(medicalDocumentRepository).save(argThat(doc -> doc.getFileName() != null && doc.getFileName().length() <= 250 && doc.getFileName().endsWith("...")));
    }

    @Test
    @DisplayName("Should detect multi-patient batch and segregate individual clinical analysis and matched doctors")
    void testAnalyzeDocuments_MultiPatient_SegregatesIndividually() {
        testUser.setScanQuota(1);

        byte[] pdfMagic = new byte[]{'%', 'P', 'D', 'F', '-'};
        String p1Content = "BỆNH VIỆN BẠCH MAI\nBỆNH NHÂN: NGUYỄN VĂN BÌNH\nTuổi: 52\nGiới tính: Nam\nGlucose: 14.5 mmol/L";
        String p2Content = "BỆNH VIỆN CHỢ RẪY\nBỆNH NHÂN: HOÀNG THU TRANG\nTuổi: 29\nGiới tính: Nữ\nAST: 85 U/L";

        byte[] b1 = new byte[pdfMagic.length + p1Content.getBytes().length];
        System.arraycopy(pdfMagic, 0, b1, 0, pdfMagic.length);
        System.arraycopy(p1Content.getBytes(), 0, b1, pdfMagic.length, p1Content.getBytes().length);

        byte[] b2 = new byte[pdfMagic.length + p2Content.getBytes().length];
        System.arraycopy(pdfMagic, 0, b2, 0, pdfMagic.length);
        System.arraycopy(p2Content.getBytes(), 0, b2, pdfMagic.length, p2Content.getBytes().length);

        MockMultipartFile f1 = new MockMultipartFile("files", "nguyen_van_binh_blood.pdf", "application/pdf", b1);
        MockMultipartFile f2 = new MockMultipartFile("files", "hoang_thu_trang_liver.pdf", "application/pdf", b2);

        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenAnswer(inv -> {
            byte[] arg = inv.getArgument(0);
            String str = new String(arg, java.nio.charset.StandardCharsets.UTF_8);
            if (str.contains("HOÀNG THU TRANG")) {
                return p2Content;
            }
            return p1Content;
        });

        com.mediassist.ai.ClinicalAiResult res1 = new com.mediassist.ai.ClinicalAiResult();
        res1.setModelUsed("gemini-flash");
        res1.setClinicalSummary("Bệnh nhân Bình có đường huyết tăng cao");
        res1.setRecommendedSpecialtySlug("endocrinology");
        res1.setRecommendedSpecialtyName("Nội tiết - Đái tháo đường");

        com.mediassist.ai.ClinicalAiResult res2 = new com.mediassist.ai.ClinicalAiResult();
        res2.setModelUsed("gemini-flash");
        res2.setClinicalSummary("Bệnh nhân Trang có men gan tăng cao");
        res2.setRecommendedSpecialtySlug("gastroenterology");
        res2.setRecommendedSpecialtyName("Tiêu hóa - Gan mật");

        when(clinicalRagService.performDocumentRagAnalysis(anyString(), eq("nguyen_van_binh_blood.pdf"), any()))
                .thenReturn(res1);
        when(clinicalRagService.performDocumentRagAnalysis(anyString(), eq("hoang_thu_trang_liver.pdf"), any()))
                .thenReturn(res2);

        DoctorMatchDto docEndo = new DoctorMatchDto();
        docEndo.setDoctorId(UUID.randomUUID());
        docEndo.setFullName("BS CKII Lê Văn Nội Tiết");

        DoctorMatchDto docGastro = new DoctorMatchDto();
        docGastro.setDoctorId(UUID.randomUUID());
        docGastro.setFullName("BS CKI Trần Thị Tiêu Hóa");

        lenient().when(doctorSemanticSearchService.searchDoctors(anyString(), anyInt()))
                .thenAnswer(inv -> {
                    String q = inv.getArgument(0);
                    if (q.contains("endocrinology") || q.contains("Glucose") || q.contains("BÌNH")) {
                        return List.of(docEndo);
                    }
                    return List.of(docGastro);
                });

        DocumentAnalysisResponse resp = analysisService.analyzeDocuments(List.of(f1, f2), "patient@mediassist.local");

        assertNotNull(resp);
        assertTrue(resp.isMultiPatientDetected());
        assertEquals(2, resp.getFilesCount());
        assertNotNull(resp.getPatientAnalyses());
        assertEquals(2, resp.getPatientAnalyses().size());

        var pAnalysis1 = resp.getPatientAnalyses().get(0);
        assertEquals("nguyen_van_binh_blood.pdf", pAnalysis1.getSourceFileName());
        assertTrue(pAnalysis1.getPatientName().toUpperCase().contains("NGUYỄN VĂN BÌNH"));
        assertEquals("Nội tiết - Đái tháo đường", pAnalysis1.getRecommendedSpecialtyName());

        var pAnalysis2 = resp.getPatientAnalyses().get(1);
        assertEquals("hoang_thu_trang_liver.pdf", pAnalysis2.getSourceFileName());
        assertTrue(pAnalysis2.getPatientName().toUpperCase().contains("HOÀNG THU TRANG"));
        assertEquals("Tiêu hóa - Gan mật", pAnalysis2.getRecommendedSpecialtyName());

        assertEquals(0, testUser.getScanQuota());
    }

    @Test
    @DisplayName("Should not trigger multi-patient segregation when all files belong to same patient")
    void testAnalyzeDocuments_SamePatientMultiFiles_Consolidates() {
        testUser.setScanQuota(1);

        byte[] pdfMagic = new byte[]{'%', 'P', 'D', 'F', '-'};
        String p1Content = "BỆNH VIỆN BẠCH MAI\nBỆNH NHÂN: NGUYỄN VĂN BÌNH\nTuổi: 52\nGiới tính: Nam\nGlucose: 14.5 mmol/L";
        String p2Content = "BỆNH VIỆN BẠCH MAI\nBỆNH NHÂN: NGUYỄN VĂN BÌNH\nTuổi: 52\nGiới tính: Nam\nHbA1c: 8.5 %";

        byte[] b1 = new byte[pdfMagic.length + p1Content.getBytes().length];
        System.arraycopy(pdfMagic, 0, b1, 0, pdfMagic.length);
        System.arraycopy(p1Content.getBytes(), 0, b1, pdfMagic.length, p1Content.getBytes().length);

        byte[] b2 = new byte[pdfMagic.length + p2Content.getBytes().length];
        System.arraycopy(pdfMagic, 0, b2, 0, pdfMagic.length);
        System.arraycopy(p2Content.getBytes(), 0, b2, pdfMagic.length, p2Content.getBytes().length);

        MockMultipartFile f1 = new MockMultipartFile("files", "page1.pdf", "application/pdf", b1);
        MockMultipartFile f2 = new MockMultipartFile("files", "page2.pdf", "application/pdf", b2);

        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(p1Content);

        com.mediassist.ai.ClinicalAiResult mockResult = new com.mediassist.ai.ClinicalAiResult();
        mockResult.setModelUsed("mock-model");
        mockResult.setClinicalSummary("Bệnh nhân Bình đái tháo đường");
        when(clinicalRagService.performDocumentRagAnalysis(any(), any(), any())).thenReturn(mockResult);

        DocumentAnalysisResponse resp = analysisService.analyzeDocuments(List.of(f1, f2), "patient@mediassist.local");

        assertNotNull(resp);
        assertFalse(resp.isMultiPatientDetected());
        assertEquals(2, resp.getFilesCount());
        assertEquals(0, testUser.getScanQuota());
    }

    @Test
    @DisplayName("Should retrieve full analysis data for a document successfully")
    void testGetDocumentAnalysis_Success() {
        UUID docId = UUID.randomUUID();
        MedicalDocument doc = new MedicalDocument();
        doc.setId(docId);
        doc.setFileName("xet_nghiem_mau.pdf");
        doc.setFileSizeBytes(102400);
        doc.setContentType("application/pdf");
        doc.setStoragePath("patients/test-user/doc.pdf");

        DocumentAnalysis da = new DocumentAnalysis();
        da.setId(UUID.randomUUID());
        da.setDocument(doc);
        da.setClinicalSummary("Bệnh nhân có tăng đường huyết cần theo dõi nội tiết");
        da.setPlainLanguageExplanation("Chỉ số đường trong máu của bạn cao hơn bình thường");
        da.setRecommendedSpecialtySlug("endocrinology");
        da.setRecommendedSpecialtyName("Nội Tiết - Đái Tháo Đường");
        da.setAbnormalIndicatorsJson("[{\"name\":\"Glucose\",\"value\":\"12.4\",\"unit\":\"mmol/L\",\"referenceRange\":\"3.9 - 6.4\",\"status\":\"HIGH\",\"clinicalSignificance\":\"Tăng đường huyết\"}]");
        da.setSuggestedQuestionsJson("[\"Tôi có cần dùng thuốc hạ đường huyết không?\"]");
        da.setMetadataJson("{\"hospitalName\":\"BV Chợ Rẫy\",\"orderingDoctor\":\"BS. Tuấn\"}");

        when(medicalDocumentRepository.findById(docId)).thenReturn(Optional.of(doc));
        when(documentAnalysisRepository.findByDocumentId(docId)).thenReturn(Optional.of(da));

        DocumentAnalysisResponse response = analysisService.getDocumentAnalysis(docId);

        assertNotNull(response);
        assertEquals(docId, response.getDocumentId());
        assertEquals("xet_nghiem_mau.pdf", response.getFileName());
        assertEquals("Bệnh nhân có tăng đường huyết cần theo dõi nội tiết", response.getClinicalSummary());
        assertEquals("BV Chợ Rẫy", response.getHospitalName());
        assertEquals("BS. Tuấn", response.getOrderingDoctor());
        assertNotNull(response.getIndicators());
        assertEquals(1, response.getIndicators().size());
        assertEquals("Glucose", response.getIndicators().get(0).getName());
        assertEquals("HIGH", response.getIndicators().get(0).getStatus());
    }

    @Test
    @DisplayName("purchaseQuota: benh nhan chua xac thuc email bi chan, quota/VIP khong doi")
    void purchaseQuota_UnverifiedPatient_Blocked() {
        testUser.setRole(com.mediassist.model.entity.Role.PATIENT);
        testUser.setEmailVerified(false);

        com.mediassist.common.AppException ex = assertThrows(com.mediassist.common.AppException.class,
                () -> analysisService.purchaseQuota("patient@mediassist.local",
                        new com.mediassist.dto.PurchaseQuotaRequest("VIP_MONTHLY", "STRIPE")));

        assertEquals("EMAIL_NOT_VERIFIED", ex.getCode());
        assertEquals("FREE", testUser.getSubscriptionTier());
        assertNull(testUser.getVipValidUntil());
    }

    @Test
    @DisplayName("purchaseQuota: benh nhan da xac thuc email van mua goi binh thuong")
    void purchaseQuota_VerifiedPatient_Allowed() {
        testUser.setRole(com.mediassist.model.entity.Role.PATIENT);
        testUser.markEmailVerified(java.time.LocalDateTime.now());
        lenient().when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        analysisService.purchaseQuota("patient@mediassist.local",
                new com.mediassist.dto.PurchaseQuotaRequest("VIP_MONTHLY", "STRIPE"));

        assertEquals("VIP_MONTHLY", testUser.getSubscriptionTier());
        assertNotNull(testUser.getVipValidUntil());
    }

    @Test
    @DisplayName("analyzeDocument: su dung Strict Vector-RAG 5-arg khi ClinicalKnowledgeRagService tra ve chunks")
    void analyzeDocument_WithClinicalKnowledgeRag_UsesStrictVectorRag() {
        String mockReport = """
                PHIẾU XÉT NGHIỆM ĐƯỜNG HUYẾT - BỆNH VIỆN BẠCH MAI
                Glucose: 11.4 mmol/L (Bình thường: 3.9 - 5.6)
                HbA1c: 8.2 % (Bình thường: 4.0 - 5.6)
                """;
        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(mockReport);
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(List.of());

        com.mediassist.service.ClinicalKnowledgeRagService kbService = mock(com.mediassist.service.ClinicalKnowledgeRagService.class);
        com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto loincChunk = new com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto(
                UUID.randomUUID(), "LOINC:2345-7", "LOINC_LAB", "2345-7",
                "Glucose huyết tương lúc đói", "endocrinology", "Nội Tiết & Đái Tháo Đường",
                "URGENT", "Ngưỡng chuẩn BYT QĐ 3280: 3.9 - 5.6 mmol/L", "LOINC v2.76 & Quyết định 3280/QĐ-BYT Bộ Y Tế",
                true, 0.93
        );
        when(kbService.retrieveRelevantKnowledge(anyString(), eq(4))).thenReturn(List.of(loincChunk));
        analysisService.setClinicalKnowledgeRagService(kbService);

        com.mediassist.ai.ClinicalAiResult strictDocResult = new com.mediassist.ai.ClinicalAiResult();
        strictDocResult.setModelUsed("gemini-2.5-flash");
        strictDocResult.setRecommendedSpecialtySlug("endocrinology");
        strictDocResult.setRecommendedSpecialtyName("Endocrinology & Diabetes (Nội Tiết & Đái Tháo Đường)");
        strictDocResult.setClinicalSummary("Tăng đường huyết và HbA1c vượt ngưỡng chuẩn BYT.");
        when(clinicalRagService.performDocumentRagAnalysis(anyString(), anyString(), anyList(), anyList(), anyList()))
                .thenReturn(strictDocResult);

        MockMultipartFile file = new MockMultipartFile(
                "file", "Glucose_HbA1c.pdf", "application/pdf", mockReport.getBytes()
        );

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertEquals("endocrinology", response.getRecommendedSpecialtySlug());
        verify(kbService).retrieveRelevantKnowledge(anyString(), eq(4));
        verify(clinicalRagService).performDocumentRagAnalysis(
                anyString(), eq("Glucose_HbA1c.pdf"), anyList(), anyList(), eq(List.of(loincChunk))
        );
    }

    @Test
    @DisplayName("analyzeDocument: van giu 5-arg LOINC/BYT grounding ngay ca khi kho vector tra ve rong")
    void analyzeDocument_WithEmptyKnowledgeChunks_StillPreservesBytLoincFiveArgCall() {
        String mockReport = """
                PHIẾU XÉT NGHIỆM HÓA SINH
                Glucose: 11.4 mmol/L (Bình thường: 3.9 - 5.6)
                HbA1c: 8.2 % (Bình thường: 4.0 - 5.6)
                """;
        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(mockReport);
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(List.of());

        com.mediassist.service.ClinicalKnowledgeRagService kbService = mock(com.mediassist.service.ClinicalKnowledgeRagService.class);
        when(kbService.retrieveRelevantKnowledge(anyString(), eq(4))).thenReturn(List.of());
        analysisService.setClinicalKnowledgeRagService(kbService);

        com.mediassist.ai.ClinicalAiResult aiResult = new com.mediassist.ai.ClinicalAiResult();
        aiResult.setModelUsed("gemini-2.5-flash");
        aiResult.setRecommendedSpecialtySlug("endocrinology");
        aiResult.setRecommendedSpecialtyName("Endocrinology & Diabetes (Nội Tiết & Đái Tháo Đường)");
        aiResult.setClinicalSummary("Đường huyết lúc đói và HbA1c vượt ngưỡng chuẩn.");
        when(clinicalRagService.performDocumentRagAnalysis(anyString(), anyString(), anyList(), anyList(), anyList()))
                .thenReturn(aiResult);

        MockMultipartFile file = new MockMultipartFile(
                "file", "Empty_KB_Still_LOINC.pdf", "application/pdf", mockReport.getBytes()
        );

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertEquals("endocrinology", response.getRecommendedSpecialtySlug());
        verify(clinicalRagService).performDocumentRagAnalysis(
                anyString(),
                eq("Empty_KB_Still_LOINC.pdf"),
                anyList(),
                argThat(list -> list != null && !list.isEmpty()),
                eq(List.of())
        );
    }

    @Test
    @DisplayName("analyzeDocument: Zero-Prescription Guardrail loai bo thuoc/lieu luong khoi narrative nhung giu nguyen chi so va don vi xet nghiem")
    void analyzeDocument_ZeroPrescriptionGuardrailSanitizesSummaryAndQuestionsButPreservesLabUnits() {
        String mockReport = """
                PHIẾU XÉT NGHIỆM SINH HÓA MÁU
                Glucose: 10.5 mmol/L (Tham chiếu: 3.9 - 5.6)
                Men gan ALT (GPT): 92 U/L (Tham chiếu: 0 - 41)
                """;
        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(mockReport);

        DoctorMatchDto doc = new DoctorMatchDto(
                UUID.randomUUID(), "BS.CKII Lê Thị An", "Chuyên khoa Nội tiết",
                "002345/BYT-CCHN", 14, new BigDecimal("350000"), 0.94,
                List.of("Endocrinology")
        );
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(List.of(doc));

        com.mediassist.ai.ClinicalAiResult unsafeAiResult = new com.mediassist.ai.ClinicalAiResult();
        unsafeAiResult.setModelUsed("gemini-2.5-flash");
        unsafeAiResult.setRecommendedSpecialtySlug("endocrinology");
        unsafeAiResult.setClinicalSummary("Bệnh nhân có chỉ số đường huyết lúc đói 10.5 mmol/L tăng cao vượt ngưỡng chuẩn Bộ Y Tế. Hãy uống Metformin 500mg mỗi ngày và kháng sinh Augmentin.");
        unsafeAiResult.setPlainLanguageExplanation("Chỉ số Glucose của bạn đang tăng. Bạn nên mua thuốc Panadol để uống kèm.");
        unsafeAiResult.setDoctorRecommendationReason("Đề xuất BS Lê Thị An để theo dõi đường huyết. Bác sĩ sẽ cho bạn uống Paracetamol 500mg ngay.");
        unsafeAiResult.setSuggestedQuestions(List.of(
                "Kết quả Glucose 10.5 mmol/L của tôi cần làm thêm xét nghiệm gì?",
                "Tôi có nên mua thuốc Ibuprofen 400mg uống thêm không?"
        ));
        when(clinicalRagService.performDocumentRagAnalysis(any(), any(), any())).thenReturn(unsafeAiResult);

        MockMultipartFile file = new MockMultipartFile(
                "file", "Zero_Rx_Doc.pdf", "application/pdf", mockReport.getBytes()
        );

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertFalse(response.getClinicalSummary().toLowerCase().contains("augmentin"));
        assertFalse(response.getClinicalSummary().toLowerCase().contains("metformin 500mg"));
        assertTrue(response.getClinicalSummary().contains("10.5 mmol/L"));
        assertFalse(response.getPlainLanguageExplanation().toLowerCase().contains("panadol"));
        assertFalse(response.getDoctorRecommendationReason().toLowerCase().contains("paracetamol"));
        assertEquals(1, response.getSuggestedQuestions().size());
        assertTrue(response.getSuggestedQuestions().get(0).contains("10.5 mmol/L"));
        assertTrue(response.getIndicators().stream().anyMatch(i ->
                i.getName().contains("Glucose") && "10.5".equals(i.getValue()) && "mmol/L".equals(i.getUnit())));
    }

    @Test
    @DisplayName("analyzeDocument: khi AI gan co phi y te (isMedicalRelated=false), an danh sach bac si, chuyen khoa va chi so")
    void analyzeDocument_WhenAiFlagsNonMedical_SuppressesDoctorsSpecialtiesAndIndicators() {
        String weirdDoc = """
                PHIẾU THANH TOÁN SIÊU THỊ ABC
                Mặt hàng: Nước ngọt có ga - 25.000 VND
                Cảm ơn quý khách hẹn gặp lại
                """;
        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(weirdDoc);

        com.mediassist.ai.ClinicalAiResult nonMedicalResult = new com.mediassist.ai.ClinicalAiResult();
        nonMedicalResult.setMedicalRelated(false);
        nonMedicalResult.setModelUsed("gemini-2.5-flash");
        nonMedicalResult.setClinicalSummary("Tài liệu không thuộc phạm vi hồ sơ y tế.");
        nonMedicalResult.setPlainLanguageExplanation("Đây là hóa đơn bán hàng thông thường, không phải phiếu xét nghiệm.");
        when(clinicalRagService.performDocumentRagAnalysis(any(), any(), any())).thenReturn(nonMedicalResult);

        MockMultipartFile file = new MockMultipartFile(
                "file", "invoice.pdf", "application/pdf", weirdDoc.getBytes()
        );

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertNull(response.getRecommendedSpecialtySlug());
        assertEquals("Không thuộc phạm vi y tế", response.getRecommendedSpecialtyName());
        assertTrue(response.getIndicators().isEmpty());
        assertTrue(response.getMatchedDoctors().isEmpty());
        assertNull(response.getDoctorRecommendationReason());
    }

    @Test
    @DisplayName("getDocumentAnalysis: tai lai ban scan cu (chua luu recommendedDoctorId) van truy van pgvector de hien thi danh sach bac si phu hop")
    void getDocumentAnalysis_HydratesMatchedDoctorsAndReasonForLegacySavedScan() {
        UUID docId = UUID.randomUUID();
        MedicalDocument doc = new MedicalDocument();
        doc.setId(docId);
        doc.setFileName("Phieu_Xet_Nghiem_Tu_Nguyen.pdf");
        doc.setFileSizeBytes(84512);
        doc.setContentType("application/pdf");
        doc.setStoragePath("patients/test-user/Phieu_Xet_Nghiem_Tu_Nguyen.pdf");

        DocumentAnalysis da = new DocumentAnalysis();
        da.setId(UUID.randomUUID());
        da.setDocument(doc);
        da.setClinicalSummary("Bạch cầu WBC 13.8 G/L và CRP 24.5 mg/L tăng cao gợi ý phản ứng viêm.");
        da.setPlainLanguageExplanation("Chỉ số viêm của bạn đang tăng.");
        da.setRecommendedSpecialtySlug("general-internal-medicine");
        da.setRecommendedSpecialtyName("General Internal Medicine (Nội Tổng Quát)");
        da.setAbnormalIndicatorsJson("[{\"name\":\"Bạch cầu (WBC)\",\"value\":\"13.8\",\"unit\":\"G/L\",\"referenceRange\":\"4.0 - 10.0\",\"status\":\"ELEVATED\",\"clinicalSignificance\":\"Tăng bạch cầu\"}]");
        da.setSuggestedQuestionsJson("[\"Tôi có cần xét nghiệm lại CRP sau 3 ngày không?\"]");
        da.setMetadataJson("{\"hospitalName\":\"Bệnh viện Thống Nhất\",\"patientName\":\"Tự Nguyễn\"}");

        DoctorMatchDto topDoc = new DoctorMatchDto(
                UUID.randomUUID(), "BS. CKII. Nguyễn Minh Khôi", "Chuyên khoa Nội Tổng Quát",
                "004123/BYT-CCHN", 16, new BigDecimal("350000"), 0.91,
                List.of("General Internal Medicine (Nội Tổng Quát)")
        );
        DoctorMatchDto secondDoc = new DoctorMatchDto(
                UUID.randomUUID(), "ThS. BS. Trần Thu Hà", "Nội Tổng Quát & Bệnh lý chuyển hóa",
                "005891/BYT-CCHN", 11, new BigDecimal("300000"), 0.87,
                List.of("General Internal Medicine (Nội Tổng Quát)")
        );

        when(medicalDocumentRepository.findById(docId)).thenReturn(Optional.of(doc));
        when(documentAnalysisRepository.findByDocumentId(docId)).thenReturn(Optional.of(da));
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4)))
                .thenReturn(List.of(topDoc, secondDoc));

        DocumentAnalysisResponse response = analysisService.getDocumentAnalysis(docId);

        assertNotNull(response);
        assertFalse(response.isCachedResult());
        assertNotNull(response.getMatchedDoctors());
        assertEquals(2, response.getMatchedDoctors().size());
        assertEquals("BS. CKII. Nguyễn Minh Khôi", response.getMatchedDoctors().get(0).getFullName());
        assertTrue(response.getMatchedDoctors().get(0).isAiRecommended());
        assertNotNull(response.getDoctorRecommendationReason());
        assertFalse(response.getDoctorRecommendationReason().isBlank());

        org.mockito.ArgumentCaptor<String> queryCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(doctorSemanticSearchService).searchDoctors(queryCaptor.capture(), eq(4));
        assertTrue(queryCaptor.getValue().contains("Nội Tổng Quát"));
        assertTrue(queryCaptor.getValue().contains("Bạch cầu (WBC)"));
    }

    @Test
    @DisplayName("getDocumentAnalysis: giu nguyen thu tu bac si AI da chon (recommendedDoctorId) va ly do luu trong metadataJson")
    void getDocumentAnalysis_PrioritizesSavedRecommendedDoctorIdAndPreservesReason() {
        UUID docId = UUID.randomUUID();
        UUID docAId = UUID.randomUUID();
        UUID docBId = UUID.randomUUID();

        MedicalDocument doc = new MedicalDocument();
        doc.setId(docId);
        doc.setFileName("Mo_Mau_Gan_Nhiem_Mo.pdf");
        doc.setFileSizeBytes(51200);
        doc.setContentType("application/pdf");

        DocumentAnalysis da = new DocumentAnalysis();
        da.setId(UUID.randomUUID());
        da.setDocument(doc);
        da.setClinicalSummary("Cholesterol và Triglyceride tăng.");
        da.setPlainLanguageExplanation("Mỡ máu tăng.");
        da.setRecommendedSpecialtySlug("cardiology");
        da.setRecommendedSpecialtyName("Cardiology (Tim Mạch)");
        da.setAbnormalIndicatorsJson("[{\"name\":\"Cholesterol toàn phần\",\"value\":\"6.8\",\"unit\":\"mmol/L\",\"referenceRange\":\"3.9 - 5.2\",\"status\":\"HIGH\",\"clinicalSignificance\":\"Tăng mỡ máu\"}]");
        da.setSuggestedQuestionsJson("[]");
        da.setMetadataJson(String.format(
                "{\"recommendedDoctorId\":\"%s\",\"doctorRecommendationReason\":\"Ưu tiên BS B vì chuyên sâu rối loạn lipid máu.\",\"modelUsed\":\"gemini-2.5-flash\"}",
                docBId));

        DoctorMatchDto docA = new DoctorMatchDto(docAId, "BS. A", "Tim mạch", "001/BYT", 10, new BigDecimal("300000"), 0.90, List.of("Cardiology"));
        DoctorMatchDto docB = new DoctorMatchDto(docBId, "BS. B", "Tim mạch & Rối loạn chuyển hóa", "002/BYT", 18, new BigDecimal("400000"), 0.89, List.of("Cardiology"));

        when(medicalDocumentRepository.findById(docId)).thenReturn(Optional.of(doc));
        when(documentAnalysisRepository.findByDocumentId(docId)).thenReturn(Optional.of(da));
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(List.of(docA, docB));

        DocumentAnalysisResponse response = analysisService.getDocumentAnalysis(docId);

        assertEquals(2, response.getMatchedDoctors().size());
        assertEquals(docBId, response.getMatchedDoctors().get(0).getDoctorId());
        assertTrue(response.getMatchedDoctors().get(0).isAiRecommended());
        assertEquals("Ưu tiên BS B vì chuyên sâu rối loạn lipid máu.", response.getDoctorRecommendationReason());
        assertEquals("gemini-2.5-flash", response.getModelUsed());
    }

    @Test
    @DisplayName("getDocumentAnalysis: tai lieu trong khong co chuyen khoa van an bac si de dam bao an toan y te")
    void getDocumentAnalysis_WhenSpecialtyMissing_ReturnsEmptyDoctorsWithoutSearch() {
        UUID docId = UUID.randomUUID();
        MedicalDocument doc = new MedicalDocument();
        doc.setId(docId);
        doc.setFileName("blank_form.pdf");

        DocumentAnalysis da = new DocumentAnalysis();
        da.setId(UUID.randomUUID());
        da.setDocument(doc);
        da.setClinicalSummary("Phiếu chỉ định trắng.");
        da.setPlainLanguageExplanation("Không có chỉ số.");
        da.setRecommendedSpecialtySlug(null);
        da.setRecommendedSpecialtyName("Chưa xác định (Cần bổ sung kết quả)");
        da.setAbnormalIndicatorsJson("[]");
        da.setSuggestedQuestionsJson("[]");

        when(medicalDocumentRepository.findById(docId)).thenReturn(Optional.of(doc));
        when(documentAnalysisRepository.findByDocumentId(docId)).thenReturn(Optional.of(da));

        DocumentAnalysisResponse response = analysisService.getDocumentAnalysis(docId);

        assertNotNull(response.getMatchedDoctors());
        assertTrue(response.getMatchedDoctors().isEmpty());
        assertTrue(response.getDoctorRecommendationReason().contains("Không đủ cơ sở lâm sàng"));
        verify(doctorSemanticSearchService, never()).searchDoctors(anyString(), anyInt());
    }

    @Test
    @DisplayName("getDocumentAnalysis: phuc hoi danh sach ho so da benh nhan va danh sach bac si tong hop tu metadataJson")
    void getDocumentAnalysis_WhenMultiPatient_RestoresPatientAnalysesAndDoctors() throws Exception {
        UUID docId = UUID.randomUUID();
        UUID doc1Id = UUID.randomUUID();
        UUID doc2Id = UUID.randomUUID();

        MedicalDocument doc = new MedicalDocument();
        doc.setId(docId);
        doc.setFileName("Bo_Ho_So_2_Nguoi.pdf");

        com.mediassist.dto.DocumentPatientAnalysisDto p1 = new com.mediassist.dto.DocumentPatientAnalysisDto();
        p1.setSourceFileName("bn1.pdf");
        p1.setPatientName("Bệnh nhân A");
        p1.setRecommendedSpecialtySlug("endocrinology");
        p1.setRecommendedSpecialtyName("Nội Tiết");
        p1.setMatchedDoctors(List.of(new DoctorMatchDto(doc1Id, "BS. Nội Tiết", "Bio", "111/BYT", 12, new BigDecimal("350000"), 0.92, List.of("Endocrinology"))));

        com.mediassist.dto.DocumentPatientAnalysisDto p2 = new com.mediassist.dto.DocumentPatientAnalysisDto();
        p2.setSourceFileName("bn2.pdf");
        p2.setPatientName("Bệnh nhân B");
        p2.setRecommendedSpecialtySlug("gastroenterology");
        p2.setRecommendedSpecialtyName("Tiêu Hóa");
        p2.setMatchedDoctors(List.of(new DoctorMatchDto(doc2Id, "BS. Tiêu Hóa", "Bio", "222/BYT", 14, new BigDecimal("350000"), 0.90, List.of("Gastroenterology"))));

        String metadataJson = objectMapper.writeValueAsString(java.util.Map.of(
                "multiPatientDetected", "true",
                "patientAnalysesJson", objectMapper.writeValueAsString(List.of(p1, p2))
        ));

        DocumentAnalysis da = new DocumentAnalysis();
        da.setId(UUID.randomUUID());
        da.setDocument(doc);
        da.setClinicalSummary("Phát hiện 2 bệnh nhân.");
        da.setPlainLanguageExplanation("Mỗi bệnh nhân một thẻ riêng.");
        da.setRecommendedSpecialtySlug("multi-specialty");
        da.setRecommendedSpecialtyName("Đa Chuyên Khoa (2 người bệnh)");
        da.setAbnormalIndicatorsJson("[]");
        da.setSuggestedQuestionsJson("[]");
        da.setMetadataJson(metadataJson);

        when(medicalDocumentRepository.findById(docId)).thenReturn(Optional.of(doc));
        when(documentAnalysisRepository.findByDocumentId(docId)).thenReturn(Optional.of(da));

        DocumentAnalysisResponse response = analysisService.getDocumentAnalysis(docId);

        assertTrue(response.isMultiPatientDetected());
        assertEquals(2, response.getPatientAnalyses().size());
        assertEquals(2, response.getMatchedDoctors().size());
        assertEquals(doc1Id, response.getMatchedDoctors().get(0).getDoctorId());
        assertEquals(doc2Id, response.getMatchedDoctors().get(1).getDoctorId());
    }

    @Test
    @DisplayName("isPanicIndicator & evaluateAndFlagPanicValues respect Troponin ng/L units and recover stale false panic")
    void testTroponinNgPerLiterUnitNormalization_NoFalseCriticalPanic() {
        assertFalse(MedicalDocumentAnalysisService.isPanicIndicator("Troponin I hs", 12.0, "ng/L"));
        assertTrue(MedicalDocumentAnalysisService.isPanicIndicator("Troponin I hs", 65.0, "ng/L"));
        assertTrue(MedicalDocumentAnalysisService.isPanicIndicator("Troponin T hs", 0.08, "ng/mL"));

        com.mediassist.dto.AbnormalIndicatorDto staleTroponin = new com.mediassist.dto.AbnormalIndicatorDto(
                "Troponin I hs", "12", "ng/L", "< 14", "CRITICAL_PANIC",
                "CẢNH BÁO NGUY KỊCH: Chỉ số Troponin I hs đo được 12 ng/L đạt ngưỡng báo động đỏ đe dọa tính mạng!"
        );

        List<com.mediassist.dto.AbnormalIndicatorDto> recovered = analysisService.evaluateAndFlagPanicValues(List.of(staleTroponin));
        assertEquals("NORMAL", recovered.get(0).getStatus());
        assertFalse(recovered.get(0).getClinicalSignificance().contains("CẢNH BÁO NGUY KỊCH"));
    }

    @Test
    @DisplayName("getDocumentAnalysis keeps Cardiology specialist at #0 over lower-scoring General Internal preferredDoctorId and assigns single aiRecommended")
    void testGetDocumentAnalysis_CardiologySpecialistNotDemotedByLowerScoringGeneralInternalPreferred() {
        UUID docId = UUID.randomUUID();
        UUID cardioId = UUID.randomUUID();
        UUID generalId = UUID.randomUUID();

        MedicalDocument doc = new MedicalDocument();
        doc.setId(docId);
        doc.setFileName("Ho_So_Noi_Khoa.pdf");

        DocumentAnalysis da = new DocumentAnalysis();
        da.setId(UUID.randomUUID());
        da.setDocument(doc);
        da.setClinicalSummary("Đau thắt ngực khi gắng sức.");
        da.setPlainLanguageExplanation("Troponin 12 ng/L an toàn, cần khám Tim mạch.");
        da.setRecommendedSpecialtySlug("cardiology");
        da.setRecommendedSpecialtyName("Cardiology (Tim Mạch)");
        da.setAbnormalIndicatorsJson("[{\"name\":\"Troponin I hs\",\"value\":\"12\",\"unit\":\"ng/L\",\"referenceRange\":\"< 14\",\"status\":\"CRITICAL_PANIC\",\"clinicalSignificance\":\"CẢNH BÁO NGUY KỊCH: giả\"}]");
        da.setSuggestedQuestionsJson("[]");
        da.setMetadataJson(String.format(
                "{\"isCriticalPanic\":\"true\",\"recommendedDoctorId\":\"%s\",\"doctorRecommendationReason\":\"Mặc dù danh sách bác sĩ hiện có chuyên khoa Nội tổng quát, nhưng bác sĩ đa khoa có thể theo dõi.\",\"modelUsed\":\"gemini-3-flash-preview\"}",
                generalId));

        DoctorMatchDto cardioDoc = new DoctorMatchDto(cardioId, "Nguyễn Văn An", "Tim mạch can thiệp", "CCHN-1", 16, new BigDecimal("320000"), 0.86, List.of("Cardiology (Tim mạch)"));
        DoctorMatchDto generalDoc = new DoctorMatchDto(generalId, "Bùi Quang Huy", "Nội tổng quát", "CCHN-2", 11, new BigDecimal("250000"), 0.69, List.of("General Internal Medicine (Nội tổng quát)"));

        when(medicalDocumentRepository.findById(docId)).thenReturn(Optional.of(doc));
        when(documentAnalysisRepository.findByDocumentId(docId)).thenReturn(Optional.of(da));
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(List.of(cardioDoc, generalDoc));

        DocumentAnalysisResponse response = analysisService.getDocumentAnalysis(docId);

        assertFalse(response.isCriticalPanic(), "Troponin 12 ng/L must NOT trigger critical panic banner");
        assertEquals("NORMAL", response.getIndicators().get(0).getStatus());
        assertEquals("URGENT", response.getClinicalUrgencyLevel(), "Symptomatic angina should trigger amber URGENT clinical warning");
        assertNotNull(response.getUrgentClinicalAlertTitle());
        assertNotNull(response.getUrgentClinicalAlertMessage());
        assertEquals(cardioId, response.getMatchedDoctors().get(0).getDoctorId());
        assertTrue(response.getMatchedDoctors().get(0).isAiRecommended());
        assertFalse(response.getMatchedDoctors().get(1).isAiRecommended(), "Only the top doctor should have aiRecommended=true");
        assertFalse(response.getDoctorRecommendationReason().contains("Mặc dù danh sách bác sĩ hiện có chuyên khoa Nội tổng quát"));
    }

    @Test
    @DisplayName("getDocumentAnalysis assigns URGENT for exertional angina + normal Troponin, and ROUTINE when angina is negated")
    void testClinicalUrgencyTier_CardiacUrgentVsNegatedRoutine() {
        UUID urgentDocId = UUID.randomUUID();
        MedicalDocument urgentDoc = new MedicalDocument();
        urgentDoc.setId(urgentDocId);
        urgentDoc.setFileName("Ho_So_Noi_Khoa.pdf");

        DocumentAnalysis urgentAnalysis = new DocumentAnalysis();
        urgentAnalysis.setId(UUID.randomUUID());
        urgentAnalysis.setDocument(urgentDoc);
        urgentAnalysis.setClinicalSummary("Đau thắt ngực khi gắng sức nghi ngờ thiếu máu cơ tim.");
        urgentAnalysis.setPlainLanguageExplanation("Chỉ số men tim Troponin 12 ng/L an toàn, cần bác sĩ Tim mạch theo dõi kỹ.");
        urgentAnalysis.setRecommendedSpecialtySlug("cardiology");
        urgentAnalysis.setRecommendedSpecialtyName("Cardiology (Tim Mạch)");
        urgentAnalysis.setAbnormalIndicatorsJson("[{\"name\":\"Troponin I hs\",\"value\":\"12\",\"unit\":\"ng/L\",\"referenceRange\":\"< 14\",\"status\":\"NORMAL\"}]");
        urgentAnalysis.setSuggestedQuestionsJson("[]");

        when(medicalDocumentRepository.findById(urgentDocId)).thenReturn(Optional.of(urgentDoc));
        when(documentAnalysisRepository.findByDocumentId(urgentDocId)).thenReturn(Optional.of(urgentAnalysis));

        DocumentAnalysisResponse urgentResp = analysisService.getDocumentAnalysis(urgentDocId);
        assertFalse(urgentResp.isCriticalPanic());
        assertEquals("URGENT", urgentResp.getClinicalUrgencyLevel());
        assertTrue(urgentResp.getUrgentClinicalAlertTitle().contains("TIM MẠCH"));

        UUID routineDocId = UUID.randomUUID();
        MedicalDocument routineDoc = new MedicalDocument();
        routineDoc.setId(routineDocId);
        routineDoc.setFileName("Kham_Dinh_Ky.pdf");

        DocumentAnalysis routineAnalysis = new DocumentAnalysis();
        routineAnalysis.setId(UUID.randomUUID());
        routineAnalysis.setDocument(routineDoc);
        routineAnalysis.setClinicalSummary("Khám tổng quát định kỳ.");
        routineAnalysis.setPlainLanguageExplanation("Không đau thắt ngực, loại trừ thiếu máu cơ tim. Mọi chỉ số bình thường.");
        routineAnalysis.setRecommendedSpecialtySlug("general-internal-medicine");
        routineAnalysis.setRecommendedSpecialtyName("Nội Tổng Quát");
        routineAnalysis.setAbnormalIndicatorsJson("[{\"name\":\"Troponin I hs\",\"value\":\"8\",\"unit\":\"ng/L\",\"referenceRange\":\"< 14\",\"status\":\"NORMAL\"}]");
        routineAnalysis.setSuggestedQuestionsJson("[]");

        when(medicalDocumentRepository.findById(routineDocId)).thenReturn(Optional.of(routineDoc));
        when(documentAnalysisRepository.findByDocumentId(routineDocId)).thenReturn(Optional.of(routineAnalysis));

        DocumentAnalysisResponse routineResp = analysisService.getDocumentAnalysis(routineDocId);
        assertFalse(routineResp.isCriticalPanic());
        assertEquals("ROUTINE", routineResp.getClinicalUrgencyLevel());
        assertNull(routineResp.getUrgentClinicalAlertTitle());
    }

    @Test
    @DisplayName("Offline fallback routes 30-indicator Liver abnormality panel to gastroenterology even when WBC is normal, and avoids false missing-basis reason")
    void testOfflineFallback_LiverAbnormalPanelWithNormalWbc_RoutesToGastroenterology() {
        com.mediassist.service.ClinicalOntologyService realOntology = new com.mediassist.service.ClinicalOntologyService(objectMapper);
        realOntology.initOntologies();
        MedicalDocumentAnalysisService serviceWithOntology = new MedicalDocumentAnalysisService(
                pdfExtractionService, doctorSemanticSearchService, medicalDocumentRepository,
                documentAnalysisRepository, userRepository, objectMapper, medicalDocumentValidator,
                storageService, clinicalRagService, rateLimiterService, realOntology
        );

        List<com.mediassist.dto.AbnormalIndicatorDto> panel = List.of(
                new com.mediassist.dto.AbnormalIndicatorDto("Bach cau (WBC) [6690-2]", "6.8", "G/L", "4.0 - 10.0", "NORMAL", "Bình thường"),
                new com.mediassist.dto.AbnormalIndicatorDto("Neutrophil (NEU%) [770-8]", "58.2", "%", "40.0 - 70.0", "NORMAL", "Bình thường"),
                new com.mediassist.dto.AbnormalIndicatorDto("Men gan AST (SGOT) [1920-8]", "88.0", "U/L", "< 37.0", "ELEVATED", "Tăng"),
                new com.mediassist.dto.AbnormalIndicatorDto("Men gan ALT (SGPT) [1742-6]", "95.0", "U/L", "< 41.0", "ELEVATED", "Tăng"),
                new com.mediassist.dto.AbnormalIndicatorDto("Gamma-GT (GGT) [2324-2]", "145.0", "U/L", "11.0 - 50.0", "ELEVATED", "Tăng"),
                new com.mediassist.dto.AbnormalIndicatorDto("Bilirubin toan phan [1975-2]", "22.5", "umol/L", "5.1 - 17.0", "ELEVATED", "Tăng"),
                new com.mediassist.dto.AbnormalIndicatorDto("Albumin huyet thanh [1751-7]", "32.5", "g/L", "35.0 - 52.0", "LOW", "Giảm")
        );

        UUID docId = UUID.randomUUID();
        MedicalDocument doc = new MedicalDocument();
        doc.setId(docId);
        doc.setFileName("Phieu_Xet_Nghiem_Gan.pdf");

        DocumentAnalysis staleOffline = new DocumentAnalysis();
        staleOffline.setId(UUID.randomUUID());
        staleOffline.setDocument(doc);
        staleOffline.setClinicalSummary("Chế độ Ngoại tuyến: Đã bóc tách 30 chỉ số...");
        staleOffline.setPlainLanguageExplanation("Ngoại tuyến.");
        staleOffline.setRecommendedSpecialtySlug("pulmonology");
        staleOffline.setRecommendedSpecialtyName("Pulmonology (Hô Hấp & Phổi)");
        try {
            staleOffline.setAbnormalIndicatorsJson(objectMapper.writeValueAsString(panel));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        staleOffline.setSuggestedQuestionsJson("[]");
        staleOffline.setMetadataJson("{\"modelUsed\":\"local-deterministic-engine (Safe Offline Fallback)\",\"doctorRecommendationReason\":\"Không đủ cơ sở lâm sàng để đề xuất bác sĩ do tài liệu chưa có kết quả xét nghiệm cụ thể.\"}");

        DoctorMatchDto gastroDoc = new DoctorMatchDto(UUID.randomUUID(), "Phạm Quốc Tuấn", "Tiêu hóa - Gan mật", "CCHN-G1", 16, new BigDecimal("350000"), 0.88, List.of("Gastroenterology (Tiêu hóa - Gan mật)"));
        when(medicalDocumentRepository.findById(docId)).thenReturn(Optional.of(doc));
        when(documentAnalysisRepository.findByDocumentId(docId)).thenReturn(Optional.of(staleOffline));
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4))).thenReturn(List.of(gastroDoc));

        DocumentAnalysisResponse response = serviceWithOntology.getDocumentAnalysis(docId);

        assertEquals("gastroenterology", response.getRecommendedSpecialtySlug());
        assertEquals("URGENT", response.getClinicalUrgencyLevel());
        assertFalse(response.getDoctorRecommendationReason().contains("Không đủ cơ sở lâm sàng"));
        assertTrue(response.getDoctorRecommendationReason().contains("Phạm Quốc Tuấn"));
    }

    @Test
    @DisplayName("Should inject PII-free patient clinical context + Quy Nhon address into document RAG & doctor search")
    void testAnalyzeDocumentPassesPatientClinicalContextAndQuyNhonAddress() {
        com.mediassist.model.entity.PatientProfile profile = new com.mediassist.model.entity.PatientProfile();
        profile.setUser(testUser);
        profile.setDateOfBirth(java.time.LocalDate.of(1980, 3, 15));
        profile.setGender("FEMALE");
        profile.setBloodGroup("A+");
        profile.setAllergies("Dị ứng thuốc cản quang Iod");
        profile.setMedicalHistory("Suy thận mạn giai đoạn 2");
        profile.setAddress("120 Lê Hồng Phong, TP. Quy Nhơn, Bình Định");
        profile.setCitizenId("052080009999");

        com.mediassist.repository.PatientProfileRepository profileRepo = mock(com.mediassist.repository.PatientProfileRepository.class);
        when(profileRepo.findByUserId(testUser.getId())).thenReturn(Optional.of(profile));
        analysisService.setPatientProfileRepository(profileRepo);

        String mockPdfContent = """
                BỆNH VIỆN ĐA KHOA TỈNH BÌNH ĐỊNH
                PHIẾU KẾT QUẢ XÉT NGHIỆM SINH HÓA MÁU
                Creatinine: 158 µmol/L (Tham chiếu: 44 - 97) -> TĂNG
                Urea: 9.8 mmol/L (Tham chiếu: 2.5 - 7.5) -> TĂNG
                """;
        when(pdfExtractionService.extractTextFromPdf(any(byte[].class))).thenReturn(mockPdfContent);

        DoctorMatchDto qnNephroDoc = new DoctorMatchDto(
                UUID.randomUUID(), "BS. CKII. Võ Thị Thu Hà", "BVĐK Tỉnh Bình Định",
                "CCHN-QN-99", 15, new BigDecimal("300000"), 0.95,
                List.of("Nephrology (Thận - Tiết Niệu)")
        );
        qnNephroDoc.setCity("TP. Quy Nhơn");
        when(doctorSemanticSearchService.searchDoctors(anyString(), eq(4), isNull(), isNull(), eq("120 Lê Hồng Phong, TP. Quy Nhơn, Bình Định")))
                .thenReturn(List.of(qnNephroDoc));

        com.mediassist.ai.ClinicalAiResult nephroResult = new com.mediassist.ai.ClinicalAiResult();
        nephroResult.setModelUsed("gemini-3-flash-preview");
        nephroResult.setMedicalRelated(true);
        nephroResult.setRecommendedSpecialtySlug("nephrology");
        nephroResult.setRecommendedSpecialtyName("Nephrology (Thận - Tiết Niệu)");
        nephroResult.setClinicalSummary("Creatinine và Urea tăng phù hợp nền suy thận mạn giai đoạn 2.");
        nephroResult.setPlainLanguageExplanation("Cần theo dõi chức năng thận và lưu ý dị ứng thuốc cản quang Iod.");
        nephroResult.setRecommendedDoctorId(qnNephroDoc.getDoctorId());
        nephroResult.setDoctorRecommendationReason("Đề xuất BS. CKII. Võ Thị Thu Hà tại Quy Nhơn.");

        org.mockito.ArgumentCaptor<String> contextCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        when(clinicalRagService.performDocumentRagAnalysis(
                anyString(),
                eq("Ket_Qua_Than_Quy_Nhon.pdf"),
                anyList(),
                anyList(),
                anyList(),
                contextCaptor.capture()
        )).thenReturn(nephroResult);

        MockMultipartFile file = new MockMultipartFile(
                "file", "Ket_Qua_Than_Quy_Nhon.pdf", "application/pdf", mockPdfContent.getBytes()
        );

        DocumentAnalysisResponse response = analysisService.analyzeDocument(file, "patient@mediassist.local");

        assertNotNull(response);
        assertEquals("nephrology", response.getRecommendedSpecialtySlug());
        assertFalse(response.getMatchedDoctors().isEmpty());
        assertEquals(qnNephroDoc.getDoctorId(), response.getMatchedDoctors().get(0).getDoctorId());

        String capturedContext = contextCaptor.getValue();
        assertTrue(capturedContext.contains("Suy thận mạn giai đoạn 2"));
        assertTrue(capturedContext.contains("Dị ứng thuốc cản quang Iod"));
        assertTrue(capturedContext.contains("Nữ"));
        assertTrue(capturedContext.contains("A+"));
        assertFalse(capturedContext.contains("052080009999"));
        assertFalse(capturedContext.contains("Lê Hồng Phong"));

        verify(doctorSemanticSearchService, times(2))
                .searchDoctors(anyString(), eq(4), isNull(), isNull(), eq("120 Lê Hồng Phong, TP. Quy Nhơn, Bình Định"));
    }
}
