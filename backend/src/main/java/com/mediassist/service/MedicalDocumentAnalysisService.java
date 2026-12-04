package com.mediassist.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mediassist.dto.AbnormalIndicatorDto;
import com.mediassist.dto.DoctorMatchDto;
import com.mediassist.dto.DocumentAnalysisResponse;
import com.mediassist.dto.PurchaseQuotaRequest;
import com.mediassist.dto.UserQuotaDto;
import com.mediassist.dto.clinical.LabIndicatorDto;
import com.mediassist.model.entity.DocumentAnalysis;
import com.mediassist.model.entity.MedicalDocument;
import com.mediassist.model.entity.PatientProfile;
import com.mediassist.model.entity.User;
import com.mediassist.repository.DocumentAnalysisRepository;
import com.mediassist.repository.MedicalDocumentRepository;
import com.mediassist.repository.PatientProfileRepository;
import com.mediassist.repository.UserRepository;
import com.mediassist.util.DoctorDisplayUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class MedicalDocumentAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(MedicalDocumentAnalysisService.class);

    private final PdfExtractionService pdfExtractionService;
    private final DoctorSemanticSearchService doctorSemanticSearchService;
    private final MedicalDocumentRepository medicalDocumentRepository;
    private final DocumentAnalysisRepository documentAnalysisRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;
    private final MedicalDocumentValidator medicalDocumentValidator;
    private final StorageService storageService;
    private final ClinicalRagService clinicalRagService;
    private final SecurityRateLimiterService rateLimiterService;
    private final ClinicalOntologyService clinicalOntologyService;
    private ClinicalSafetyGuardrailService clinicalSafetyGuardrailService = new ClinicalSafetyGuardrailService();
    private com.mediassist.service.AiUsageAnalyticsService aiUsageAnalyticsService;
    private com.mediassist.service.ClinicalKnowledgeRagService clinicalKnowledgeRagService;
    private PatientProfileRepository patientProfileRepository;

    @Autowired(required = false)
    public void setPatientProfileRepository(PatientProfileRepository patientProfileRepository) {
        this.patientProfileRepository = patientProfileRepository;
    }

    @Autowired(required = false)
    public void setClinicalSafetyGuardrailService(ClinicalSafetyGuardrailService clinicalSafetyGuardrailService) {
        if (clinicalSafetyGuardrailService != null) {
            this.clinicalSafetyGuardrailService = clinicalSafetyGuardrailService;
        }
    }

    @Autowired(required = false)
    public void setAiUsageAnalyticsService(com.mediassist.service.AiUsageAnalyticsService aiUsageAnalyticsService) {
        this.aiUsageAnalyticsService = aiUsageAnalyticsService;
    }

    @Autowired(required = false)
    public void setClinicalKnowledgeRagService(com.mediassist.service.ClinicalKnowledgeRagService clinicalKnowledgeRagService) {
        this.clinicalKnowledgeRagService = clinicalKnowledgeRagService;
    }

    @org.springframework.beans.factory.annotation.Value("${app.pdf.max-pages:10}")
    private int maxPdfPages = 10;

    @Autowired
    public MedicalDocumentAnalysisService(PdfExtractionService pdfExtractionService,
                                          DoctorSemanticSearchService doctorSemanticSearchService,
                                          MedicalDocumentRepository medicalDocumentRepository,
                                          DocumentAnalysisRepository documentAnalysisRepository,
                                          UserRepository userRepository,
                                          ObjectMapper objectMapper,
                                          MedicalDocumentValidator medicalDocumentValidator,
                                          StorageService storageService,
                                          ClinicalRagService clinicalRagService,
                                          SecurityRateLimiterService rateLimiterService,
                                          ClinicalOntologyService clinicalOntologyService) {
        this.pdfExtractionService = pdfExtractionService;
        this.doctorSemanticSearchService = doctorSemanticSearchService;
        this.medicalDocumentRepository = medicalDocumentRepository;
        this.documentAnalysisRepository = documentAnalysisRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
        this.medicalDocumentValidator = medicalDocumentValidator;
        this.storageService = storageService;
        this.clinicalRagService = clinicalRagService;
        this.rateLimiterService = rateLimiterService;
        this.clinicalOntologyService = clinicalOntologyService;
    }

    public MedicalDocumentAnalysisService(PdfExtractionService pdfExtractionService,
                                          DoctorSemanticSearchService doctorSemanticSearchService,
                                          MedicalDocumentRepository medicalDocumentRepository,
                                          DocumentAnalysisRepository documentAnalysisRepository,
                                          UserRepository userRepository,
                                          ObjectMapper objectMapper,
                                          MedicalDocumentValidator medicalDocumentValidator,
                                          StorageService storageService,
                                          ClinicalRagService clinicalRagService) {
        this(pdfExtractionService, doctorSemanticSearchService, medicalDocumentRepository,
             documentAnalysisRepository, userRepository, objectMapper, medicalDocumentValidator,
             storageService, clinicalRagService, null, null);
    }

    private final java.util.concurrent.Semaphore ocrSemaphore = new java.util.concurrent.Semaphore(5, true);

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    @org.springframework.beans.factory.annotation.Qualifier("medicalOcrExecutor")
    private java.util.concurrent.Executor medicalOcrExecutor;

    public void setMedicalOcrExecutor(java.util.concurrent.Executor medicalOcrExecutor) {
        this.medicalOcrExecutor = medicalOcrExecutor;
    }

    public static final String CRITICAL_PANIC_WARNING = "⚠️ CẢNH BÁO NGUY KỊCH (CRITICAL PANIC VALUE): Phát hiện chỉ số xét nghiệm vượt ngưỡng an toàn đe dọa tính mạng! Đề nghị bệnh nhân liên hệ Cấp cứu 115 hoặc đến ngay Bệnh viện gần nhất để xử trí khẩn cấp.\n\n";

    /**
     * Evaluates whether a lab indicator hits life-threatening critical panic value thresholds:
     * - Potassium (K+): < 2.8 or > 6.2 mmol/L (Arryhthmia / Cardiac arrest risk)
     * - Glucose: < 2.2 or > 25.0 mmol/L (Severe Hypoglycemia coma / DKA / HHS hyperosmolar coma)
     * - Sodium (Na+): < 120.0 or > 160.0 mmol/L (Severe Hyponatremia brain edema / Hypernatremia)
     * - Platelets (PLT): < 30 x10^9/L (Spontaneous intracranial / internal hemorrhage risk)
     * - Troponin (cTnT, cTnI): > 0.05 ng/mL (Acute Myocardial Infarction / ACS)
     */
    public static boolean isPanicIndicator(String name, Double valNum, String unit) {
        if (name == null || valNum == null) return false;
        String n = stripAccents(name).toLowerCase().trim();

        // 1. Potassium / Kali / K+ (< 2.8 or > 6.2 mmol/L)
        if (n.contains("kali") || n.contains("potassium") || n.matches(".*\\bk\\+?\\b.*")) {
            return valNum < 2.8 || valNum > 6.2;
        }

        // 2. Glucose / Đường huyết (< 2.2 or > 25.0 mmol/L, or in mg/dL < 40 or > 450)
        if (n.contains("glucose") || n.contains("duong huyet") || n.contains("duong mau") || n.matches(".*\\bglu\\b.*")) {
            if (unit != null && unit.toLowerCase().contains("mg/dl")) {
                return valNum < 40.0 || valNum > 450.0;
            }
            return valNum < 2.2 || valNum > 25.0;
        }

        // 3. Sodium / Natri / Na+ (< 120.0 or > 160.0 mmol/L)
        if (n.contains("natri") || n.contains("sodium") || n.matches(".*\\bna\\+?\\b.*")) {
            return valNum < 120.0 || valNum > 160.0;
        }

        // 4. Platelets / Tiểu cầu / PLT (< 30 x10^9/L)
        if (n.contains("tieu cau") || n.contains("platelet") || n.matches(".*\\bplt\\b.*")) {
            return valNum < 30.0;
        }

        // 5. Troponin (cTnT, cTnI, Troponin): > 0.05 ng/mL (or > 50.0 ng/L / pg/mL)
        if (n.contains("troponin") || n.matches(".*\\btnt\\b.*") || n.matches(".*\\btni\\b.*")) {
            String u = unit != null ? unit.toLowerCase(Locale.ROOT).replaceAll("\\s+", "") : "";
            if (u.contains("ng/l") || u.contains("pg/ml")) {
                return valNum > 50.0;
            }
            return valNum > 0.05;
        }

        return false;
    }

    public List<AbnormalIndicatorDto> evaluateAndFlagPanicValues(List<AbnormalIndicatorDto> indicators) {
        if (indicators == null || indicators.isEmpty()) {
            return indicators;
        }
        for (AbnormalIndicatorDto ind : indicators) {
            Double val = null;
            if (ind.getValue() != null) {
                try {
                    val = Double.parseDouble(ind.getValue().replace(',', '.'));
                } catch (Exception ignored) {}
            }
            if (val != null) {
                boolean panic = isPanicIndicator(ind.getName(), val, ind.getUnit());
                LabIndicatorDto matchedLoinc = clinicalOntologyService != null
                        ? clinicalOntologyService.fuzzyMatchIndicator(ind.getName()).orElse(null)
                        : null;
                if (!panic && matchedLoinc != null) {
                    String ontStatus = clinicalOntologyService.evaluateIndicatorStatus(matchedLoinc, val, ind.getUnit());
                    panic = "CRITICAL_PANIC".equalsIgnoreCase(ontStatus);
                }

                if (panic) {
                    ind.setStatus("CRITICAL_PANIC");
                    if (ind.getClinicalSignificance() == null || !ind.getClinicalSignificance().contains("CẢNH BÁO NGUY KỊCH")) {
                        ind.setClinicalSignificance(String.format(
                                "CẢNH BÁO NGUY KỊCH: Chỉ số %s đo được %s %s đạt ngưỡng báo động đỏ đe dọa tính mạng! Đề nghị cấp cứu 115 hoặc can thiệp y tế khẩn cấp ngay lập tức.",
                                ind.getName(), ind.getValue(), ind.getUnit() != null ? ind.getUnit() : ""
                        ));
                    }
                } else if ("CRITICAL_PANIC".equalsIgnoreCase(ind.getStatus())) {
                    // Recover stale false-positive CRITICAL_PANIC stored with incompatible unit conversions (e.g. Troponin 12 ng/L vs 0.05 ng/mL)
                    String correctedStatus = matchedLoinc != null
                            ? clinicalOntologyService.evaluateIndicatorStatus(matchedLoinc, val, ind.getUnit())
                            : calculateStatus(val, ind.getReferenceRange(), null, null, "", null, ind.getName(), ind.getUnit());
                    if ("CRITICAL_PANIC".equalsIgnoreCase(correctedStatus) || "UNKNOWN".equalsIgnoreCase(correctedStatus)) {
                        correctedStatus = "NORMAL";
                    }
                    ind.setStatus(correctedStatus);
                    String unitStr = ind.getUnit() != null ? ind.getUnit() : "";
                    if ("NORMAL".equalsIgnoreCase(correctedStatus)) {
                        ind.setClinicalSignificance(String.format(
                                "Chỉ số %s đo được %s %s nằm trong giới hạn tham chiếu an toàn (%s).",
                                ind.getName(), ind.getValue(), unitStr,
                                ind.getReferenceRange() != null ? ind.getReferenceRange() : "theo chuẩn xét nghiệm"
                        ));
                    } else if ("ELEVATED".equalsIgnoreCase(correctedStatus)) {
                        ind.setClinicalSignificance(String.format(
                                "Chỉ số %s đo được %s %s cao hơn ngưỡng tham chiếu (%s), cần được bác sĩ chuyên khoa theo dõi.",
                                ind.getName(), ind.getValue(), unitStr,
                                ind.getReferenceRange() != null ? ind.getReferenceRange() : "theo chuẩn"
                        ));
                    } else {
                        ind.setClinicalSignificance(String.format(
                                "Chỉ số %s đo được %s %s thấp hơn ngưỡng tham chiếu (%s).",
                                ind.getName(), ind.getValue(), unitStr,
                                ind.getReferenceRange() != null ? ind.getReferenceRange() : "theo chuẩn"
                        ));
                    }
                }
            } else if ("CRITICAL_PANIC".equalsIgnoreCase(ind.getStatus())) {
                ind.setStatus("CRITICAL_PANIC");
                if (ind.getClinicalSignificance() == null || !ind.getClinicalSignificance().contains("CẢNH BÁO NGUY KỊCH")) {
                    ind.setClinicalSignificance(String.format(
                            "CẢNH BÁO NGUY KỊCH: Chỉ số %s đo được %s %s đạt ngưỡng báo động đỏ đe dọa tính mạng! Đề nghị cấp cứu 115 hoặc can thiệp y tế khẩn cấp ngay lập tức.",
                            ind.getName(), ind.getValue(), ind.getUnit() != null ? ind.getUnit() : ""
                    ));
                }
            }
        }
        return indicators;
    }

    public static boolean containsCriticalPanic(List<AbnormalIndicatorDto> indicators) {
        if (indicators == null || indicators.isEmpty()) return false;
        return indicators.stream().anyMatch(i -> "CRITICAL_PANIC".equalsIgnoreCase(i.getStatus()));
    }

    private record ClinicalUrgencyAssessment(String level, String title, String message) {}

    private static final List<String> URGENT_CARDIAC_KEYWORDS = List.of(
            "dau that nguc", "thieu mau co tim", "benh mach vanh", "hoi chung vanh",
            "nhoi mau co tim", "nguy co nhoi mau", "roi loan nhip", "suy tim",
            "con tang huyet ap", "tang huyet ap kich phat"
    );

    private static final List<String> URGENT_SYSTEMIC_KEYWORDS = List.of(
            "thieu mau nao cuc bo", "con thoang thieu mau nao", "yeu nua nguoi",
            "co giat", "dong kinh", "xuat huyet tieu hoa", "suy than",
            "tien san giat", "tran dich mang phoi", "kho tho gang suc"
    );

    private static final Pattern URGENCY_NEGATION_PATTERN = Pattern.compile(
            "\\b(?:khong|chua|phu nhan|loai tru|am tinh|khong co|khong ghi nhan|binh thuong)\\b"
    );

    private void applyClinicalUrgency(DocumentAnalysisResponse resp) {
        if (resp == null) return;
        ClinicalUrgencyAssessment assessment = evaluateClinicalUrgency(
                resp.isCriticalPanic(),
                resp.getRecommendedSpecialtySlug(),
                resp.getRecommendedSpecialtyName(),
                resp.getClinicalSummary(),
                resp.getPlainLanguageExplanation(),
                resp.getIndicators()
        );
        resp.setClinicalUrgencyLevel(assessment.level());
        resp.setUrgentClinicalAlertTitle(assessment.title());
        resp.setUrgentClinicalAlertMessage(assessment.message());
    }

    private ClinicalUrgencyAssessment evaluateClinicalUrgency(
            boolean isCriticalPanic,
            String specialtySlug,
            String specialtyName,
            String clinicalSummary,
            String plainExplanation,
            List<AbnormalIndicatorDto> indicators) {
        if (isCriticalPanic) {
            return new ClinicalUrgencyAssessment("CRITICAL_PANIC", null, null);
        }
        if (specialtySlug == null || specialtySlug.isBlank() || "Không thuộc phạm vi y tế".equalsIgnoreCase(specialtyName)) {
            return new ClinicalUrgencyAssessment("ROUTINE", null, null);
        }

        String combinedText = ((clinicalSummary != null ? clinicalSummary : "") + "\n"
                + (plainExplanation != null ? plainExplanation : "")).trim();
        if (!combinedText.isBlank()) {
            String normalized = stripAccents(combinedText).toLowerCase(Locale.ROOT);
            String[] clauses = normalized.split("[.;,!?\\n]+");

            if (containsAffirmedUrgentKeyword(clauses, URGENT_CARDIAC_KEYWORDS)) {
                return new ClinicalUrgencyAssessment(
                        "URGENT",
                        "CẢNH BÁO NGUY CƠ TIM MẠCH — CẦN KHÁM CHUYÊN KHOA SỚM (URGENT)",
                        "Dù chỉ số xét nghiệm hiện chưa vượt ngưỡng báo động đỏ cấp cứu, hồ sơ ghi nhận triệu chứng/nguy cơ tim mạch cần đánh giá sớm "
                                + "(đo điện tâm đồ ECG, siêu âm tim, kiểm tra mạch vành). Vui lòng đặt lịch khám bác sĩ Tim mạch sớm; "
                                + "nếu xuất hiện đau thắt ngực lúc nghỉ, kéo dài > 15 phút, vã mồ hôi lạnh hoặc khó thở, hãy gọi Cấp cứu 115 ngay."
                );
            }

            if (containsAffirmedUrgentKeyword(clauses, URGENT_SYSTEMIC_KEYWORDS)) {
                String specDisplay = (specialtyName != null && !specialtyName.isBlank()) ? specialtyName : "chuyên khoa phù hợp";
                return new ClinicalUrgencyAssessment(
                        "URGENT",
                        "CẢNH BÁO NGUY CƠ LÂM SÀNG — CẦN KHÁM CHUYÊN KHOA SỚM (URGENT)",
                        "Hồ sơ ghi nhận dấu hiệu lâm sàng có nguy cơ diễn tiến nặng cần được bác sĩ " + specDisplay
                                + " thăm khám trực tiếp trong thời gian sớm nhất. Nếu triệu chứng đột ngột trở nặng (khó thở, yếu liệt, co giật, chảy máu nhiều), hãy liên hệ Cấp cứu 115 ngay."
                );
            }
        }

        long abnormalCount = indicators == null ? 0 : indicators.stream()
                .filter(i -> "ELEVATED".equalsIgnoreCase(i.getStatus())
                        || "HIGH".equalsIgnoreCase(i.getStatus())
                        || "LOW".equalsIgnoreCase(i.getStatus()))
                .count();
        if (abnormalCount >= 3) {
            String specDisplay = (specialtyName != null && !specialtyName.isBlank()) ? specialtyName : "chuyên khoa";
            return new ClinicalUrgencyAssessment(
                    "URGENT",
                    "PHÁT HIỆN NHIỀU CHỈ SỐ BẤT THƯỜNG — NÊN KHÁM CHUYÊN KHOA SỚM",
                    "Phiếu xét nghiệm có " + abnormalCount + " chỉ số ngoài ngưỡng bình thường. Bạn nên đặt lịch trao đổi sớm với bác sĩ "
                            + specDisplay + " để được đánh giá toàn diện và điều chỉnh hướng điều trị kịp thời."
            );
        }

        return new ClinicalUrgencyAssessment("ROUTINE", null, null);
    }

    private boolean containsAffirmedUrgentKeyword(String[] clauses, List<String> keywords) {
        for (String rawClause : clauses) {
            String clause = rawClause.trim();
            if (clause.isEmpty()) continue;
            for (String kw : keywords) {
                int idx = clause.indexOf(kw);
                if (idx >= 0) {
                    String prefix = clause.substring(0, idx).trim();
                    if (!URGENCY_NEGATION_PATTERN.matcher(prefix).find()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private record SavedDoctorResolution(List<DoctorMatchDto> doctors, String reason) {}

    public DocumentAnalysisResponse getDocumentAnalysis(UUID documentId) {
        MedicalDocument doc = medicalDocumentRepository.findById(documentId)
                .orElseThrow(() -> new com.mediassist.common.AppException(
                        org.springframework.http.HttpStatus.NOT_FOUND,
                        "NOT_FOUND",
                        "Không tìm thấy tài liệu y tế yêu cầu."
                ));

        Optional<DocumentAnalysis> analysisOpt = documentAnalysisRepository.findByDocumentId(doc.getId());
        if (analysisOpt.isPresent()) {
            return hydrateSavedAnalysisResponse(doc, analysisOpt.get(), doc.getFileName(), false);
        }

        DocumentAnalysisResponse resp = new DocumentAnalysisResponse();
        resp.setDocumentId(doc.getId());
        resp.setFileName(doc.getFileName());
        resp.setFileSizeBytes(doc.getFileSizeBytes());
        resp.setContentType(doc.getContentType());
        resp.setHasFile(doc.hasStoredFile());
        resp.setClinicalSummary("Chưa có kết quả phân tích AI lưu trữ cho hồ sơ này.");
        resp.setIndicators(Collections.emptyList());
        resp.setSuggestedQuestions(Collections.emptyList());
        resp.setMatchedDoctors(Collections.emptyList());
        return resp;
    }

    private DocumentAnalysisResponse buildCachedResponse(MedicalDocument existingDoc, String fallbackFileName) {
        Optional<DocumentAnalysis> existingAnalysisOpt = documentAnalysisRepository.findByDocumentId(existingDoc.getId());
        if (existingAnalysisOpt.isEmpty()) {
            return null;
        }
        DocumentAnalysis existingAnalysis = existingAnalysisOpt.get();

        // 🚨 STALE OFFLINE CACHE INVALIDATION: If previously processed in Safe Offline mode, do NOT serve stale cache
        String summary = existingAnalysis.getClinicalSummary();
        boolean isStaleOffline = summary != null && (
                summary.contains("Chế độ Ngoại tuyến") ||
                summary.contains("Ngoại tuyến") ||
                summary.contains("chưa kết nối API Key") ||
                summary.contains("chưa có kết nối mô hình")
        );
        if (isStaleOffline) {
            log.info("🔄 [STALE OFFLINE CACHE INVALIDATED] Existing analysis for document '{}' was generated in Safe Offline Fallback mode. Invalidating cache to trigger live Online AI analysis.", existingDoc.getFileName());
            return null;
        }

        return hydrateSavedAnalysisResponse(existingDoc, existingAnalysis, fallbackFileName, true);
    }

    private DocumentAnalysisResponse hydrateSavedAnalysisResponse(
            MedicalDocument doc,
            DocumentAnalysis savedAnalysis,
            String fallbackFileName,
            boolean markCached) {

        List<AbnormalIndicatorDto> indicators = new ArrayList<>();
        List<String> questions = new ArrayList<>();
        try {
            if (savedAnalysis.getAbnormalIndicatorsJson() != null && !savedAnalysis.getAbnormalIndicatorsJson().isBlank()) {
                indicators = objectMapper.readValue(savedAnalysis.getAbnormalIndicatorsJson(), new TypeReference<List<AbnormalIndicatorDto>>() {});
            }
            if (savedAnalysis.getSuggestedQuestionsJson() != null && !savedAnalysis.getSuggestedQuestionsJson().isBlank()) {
                questions = objectMapper.readValue(savedAnalysis.getSuggestedQuestionsJson(), new TypeReference<List<String>>() {});
            }
        } catch (Exception ignored) {}
        indicators = evaluateAndFlagPanicValues(indicators);
        boolean isCriticalPanic = containsCriticalPanic(indicators);

        DocumentAnalysisResponse resp = new DocumentAnalysisResponse();
        String effectiveFileName = doc.getFileName() != null ? doc.getFileName() : fallbackFileName;
        resp.setDocumentId(doc.getId());
        resp.setFileName(effectiveFileName);
        resp.setFileSizeBytes(doc.getFileSizeBytes());
        resp.setContentType(doc.getContentType());
        resp.setClinicalSummary(savedAnalysis.getClinicalSummary());
        resp.setPlainLanguageExplanation(savedAnalysis.getPlainLanguageExplanation());
        resp.setIndicators(indicators);
        String specialtySlug = savedAnalysis.getRecommendedSpecialtySlug();
        String specialtyName = savedAnalysis.getRecommendedSpecialtyName();
        resp.setRecommendedSpecialtySlug(specialtySlug);
        resp.setRecommendedSpecialtyName(specialtyName);
        resp.setSuggestedQuestions(questions);
        resp.setHasFile(doc.hasStoredFile());
        resp.setCachedResult(markCached);
        if (markCached) {
            resp.setModelUsed("SHA-256 Deduplication Cache (0 LLM Tokens)");
        }

        UUID savedRecommendedDoctorId = null;
        String savedDocReason = null;
        boolean isMulti = false;
        List<com.mediassist.dto.DocumentPatientAnalysisDto> patientAnalyses = Collections.emptyList();

        if (savedAnalysis.getMetadataJson() != null && !savedAnalysis.getMetadataJson().isBlank()) {
            try {
                com.fasterxml.jackson.databind.JsonNode metaNode = objectMapper.readTree(savedAnalysis.getMetadataJson());
                if (metaNode.has("hospitalName") && !metaNode.get("hospitalName").isNull()) resp.setHospitalName(metaNode.get("hospitalName").asText());
                if (metaNode.has("departmentName") && !metaNode.get("departmentName").isNull()) resp.setDepartmentName(metaNode.get("departmentName").asText());
                if (metaNode.has("orderingDoctor") && !metaNode.get("orderingDoctor").isNull()) resp.setOrderingDoctor(metaNode.get("orderingDoctor").asText());
                if (metaNode.has("testDate") && !metaNode.get("testDate").isNull()) resp.setTestDate(metaNode.get("testDate").asText());
                if (metaNode.has("sidCode") && !metaNode.get("sidCode").isNull()) resp.setSidCode(metaNode.get("sidCode").asText());
                if (metaNode.has("patientName") && !metaNode.get("patientName").isNull()) resp.setPatientName(metaNode.get("patientName").asText());
                if (metaNode.has("patientAge") && !metaNode.get("patientAge").isNull()) resp.setPatientAge(metaNode.get("patientAge").asText());
                if (metaNode.has("patientGender") && !metaNode.get("patientGender").isNull()) resp.setPatientGender(metaNode.get("patientGender").asText());
                if (metaNode.has("deviceModel") && !metaNode.get("deviceModel").isNull()) resp.setDeviceModel(metaNode.get("deviceModel").asText());
                if (metaNode.has("isCriticalPanic") && !metaNode.get("isCriticalPanic").isNull() && indicators.isEmpty()) {
                    isCriticalPanic = isCriticalPanic || metaNode.get("isCriticalPanic").asBoolean();
                }
                if (metaNode.has("recommendedDoctorId") && !metaNode.get("recommendedDoctorId").isNull()) {
                    try {
                        savedRecommendedDoctorId = UUID.fromString(metaNode.get("recommendedDoctorId").asText().trim());
                    } catch (IllegalArgumentException ignored) {}
                }
                if (metaNode.has("doctorRecommendationReason") && !metaNode.get("doctorRecommendationReason").isNull()) {
                    savedDocReason = metaNode.get("doctorRecommendationReason").asText();
                }
                if (!markCached && metaNode.has("modelUsed") && !metaNode.get("modelUsed").isNull()) {
                    resp.setModelUsed(metaNode.get("modelUsed").asText());
                }

                isMulti = metaNode.has("multiPatientDetected")
                        && (metaNode.get("multiPatientDetected").asBoolean()
                        || "true".equalsIgnoreCase(metaNode.get("multiPatientDetected").asText()));
                resp.setMultiPatientDetected(isMulti);
                if (isMulti && metaNode.has("patientAnalysesJson") && !metaNode.get("patientAnalysesJson").isNull()) {
                    String pJson = metaNode.get("patientAnalysesJson").asText();
                    try {
                        patientAnalyses = objectMapper.readValue(
                                pJson,
                                new com.fasterxml.jackson.core.type.TypeReference<List<com.mediassist.dto.DocumentPatientAnalysisDto>>() {}
                        );
                        resp.setPatientAnalyses(patientAnalyses);
                    } catch (Exception ex) {
                        log.warn("Failed to deserialize saved patientAnalyses: {}", ex.getMessage());
                    }
                }
            } catch (Exception ignored) {}
        }

        if (isMulti && patientAnalyses != null && !patientAnalyses.isEmpty()) {
            List<DoctorMatchDto> combinedDoctors = new ArrayList<>();
            for (com.mediassist.dto.DocumentPatientAnalysisDto patient : patientAnalyses) {
                if ((patient.getMatchedDoctors() == null || patient.getMatchedDoctors().isEmpty())
                        && patient.getRecommendedSpecialtySlug() != null
                        && !patient.getRecommendedSpecialtySlug().isBlank()) {
                    SavedDoctorResolution patientResolution = resolveDoctorsForSavedAnalysis(
                            patient.getRecommendedSpecialtySlug(),
                            patient.getRecommendedSpecialtyName(),
                            patient.getIndicators(),
                            patient.getSourceFileName() != null ? patient.getSourceFileName() : effectiveFileName,
                            null,
                            patient.getDoctorRecommendationReason()
                    );
                    patient.setMatchedDoctors(patientResolution.doctors());
                    if ((patient.getDoctorRecommendationReason() == null || patient.getDoctorRecommendationReason().isBlank())
                            && patientResolution.reason() != null) {
                        patient.setDoctorRecommendationReason(patientResolution.reason());
                    }
                }
                if (patient.getMatchedDoctors() != null) {
                    for (DoctorMatchDto candidate : patient.getMatchedDoctors()) {
                        if (candidate.getDoctorId() == null || combinedDoctors.stream().noneMatch(d -> candidate.getDoctorId().equals(d.getDoctorId()))) {
                            combinedDoctors.add(candidate);
                        }
                    }
                }
            }
            resp.setMatchedDoctors(combinedDoctors);
            resp.setDoctorRecommendationReason(
                    savedDocReason != null && !savedDocReason.isBlank()
                            ? savedDocReason
                            : "Hệ thống đã phân loại và đề xuất bác sĩ chuyên khoa riêng biệt cho từng người bệnh để đảm bảo an toàn y tế."
            );
        } else {
            SavedDoctorResolution resolution = resolveDoctorsForSavedAnalysis(
                    specialtySlug,
                    specialtyName,
                    indicators,
                    effectiveFileName,
                    savedRecommendedDoctorId,
                    savedDocReason
            );
            resp.setMatchedDoctors(resolution.doctors());
            resp.setDoctorRecommendationReason(resolution.reason());
        }

        resp.setCriticalPanic(isCriticalPanic);
        if (!isMulti && resp.getModelUsed() != null && resp.getModelUsed().contains("local-deterministic-engine")) {
            String dominantSlug = resolveDominantAbnormalSpecialty(indicators);
            if (dominantSlug != null && !dominantSlug.equalsIgnoreCase(specialtySlug)) {
                String dominantName = getSpecialtyDisplayName(dominantSlug);
                resp.setRecommendedSpecialtySlug(dominantSlug);
                resp.setRecommendedSpecialtyName(dominantName);
                SavedDoctorResolution corrected = resolveDoctorsForSavedAnalysis(
                        dominantSlug, dominantName, indicators, effectiveFileName, null, null);
                resp.setMatchedDoctors(corrected.doctors());
                resp.setDoctorRecommendationReason(corrected.reason());
            }
        }
        applyClinicalUrgency(resp);
        return resp;
    }

    private SavedDoctorResolution resolveDoctorsForSavedAnalysis(
            String specialtySlug,
            String specialtyName,
            List<AbnormalIndicatorDto> indicators,
            String fileName,
            UUID preferredDoctorId,
            String savedReason) {

        if (specialtySlug == null || specialtySlug.isBlank()) {
            String nonSpecialtyReason = "Không thuộc phạm vi y tế".equalsIgnoreCase(specialtyName)
                    ? null
                    : "Không đủ cơ sở lâm sàng để đề xuất bác sĩ do tài liệu chưa có chỉ số kết quả xét nghiệm cụ thể hoặc hình ảnh quá mờ để nhận diện số liệu.";
            return new SavedDoctorResolution(Collections.emptyList(), nonSpecialtyReason);
        }

        if (doctorSemanticSearchService == null) {
            return new SavedDoctorResolution(Collections.emptyList(), savedReason);
        }

        String resolvedSpecialtyName = (specialtyName != null && !specialtyName.isBlank()) ? specialtyName : "Nội Tổng Quát";
        String focusedQuery = buildFocusedDoctorQuery(specialtySlug, resolvedSpecialtyName, indicators, fileName);
        List<DoctorMatchDto> matchedDoctors = doctorSemanticSearchService.searchDoctors(focusedQuery, 4);

        if (matchedDoctors == null || matchedDoctors.isEmpty()) {
            return new SavedDoctorResolution(Collections.emptyList(), savedReason);
        }

        String displaySpec = (specialtyName != null && !specialtyName.isBlank()) ? specialtyName : "Chuyên khoa";
        return reconcileMatchedDoctors(matchedDoctors, preferredDoctorId, specialtySlug, displaySpec, indicators, savedReason);
    }

    private SavedDoctorResolution reconcileMatchedDoctors(
            List<DoctorMatchDto> rawDoctors,
            UUID preferredDoctorId,
            String specialtySlug,
            String specialtyDisplay,
            List<AbnormalIndicatorDto> indicators,
            String candidateReason) {

        List<DoctorMatchDto> qualified = rawDoctors.stream()
                .filter(d -> d.getSimilarityScore() >= 0.35)
                .collect(Collectors.toCollection(ArrayList::new));
        List<DoctorMatchDto> matchedDoctors = qualified.isEmpty() ? new ArrayList<>(rawDoctors) : qualified;

        if (preferredDoctorId != null && matchedDoctors.size() > 1) {
            int preferredIdx = -1;
            for (int i = 0; i < matchedDoctors.size(); i++) {
                if (preferredDoctorId.equals(matchedDoctors.get(i).getDoctorId())) {
                    preferredIdx = i;
                    break;
                }
            }
            if (preferredIdx > 0) {
                DoctorMatchDto currentTop = matchedDoctors.get(0);
                DoctorMatchDto preferred = matchedDoctors.get(preferredIdx);
                boolean topMatchesTarget = matchesTargetSpecialty(currentTop, specialtySlug, specialtyDisplay);
                boolean preferredMatchesTarget = matchesTargetSpecialty(preferred, specialtySlug, specialtyDisplay);
                boolean closeEnoughScore = preferred.getSimilarityScore() >= currentTop.getSimilarityScore() - 0.055;
                if (closeEnoughScore && (!topMatchesTarget || preferredMatchesTarget)) {
                    matchedDoctors.remove(preferredIdx);
                    matchedDoctors.add(0, preferred);
                }
            }
        }

        for (DoctorMatchDto doc : matchedDoctors) {
            doc.setAiRecommended(false);
            doc.setAiRecommendationReason(null);
        }

        DoctorMatchDto top = matchedDoctors.get(0);
        top.setAiRecommended(true);

        boolean topChangedFromPreferred = preferredDoctorId != null && !preferredDoctorId.equals(top.getDoctorId());
        boolean staleWrongSpecialtyApology = candidateReason != null
                && matchesTargetSpecialty(top, specialtySlug, specialtyDisplay)
                && !matchesTargetSpecialty(top, "general-internal-medicine", "Nội tổng quát")
                && candidateReason.contains("chuyên khoa Nội tổng quát");

        boolean noBasisWithData = candidateReason != null
                && indicators != null && !indicators.isEmpty()
                && candidateReason.toLowerCase(Locale.ROOT).contains("không đủ cơ sở lâm sàng");

        String reason = candidateReason;
        if (reason == null || reason.isBlank() || isMetaComplaint(reason) || topChangedFromPreferred || staleWrongSpecialtyApology || noBasisWithData) {
            reason = buildClinicalDoctorRecommendationReason(top, specialtyDisplay, indicators);
        } else {
            ClinicalSafetyGuardrailService.SanitizationResult reasonCheck =
                    clinicalSafetyGuardrailService.sanitizeDocumentAdvice(reason);
            if (reasonCheck.intercepted()) {
                reason = ClinicalSafetyGuardrailService.SAFE_DOCUMENT_FALLBACK_ADVICE.equals(reasonCheck.sanitizedText())
                        ? buildClinicalDoctorRecommendationReason(top, specialtyDisplay, indicators)
                        : reasonCheck.sanitizedText();
            }
        }

        top.setAiRecommendationReason(reason);
        return new SavedDoctorResolution(matchedDoctors, reason);
    }

    private boolean matchesTargetSpecialty(DoctorMatchDto doc, String specialtySlug, String specialtyName) {
        if (doc == null || doc.getSpecialties() == null || doc.getSpecialties().isEmpty()) {
            return false;
        }
        String docSpecs = stripAccents(String.join(" ", doc.getSpecialties())).toLowerCase(Locale.ROOT);
        String targetSlug = specialtySlug != null ? stripAccents(specialtySlug).toLowerCase(Locale.ROOT) : "";
        String targetName = specialtyName != null ? stripAccents(specialtyName).toLowerCase(Locale.ROOT) : "";
        if (!targetSlug.isBlank() && docSpecs.contains(targetSlug)) {
            return true;
        }
        // Extract primary keyword from display name e.g. "Cardiology (Tim Mach)" -> "cardiology" or "tim mach"
        for (String token : targetName.split("[()/,\\-]+")) {
            String trimmed = token.trim();
            if (trimmed.length() >= 4 && docSpecs.contains(trimmed)) {
                return true;
            }
        }
        return false;
    }

    public DocumentAnalysisResponse analyzeDocument(MultipartFile file, String userEmail) {
        if (file == null || file.isEmpty()) {
            throw new com.mediassist.common.AppException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "INVALID_FILE",
                    "Vui lòng chọn tệp tài liệu y tế (PDF hoặc ảnh) để phân tích."
            );
        }
        return analyzeDocuments(java.util.Collections.singletonList(file), userEmail);
    }

    public DocumentAnalysisResponse analyzeDocuments(List<MultipartFile> files, String userEmail) {
        if (files == null || files.isEmpty()) {
            throw new com.mediassist.common.AppException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "INVALID_FILE",
                    "Vui lòng chọn ít nhất một tệp tài liệu y tế (PDF hoặc ảnh) để phân tích."
            );
        }

        // 1. User & Quota Verification (Anti-Abuse)
        if (userEmail == null || userEmail.isBlank()) {
            throw new com.mediassist.common.AppException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "UNAUTHORIZED",
                    "Vui lòng đăng nhập tài khoản để sử dụng tính năng này."
            );
        }
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new com.mediassist.common.AppException(
                        org.springframework.http.HttpStatus.UNAUTHORIZED,
                        "UNAUTHORIZED",
                        "Người dùng không tồn tại trên hệ thống."
                ));

        PatientProfile patientProfile = (patientProfileRepository != null)
                ? patientProfileRepository.findByUserId(user.getId()).orElse(null)
                : null;
        PatientClinicalContextBuilder.PatientClinicalContext patientContext =
                PatientClinicalContextBuilder.fromProfile(patientProfile);
        String profileLocation = patientContext.profileLocation();

        List<String> fileNames = new ArrayList<>();
        List<byte[]> filesBytesList = new ArrayList<>();
        List<String> contentTypes = new ArrayList<>();
        long totalSize = 0;
        StringBuilder hashJoiner = new StringBuilder();

        for (int i = 0; i < files.size(); i++) {
            MultipartFile f = files.get(i);
            String fn = f.getOriginalFilename() != null ? f.getOriginalFilename() : ("document_" + (i + 1));
            fileNames.add(fn);
            byte[] b;
            try {
                b = f.getBytes();
            } catch (Exception e) {
                throw new com.mediassist.common.AppException(
                        org.springframework.http.HttpStatus.BAD_REQUEST,
                        "FILE_READ_ERROR",
                        "Không thể đọc dữ liệu tệp " + fn + ": " + e.getMessage()
                );
            }
            filesBytesList.add(b);
            String ct = f.getContentType() != null ? f.getContentType() : (fn.toLowerCase().endsWith(".pdf") ? "application/pdf" : "image/jpeg");
            contentTypes.add(ct);
            totalSize += f.getSize();

            String singleHash = calculateSha256(b);
            if (i > 0) hashJoiner.append(":");
            hashJoiner.append(singleHash);
        }

        String fileHash = (files.size() == 1)
                ? hashJoiner.toString()
                : calculateSha256(hashJoiner.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        String rawFileName = (files.size() == 1)
                ? fileNames.get(0)
                : String.format("Bộ hồ sơ (%d tệp): %s", files.size(), String.join(", ", fileNames));
        String fileName = rawFileName.length() > 250 ? rawFileName.substring(0, 247) + "..." : rawFileName;
        String contentType = (files.size() == 1)
                ? contentTypes.get(0)
                : "multipart/mixed";
        long size = totalSize;

        log.info("🩺 Ingesting {} medical document(s): '{}' ({} bytes, hash: {}) for user: {}",
                files.size(), fileName, size, fileHash, userEmail);

        // 2. SHA-256 Checksum & Deduplication Lookup (Token Protection)
        Optional<MedicalDocument> existingDocOpt = medicalDocumentRepository.findFirstByUserIdAndFileHashOrderByCreatedAtDesc(user.getId(), fileHash);
        MedicalDocument existingDoc = null;
        boolean isReanalyzingStaleOffline = false;

        if (existingDocOpt.isPresent()) {
            DocumentAnalysisResponse cachedResponse = buildCachedResponse(existingDocOpt.get(), fileName);
            if (cachedResponse != null) {
                log.info("⚡ [CACHE HIT - DEDUPLICATION] Document(s) '{}' (hash: {}) previously analyzed for user {}. Returning cached result. 0 LLM tokens consumed.", fileName, fileHash, userEmail);
                cachedResponse.setFilesCount(files.size());
                cachedResponse.setFileNames(fileNames);
                return cachedResponse;
            }
            existingDoc = existingDocOpt.get();
            isReanalyzingStaleOffline = true;
            log.info("🔄 [RE-ANALYZING STALE OFFLINE] Existing document '{}' found for user {}, but cached analysis was offline fallback. Re-analyzing with live online AI without charging additional quota.", fileName, userEmail);
        }

        // 3. Atomic Quota Pre-check & Reservation (Anti-Abuse & Race Condition Shield)
        boolean isVip = user.isVipActive();
        boolean quotaDeducted = false;
        if (!isVip && !isReanalyzingStaleOffline) {
            int rowsUpdated = userRepository.deductScanQuota(user.getId());
            if (rowsUpdated == 0) {
                log.warn("🚫 [QUOTA EXCEEDED] User {} has 0 scan quota and is not an active VIP subscriber.", userEmail);
                throw new com.mediassist.common.AppException(
                        org.springframework.http.HttpStatus.PAYMENT_REQUIRED,
                        "QUOTA_EXCEEDED",
                        "Bạn đã sử dụng hết lượt phân tích tài liệu miễn phí. Vui lòng mua gói quét lẻ (29.000đ) hoặc nâng cấp MediPass VIP (149.000đ/tháng) để tiếp tục."
                );
            }
            quotaDeducted = true;
            log.info("💳 Atomically deducted 1 scan quota for user {}. Starting analysis pipeline for batch of {} file(s).", userEmail, files.size());
        }

        String storagePath = null;
        MedicalDocument medDoc = null;
        java.util.concurrent.CompletableFuture<String> asyncStorageUploadFuture = null;
        try {
            // 4. File Format & Magic Bytes Inspection for each file
            for (int i = 0; i < files.size(); i++) {
                medicalDocumentValidator.validateFileHeader(filesBytesList.get(i), contentTypes.get(i), fileNames.get(i));
            }

            // 4b. Dispatch parallel extraction across files
            List<java.util.concurrent.CompletableFuture<String>> extractionFutures = new ArrayList<>();
            java.util.concurrent.Executor executor = (medicalOcrExecutor != null)
                    ? medicalOcrExecutor
                    : java.util.concurrent.ForkJoinPool.commonPool();

            for (int i = 0; i < files.size(); i++) {
                final int idx = i;
                final byte[] b = filesBytesList.get(idx);
                final String ct = contentTypes.get(idx);
                final String fn = fileNames.get(idx);
                extractionFutures.add(java.util.concurrent.CompletableFuture.supplyAsync(() -> {
                    return extractDocumentText(b, ct, fn);
                }, executor));
            }

            try {
                java.util.concurrent.CompletableFuture.allOf(extractionFutures.toArray(new java.util.concurrent.CompletableFuture[0]))
                        .get(45, java.util.concurrent.TimeUnit.SECONDS);
            } catch (Exception ex) {
                log.warn("Multi-file text extraction timeout or error: {}. Assembling available extracted texts.", ex.getMessage());
            }

            List<String> individualTexts = new ArrayList<>();
            List<Map<String, String>> perFileMetadata = new ArrayList<>();
            Set<String> distinctNormalizedPatientNames = new LinkedHashSet<>();

            for (int i = 0; i < files.size(); i++) {
                String t = extractionFutures.get(i).getNow("");
                individualTexts.add(t != null ? t : "");
                Map<String, String> m = extractDocumentMetadata(t);
                perFileMetadata.add(m);
                String pName = m.get("patientName");
                if (pName != null && !pName.isBlank()) {
                    String clean = stripAccents(pName).toLowerCase().replaceAll("[^a-z0-9]", " ").trim();
                    if (!clean.isEmpty()) {
                        distinctNormalizedPatientNames.add(clean);
                    }
                }
            }

            boolean isMultiPatient = (files.size() > 1 && distinctNormalizedPatientNames.size() > 1);
            if (!isMultiPatient && files.size() > 1) {
                Set<String> genders = new HashSet<>();
                Set<String> sids = new HashSet<>();
                for (Map<String, String> m : perFileMetadata) {
                    String g = m.get("patientGender");
                    if (g != null && !g.isBlank()) genders.add(g.toLowerCase().trim());
                    String s = m.get("sidCode");
                    if (s != null && !s.isBlank()) sids.add(s.toLowerCase().trim());
                }
                if (genders.size() > 1 && sids.size() > 1) {
                    isMultiPatient = true;
                }
            }

            // Pipelined Asynchronous Cloud Storage Upload
            final byte[] uploadBytes;
            final String uploadName;
            final String uploadType;
            if (files.size() == 1) {
                uploadBytes = filesBytesList.get(0);
                uploadName = fileNames.get(0);
                uploadType = contentTypes.get(0);
            } else {
                byte[] zipBytes = null;
                try (java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                     java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(baos)) {
                    for (int i = 0; i < files.size(); i++) {
                        String entryName = (i + 1) + "_" + fileNames.get(i).replaceAll("[^a-zA-Z0-9._-]", "_");
                        java.util.zip.ZipEntry entry = new java.util.zip.ZipEntry(entryName);
                        zos.putNextEntry(entry);
                        zos.write(filesBytesList.get(i));
                        zos.closeEntry();
                    }
                    zos.finish();
                    zipBytes = baos.toByteArray();
                } catch (Exception zipEx) {
                    log.warn("Could not create multi-file ZIP archive: {}. Falling back to primary file.", zipEx.getMessage());
                }
                if (zipBytes != null && zipBytes.length > 0) {
                    uploadBytes = zipBytes;
                    uploadName = "Ho_So_Tong_Hop_" + files.size() + "_Tep.zip";
                    uploadType = "application/zip";
                } else {
                    uploadBytes = filesBytesList.get(0);
                    uploadName = fileNames.get(0);
                    uploadType = contentTypes.get(0);
                }
            }
            final UUID uploadUserId = user.getId();

            // 4c. Multi-Patient Clinical Segregation Branch
            if (isMultiPatient) {
                log.info("🚨 [MULTI-PATIENT DETECTED] Found {} distinct patient records across {} files. Executing clinical segregation pipeline.",
                        distinctNormalizedPatientNames.size(), files.size());

                for (int i = 0; i < files.size(); i++) {
                    medicalDocumentValidator.validateDocument(filesBytesList.get(i), contentTypes.get(i), individualTexts.get(i), fileNames.get(i));
                }

                List<java.util.concurrent.CompletableFuture<com.mediassist.dto.DocumentPatientAnalysisDto>> individualFutures = new ArrayList<>();
                for (int i = 0; i < files.size(); i++) {
                    final int idx = i;
                    final byte[] b = filesBytesList.get(idx);
                    final String ct = contentTypes.get(idx);
                    final String fn = fileNames.get(idx);
                    final String txt = individualTexts.get(idx);
                    individualFutures.add(java.util.concurrent.CompletableFuture.supplyAsync(() -> {
                        try {
                            return analyzeIndividualDocument(b, ct, fn, txt);
                        } catch (Exception ex) {
                            log.error("Error analyzing individual document {}: {}", fn, ex.getMessage(), ex);
                            com.mediassist.dto.DocumentPatientAnalysisDto errDto = new com.mediassist.dto.DocumentPatientAnalysisDto();
                            errDto.setSourceFileName(fn);
                            errDto.setPatientName("Tệp: " + fn);
                            errDto.setClinicalSummary("Không thể phân tích độc lập tệp " + fn + ": " + ex.getMessage());
                            errDto.setPlainLanguageExplanation("Đã xảy ra sự cố khi phân tích riêng tệp này.");
                            return errDto;
                        }
                    }, executor));
                }

                try {
                    java.util.concurrent.CompletableFuture.allOf(individualFutures.toArray(new java.util.concurrent.CompletableFuture[0]))
                            .get(60, java.util.concurrent.TimeUnit.SECONDS);
                } catch (Exception ex) {
                    log.warn("Multi-patient individual analysis timeout: {}. Continuing with available results.", ex.getMessage());
                }

                List<com.mediassist.dto.DocumentPatientAnalysisDto> patientAnalyses = new ArrayList<>();
                for (var f : individualFutures) {
                    try {
                        patientAnalyses.add(f.get());
                    } catch (Exception ex) {
                        log.error("Failed to retrieve individual patient analysis: {}", ex.getMessage());
                    }
                }

                StringBuilder sumSb = new StringBuilder();
                sumSb.append(String.format("🚨 PHÁT HIỆN HỒ SƠ Y TẾ CỦA %d BỆNH NHÂN KHÁC NHAU TRONG CÙNG ĐỢT QUÉT:\n\n", patientAnalyses.size()));
                for (int i = 0; i < patientAnalyses.size(); i++) {
                    com.mediassist.dto.DocumentPatientAnalysisDto p = patientAnalyses.get(i);
                    String pName = (p.getPatientName() != null && !p.getPatientName().isBlank()) ? p.getPatientName() : ("Bệnh nhân " + (i + 1));
                    String pAgeGender = ((p.getPatientAge() != null ? p.getPatientAge() + " tuổi" : "") + (p.getPatientGender() != null ? ((p.getPatientAge() != null ? " - " : "") + p.getPatientGender()) : "")).trim();
                    sumSb.append(String.format("• Hồ sơ %d: %s%s (Tệp: %s) ➔ Chuyên khoa đề xuất: %s. %s\n",
                            (i + 1), pName, (!pAgeGender.isEmpty() ? " (" + pAgeGender + ")" : ""),
                            p.getSourceFileName(),
                            p.getRecommendedSpecialtyName() != null ? p.getRecommendedSpecialtyName() : "Tổng quát",
                            (p.getIndicators() == null || p.getIndicators().isEmpty()) ? "Không ghi nhận chỉ số bất thường." : ("Ghi nhận " + p.getIndicators().size() + " chỉ số cần lưu ý.")));
                }
                sumSb.append("\n⚠️ Để bảo đảm an toàn y tế và không chỉ định sai bác sĩ điều trị, MediAssist-AI đã tự động phân tách độc lập hồ sơ, chỉ số xét nghiệm và bác sĩ chuyên khoa tương ứng cho từng người bệnh theo các thẻ bên dưới.");

                StringBuilder expSb = new StringBuilder();
                expSb.append(String.format("Hệ thống phát hiện tài liệu tải lên chứa kết quả y tế của %d người bệnh khác nhau. Để đảm bảo an toàn y khoa và phác đồ chính xác, AI đã tự động phân tách thành %d hồ sơ riêng biệt. Vui lòng bấm vào từng thẻ người bệnh để theo dõi chỉ số lâm sàng chi tiết và kết nối với bác sĩ chuyên khoa phù hợp.",
                        patientAnalyses.size(), patientAnalyses.size()));

                List<AbnormalIndicatorDto> combinedIndicators = new ArrayList<>();
                List<DoctorMatchDto> combinedDoctors = new ArrayList<>();
                List<String> combinedQuestions = new ArrayList<>();
                for (com.mediassist.dto.DocumentPatientAnalysisDto p : patientAnalyses) {
                    if (p.getIndicators() != null) {
                        p.setIndicators(evaluateAndFlagPanicValues(p.getIndicators()));
                        boolean pPanic = containsCriticalPanic(p.getIndicators());
                        p.setCriticalPanic(pPanic);
                        if (pPanic && p.getClinicalSummary() != null && !p.getClinicalSummary().contains("CRITICAL PANIC VALUE")) {
                            p.setClinicalSummary(CRITICAL_PANIC_WARNING + p.getClinicalSummary());
                        }
                        combinedIndicators.addAll(p.getIndicators());
                    }
                    if (p.getMatchedDoctors() != null) {
                        for (DoctorMatchDto d : p.getMatchedDoctors()) {
                            if (combinedDoctors.stream().noneMatch(cd -> cd.getDoctorId().equals(d.getDoctorId()))) {
                                combinedDoctors.add(d);
                            }
                        }
                    }
                    if (p.getSuggestedQuestions() != null) {
                        for (String q : p.getSuggestedQuestions()) {
                            if (!combinedQuestions.contains(q)) combinedQuestions.add(q);
                        }
                    }
                }

                String topSpecialtyName = "Đa Chuyên Khoa (" + patientAnalyses.size() + " người bệnh)";
                String topSpecialtySlug = "multi-specialty";
                String topDocReason = "Hệ thống đã phân loại và đề xuất bác sĩ chuyên khoa riêng biệt cho từng người bệnh để đảm bảo an toàn y tế.";

                if (!isReanalyzingStaleOffline || existingDoc == null || existingDoc.getStoragePath() == null || existingDoc.getStoragePath().isBlank()) {
                    try {
                        storagePath = storageService.uploadDocument(uploadBytes, uploadName, uploadType, uploadUserId);
                    } catch (Exception uploadEx) {
                        log.warn("Storage upload failed for multi-patient batch: {}. Continuing without permanent storage URL.", uploadEx.getMessage());
                    }
                } else if (isReanalyzingStaleOffline && existingDoc != null) {
                    storagePath = existingDoc.getStoragePath();
                }

                if (isReanalyzingStaleOffline && existingDoc != null) {
                    medDoc = existingDoc;
                    medDoc.setFileName(fileName);
                    medDoc.setFileSizeBytes(size);
                    medDoc.setContentType(contentType);
                    medDoc.setStatus("PROCESSED");
                    medDoc.setStoragePath(storagePath);
                    medDoc.setValidMedical(true);
                    medicalDocumentRepository.save(medDoc);
                } else {
                    try {
                        medDoc = new MedicalDocument();
                        medDoc.setUser(user);
                        medDoc.setFileName(fileName);
                        medDoc.setFileSizeBytes(size);
                        medDoc.setContentType(contentType);
                        medDoc.setStatus("PROCESSED");
                        medDoc.setStoragePath(storagePath);
                        medDoc.setFileHash(fileHash);
                        medDoc.setValidMedical(true);
                        medDoc = medicalDocumentRepository.save(medDoc);
                    } catch (org.springframework.dao.DataIntegrityViolationException dive) {
                        if (quotaDeducted) {
                            try {
                                userRepository.restoreScanQuota(user.getId());
                                quotaDeducted = false;
                            } catch (Exception ignored) {}
                        }
                        for (int attempt = 0; attempt < 5; attempt++) {
                            Optional<MedicalDocument> winnerDoc = medicalDocumentRepository.findFirstByUserIdAndFileHashOrderByCreatedAtDesc(user.getId(), fileHash);
                            if (winnerDoc.isPresent()) {
                                DocumentAnalysisResponse cached = buildCachedResponse(winnerDoc.get(), fileName);
                                if (cached != null) {
                                    cached.setFilesCount(files.size());
                                    cached.setFileNames(fileNames);
                                    return cached;
                                }
                            }
                            try { Thread.sleep(150); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); break; }
                        }
                        throw dive;
                    }
                }

                Map<String, String> metadataMap = new LinkedHashMap<>();
                if (!patientAnalyses.isEmpty()) {
                    com.mediassist.dto.DocumentPatientAnalysisDto first = patientAnalyses.get(0);
                    metadataMap.put("hospitalName", first.getHospitalName());
                    metadataMap.put("departmentName", first.getDepartmentName());
                    metadataMap.put("orderingDoctor", first.getOrderingDoctor());
                    metadataMap.put("testDate", first.getTestDate());
                    metadataMap.put("sidCode", first.getSidCode());
                    metadataMap.put("patientName", first.getPatientName());
                    metadataMap.put("patientAge", first.getPatientAge());
                    metadataMap.put("patientGender", first.getPatientGender());
                }
                boolean isBatchPanic = containsCriticalPanic(combinedIndicators);
                if (isBatchPanic && sumSb.indexOf("CRITICAL PANIC VALUE") == -1) {
                    sumSb.insert(0, CRITICAL_PANIC_WARNING);
                }
                metadataMap.put("multiPatientDetected", "true");
                metadataMap.put("isCriticalPanic", String.valueOf(isBatchPanic));
                metadataMap.put("doctorRecommendationReason", topDocReason);
                metadataMap.put("modelUsed", "Multi-Patient Clinical Segregation Engine");
                try {
                    metadataMap.put("patientAnalysesJson", objectMapper.writeValueAsString(patientAnalyses));
                } catch (Exception e) {
                    log.error("Failed to serialize patientAnalysesJson: {}", e.getMessage());
                }

                final MedicalDocument targetDoc = medDoc;
                Optional<DocumentAnalysis> existingAnalysisOpt = documentAnalysisRepository.findByDocumentId(targetDoc.getId());
                DocumentAnalysis analysis = existingAnalysisOpt.orElseGet(() -> {
                    DocumentAnalysis da = new DocumentAnalysis();
                    da.setDocument(targetDoc);
                    return da;
                });
                analysis.setClinicalSummary(sumSb.toString());
                analysis.setPlainLanguageExplanation(expSb.toString());
                analysis.setRecommendedSpecialtySlug(topSpecialtySlug);
                analysis.setRecommendedSpecialtyName(topSpecialtyName);
                try {
                    analysis.setMetadataJson(objectMapper.writeValueAsString(metadataMap));
                    analysis.setAbnormalIndicatorsJson(objectMapper.writeValueAsString(combinedIndicators));
                    analysis.setSuggestedQuestionsJson(objectMapper.writeValueAsString(combinedQuestions));
                } catch (Exception e) {
                    analysis.setAbnormalIndicatorsJson("[]");
                    analysis.setSuggestedQuestionsJson("[]");
                }
                documentAnalysisRepository.save(analysis);

                if (rateLimiterService != null) {
                    rateLimiterService.recordSuccessfulUpload(userEmail);
                }

                DocumentAnalysisResponse response = new DocumentAnalysisResponse();
                response.setDocumentId(medDoc.getId());
                response.setFileName(fileName);
                response.setFileSizeBytes(size);
                response.setContentType(contentType);
                response.setClinicalSummary(sumSb.toString());
                response.setPlainLanguageExplanation(expSb.toString());
                response.setIndicators(combinedIndicators);
                response.setRecommendedSpecialtySlug(topSpecialtySlug);
                response.setRecommendedSpecialtyName(topSpecialtyName);
                response.setSuggestedQuestions(combinedQuestions);
                response.setMatchedDoctors(combinedDoctors);
                response.setHasFile(storagePath != null && !storagePath.isBlank());
                response.setCachedResult(false);
                response.setModelUsed("Multi-Patient Clinical Segregation Engine");
                response.setDoctorRecommendationReason(topDocReason);
                response.setFilesCount(files.size());
                response.setFileNames(fileNames);
                response.setMultiPatientDetected(true);
                response.setPatientAnalyses(patientAnalyses);
                response.setCriticalPanic(isBatchPanic);
                if (!patientAnalyses.isEmpty()) {
                    com.mediassist.dto.DocumentPatientAnalysisDto first = patientAnalyses.get(0);
                    response.setHospitalName(first.getHospitalName());
                    response.setDepartmentName(first.getDepartmentName());
                    response.setOrderingDoctor(first.getOrderingDoctor());
                    response.setTestDate(first.getTestDate());
                    response.setSidCode(first.getSidCode());
                    response.setPatientName(first.getPatientName());
                    response.setPatientAge(first.getPatientAge());
                    response.setPatientGender(first.getPatientGender());
                }
                applyClinicalUrgency(response);
                return response;
            }

            // Single patient or homogeneous multi-file batch continues below:
            String extractedText;
            if (files.size() == 1) {
                extractedText = individualTexts.get(0);
            } else {
                StringBuilder sb = new StringBuilder();
                sb.append(String.format("[HỒ SƠ Y TẾ TỔNG HỢP: %d TÀI LIỆU ĐÍNH KÈM]\n\n", files.size()));
                for (int i = 0; i < files.size(); i++) {
                    String t = individualTexts.get(i);
                    sb.append(String.format("=== TÀI LIỆU %d/%d: %s (%s) ===\n%s\n\n",
                            (i + 1), files.size(), fileNames.get(i), contentTypes.get(i),
                            (t != null && !t.isBlank() ? t : "(Không trích xuất được nội dung)")));
                }
                extractedText = sb.toString().trim();
            }

            // 5. Gatekeeper Validation (Readability + Clinical Sieve on combined text)
            medicalDocumentValidator.validateDocument(filesBytesList.get(0), contentTypes.get(0), extractedText, fileName);

            // 6. Dynamic Metadata Extraction from raw text
            Map<String, String> rawMeta = extractDocumentMetadata(extractedText);
            String patientGender = rawMeta.get("patientGender");

            // 7. Comprehensive Lab Scanning across all files
            List<AbnormalIndicatorDto> parsedIndicators = parseIndicators(extractedText, fileName, patientGender);

            // 7b. Evidence-Grounding: Match indicators against LOINC/BYT ontology (QĐ 3280/QĐ-BYT)
            parsedIndicators = enrichWithOntology(parsedIndicators);

            // 8. Smart Clinical Windowing for Verbose Documents
            String clinicalContext = distillClinicalContext(extractedText, fileName, parsedIndicators);

            // 8b. Pre-RAG Semantic Retrieval
            String preRagQuery = buildInitialDoctorQuery(parsedIndicators, clinicalContext);
            List<DoctorMatchDto> preRagCandidates = (profileLocation != null)
                    ? doctorSemanticSearchService.searchDoctors(preRagQuery, 4, null, null, profileLocation)
                    : doctorSemanticSearchService.searchDoctors(preRagQuery, 4);

            // 9. AI-First Clinical Reasoning via Gemini / OpenRouter (Strict Vector-RAG over pgvector KB)
            com.mediassist.ai.ClinicalAiResult ragResult = executeDocumentRagAnalysis(
                    clinicalContext, fileName, preRagCandidates, parsedIndicators, preRagQuery, patientContext.promptBlock());

            // 9b. Pipelined Asynchronous Cloud Storage Upload (Lazy - only after AI succeeds)
            if (!isReanalyzingStaleOffline || existingDoc == null || existingDoc.getStoragePath() == null || existingDoc.getStoragePath().isBlank()) {
                java.util.function.Supplier<String> uploadSupplier = () -> {
                    try {
                        return storageService.uploadDocument(uploadBytes, uploadName, uploadType, uploadUserId);
                    } catch (Exception uploadEx) {
                        log.warn("Non-fatal error in asynchronous cloud storage upload: {}. Will fallback synchronously.", uploadEx.getMessage());
                        return null;
                    }
                };
                asyncStorageUploadFuture = (medicalOcrExecutor != null)
                        ? java.util.concurrent.CompletableFuture.supplyAsync(uploadSupplier, medicalOcrExecutor)
                        : java.util.concurrent.CompletableFuture.supplyAsync(uploadSupplier);
            }

            // 10. Derive specialty and findings strictly from AI reasoning with clinical safety gating
            PostRagClinicalOutcome outcome = resolvePostRagOutcome(ragResult, parsedIndicators, preRagCandidates, fileName, profileLocation);
            List<AbnormalIndicatorDto> indicators = outcome.indicators();
            boolean isCriticalPanic = outcome.criticalPanic();
            String specialtySlug = outcome.specialtySlug();
            String specialtyName = outcome.specialtyName();
            List<DoctorMatchDto> matchedDoctors = outcome.matchedDoctors();
            String clinicalSummary = outcome.clinicalSummary();
            String plainExplanation = outcome.plainExplanation();
            List<String> suggestedQuestions = outcome.suggestedQuestions();

            // Dynamic Metadata Consolidation
            String finalHospital = (ragResult.getHospitalName() != null && !ragResult.getHospitalName().isBlank())
                    ? ragResult.getHospitalName() : rawMeta.get("hospitalName");
            String finalDept = (ragResult.getDepartmentName() != null && !ragResult.getDepartmentName().isBlank())
                    ? ragResult.getDepartmentName() : rawMeta.get("departmentName");
            String finalDoc = (ragResult.getOrderingDoctor() != null && !ragResult.getOrderingDoctor().isBlank())
                    ? ragResult.getOrderingDoctor() : rawMeta.get("orderingDoctor");
            String finalDate = (ragResult.getTestDate() != null && !ragResult.getTestDate().isBlank())
                    ? ragResult.getTestDate() : rawMeta.get("testDate");
            String finalSid = (ragResult.getSidCode() != null && !ragResult.getSidCode().isBlank())
                    ? ragResult.getSidCode() : rawMeta.get("sidCode");
            String finalPat = (ragResult.getPatientName() != null && !ragResult.getPatientName().isBlank())
                    ? ragResult.getPatientName() : rawMeta.get("patientName");
            String finalAge = (ragResult.getPatientAge() != null && !ragResult.getPatientAge().isBlank())
                    ? ragResult.getPatientAge() : rawMeta.get("patientAge");
            String finalGender = (ragResult.getPatientGender() != null && !ragResult.getPatientGender().isBlank())
                    ? ragResult.getPatientGender() : rawMeta.get("patientGender");
            String finalDev = (ragResult.getDeviceModel() != null && !ragResult.getDeviceModel().isBlank())
                    ? ragResult.getDeviceModel() : rawMeta.get("deviceModel");

            // Await async cloud storage upload
            if (asyncStorageUploadFuture != null) {
                try {
                    storagePath = asyncStorageUploadFuture.get(10, java.util.concurrent.TimeUnit.SECONDS);
                } catch (Exception ex) {
                    log.warn("Async storage upload exceeded timeout: {}. Attempting synchronous fallback.", ex.getMessage());
                    try {
                        storagePath = storageService.uploadDocument(uploadBytes, uploadName, uploadType, uploadUserId);
                    } catch (Exception syncEx) {
                        log.warn("Synchronous storage fallback also failed: {}. Continuing without permanent storage URL.", syncEx.getMessage());
                    }
                }
            } else if (isReanalyzingStaleOffline && existingDoc != null) {
                storagePath = existingDoc.getStoragePath();
            }

            // 11. LAZY CLOUD UPLOAD & PERSISTENCE
            // Architecture Rule: ONLY persist to Cloud/EMR when analysis has succeeded!
            if (isReanalyzingStaleOffline && existingDoc != null) {
                medDoc = existingDoc;
                medDoc.setFileName(fileName);
                medDoc.setFileSizeBytes(size);
                medDoc.setContentType(contentType);
                medDoc.setStatus("PROCESSED");
                medDoc.setStoragePath(storagePath);
                medDoc.setValidMedical(true);
                medicalDocumentRepository.save(medDoc);
            } else {
                try {
                    medDoc = new MedicalDocument();
                    medDoc.setUser(user);
                    medDoc.setFileName(fileName);
                    medDoc.setFileSizeBytes(size);
                    medDoc.setContentType(contentType);
                    medDoc.setStatus("PROCESSED");
                    medDoc.setStoragePath(storagePath);
                    medDoc.setFileHash(fileHash);
                    medDoc.setValidMedical(true);
                    medDoc = medicalDocumentRepository.save(medDoc);
                } catch (org.springframework.dao.DataIntegrityViolationException dive) {
                    log.warn("⚡ [RACE CONDITION RECOVERY] Concurrent duplicate upload detected for user {} with file hash {}. Rolling back duplicate and serving winner cached record.", userEmail, fileHash);
                    // 1. Compensating action: Restore scan quota that was deducted for this request
                    if (quotaDeducted) {
                        try {
                            userRepository.restoreScanQuota(user.getId());
                            quotaDeducted = false;
                            log.info("💳 [RACE RECOVERY] Restored deducted quota for duplicate upload of user {}", userEmail);
                        } catch (Exception restoreEx) {
                            log.error("Failed to restore quota during deduplication collision recovery: {}", restoreEx.getMessage());
                        }
                    }
                    // 2. Compensating action: Clean up redundant cloud storage upload
                    if (storagePath != null) {
                        try {
                            storageService.deleteDocument(storagePath);
                            storagePath = null;
                        } catch (Exception delEx) {
                            log.error("Failed to delete duplicate storage file: {}", delEx.getMessage());
                        }
                    }
                    // 3. Gracefully retrieve the winning document and return its cached analysis
                    for (int attempt = 0; attempt < 5; attempt++) {
                        Optional<MedicalDocument> winnerDoc = medicalDocumentRepository.findFirstByUserIdAndFileHashOrderByCreatedAtDesc(user.getId(), fileHash);
                        if (winnerDoc.isPresent()) {
                            DocumentAnalysisResponse cached = buildCachedResponse(winnerDoc.get(), fileName);
                            if (cached != null) {
                                log.info("⚡ [RACE RECOVERY SUCCESS] Successfully returned concurrent winner analysis for user {}", userEmail);
                                cached.setFilesCount(files.size());
                                cached.setFileNames(fileNames);
                                return cached;
                            }
                        }
                        try {
                            Thread.sleep(150);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    }
                    throw dive;
                }
            }

            Map<String, String> metadataMap = new LinkedHashMap<>();
            metadataMap.put("hospitalName", finalHospital);
            metadataMap.put("departmentName", finalDept);
            metadataMap.put("orderingDoctor", finalDoc);
            metadataMap.put("testDate", finalDate);
            metadataMap.put("sidCode", finalSid);
            metadataMap.put("patientName", finalPat);
            metadataMap.put("patientAge", finalAge);
            metadataMap.put("patientGender", finalGender);
            metadataMap.put("deviceModel", finalDev);
            metadataMap.put("multiPatientDetected", "false");
            metadataMap.put("isCriticalPanic", String.valueOf(isCriticalPanic));
            if (ragResult.getRecommendedDoctorId() != null) {
                metadataMap.put("recommendedDoctorId", ragResult.getRecommendedDoctorId().toString());
            }
            if (ragResult.getDoctorRecommendationReason() != null && !ragResult.getDoctorRecommendationReason().isBlank()) {
                metadataMap.put("doctorRecommendationReason", ragResult.getDoctorRecommendationReason());
            }
            if (ragResult.getModelUsed() != null && !ragResult.getModelUsed().isBlank()) {
                metadataMap.put("modelUsed", ragResult.getModelUsed());
            }

            final MedicalDocument targetDoc = medDoc;
            Optional<DocumentAnalysis> existingAnalysisOpt = documentAnalysisRepository.findByDocumentId(targetDoc.getId());
            DocumentAnalysis analysis = existingAnalysisOpt.orElseGet(() -> {
                DocumentAnalysis da = new DocumentAnalysis();
                da.setDocument(targetDoc);
                return da;
            });
            analysis.setClinicalSummary(clinicalSummary);
            analysis.setPlainLanguageExplanation(plainExplanation);
            analysis.setRecommendedSpecialtySlug(specialtySlug);
            analysis.setRecommendedSpecialtyName(specialtyName);

            try {
                analysis.setMetadataJson(objectMapper.writeValueAsString(metadataMap));
                analysis.setAbnormalIndicatorsJson(objectMapper.writeValueAsString(indicators));
                analysis.setSuggestedQuestionsJson(objectMapper.writeValueAsString(suggestedQuestions));
            } catch (Exception e) {
                analysis.setAbnormalIndicatorsJson("[]");
                analysis.setSuggestedQuestionsJson("[]");
            }
            documentAnalysisRepository.save(analysis);

            if (rateLimiterService != null) {
                rateLimiterService.recordSuccessfulUpload(userEmail);
            }

            // 12. Assemble Response DTO
            DocumentAnalysisResponse response = new DocumentAnalysisResponse();
            response.setDocumentId(medDoc.getId());
            response.setFileName(fileName);
            response.setFileSizeBytes(size);
            response.setContentType(contentType);
            response.setClinicalSummary(clinicalSummary);
            response.setPlainLanguageExplanation(plainExplanation);
            response.setIndicators(indicators);
            response.setRecommendedSpecialtySlug(specialtySlug);
            response.setRecommendedSpecialtyName(specialtyName);
            response.setSuggestedQuestions(suggestedQuestions);
            response.setMatchedDoctors(matchedDoctors);
            response.setHasFile(storagePath != null && !storagePath.isBlank());
            response.setCachedResult(false);
            response.setModelUsed(ragResult.getModelUsed());
            response.setDoctorRecommendationReason(ragResult.getDoctorRecommendationReason());
            response.setFilesCount(files.size());
            response.setFileNames(fileNames);

            // Dynamic Clinical Metadata
            response.setHospitalName(finalHospital);
            response.setDepartmentName(finalDept);
            response.setOrderingDoctor(finalDoc);
            response.setTestDate(finalDate);
            response.setSidCode(finalSid);
            response.setPatientName(finalPat);
            response.setPatientAge(finalAge);
            response.setPatientGender(finalGender);
            response.setDeviceModel(finalDev);
            response.setPiiProtected(ragResult.isPiiProtected());
            response.setPiiEntitiesCount(ragResult.getPiiEntitiesCount());
            response.setPiiMaskedTypes(ragResult.getPiiMaskedTypes());
            response.setCriticalPanic(isCriticalPanic);
            applyClinicalUrgency(response);
            // 13. Record AI FinOps Token Usage & Execution Trace
            if (aiUsageAnalyticsService != null) {
                try {
                    String usedModel = ragResult.getModelUsed() != null ? ragResult.getModelUsed() : "gemini-3-flash-preview";
                    boolean offlineModel = usedModel.toLowerCase(java.util.Locale.ROOT).contains("deterministic")
                            || usedModel.toLowerCase(java.util.Locale.ROOT).contains("offline");
                    int promptTokens = ragResult.getPromptTokens() != null
                            ? ragResult.getPromptTokens()
                            : (offlineModel ? 0 : Math.max(150, (clinicalContext.length() / 4) + 200));
                    int completionTokens = ragResult.getCompletionTokens() != null
                            ? ragResult.getCompletionTokens()
                            : (offlineModel ? 0 : Math.max(150, ((clinicalSummary != null ? clinicalSummary.length() : 0) + (plainExplanation != null ? plainExplanation.length() : 0)) / 4));
                    String tokenSource = ragResult.getTokenSource() != null
                            ? ragResult.getTokenSource()
                            : (offlineModel ? "LOCAL_ZERO" : "ESTIMATED");
                    boolean rotatedOrFallback = ragResult.isFallbackUsed() || offlineModel;
                    com.mediassist.model.entity.AiTokenUsage.RequestStatus traceStatus = rotatedOrFallback
                            ? com.mediassist.model.entity.AiTokenUsage.RequestStatus.FALLBACK
                            : com.mediassist.model.entity.AiTokenUsage.RequestStatus.SUCCESS;
                    String safePreview = ragResult.getPromptPreview() != null ? ragResult.getPromptPreview() : fileName;

                    aiUsageAnalyticsService.recordUsageWithTrace(
                            com.mediassist.model.entity.AiTokenUsage.ServiceType.DOCUMENT_ANALYSIS,
                            usedModel,
                            promptTokens,
                            completionTokens,
                            tokenSource,
                            traceStatus,
                            rotatedOrFallback,
                            ragResult.getLatencyMs(),
                            ragResult.getRotationTrace(),
                            ragResult.getErrorMessage(),
                            safePreview,
                            user,
                            null
                    );
                } catch (Exception ex) {
                    log.warn("⚠️ Failed to record document analysis AI token usage: {}", ex.getMessage());
                }
            }

            return response;

        } catch (Exception e) {
            if (quotaDeducted) {
                try {
                    userRepository.restoreScanQuota(user.getId());
                    log.info("💳 [COMPENSATING ACTION] Restored 1 scan quota for user {} due to pipeline failure: {}", userEmail, e.getMessage());
                } catch (Exception restoreEx) {
                    log.error("Failed to restore scan quota for user {}: {}", userEmail, restoreEx.getMessage());
                }
            }
            if (storagePath == null && asyncStorageUploadFuture != null) {
                try {
                    storagePath = asyncStorageUploadFuture.getNow(null);
                } catch (Exception ignored) {}
            }
            if (storagePath != null) {
                log.warn("🚨 [ROLLBACK COMPENSATING ACTION] Pipeline failure after cloud upload. Deleting orphan storage object for document pipeline: {}", storagePath);
                try {
                    storageService.deleteDocument(storagePath);
                } catch (Exception deleteEx) {
                    log.error("Failed to delete orphan file: {}", deleteEx.getMessage());
                }
            }
            if (medDoc != null && medDoc.getId() != null) {
                try {
                    medicalDocumentRepository.delete(medDoc);
                } catch (Exception deleteDocEx) {
                    log.error("Failed to rollback saved medical document: {}", deleteDocEx.getMessage());
                }
            }
            if (rateLimiterService != null) {
                rateLimiterService.recordFailedUpload(userEmail);
            }
            if (aiUsageAnalyticsService != null) {
                try {
                    String errMsg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                    com.mediassist.model.entity.AiTokenUsage.RequestStatus errStatus =
                            errMsg.toLowerCase(java.util.Locale.ROOT).contains("timeout")
                                    ? com.mediassist.model.entity.AiTokenUsage.RequestStatus.TIMEOUT
                                    : com.mediassist.model.entity.AiTokenUsage.RequestStatus.ERROR;
                    aiUsageAnalyticsService.recordUsageWithTrace(
                            com.mediassist.model.entity.AiTokenUsage.ServiceType.DOCUMENT_ANALYSIS,
                            "pipeline-error",
                            0,
                            0,
                            "ESTIMATED",
                            errStatus,
                            false,
                            null,
                            null,
                            errMsg,
                            fileName,
                            user,
                            null
                    );
                } catch (Exception ignored) {}
            }
            throw e;
        }
    }

    /**
     * Instant document analysis preview for testing & Landing Page without requiring patient login or quota deduction.
     * Enforces strict medical validation, real PDF/OCR extraction, and real pgvector doctor matching.
     */
    public DocumentAnalysisResponse analyzeDocumentPreview(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new com.mediassist.common.AppException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "EMPTY_FILE",
                    "Tệp tin rỗng hoặc không có dữ liệu."
            );
        }
        return analyzeDocumentsPreview(java.util.Collections.singletonList(file));
    }

    public DocumentAnalysisResponse analyzeDocumentsPreview(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new com.mediassist.common.AppException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "EMPTY_FILE",
                    "Tệp tin rỗng hoặc không có dữ liệu."
            );
        }

        List<String> fileNames = new ArrayList<>();
        List<byte[]> filesBytesList = new ArrayList<>();
        List<String> contentTypes = new ArrayList<>();
        long totalSize = 0;

        for (int i = 0; i < files.size(); i++) {
            MultipartFile f = files.get(i);
            String fn = f.getOriginalFilename() != null ? f.getOriginalFilename() : ("document_" + (i + 1));
            fileNames.add(fn);
            byte[] b;
            try {
                b = f.getBytes();
            } catch (Exception e) {
                throw new com.mediassist.common.AppException(
                        org.springframework.http.HttpStatus.BAD_REQUEST,
                        "FILE_READ_ERROR",
                        "Không thể đọc dữ liệu tệp " + fn + ": " + e.getMessage()
                );
            }
            filesBytesList.add(b);
            String ct = f.getContentType() != null ? f.getContentType() : (fn.toLowerCase().endsWith(".pdf") ? "application/pdf" : "image/jpeg");
            contentTypes.add(ct);
            totalSize += f.getSize();
        }

        String rawFileName = (files.size() == 1)
                ? fileNames.get(0)
                : String.format("Bộ hồ sơ (%d tệp): %s", files.size(), String.join(", ", fileNames));
        String fileName = rawFileName.length() > 250 ? rawFileName.substring(0, 247) + "..." : rawFileName;
        String contentType = (files.size() == 1)
                ? contentTypes.get(0)
                : "multipart/mixed";
        long size = totalSize;

        log.info("🩺 [PREVIEW REAL SCAN] Ingesting {} document(s): '{}' ({} bytes)", files.size(), fileName, size);

        // 1. File Format & Magic Bytes Inspection
        for (int i = 0; i < files.size(); i++) {
            medicalDocumentValidator.validateFileHeader(filesBytesList.get(i), contentTypes.get(i), fileNames.get(i));
        }

        // 2. Parallel Extraction across files
        List<java.util.concurrent.CompletableFuture<String>> extractionFutures = new ArrayList<>();
        java.util.concurrent.Executor executor = (medicalOcrExecutor != null)
                ? medicalOcrExecutor
                : java.util.concurrent.ForkJoinPool.commonPool();

        for (int i = 0; i < files.size(); i++) {
            final int idx = i;
            final byte[] b = filesBytesList.get(idx);
            final String ct = contentTypes.get(idx);
            final String fn = fileNames.get(idx);
            extractionFutures.add(java.util.concurrent.CompletableFuture.supplyAsync(() -> {
                return extractDocumentText(b, ct, fn);
            }, executor));
        }

        try {
            java.util.concurrent.CompletableFuture.allOf(extractionFutures.toArray(new java.util.concurrent.CompletableFuture[0]))
                    .get(45, java.util.concurrent.TimeUnit.SECONDS);
        } catch (Exception ex) {
            log.warn("Multi-file preview extraction timeout or error: {}", ex.getMessage());
        }

        String extractedText;
        if (files.size() == 1) {
            extractedText = extractionFutures.get(0).getNow("");
        } else {
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("[HỒ SƠ Y TẾ TỔNG HỢP: %d TÀI LIỆU ĐÍNH KÈM]\n\n", files.size()));
            for (int i = 0; i < files.size(); i++) {
                String t = extractionFutures.get(i).getNow("");
                sb.append(String.format("=== TÀI LIỆU %d/%d: %s (%s) ===\n%s\n\n",
                        (i + 1), files.size(), fileNames.get(i), contentTypes.get(i),
                        (t != null && !t.isBlank() ? t : "(Không trích xuất được nội dung)")));
            }
            extractedText = sb.toString().trim();
        }

        // 3. Strict Gatekeeper Validation
        medicalDocumentValidator.validateDocument(filesBytesList.get(0), contentTypes.get(0), extractedText, fileName);

        // 4. Dynamic Metadata Extraction
        Map<String, String> rawMeta = extractDocumentMetadata(extractedText);
        String patientGender = rawMeta.get("patientGender");

        // 5. Comprehensive Lab Scanning across all files
        List<AbnormalIndicatorDto> parsedIndicators = parseIndicators(extractedText, fileName, patientGender);

        // 5b. Evidence-Grounding: Match indicators against LOINC/BYT ontology (QĐ 3280/QĐ-BYT)
        parsedIndicators = enrichWithOntology(parsedIndicators);

        // 6. Smart Clinical Windowing
        String clinicalContext = distillClinicalContext(extractedText, fileName, parsedIndicators);

        // 7. Pre-RAG Semantic Retrieval
        String preRagQuery = buildInitialDoctorQuery(parsedIndicators, clinicalContext);
        List<DoctorMatchDto> preRagCandidates = doctorSemanticSearchService.searchDoctors(preRagQuery, 4);

        // 8. AI-First Clinical Reasoning (Strict Vector-RAG over pgvector KB)
        com.mediassist.ai.ClinicalAiResult ragResult = executeDocumentRagAnalysis(
                clinicalContext, fileName, preRagCandidates, parsedIndicators, preRagQuery);

        // 9. Derive specialty and findings
        PostRagClinicalOutcome outcome = resolvePostRagOutcome(ragResult, parsedIndicators, preRagCandidates, fileName);
        List<AbnormalIndicatorDto> indicators = outcome.indicators();
        boolean isCriticalPanic = outcome.criticalPanic();
        String specialtySlug = outcome.specialtySlug();
        String specialtyName = outcome.specialtyName();
        List<DoctorMatchDto> matchedDoctors = outcome.matchedDoctors();
        String clinicalSummary = outcome.clinicalSummary();
        String plainExplanation = outcome.plainExplanation();
        List<String> suggestedQuestions = outcome.suggestedQuestions();

        // Dynamic Metadata Consolidation
        String finalHospital = (ragResult.getHospitalName() != null && !ragResult.getHospitalName().isBlank())
                ? ragResult.getHospitalName() : rawMeta.get("hospitalName");
        String finalDept = (ragResult.getDepartmentName() != null && !ragResult.getDepartmentName().isBlank())
                ? ragResult.getDepartmentName() : rawMeta.get("departmentName");
        String finalDoc = (ragResult.getOrderingDoctor() != null && !ragResult.getOrderingDoctor().isBlank())
                ? ragResult.getOrderingDoctor() : rawMeta.get("orderingDoctor");
        String finalDate = (ragResult.getTestDate() != null && !ragResult.getTestDate().isBlank())
                ? ragResult.getTestDate() : rawMeta.get("testDate");
        String finalSid = (ragResult.getSidCode() != null && !ragResult.getSidCode().isBlank())
                ? ragResult.getSidCode() : rawMeta.get("sidCode");
        String finalPat = (ragResult.getPatientName() != null && !ragResult.getPatientName().isBlank())
                ? ragResult.getPatientName() : rawMeta.get("patientName");
        String finalAge = (ragResult.getPatientAge() != null && !ragResult.getPatientAge().isBlank())
                ? ragResult.getPatientAge() : rawMeta.get("patientAge");
        String finalGender = (ragResult.getPatientGender() != null && !ragResult.getPatientGender().isBlank())
                ? ragResult.getPatientGender() : rawMeta.get("patientGender");
        String finalDev = (ragResult.getDeviceModel() != null && !ragResult.getDeviceModel().isBlank())
                ? ragResult.getDeviceModel() : rawMeta.get("deviceModel");

        DocumentAnalysisResponse response = new DocumentAnalysisResponse();
        response.setDocumentId(UUID.randomUUID());
        response.setFileName(fileName);
        response.setFileSizeBytes(size);
        response.setContentType(contentType);
        response.setClinicalSummary(clinicalSummary);
        response.setPlainLanguageExplanation(plainExplanation);
        response.setIndicators(indicators);
        response.setRecommendedSpecialtySlug(specialtySlug);
        response.setRecommendedSpecialtyName(specialtyName);
        response.setSuggestedQuestions(suggestedQuestions);
        response.setMatchedDoctors(matchedDoctors);
        response.setCachedResult(false);
        response.setModelUsed(ragResult.getModelUsed());
        response.setDoctorRecommendationReason(ragResult.getDoctorRecommendationReason());
        response.setFilesCount(files.size());
        response.setFileNames(fileNames);

        // Dynamic Clinical Metadata
        response.setHospitalName(finalHospital);
        response.setDepartmentName(finalDept);
        response.setOrderingDoctor(finalDoc);
        response.setTestDate(finalDate);
        response.setSidCode(finalSid);
        response.setPatientName(finalPat);
        response.setPatientAge(finalAge);
        response.setPatientGender(finalGender);
        response.setDeviceModel(finalDev);
        response.setPiiProtected(ragResult.isPiiProtected());
        response.setPiiEntitiesCount(ragResult.getPiiEntitiesCount());
        response.setPiiMaskedTypes(ragResult.getPiiMaskedTypes());
        response.setCriticalPanic(isCriticalPanic);
        applyClinicalUrgency(response);

        return response;
    }

    @Transactional(readOnly = true)
    public com.mediassist.dto.UserQuotaDto getUserQuota(String userEmail) {
        if (userEmail == null || userEmail.isBlank()) {
            throw new com.mediassist.common.AppException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "UNAUTHORIZED",
                    "Vui lòng đăng nhập tài khoản."
            );
        }
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new com.mediassist.common.AppException(
                        org.springframework.http.HttpStatus.NOT_FOUND,
                        "USER_NOT_FOUND",
                        "Người dùng không tồn tại trên hệ thống."
                ));

        boolean isVip = user.isVipActive();
        return new com.mediassist.dto.UserQuotaDto(
                user.getScanQuota(),
                user.getSubscriptionTier(),
                user.getVipValidUntil(),
                isVip,
                user.hasScanQuota()
        );
    }

    @Transactional
    public UserQuotaDto purchaseQuota(String userEmail, PurchaseQuotaRequest request) {
        if (userEmail == null || userEmail.isBlank()) {
            throw new com.mediassist.common.AppException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "UNAUTHORIZED",
                    "Vui lòng đăng nhập tài khoản."
            );
        }
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new com.mediassist.common.AppException(
                        org.springframework.http.HttpStatus.NOT_FOUND,
                        "USER_NOT_FOUND",
                        "Người dùng không tồn tại trên hệ thống."
                ));
        EmailVerificationGuard.requireVerifiedPatient(user);

        String pkg = request.getPackageId() != null ? request.getPackageId().toUpperCase() : "BASIC_5";
        LocalDateTime now = LocalDateTime.now();

        switch (pkg) {
            case "VIP_MONTHLY" -> {
                user.setSubscriptionTier("VIP_MONTHLY");
                LocalDateTime validUntil = (user.getVipValidUntil() != null && user.getVipValidUntil().isAfter(now))
                        ? user.getVipValidUntil().plusDays(30)
                        : now.plusDays(30);
                user.setVipValidUntil(validUntil);
                log.info("💎 [PURCHASE] User {} subscribed to VIP_MONTHLY until {}", userEmail, validUntil);
            }
            case "VIP_ENTERPRISE" -> {
                user.setSubscriptionTier("VIP_ENTERPRISE");
                LocalDateTime validUntil = (user.getVipValidUntil() != null && user.getVipValidUntil().isAfter(now))
                        ? user.getVipValidUntil().plusDays(90)
                        : now.plusDays(90);
                user.setVipValidUntil(validUntil);
                log.info("💎 [PURCHASE] User {} subscribed to VIP_ENTERPRISE until {}", userEmail, validUntil);
            }
            default -> { // BASIC_5
                user.setScanQuota(user.getScanQuota() + 5);
                if (user.getSubscriptionTier() == null) {
                    user.setSubscriptionTier("BASIC");
                }
                log.info("💳 [PURCHASE] User {} purchased +5 scan quota. Total quota: {}", userEmail, user.getScanQuota());
            }
        }

        User updated = userRepository.save(user);
        boolean isVip = updated.isVipActive();
        return new UserQuotaDto(
                updated.getScanQuota(),
                updated.getSubscriptionTier(),
                updated.getVipValidUntil(),
                isVip,
                updated.hasScanQuota()
        );
    }

    private String calculateSha256(byte[] data) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(data);
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            return UUID.randomUUID().toString();
        }
    }

    /**
     * Extracts administrative clinical metadata directly from the document header lines:
     * Hospital Name, Department, Ordering Doctor, Test Date, SID, Patient Name, Age, Gender, Device Model.
     */
    public Map<String, String> extractDocumentMetadata(String text) {
        Map<String, String> meta = new HashMap<>();
        if (text == null || text.isBlank()) return meta;

        // Hospital / Clinic Name: matches "Bệnh viện ...", "BV ...", "Trung tâm y tế ...", "Phòng khám ..."
        Matcher mHosp = Pattern.compile("(?ium)^[ \\t]*((?:bệnh\\s*viện|bv|trung\\s*tâm\\s*y\\s*tế|phòng\\s*khám|hospital|clinic)[ \\t]*[:–-]?[ \\t]*[^\\r\\n]{3,80})").matcher(text);
        if (mHosp.find()) {
            meta.put("hospitalName", mHosp.group(1).trim());
        }

        // Department:
        Matcher mDept = Pattern.compile("(?ium)^[ \\t]*((?:khoa|phòng|department)[ \\t]*[:–-]?[ \\t]*[^\\r\\n]{3,60})").matcher(text);
        if (mDept.find()) {
            meta.put("departmentName", mDept.group(1).trim());
        }

        // Ordering Doctor:
        Matcher mDoc = Pattern.compile("(?ium)(?:bác\\s*sĩ\\s*chỉ\\s*định|bs\\s*chỉ\\s*định|bác\\s*sĩ\\s*điều\\s*trị|bác\\s*sĩ|người\\s*ký|doctor)\\s*[:–-]?[ \\t]*([\\p{L}\\p{M}0-9_\\-. ]{3,40})").matcher(text);
        if (mDoc.find()) {
            meta.put("orderingDoctor", mDoc.group(1).trim());
        }

        // Test Date:
        Matcher mDate = Pattern.compile("(?ium)(?:ngày\\s*xét\\s*nghiệm|ngày\\s*lấy\\s*mẫu|ngày|thời\\s*gian|date|time)\\s*[:–-]?[ \\t]*([0-9]{1,2}[/-][0-9]{1,2}[/-][0-9]{2,4}(?:[ \\t]+[0-9]{1,2}:[0-9]{1,2}(?::[0-9]{1,2})?)?)").matcher(text);
        if (mDate.find()) {
            meta.put("testDate", mDate.group(1).trim());
        }

        // SID / Barcode:
        Matcher mSid = Pattern.compile("(?ium)(?:mã\\s*sid|sid|mã\\s*xn|mã\\s*bn|số\\s*phiếu|barcode|stt)\\s*[:–-]?[ \\t]*([A-Za-z0-9_\\-]{3,25})").matcher(text);
        if (mSid.find()) {
            meta.put("sidCode", mSid.group(1).trim());
        }

        // Patient Name:
        Matcher mPatient = Pattern.compile("(?ium)(?:họ\\s*(?:và|&)?\\s*tên(?:\\s*bn|\\s*bệnh\\s*nhân)?|tên\\s*bệnh\\s*nhân|bệnh\\s*nhân|người\\s*bệnh|patient\\s*name)\\s*[:–-]?[ \\t]*([\\p{L}\\p{M} ]{3,40})").matcher(text);
        if (mPatient.find()) {
            String rawName = mPatient.group(1).trim();
            rawName = rawName.replaceAll("(?i)\\s+(?:tuổi|nam|nữ|ns|sinh|nam\\s*sinh).*$", "").trim();
            if (!rawName.isBlank()) {
                meta.put("patientName", rawName);
            }
        }

        // Patient Age:
        Matcher mAge = Pattern.compile("(?ium)(?:tuổi|tuoi|age)\\s*[:–-]?[ \\t]*([0-9]{1,3})\\b").matcher(text);
        if (mAge.find()) {
            meta.put("patientAge", mAge.group(1).trim());
        }

        // Patient Gender:
        Matcher mGender = Pattern.compile("(?ium)(?:giới\\s*tính|gioi\\s*tinh|gender|sex)\\s*[:–-]?[ \\t]*(nam|nữ|nu|male|female)(?:[^\\p{L}]|$)").matcher(text);
        if (mGender.find()) {
            String g = mGender.group(1).trim();
            meta.put("patientGender", (stripAccents(g).equalsIgnoreCase("nam") || g.equalsIgnoreCase("male")) ? "Nam" : "Nữ");
        }

        // Device Model:
        Matcher mDev = Pattern.compile("(?ium)(?:thiết\\s*bị|máy\\s*xn|máy\\s*xét\\s*nghiệm|máy\\s*tự\\s*động|analyzer|instrument)\\s*[:–-]?[ \\t]*([^\\r\\n]{3,40})").matcher(text);
        if (mDev.find()) {
            meta.put("deviceModel", mDev.group(1).trim());
        }

        return meta;
    }

    /**
     * Universal Dynamic Laboratory Indicator Extractor.
     * Operates with Multi-Pattern Resilient Strategy (Delimiter, Columnar, Tabular),
     * numeric values, units, reference ranges, and qualitative findings directly from the document.
     */
    public List<AbnormalIndicatorDto> parseIndicators(String text, String fileName) {
        return parseIndicators(text, fileName, null);
    }

    public List<AbnormalIndicatorDto> parseIndicators(String text, String fileName, String patientGender) {
        if (text == null || text.isBlank()) {
            return Collections.emptyList();
        }

        List<AbnormalIndicatorDto> list = new ArrayList<>();
        String[] lines = text.split("\\r?\\n");
        Set<String> detected = new HashSet<>();

        // Pattern 1: Space-separated Table Row (Name Value Unit RefRange Remainder/Status)
        // Highly resilient for single-space PDFBox extraction: "Glucose huyet doi [2345-7] 9.6 mmol/L 3.9 - 6.4 [!] TANG CAO"
        Pattern tableRowPattern = Pattern.compile(
                "^\\s*(?:[0-9]+[.)-]|[-*•])?\\s*([\\p{L}\\p{M}0-9_\\-\\s()/+%\\[\\]]{2,55}?)\\s+([0-9]+[.,]?[0-9]*)(?:\\s+([a-zA-Zµ/%]+(?:/[a-zA-Z0-9.]+)*))?\\s+([0-9]+[.,]?[0-9]*\\s*-\\s*[0-9]+[.,]?[0-9]*|[><=]\\s*[0-9]+[.,]?[0-9]*)(?:\\s+(.*))?$",
                Pattern.CASE_INSENSITIVE
        );

        // Pattern 2: Delimiter-based (Name : Value Unit RefRange or Name = Value, or Name - Value preceded by letter)
        Pattern genericPattern = Pattern.compile(
                "^\\s*(?:[0-9]+[.)-]|[-*•])?\\s*([\\p{L}\\p{M}0-9_\\-\\s()/+%\\[\\]]{2,55}?)(?:\\s*[:=]\\s*|(?<=[\\p{L}\\)\\]])\\s*[-–]\\s*)([0-9]+[.,]?[0-9]*)\\s*([a-zA-Zµ/%]+(?:/[a-zA-Z0-9.]+)*)*(.*)$",
                Pattern.CASE_INSENSITIVE
        );

        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.length() < 5) continue;

            String candidateName = null;
            String valStr = null;
            String unit = "";
            String remainder = "";

            Matcher mTableRow = tableRowPattern.matcher(line);
            Matcher mGeneric = genericPattern.matcher(line);

            if (mTableRow.find()) {
                candidateName = mTableRow.group(1).trim();
                valStr = mTableRow.group(2).replace(',', '.');
                unit = mTableRow.group(3) != null ? mTableRow.group(3).trim() : "";
                String directRef = mTableRow.group(4) != null ? mTableRow.group(4).trim() : "";
                String rest = mTableRow.group(5) != null ? mTableRow.group(5).trim() : "";
                remainder = (directRef + " " + rest).trim();
            } else if (mGeneric.find()) {
                candidateName = mGeneric.group(1).trim();
                valStr = mGeneric.group(2).replace(',', '.');
                unit = mGeneric.group(3) != null ? mGeneric.group(3).trim() : "";
                remainder = mGeneric.group(4) != null ? mGeneric.group(4).trim() : "";
            } else {
                // Table-splitting strategy for whitespace or tab columns (2+ spaces or tabs)
                String[] parts = line.split("\\t+|\\s{2,}");
                if (parts.length >= 2) {
                    String col0 = parts[0].replaceAll("^(?:[0-9]+[.)-]|[-*•])\\s*", "").trim();
                    String col1 = parts[1].trim();

                    if (col1.matches("^[0-9]+[.,]?[0-9]*$")) {
                        candidateName = col0;
                        valStr = col1.replace(',', '.');

                        for (int p = 2; p < parts.length; p++) {
                            String part = parts[p].trim();
                            if (part.matches(".*[0-9]+[.,]?[0-9]*\\s*-\\s*[0-9]+[.,]?[0-9]*.*") || part.matches(".*[><=]\\s*[0-9]+.*")) {
                                if (remainder.isBlank()) {
                                    remainder = part;
                                } else {
                                    remainder += " " + part;
                                }
                            } else if (part.matches("^[a-zA-Zµ/%]+(/[a-zA-Z0-9.]+)*$") && !part.equalsIgnoreCase("H") && !part.equalsIgnoreCase("L")) {
                                if (unit.isBlank()) {
                                    unit = part;
                                } else {
                                    remainder += " " + part;
                                }
                            } else {
                                remainder = remainder.isBlank() ? part : remainder + " " + part;
                            }
                        }
                    }
                }
            }

            if (candidateName != null && valStr != null) {
                // Filter out non-test administrative lines, long identity numbers (CCCD/CMND/BHYT/Phone), and table headers
                String cleanName = stripAccents(candidateName).toLowerCase().trim();
                boolean isTuoiFilter = cleanName.contains("tuoi") && !cleanName.contains("soi tuoi");
                boolean isGioFilter = cleanName.contains("gio")
                        && !cleanName.contains("24 gio")
                        && !cleanName.contains("2 gio")
                        && !cleanName.contains("protein")
                        && !cleanName.contains("glucose")
                        && !cleanName.contains("duong huyet");
                boolean isNamFilter = cleanName.contains("nam")
                        && !cleanName.contains("soi nam")
                        && !cleanName.contains("cay nam")
                        && !cleanName.contains("nam men")
                        && !cleanName.contains("nam soi")
                        && !cleanName.contains("nam candida")
                        && !cleanName.contains("nam da")
                        && (cleanName.equals("nam") || cleanName.contains("nam sinh") || cleanName.contains("gioi tinh") || cleanName.startsWith("nam 19") || cleanName.startsWith("nam 20") || cleanName.contains("nam:"));

                if (valStr.length() > 8 ||
                    cleanName.contains("ngay") || cleanName.contains("thang") ||
                    isNamFilter || isGioFilter || isTuoiFilter ||
                    cleanName.contains("trang") || cleanName.contains("khoa") || cleanName.contains("dien thoai") || cleanName.contains("sdt") ||
                    cleanName.contains("stt") || cleanName.contains("ma bn") || cleanName.contains("ma hs") ||
                    cleanName.contains("dia chi") || cleanName.contains("bac si") || cleanName.contains("benh vien") ||
                    cleanName.contains("phong kham") || cleanName.contains("cccd") || cleanName.contains("cmnd") ||
                    cleanName.contains("bhyt") || cleanName.contains("the bhyt") || cleanName.contains("so the") ||
                    cleanName.contains("sid") || cleanName.contains("gioi tinh") || cleanName.contains("ho ten") ||
                    cleanName.contains("ho va ten") || cleanName.contains("ten chi so") || cleanName.contains("ket qua") ||
                    cleanName.contains("don vi") || cleanName.contains("tham chieu") || cleanName.contains("danh gia") ||
                    cleanName.contains("ghi chu")) {
                    continue;
                }

                // Check if already captured
                final String finalCandidate = candidateName;
                final String finalCleanName = cleanName;
                boolean alreadyCaptured = detected.stream().anyMatch(d -> d.equalsIgnoreCase(finalCandidate) || finalCleanName.contains(stripAccents(d).toLowerCase()));
                if (alreadyCaptured) continue;

                // Extract reference range from remainder (handles e.g. "Tham chiếu: 30 - 100", "(Ref: 2.8-8.0)", "[> 90]")
                String refRange = "-";
                Matcher mRef = Pattern.compile("([0-9]+[.,]?[0-9]*\\s*-\\s*[0-9]+[.,]?[0-9]*|[><=]\\s*[0-9]+[.,]?[0-9]*)").matcher(remainder);
                if (mRef.find()) {
                    refRange = mRef.group(1).trim();
                }

                Double valNum = null;
                try { valNum = Double.parseDouble(valStr); } catch (Exception ignored) {}

                String status = calculateStatus(valNum, refRange, null, null, line, patientGender, candidateName, unit);
                String significance = "Chỉ số cận lâm sàng đo được trong tài liệu y tế.";
                if ("CRITICAL_PANIC".equals(status)) {
                    significance = String.format("CẢNH BÁO NGUY KỊCH: Chỉ số %s đo được %s %s vượt ngưỡng an toàn đe dọa tính mạng! Đề nghị bệnh nhân liên hệ Cấp cứu 115 hoặc đến Bệnh viện gần nhất để xử trí khẩn cấp.", candidateName, valStr, unit);
                } else if ("ELEVATED".equals(status)) {
                    significance = String.format("Chỉ số %s đo được %s %s vượt ngưỡng tham chiếu (%s), cần đánh giá chuyên khoa.", candidateName, valStr, unit, refRange);
                } else if ("LOW".equals(status)) {
                    significance = String.format("Chỉ số %s đo được %s %s thấp hơn mức tham chiếu chuẩn (%s).", candidateName, valStr, unit, refRange);
                } else {
                    significance = String.format("Chỉ số %s đo được %s %s nằm trong giới hạn tham chiếu an toàn (%s).", candidateName, valStr, unit, refRange);
                }

                list.add(new AbnormalIndicatorDto(candidateName, valStr, unit, refRange, status, significance));
                detected.add(candidateName);
            }
        }

        // --- PHASE 3: Qualitative / Serology Findings (Dương tính / Âm tính) ---
        Pattern serologyPattern = Pattern.compile(
                "(?i)\\b(hbsag|anti[-_\\s]?hbs|anti[-_\\s]?hcv|dengue\\s*ns1|dengue\\s*igm|dengue\\s*igg|hiv|vdrl|tpha|hp\\s*test|helicobacter\\s*pylori)\\b[^\\n:]*?[:=]?\\s*(duong\\s*tinh|am\\s*tinh|positive|negative)"
        );
        Matcher mSero = serologyPattern.matcher(text);
        while (mSero.find()) {
            String testCode = mSero.group(1).toUpperCase().trim();
            String resultVal = mSero.group(2).trim();
            boolean isPositive = stripAccents(resultVal).toLowerCase().contains("duong") || resultVal.toLowerCase().contains("pos");

            if (!detected.contains(testCode)) {
                String status = isPositive ? "ELEVATED" : "NORMAL";
                String significance = isPositive
                        ? String.format("Xét nghiệm %s DƯƠNG TÍNH. Đề xuất bệnh nhân khám chuyên khoa truyền nhiễm / gan mật để kiểm tra chuyên sâu.", testCode)
                        : String.format("Xét nghiệm %s Âm tính, không phát hiện kháng nguyên / kháng thể bệnh lý.", testCode);

                list.add(new AbnormalIndicatorDto(testCode, isPositive ? "DƯƠNG TÍNH" : "ÂM TÍNH", "Định tính", "Âm tính", status, significance));
                detected.add(testCode);
            }
        }

        return list;
    }

    /**
     * Evidence-Grounding Enrichment: Matches each parsed indicator against the LOINC/BYT ontology
     * (QĐ 3280/QĐ-BYT) to replace OCR-derived reference ranges with scientifically validated
     * standard ranges, attach LOINC codes, clinical relevance, and re-verify ELEVATED/LOW/NORMAL
     * status using canonical Ministry of Health reference bounds.
     *
     * This ensures all downstream analysis (LLM prompt, clinical summary, doctor matching) is
     * grounded in peer-reviewed medical standards rather than potentially blurry/incorrect OCR data.
     */
    private List<AbnormalIndicatorDto> enrichWithOntology(List<AbnormalIndicatorDto> indicators) {
        if (indicators == null || indicators.isEmpty() || clinicalOntologyService == null) {
            return indicators;
        }

        int enrichedCount = 0;
        for (AbnormalIndicatorDto ind : indicators) {
            Optional<LabIndicatorDto> match = clinicalOntologyService.fuzzyMatchIndicator(ind.getName());
            if (match.isEmpty()) continue;

            LabIndicatorDto loinc = match.get();
            enrichedCount++;

            // 1. Attach LOINC code and scientific citation
            ind.setLoincCode(loinc.getLoincCode());
            ind.setScientificBasis(String.format("QĐ 3280/QĐ-BYT (Bộ Y Tế Việt Nam), LOINC %s v2.76 (Regenstrief Institute)", loinc.getLoincCode()));

            // 2. Override reference range with BYT standard (more reliable than OCR-extracted range)
            String bytRef = loinc.getRefRangeText();
            if (bytRef != null && !bytRef.isBlank()) {
                ind.setBytReferenceRange(String.format("%s %s", bytRef, loinc.getUnit()));
                // Keep original OCR range in referenceRange for traceability, but note BYT standard
                if (ind.getReferenceRange() == null || ind.getReferenceRange().equals("-") || ind.getReferenceRange().isBlank()) {
                    ind.setReferenceRange(bytRef);
                }
            }

            // 3. Re-verify status using canonical BYT min/max bounds & panic thresholds
            Double valNum = null;
            try { valNum = Double.parseDouble(ind.getValue().replace(',', '.')); } catch (Exception ignored) {}

            boolean isPanic = false;
            if (valNum != null) {
                String ontologyStatus = clinicalOntologyService.evaluateIndicatorStatus(loinc, valNum, ind.getUnit());
                if ("CRITICAL_PANIC".equalsIgnoreCase(ontologyStatus)) {
                    isPanic = true;
                } else {
                    isPanic = isPanicIndicator(ind.getName(), valNum, ind.getUnit())
                            || isPanicIndicator(loinc.getId(), valNum, ind.getUnit())
                            || isPanicIndicator(loinc.getNameEn(), valNum, ind.getUnit());
                }
            } else {
                isPanic = "CRITICAL_PANIC".equalsIgnoreCase(ind.getStatus());
            }

            if (isPanic) {
                ind.setStatus("CRITICAL_PANIC");
            } else if (valNum != null && loinc.getRefRangeMin() != null && loinc.getRefRangeMax() != null) {
                Double normalizedVal = clinicalOntologyService.normalizeValueToOntologyUnit(loinc, valNum, ind.getUnit());
                String recalculatedStatus;
                if (normalizedVal > loinc.getRefRangeMax()) {
                    recalculatedStatus = "ELEVATED";
                } else if (normalizedVal < loinc.getRefRangeMin()) {
                    recalculatedStatus = "LOW";
                } else {
                    recalculatedStatus = "NORMAL";
                }

                // Log if BYT standard disagrees with OCR-derived status
                if (!recalculatedStatus.equals(ind.getStatus())) {
                    log.info("🔬 [LOINC CORRECTION] {} ({}) status corrected: {} → {} (BYT ref: {} - {} {})",
                            ind.getName(), loinc.getLoincCode(), ind.getStatus(), recalculatedStatus,
                            loinc.getRefRangeMin(), loinc.getRefRangeMax(), loinc.getUnit());
                }
                ind.setStatus(recalculatedStatus);
            }

            // 4. Enrich clinical significance with evidence-based explanation
            String evidenceSignificance;
            if ("CRITICAL_PANIC".equals(ind.getStatus())) {
                evidenceSignificance = String.format(
                        "CẢNH BÁO NGUY KỊCH: Chỉ số %s (%s) đo được %s %s, VƯỢT NGƯỠNG AN TOÀN ĐE DỌA TÍNH MẠNG (Tham chiếu chuẩn: %s). " +
                        "Nguy cơ biến chứng cấp tính nguy hiểm, đề nghị liên hệ Cấp cứu 115 hoặc cơ sở y tế gần nhất ngay lập tức! [Mã LOINC: %s]",
                        loinc.getNameVi(), ind.getName(), ind.getValue(), ind.getUnit(),
                        bytRef, loinc.getLoincCode());
            } else if ("ELEVATED".equals(ind.getStatus())) {
                evidenceSignificance = String.format(
                        "Chỉ số %s (%s) đo được %s %s, VƯỢT NGƯỠNG tham chiếu chuẩn Bộ Y Tế (%s). " +
                        "Ý nghĩa lâm sàng: %s. [Cơ sở: QĐ 3280/QĐ-BYT, mã LOINC %s]",
                        loinc.getNameVi(), ind.getName(), ind.getValue(), ind.getUnit(),
                        bytRef, loinc.getClinicalRelevance(), loinc.getLoincCode());
            } else if ("LOW".equals(ind.getStatus())) {
                evidenceSignificance = String.format(
                        "Chỉ số %s (%s) đo được %s %s, THẤP HƠN ngưỡng tham chiếu chuẩn Bộ Y Tế (%s). " +
                        "Ý nghĩa lâm sàng: %s. [Cơ sở: QĐ 3280/QĐ-BYT, mã LOINC %s]",
                        loinc.getNameVi(), ind.getName(), ind.getValue(), ind.getUnit(),
                        bytRef, loinc.getClinicalRelevance(), loinc.getLoincCode());
            } else {
                evidenceSignificance = String.format(
                        "Chỉ số %s (%s) đo được %s %s, nằm trong giới hạn an toàn theo chuẩn Bộ Y Tế (%s). " +
                        "[Cơ sở: QĐ 3280/QĐ-BYT, mã LOINC %s]",
                        loinc.getNameVi(), ind.getName(), ind.getValue(), ind.getUnit(),
                        bytRef, loinc.getLoincCode());
            }
            ind.setClinicalSignificance(evidenceSignificance);
        }

        if (enrichedCount > 0) {
            log.info("🧬 [LOINC ENRICHED] Matched {}/{} indicators against QĐ 3280/QĐ-BYT ontology with LOINC codes",
                    enrichedCount, indicators.size());
        }
        return indicators;
    }

    private String calculateStatus(Double valNum, String refRange, Double defaultLow, Double defaultHigh, String line) {
        return calculateStatus(valNum, refRange, defaultLow, defaultHigh, line, null, null);
    }

    private String calculateStatus(Double valNum, String refRange, Double defaultLow, Double defaultHigh, String line, String patientGender) {
        return calculateStatus(valNum, refRange, defaultLow, defaultHigh, line, patientGender, null);
    }

    private String calculateStatus(Double valNum, String refRange, Double defaultLow, Double defaultHigh, String line, String patientGender, String candidateName) {
        return calculateStatus(valNum, refRange, defaultLow, defaultHigh, line, patientGender, candidateName, null);
    }

    private String calculateStatus(Double valNum, String refRange, Double defaultLow, Double defaultHigh, String line, String patientGender, String candidateName, String unit) {
        if (candidateName != null && valNum != null && isPanicIndicator(candidateName, valNum, unit)) {
            return "CRITICAL_PANIC";
        }

        String lineClean = stripAccents(line).toLowerCase();
        String genderClean = patientGender != null ? stripAccents(patientGender).toLowerCase() : "";

        Double parsedLow = defaultLow;
        Double parsedHigh = defaultHigh;

        // Gender-specific reference range adaptation
        boolean isFemale = genderClean.contains("nu") || genderClean.contains("female") || lineClean.contains("gioi tinh: nu");
        boolean isMale = !isFemale && (genderClean.contains("nam") || genderClean.contains("male") || lineClean.contains("gioi tinh: nam"));

        String effectiveRange = refRange;
        String combined = (line + " " + (refRange != null ? refRange : "")).toLowerCase();

        if (isFemale) {
            Matcher mFem = Pattern.compile("(?:nữ|nu|female|f)\\s*[:=]?\\s*([0-9]+[.,]?[0-9]*)\\s*-\\s*([0-9]+[.,]?[0-9]*)").matcher(combined);
            if (mFem.find()) {
                effectiveRange = mFem.group(1) + " - " + mFem.group(2);
            }
        } else if (isMale) {
            Matcher mMal = Pattern.compile("(?:nam|male|m)\\s*[:=]?\\s*([0-9]+[.,]?[0-9]*)\\s*-\\s*([0-9]+[.,]?[0-9]*)").matcher(combined);
            if (mMal.find()) {
                effectiveRange = mMal.group(1) + " - " + mMal.group(2);
            }
        }

        if (effectiveRange != null && !effectiveRange.isBlank()) {
            Matcher mRange = Pattern.compile("([0-9]+[.,]?[0-9]*)\\s*-\\s*([0-9]+[.,]?[0-9]*)").matcher(effectiveRange);
            if (mRange.find()) {
                try {
                    parsedLow = Double.parseDouble(mRange.group(1).replace(',', '.'));
                    parsedHigh = Double.parseDouble(mRange.group(2).replace(',', '.'));
                } catch (Exception ignored) {}
            } else if (effectiveRange.contains(">")) {
                Matcher mGt = Pattern.compile(">\\s*([0-9]+[.,]?[0-9]*)").matcher(effectiveRange);
                if (mGt.find()) {
                    try { parsedLow = Double.parseDouble(mGt.group(1).replace(',', '.')); } catch (Exception ignored) {}
                }
            } else if (effectiveRange.contains("<")) {
                Matcher mLt = Pattern.compile("<\\s*([0-9]+[.,]?[0-9]*)").matcher(effectiveRange);
                if (mLt.find()) {
                    try { parsedHigh = Double.parseDouble(mLt.group(1).replace(',', '.')); } catch (Exception ignored) {}
                }
            }
        }

        boolean hasExplicitElevated = lineClean.contains("tang") || lineClean.contains("cao") ||
                lineClean.contains("high") || lineClean.contains("elevated") || lineClean.contains("(h)") ||
                lineClean.contains("duong tinh") || lineClean.contains("positive") || lineClean.contains("▲");
        boolean hasExplicitLow = lineClean.contains("giam") || lineClean.contains("thap") ||
                lineClean.contains("low") || lineClean.contains("(l)") || lineClean.contains("▼");

        if (valNum != null && parsedHigh != null && valNum > parsedHigh) {
            return "ELEVATED";
        } else if (valNum != null && parsedLow != null && valNum < parsedLow) {
            return "LOW";
        } else if (hasExplicitElevated) {
            return "ELEVATED";
        } else if (hasExplicitLow) {
            return "LOW";
        }
        return "NORMAL";
    }

    public static boolean isMetaComplaint(String aiReason) {
        if (aiReason == null || aiReason.isBlank()) return true;
        String lower = aiReason.toLowerCase();
        return lower.contains("không có ứng viên") ||
                lower.contains("chưa có danh sách") ||
                lower.contains("không thể đề xuất bác sĩ cụ thể") ||
                lower.contains("chưa có ứng viên") ||
                lower.contains("thuật toán tương đồng") ||
                lower.contains("pgvector") ||
                lower.contains("danh sách bác sĩ pgvector");
    }

    private String buildClinicalDoctorRecommendationReason(DoctorMatchDto doctor, String specialtyName, List<AbnormalIndicatorDto> indicators) {
        String titleAndName = DoctorDisplayUtils.formatTitleAndName(doctor.getAcademicTitle(), doctor.getFullName());

        if (indicators != null && !indicators.isEmpty()) {
            List<String> abnormalSummary = indicators.stream()
                    .filter(i -> "ELEVATED".equalsIgnoreCase(i.getStatus()) || "LOW".equalsIgnoreCase(i.getStatus()) || "CRITICAL_PANIC".equalsIgnoreCase(i.getStatus()))
                    .map(i -> String.format("%s (%s %s)", i.getName(), i.getValue(), i.getUnit()))
                    .limit(3)
                    .toList();

            if (!abnormalSummary.isEmpty()) {
                return String.format("Đề xuất %s (%s) vì tài liệu xét nghiệm ghi nhận chỉ số bất thường: %s, cần bác sĩ chuyên khoa thăm khám lâm sàng và định hướng phác đồ can thiệp kịp thời.",
                        titleAndName, specialtyName, String.join(", ", abnormalSummary));
            }
        }

        return String.format("Đề xuất %s tiếp nhận thăm khám dựa trên năng lực chuyên môn sâu về %s phù hợp với hồ sơ cận lâm sàng.",
                titleAndName, specialtyName);
    }

    private static final Map<String, String> SPECIALTY_NAMES = Map.ofEntries(
            Map.entry("cardiology", "Cardiology (Tim Mạch)"),
            Map.entry("neurology", "Neurology (Thần Kinh)"),
            Map.entry("gastroenterology", "Gastroenterology (Tiêu Hóa - Gan Mật)"),
            Map.entry("dermatology", "Dermatology (Da Liễu)"),
            Map.entry("pediatrics", "Pediatrics (Nhi Khoa)"),
            Map.entry("pulmonology", "Pulmonology (Hô Hấp & Phổi)"),
            Map.entry("orthopedics", "Orthopedics (Cơ Xương Khớp & Chấn Thương Chỉnh Hình)"),
            Map.entry("nephrology", "Nephrology & Urology (Thận - Tiết Niệu)"),
            Map.entry("obstetrics-gynecology", "Obstetrics & Gynecology (Sản Phụ Khoa)"),
            Map.entry("endocrinology", "Endocrinology & Diabetes (Nội Tiết & Đái Tháo Đường)"),
            Map.entry("ent", "Otolaryngology (Tai Mũi Họng)"),
            Map.entry("general-internal-medicine", "General Internal Medicine (Nội Tổng Quát)")
    );

    public static String getSpecialtyDisplayName(String slug) {
        if (slug == null || slug.isBlank()) {
            return "General Internal Medicine (Nội Tổng Quát)";
        }
        return SPECIALTY_NAMES.getOrDefault(slug.toLowerCase().trim(), "General Internal Medicine (Nội Tổng Quát)");
    }

    private String generateClinicalSummary(List<AbnormalIndicatorDto> indicators, String specialtyName) {
        long abnormalCount = indicators != null ? indicators.stream()
                .filter(i -> "ELEVATED".equals(i.getStatus()) || "LOW".equals(i.getStatus()) || "CRITICAL_PANIC".equals(i.getStatus()))
                .count() : 0;
        int totalCount = indicators != null ? indicators.size() : 0;

        return String.format(
                "Chế độ Ngoại tuyến: Hệ thống đã bóc tách %d chỉ số xét nghiệm từ tài liệu (ghi nhận %d chỉ số nằm ngoài khoảng tham chiếu chuẩn). " +
                "Định hướng tham khảo chuyên khoa %s. Vui lòng tham vấn Bác sĩ chuyên môn để có chẩn đoán bệnh cảnh chính xác.",
                totalCount, abnormalCount, specialtyName
        );
    }

    private String generatePlainLanguageExplanation(List<AbnormalIndicatorDto> indicators, String specialtyName) {
        StringBuilder sb = new StringBuilder();
        sb.append("⚠️ **Thông báo Chế độ Ngoại tuyến (Offline Mode)**:\n\n");
        sb.append("Kết quả dưới đây được bóc tách kỹ thuật từ tài liệu của bạn và đối chiếu với khoảng tham chiếu tiêu chuẩn của phòng xét nghiệm. ");
        sb.append("Do hệ thống chưa kết nối mô hình Trí tuệ Nhân tạo (LLM), bản giải thích chi tiết về nguyên nhân bệnh lý chưa được khởi tạo.\n\n");

        if (indicators != null && !indicators.isEmpty()) {
            List<AbnormalIndicatorDto> abnormalList = indicators.stream()
                    .filter(i -> "ELEVATED".equals(i.getStatus()) || "LOW".equals(i.getStatus()) || "CRITICAL_PANIC".equals(i.getStatus()))
                    .toList();
            if (!abnormalList.isEmpty()) {
                sb.append("**Các chỉ số cần lưu ý (nằm ngoài khoảng tham chiếu)**:\n");
                for (AbnormalIndicatorDto item : abnormalList) {
                    sb.append(String.format("• **%s**: %s %s (Tham chiếu: %s, Đánh giá: %s)\n",
                            item.getName(), item.getValue(), item.getUnit(), item.getReferenceRange(), item.getStatus()));
                }
                sb.append("\n");
            }
        }

        sb.append(String.format("👉 **Khuyến nghị**: Bạn vui lòng trao đổi trực tiếp với Bác sĩ chuyên khoa **%s** để được chẩn đoán chính xác và tư vấn phác đồ điều trị phù hợp.", specialtyName));
        return sb.toString();
    }

    private List<String> generateSuggestedQuestions(List<AbnormalIndicatorDto> indicators) {
        return List.of(
                "Bác sĩ có thể giải thích ý nghĩa các chỉ số nằm ngoài khoảng tham chiếu này không?",
                "Với kết quả này, tôi có cần làm thêm xét nghiệm hoặc chẩn đoán hình ảnh bổ sung nào không?",
                "Chế độ ăn uống, sinh hoạt hoặc dùng thuốc hiện tại của tôi cần điều chỉnh như thế nào?"
        );
    }

    private String extractDocumentText(byte[] fileBytes, String contentType, String fileName) {
        String extractedText = "";
        try {
            if (contentType.toLowerCase().contains("pdf")) {
                extractedText = pdfExtractionService.extractTextFromPdf(fileBytes);
                // Resilient fallback for Scanned Image-only PDFs without text layer
                if ((extractedText == null || extractedText.trim().length() < 30) && clinicalRagService.canProcessVision()) {
                    log.info("📄 PDF text layer is empty (< 30 chars). Invoking PDFRenderer + Vision OCR fallback for '{}' (up to {} pages)", fileName, maxPdfPages);
                    List<byte[]> pageImages = pdfExtractionService.renderPdfPagesToImages(fileBytes, Math.max(1, maxPdfPages));
                    if (!pageImages.isEmpty()) {
                        int totalPages = pageImages.size();
                        log.info("📄 Dispatching {} parallel Vision OCR tasks for '{}'...", totalPages, fileName);

                        String[] ocrResults = new String[totalPages];
                        List<java.util.concurrent.CompletableFuture<Void>> futures = new ArrayList<>();
                        java.util.concurrent.Executor executor = medicalOcrExecutor != null
                                ? medicalOcrExecutor
                                : java.util.concurrent.ForkJoinPool.commonPool();

                        for (int i = 0; i < totalPages; i++) {
                            final int pageIdx = i;
                            final byte[] imgData = pageImages.get(i);
                            futures.add(java.util.concurrent.CompletableFuture.runAsync(() -> {
                                boolean permitAcquired = false;
                                try {
                                    permitAcquired = ocrSemaphore.tryAcquire(25, java.util.concurrent.TimeUnit.SECONDS);
                                    if (permitAcquired) {
                                        String ocr = clinicalRagService.extractTextWithVision(imgData, "image/jpeg", fileName + " - Trang " + (pageIdx + 1));
                                        ocrResults[pageIdx] = ocr;
                                    } else {
                                        log.warn("OCR concurrency permit wait timed out for page {} of '{}'", pageIdx + 1, fileName);
                                        ocrResults[pageIdx] = "";
                                    }
                                } catch (Exception ex) {
                                    log.warn("Parallel OCR error on page {}: {}", pageIdx + 1, ex.getMessage());
                                    ocrResults[pageIdx] = "";
                                } finally {
                                    if (permitAcquired) {
                                        ocrSemaphore.release();
                                    }
                                }
                            }, executor));
                        }

                        // Wait for all pages to finish OCR with resilient 25s timeout
                        try {
                            java.util.concurrent.CompletableFuture.allOf(futures.toArray(new java.util.concurrent.CompletableFuture[0]))
                                    .get(25, java.util.concurrent.TimeUnit.SECONDS);
                        } catch (Exception ex) {
                            log.warn("Parallel OCR timed out or interrupted: {}. Assembling partial results...", ex.getMessage());
                        }

                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; i < totalPages; i++) {
                            String pageText = ocrResults[i];
                            if (pageText != null && !pageText.isBlank()) {
                                sb.append("--- TRANG ").append(i + 1).append(" ---\n").append(pageText).append("\n\n");
                            }
                        }

                        if (!sb.isEmpty()) {
                            extractedText = sb.toString().trim();
                            log.info("📄 Successfully extracted {} characters from scanned PDF via parallel Vision OCR", extractedText.length());
                        }
                    }
                }
            } else if (contentType.toLowerCase().contains("text") || contentType.toLowerCase().contains("plain")) {
                extractedText = new String(fileBytes, java.nio.charset.StandardCharsets.UTF_8);
            } else if (contentType.toLowerCase().contains("image/")) {
                if (clinicalRagService.canProcessVision()) {
                    boolean permitAcquired = false;
                    try {
                        permitAcquired = ocrSemaphore.tryAcquire(30, java.util.concurrent.TimeUnit.SECONDS);
                        if (permitAcquired) {
                            extractedText = clinicalRagService.extractTextWithVision(fileBytes, contentType, fileName);
                        } else {
                            log.warn("OCR concurrency throttle reached for image '{}'", fileName);
                            throw new com.mediassist.common.AppException(
                                    org.springframework.http.HttpStatus.TOO_MANY_REQUESTS,
                                    "OCR_BUSY",
                                    "Hệ thống đang tiếp nhận nhiều lượt phân tích ảnh cùng lúc. Vui lòng thử lại sau giây lát."
                            );
                        }
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        log.warn("Interrupted while waiting for OCR permit: {}", ie.getMessage());
                    } finally {
                        if (permitAcquired) {
                            ocrSemaphore.release();
                        }
                    }
                }
            }
        } catch (com.mediassist.common.AppException appEx) {
            throw appEx;
        } catch (Exception e) {
            log.warn("Could not extract text from file '{}': {}", fileName, e.getMessage());
        }
        return extractedText != null ? extractedText : "";
    }

    /**
     * Distills long, verbose multi-page medical text into a focused clinical context (<= 5500 chars).
     * Retains patient metadata header, detected abnormal indicators, clinical findings, and diagnostic conclusions,
     * while discarding repetitive non-medical administrative boilerplate.
     */
    private String distillClinicalContext(String fullText, String fileName, List<AbnormalIndicatorDto> indicators) {
        if (fullText == null || fullText.isBlank() || fullText.length() <= 4500) {
            return fullText != null ? fullText : "";
        }

        log.info("🔍 [SMART CLINICAL WINDOWING] Document '{}' has {} chars. Distilling to high-density clinical context...",
                fileName, fullText.length());

        StringBuilder distilled = new StringBuilder();
        distilled.append("=== TÓM TẮT HỒ SƠ Y TẾ TẬP TRUNG (DISTILLED CLINICAL CONTEXT) ===\n");
        distilled.append(String.format("Tài liệu y tế: %s\n\n", fileName));

        // 1. Patient & Document Header (first 10-15 lines)
        String[] lines = fullText.split("\\r?\\n");
        int headerLines = Math.min(15, lines.length);
        distilled.append("[THÔNG TIN HỒ SƠ / HÀNH CHÍNH]:\n");
        for (int i = 0; i < headerLines; i++) {
            String l = lines[i].trim();
            if (!l.isBlank()) {
                distilled.append(l).append("\n");
            }
        }
        distilled.append("\n");

        // 2. High-priority Abnormal Lab Indicators
        distilled.append("[CÁC CHỈ SỐ CẬN LÂM SÀNG BẤT THƯỜNG GHI NHẬN]:\n");
        if (indicators != null && !indicators.isEmpty()) {
            boolean hasAbnormal = false;
            for (AbnormalIndicatorDto ind : indicators) {
                if ("ELEVATED".equals(ind.getStatus()) || "LOW".equals(ind.getStatus()) || "CRITICAL_PANIC".equals(ind.getStatus())) {
                    distilled.append(String.format("- %s: %s %s (Tham chiếu: %s, Đánh giá: %s) -> %s\n",
                            ind.getName(), ind.getValue(), ind.getUnit(), ind.getReferenceRange(), ind.getStatus(), ind.getClinicalSignificance()));
                    hasAbnormal = true;
                }
            }
            if (!hasAbnormal) {
                distilled.append("(Tất cả chỉ số bóc tách đều nằm trong giới hạn tham chiếu chuẩn)\n");
            }
        }
        distilled.append("\n");

        // 3. Scan lines with high clinical relevance (exclude administrative noise)
        distilled.append("[DỮ LIỆU LÂM SÀNG & KẾT LUẬN TỪ CÁC TRANG]:\n");
        Set<String> addedLines = new HashSet<>();
        List<String> clinicalKeywords = List.of(
                "ket qua", "xet nghiem", "chan doan", "ket luan", "de nghi", "kham",
                "glucose", "cholesterol", "triglyceride", "alt", "ast", "got", "gpt",
                "creatinine", "ure", "acid uric", "wbc", "rbc", "hgb", "plt",
                "sieu am", "x-quang", "ct", "mri", "dien tim", "dien nao", "benh ly",
                "dieu tri", "don thuoc", "hen kham", "trieu chung"
        );

        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.length() < 4 || addedLines.contains(line)) continue;

            String unaccentLine = stripAccents(line).toLowerCase();
            // Skip boilerplate noise
            if (unaccentLine.contains("so tai khoan") || unaccentLine.contains("quy dinh") ||
                unaccentLine.contains("hoa don vat") || unaccentLine.contains("tien phong") ||
                unaccentLine.contains("wifi") || unaccentLine.contains("xin cam on") ||
                unaccentLine.contains("trang ") && unaccentLine.length() < 15) {
                continue;
            }

            boolean isRelevant = false;
            for (String kw : clinicalKeywords) {
                if (unaccentLine.contains(kw)) {
                    isRelevant = true;
                    break;
                }
            }

            if (isRelevant) {
                distilled.append(line).append("\n");
                addedLines.add(line);
                if (distilled.length() > 5200) {
                    distilled.append("... [Đã lược bớt nội dung lặp lại để tối ưu hóa context window] ...\n");
                    break;
                }
            }
        }

        return distilled.toString();
    }

    /**
     * Builds an initial broad clinical query from parsed indicators and distilled clinical context
     * to fetch pre-RAG doctor candidates from pgvector before calling the LLM.
     */
    private String buildInitialDoctorQuery(List<AbnormalIndicatorDto> indicators, String clinicalContext) {
        StringBuilder sb = new StringBuilder();
        if (indicators != null && !indicators.isEmpty()) {
            List<AbnormalIndicatorDto> abnormal = indicators.stream()
                    .filter(i -> "ELEVATED".equalsIgnoreCase(i.getStatus())
                            || "HIGH".equalsIgnoreCase(i.getStatus())
                            || "LOW".equalsIgnoreCase(i.getStatus())
                            || "CRITICAL_PANIC".equalsIgnoreCase(i.getStatus()))
                    .toList();
            if (!abnormal.isEmpty()) {
                String dominantSlug = resolveDominantAbnormalSpecialty(abnormal);
                if (dominantSlug != null) {
                    sb.append("Bác sĩ chuyên khoa ").append(getSpecialtyDisplayName(dominantSlug)).append(". ");
                }
                sb.append("Chỉ số bất thường: ");
                for (AbnormalIndicatorDto ind : abnormal) {
                    sb.append(ind.getName()).append(" ").append(ind.getValue()).append(" ").append(ind.getUnit() != null ? ind.getUnit() : "").append(" (").append(ind.getStatus()).append("), ");
                }
            } else {
                for (AbnormalIndicatorDto ind : indicators) {
                    sb.append(ind.getName()).append(" ");
                }
            }
        }
        if (clinicalContext != null && !clinicalContext.isBlank()) {
            String cleanContext = clinicalContext.length() > 250 ? clinicalContext.substring(0, 250) : clinicalContext;
            sb.append(cleanContext);
        }
        return sb.toString().trim();
    }

    /**
     * Aggregates LOINC targetSpecialty votes strictly across ABNORMAL indicators
     * so normal baseline tests (e.g., normal WBC in a 30-biomarker panel) never hijack specialty routing.
     */
    public String resolveDominantAbnormalSpecialty(List<AbnormalIndicatorDto> indicators) {
        if (indicators == null || indicators.isEmpty() || clinicalOntologyService == null) {
            return null;
        }
        Map<String, Integer> scores = new LinkedHashMap<>();
        for (AbnormalIndicatorDto ind : indicators) {
            if (ind == null) continue;
            String st = ind.getStatus();
            int weight;
            if ("CRITICAL_PANIC".equalsIgnoreCase(st)) {
                weight = 3;
            } else if ("ELEVATED".equalsIgnoreCase(st) || "HIGH".equalsIgnoreCase(st) || "LOW".equalsIgnoreCase(st)) {
                weight = 2;
            } else {
                continue;
            }
            Optional<LabIndicatorDto> match = (ind.getLoincCode() != null && !ind.getLoincCode().isBlank())
                    ? clinicalOntologyService.getLabIndicatorByLoinc(ind.getLoincCode())
                    : Optional.empty();
            if (match.isEmpty()) {
                match = clinicalOntologyService.fuzzyMatchIndicator(ind.getName());
            }
            if (match.isPresent()) {
                String spec = match.get().getTargetSpecialty();
                if (spec != null && !spec.isBlank()) {
                    scores.merge(spec.trim().toLowerCase(Locale.ROOT), weight, Integer::sum);
                }
            }
        }
        if (scores.isEmpty()) {
            return null;
        }
        String bestSpec = null;
        int bestScore = -1;
        for (Map.Entry<String, Integer> e : scores.entrySet()) {
            boolean isGeneral = "general-internal-medicine".equals(e.getKey());
            int effectiveScore = e.getValue() * 10 + (isGeneral ? 0 : 1);
            if (effectiveScore > bestScore) {
                bestScore = effectiveScore;
                bestSpec = e.getKey();
            }
        }
        return bestSpec;
    }

    /**
     * Executes Strict Vector-RAG clinical reasoning for documents/OCR by retrieving Top-4 verified
     * clinical knowledge chunks (WHO ICD-10 / LOINC / QĐ 3280/QĐ-BYT) when pgvector KB is wired.
     * Falls back to the 3-arg signature cleanly when no KB chunks are returned.
     */
    private record PostRagClinicalOutcome(
            boolean medicalRelated,
            List<AbnormalIndicatorDto> indicators,
            boolean criticalPanic,
            String specialtySlug,
            String specialtyName,
            List<DoctorMatchDto> matchedDoctors,
            String clinicalSummary,
            String plainExplanation,
            List<String> suggestedQuestions
    ) {}

    /**
     * Unified post-RAG clinical safety gating, pgvector doctor refinement, panic flagging,
     * and Layer-2 Zero-Prescription narrative sanitization across single, preview, and multi-patient flows.
     * Quantitative laboratory indicators (value/unit/referenceRange) remain completely unaltered.
     */
    private PostRagClinicalOutcome resolvePostRagOutcome(
            com.mediassist.ai.ClinicalAiResult ragResult,
            List<AbnormalIndicatorDto> parsedIndicators,
            List<DoctorMatchDto> preRagCandidates,
            String fileName) {
        return resolvePostRagOutcome(ragResult, parsedIndicators, preRagCandidates, fileName, null);
    }

    private PostRagClinicalOutcome resolvePostRagOutcome(
            com.mediassist.ai.ClinicalAiResult ragResult,
            List<AbnormalIndicatorDto> parsedIndicators,
            List<DoctorMatchDto> preRagCandidates,
            String fileName,
            String profileLocation) {
        if (ragResult == null) {
            ragResult = new com.mediassist.ai.ClinicalAiResult();
        }
        boolean isMedical = ragResult.isMedicalRelated();
        if (!isMedical) {
            log.info("ℹ️ [NON-MEDICAL DOC GATE] Document '{}' flagged as non-medical; suppressing specialties, doctors, and indicators.", fileName);
            List<DoctorMatchDto> emptyDoctors = Collections.emptyList();
            ragResult.setIndicators(new ArrayList<>());
            ragResult.setRecommendedSpecialtySlug(null);
            ragResult.setRecommendedSpecialtyName("Không thuộc phạm vi y tế");
            ragResult.setRecommendedDoctorId(null);
            ragResult.setDoctorRecommendationReason(null);

            String summary = (ragResult.getClinicalSummary() != null && !ragResult.getClinicalSummary().isBlank())
                    ? ragResult.getClinicalSummary()
                    : "Tài liệu tải lên không thuộc phạm vi hồ sơ y tế hoặc phiếu kết quả xét nghiệm lâm sàng.";
            String explanation = (ragResult.getPlainLanguageExplanation() != null && !ragResult.getPlainLanguageExplanation().isBlank())
                    ? ragResult.getPlainLanguageExplanation()
                    : "⚠️ Tài liệu này không phải là phiếu xét nghiệm hay hồ sơ y tế hợp lệ. Vui lòng tải lên kết quả xét nghiệm, phiếu chẩn đoán hình ảnh hoặc tóm tắt bệnh án để MediAssist-AI hỗ trợ giải thích chỉ số và ghép nối bác sĩ phù hợp.";
            List<String> questions = (ragResult.getSuggestedQuestions() != null && !ragResult.getSuggestedQuestions().isEmpty())
                    ? ragResult.getSuggestedQuestions()
                    : List.of(
                            "Bạn có kết quả xét nghiệm, siêu âm hoặc hồ sơ khám bệnh nào cần hệ thống phân tích không?",
                            "Bạn đang muốn được tư vấn về triệu chứng hay chuyên khoa y tế nào?"
                    );

            summary = clinicalSafetyGuardrailService.sanitizeDocumentAdvice(summary).sanitizedText();
            explanation = clinicalSafetyGuardrailService.sanitizeDocumentAdvice(explanation).sanitizedText();
            questions = clinicalSafetyGuardrailService.sanitizeClarifyingQuestions(questions);

            return new PostRagClinicalOutcome(
                    false,
                    Collections.emptyList(),
                    false,
                    null,
                    "Không thuộc phạm vi y tế",
                    emptyDoctors,
                    summary,
                    explanation,
                    questions != null ? questions : Collections.emptyList()
            );
        }

        List<AbnormalIndicatorDto> indicators = (ragResult.getIndicators() != null && !ragResult.getIndicators().isEmpty())
                ? ragResult.getIndicators()
                : parsedIndicators;
        indicators = evaluateAndFlagPanicValues(indicators);
        boolean isCriticalPanic = containsCriticalPanic(indicators);
        boolean hasClinicalIndicators = indicators != null && !indicators.isEmpty();

        String specialtySlug;
        String specialtyName;
        List<DoctorMatchDto> matchedDoctors;

        if (hasClinicalIndicators) {
            specialtySlug = (ragResult.getRecommendedSpecialtySlug() != null && !ragResult.getRecommendedSpecialtySlug().isBlank())
                    ? ragResult.getRecommendedSpecialtySlug().toLowerCase().trim()
                    : "general-internal-medicine";
            boolean isOfflineModel = ragResult.getModelUsed() != null
                    && (ragResult.getModelUsed().contains("local-deterministic-engine") || ragResult.getModelUsed().toLowerCase(Locale.ROOT).contains("offline"));
            if (isOfflineModel) {
                String dominantSlug = resolveDominantAbnormalSpecialty(indicators);
                if (dominantSlug != null && !dominantSlug.isBlank()) {
                    specialtySlug = dominantSlug;
                    ragResult.setRecommendedSpecialtySlug(dominantSlug);
                    ragResult.setRecommendedSpecialtyName(getSpecialtyDisplayName(dominantSlug));
                }
            }
            specialtyName = (ragResult.getRecommendedSpecialtyName() != null && !ragResult.getRecommendedSpecialtyName().isBlank())
                    ? ragResult.getRecommendedSpecialtyName()
                    : getSpecialtyDisplayName(specialtySlug);

            // Focused pgvector Doctor Retrieval based on AI-reasoned specialty & abnormal indicators
            String focusedDoctorQuery = buildFocusedDoctorQuery(specialtySlug, specialtyName, indicators, fileName);
            matchedDoctors = (profileLocation != null)
                    ? doctorSemanticSearchService.searchDoctors(focusedDoctorQuery, 4, null, null, profileLocation)
                    : doctorSemanticSearchService.searchDoctors(focusedDoctorQuery, 4);
            if ((matchedDoctors == null || matchedDoctors.isEmpty()) && preRagCandidates != null && !preRagCandidates.isEmpty()) {
                matchedDoctors = preRagCandidates;
            }

            if (matchedDoctors != null && !matchedDoctors.isEmpty()) {
                SavedDoctorResolution reconciled = reconcileMatchedDoctors(
                        matchedDoctors,
                        ragResult.getRecommendedDoctorId(),
                        specialtySlug,
                        specialtyName,
                        indicators,
                        ragResult.getDoctorRecommendationReason());
                matchedDoctors = reconciled.doctors();
                if (!matchedDoctors.isEmpty()) {
                    ragResult.setRecommendedDoctorId(matchedDoctors.get(0).getDoctorId());
                }
                ragResult.setDoctorRecommendationReason(reconciled.reason());
            }
        } else {
            // CRITICAL MEDICAL INTEGRITY RULE: Zero Fake Recommendations on blank / blurry documents
            specialtySlug = null;
            specialtyName = "Chưa xác định (Cần bổ sung kết quả)";
            matchedDoctors = Collections.emptyList();
            ragResult.setRecommendedDoctorId(null);
            ragResult.setDoctorRecommendationReason("Không đủ cơ sở lâm sàng để đề xuất bác sĩ do tài liệu chưa có chỉ số kết quả xét nghiệm cụ thể hoặc hình ảnh quá mờ để nhận diện số liệu.");
        }

        String clinicalSummary = (ragResult.getClinicalSummary() != null && !ragResult.getClinicalSummary().isBlank())
                ? ragResult.getClinicalSummary()
                : (hasClinicalIndicators ? generateClinicalSummary(indicators, specialtyName) : "Tài liệu y tế chưa ghi nhận kết quả đo lường cụ thể hoặc hình ảnh quá mờ để nhận diện số liệu. Hệ thống không chỉ định chuyên khoa và bác sĩ khi thiếu dữ liệu lâm sàng.");

        clinicalSummary = clinicalSafetyGuardrailService.sanitizeDocumentAdvice(clinicalSummary).sanitizedText();
        if (isCriticalPanic && clinicalSummary != null && !clinicalSummary.contains("CRITICAL PANIC VALUE")) {
            clinicalSummary = CRITICAL_PANIC_WARNING + clinicalSummary;
        }

        String plainExplanation = (ragResult.getPlainLanguageExplanation() != null && !ragResult.getPlainLanguageExplanation().isBlank())
                ? ragResult.getPlainLanguageExplanation()
                : (hasClinicalIndicators ? generatePlainLanguageExplanation(indicators, specialtyName) : "⚠️ Thông báo an toàn y tế: Phiếu xét nghiệm của bạn chưa có kết quả đo lường (phiếu chỉ định trắng hoặc hình ảnh mờ không đọc được số liệu). Để bảo đảm an toàn và không chẩn đoán sai lệch, hệ thống chưa đề xuất chuyên khoa và bác sĩ. Vui lòng chụp lại ảnh rõ nét hoặc tải phiếu có kết quả đầy đủ từ bệnh viện.");

        plainExplanation = clinicalSafetyGuardrailService.sanitizeDocumentAdvice(plainExplanation).sanitizedText();

        List<String> suggestedQuestions = (ragResult.getSuggestedQuestions() != null && !ragResult.getSuggestedQuestions().isEmpty())
                ? ragResult.getSuggestedQuestions()
                : generateSuggestedQuestions(indicators);
        suggestedQuestions = clinicalSafetyGuardrailService.sanitizeClarifyingQuestions(suggestedQuestions);
        if (suggestedQuestions == null || suggestedQuestions.isEmpty()) {
            suggestedQuestions = generateSuggestedQuestions(indicators);
        }

        return new PostRagClinicalOutcome(
                true,
                indicators,
                isCriticalPanic,
                specialtySlug,
                specialtyName,
                matchedDoctors,
                clinicalSummary,
                plainExplanation,
                suggestedQuestions
        );
    }

    private com.mediassist.ai.ClinicalAiResult executeDocumentRagAnalysis(
            String clinicalContext,
            String fileName,
            List<DoctorMatchDto> preRagCandidates,
            List<AbnormalIndicatorDto> parsedIndicators,
            String preRagQuery) {
        return executeDocumentRagAnalysis(clinicalContext, fileName, preRagCandidates, parsedIndicators, preRagQuery, null);
    }

    private com.mediassist.ai.ClinicalAiResult executeDocumentRagAnalysis(
            String clinicalContext,
            String fileName,
            List<DoctorMatchDto> preRagCandidates,
            List<AbnormalIndicatorDto> parsedIndicators,
            String preRagQuery,
            String patientClinicalContext) {
        List<com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto> knowledgeChunks = Collections.emptyList();
        if (clinicalKnowledgeRagService != null) {
            String ragQuery = (preRagQuery != null && !preRagQuery.isBlank()) ? preRagQuery : fileName;
            if (ragQuery != null && !ragQuery.isBlank()) {
                knowledgeChunks = clinicalKnowledgeRagService.retrieveRelevantKnowledge(ragQuery, 4);
                log.info("📚 [DOC STRICT VECTOR-RAG] Retrieved {} verified clinical knowledge chunks for '{}'",
                        knowledgeChunks != null ? knowledgeChunks.size() : 0, fileName);
            }
        }
        boolean hasKnowledge = knowledgeChunks != null && !knowledgeChunks.isEmpty();
        List<AbnormalIndicatorDto> safeIndicators = parsedIndicators != null ? parsedIndicators : Collections.emptyList();
        List<com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto> safeKnowledge = hasKnowledge ? knowledgeChunks : Collections.emptyList();
        if (patientClinicalContext != null && !patientClinicalContext.isBlank()) {
            return clinicalRagService.performDocumentRagAnalysis(
                    clinicalContext,
                    fileName,
                    preRagCandidates,
                    safeIndicators,
                    safeKnowledge,
                    patientClinicalContext
            );
        }
        if (hasKnowledge || clinicalKnowledgeRagService != null) {
            return clinicalRagService.performDocumentRagAnalysis(
                    clinicalContext,
                    fileName,
                    preRagCandidates,
                    safeIndicators,
                    safeKnowledge
            );
        }
        return clinicalRagService.performDocumentRagAnalysis(clinicalContext, fileName, preRagCandidates);
    }

    /**
     * Builds a laser-focused query for pgvector doctor matching.
     * Prevents multi-page non-medical administrative noise from degrading cosine similarity.
     */
    private String buildFocusedDoctorQuery(String specialtySlug, String specialtyName, List<AbnormalIndicatorDto> indicators, String fileName) {
        StringBuilder query = new StringBuilder();
        query.append("Bác sĩ chuyên khoa ").append(specialtyName).append(". ");

        List<String> abnormalSummary = new ArrayList<>();
        if (indicators != null) {
            for (AbnormalIndicatorDto ind : indicators) {
                String st = ind.getStatus();
                if ("ELEVATED".equalsIgnoreCase(st) || "HIGH".equalsIgnoreCase(st)
                        || "LOW".equalsIgnoreCase(st) || "CRITICAL_PANIC".equalsIgnoreCase(st)) {
                    abnormalSummary.add(ind.getName() + " " + ind.getValue() + " " + ind.getUnit() + " (" + st + ")");
                }
            }
        }

        if (!abnormalSummary.isEmpty()) {
            query.append("Tình trạng cận lâm sàng bất thường: ")
                    .append(String.join(", ", abnormalSummary))
                    .append(". ");
        }

        query.append("Tư vấn chẩn đoán và điều trị bệnh lý chuyên khoa ").append(specialtySlug).append(".");
        return query.toString();
    }

    /**
     * Performs isolated, independent clinical analysis for an individual document within a multi-document batch.
     * Prevents cross-contamination between different patients or distinct clinical reports.
     */
    private com.mediassist.dto.DocumentPatientAnalysisDto analyzeIndividualDocument(
            byte[] fileBytes,
            String contentType,
            String fileName,
            String extractedText) {

        Map<String, String> rawMeta = extractDocumentMetadata(extractedText);
        String patientGender = rawMeta.get("patientGender");

        List<AbnormalIndicatorDto> parsedIndicators = parseIndicators(extractedText, fileName, patientGender);
        parsedIndicators = enrichWithOntology(parsedIndicators);
        String clinicalContext = distillClinicalContext(extractedText, fileName, parsedIndicators);

        String preRagQuery = buildInitialDoctorQuery(parsedIndicators, clinicalContext);
        List<DoctorMatchDto> preRagCandidates = doctorSemanticSearchService.searchDoctors(preRagQuery, 4);

        com.mediassist.ai.ClinicalAiResult ragResult = executeDocumentRagAnalysis(
                clinicalContext, fileName, preRagCandidates, parsedIndicators, preRagQuery);

        PostRagClinicalOutcome outcome = resolvePostRagOutcome(ragResult, parsedIndicators, preRagCandidates, fileName);
        List<AbnormalIndicatorDto> indicators = outcome.indicators();
        boolean isCriticalPanic = outcome.criticalPanic();
        String specialtySlug = outcome.specialtySlug();
        String specialtyName = outcome.specialtyName();
        List<DoctorMatchDto> matchedDoctors = outcome.matchedDoctors();
        String clinicalSummary = outcome.clinicalSummary();
        String plainExplanation = outcome.plainExplanation();
        List<String> suggestedQuestions = outcome.suggestedQuestions();

        String finalHospital = (ragResult.getHospitalName() != null && !ragResult.getHospitalName().isBlank())
                ? ragResult.getHospitalName() : rawMeta.get("hospitalName");
        String finalDept = (ragResult.getDepartmentName() != null && !ragResult.getDepartmentName().isBlank())
                ? ragResult.getDepartmentName() : rawMeta.get("departmentName");
        String finalDoc = (ragResult.getOrderingDoctor() != null && !ragResult.getOrderingDoctor().isBlank())
                ? ragResult.getOrderingDoctor() : rawMeta.get("orderingDoctor");
        String finalDate = (ragResult.getTestDate() != null && !ragResult.getTestDate().isBlank())
                ? ragResult.getTestDate() : rawMeta.get("testDate");
        String finalSid = (ragResult.getSidCode() != null && !ragResult.getSidCode().isBlank())
                ? ragResult.getSidCode() : rawMeta.get("sidCode");
        String finalPat = (ragResult.getPatientName() != null && !ragResult.getPatientName().isBlank())
                ? ragResult.getPatientName() : rawMeta.get("patientName");
        String finalAge = (ragResult.getPatientAge() != null && !ragResult.getPatientAge().isBlank())
                ? ragResult.getPatientAge() : rawMeta.get("patientAge");
        String finalGender = (ragResult.getPatientGender() != null && !ragResult.getPatientGender().isBlank())
                ? ragResult.getPatientGender() : rawMeta.get("patientGender");
        String finalDev = (ragResult.getDeviceModel() != null && !ragResult.getDeviceModel().isBlank())
                ? ragResult.getDeviceModel() : rawMeta.get("deviceModel");

        com.mediassist.dto.DocumentPatientAnalysisDto dto = new com.mediassist.dto.DocumentPatientAnalysisDto();
        dto.setSourceFileName(fileName);
        dto.setPatientName(finalPat != null && !finalPat.isBlank() ? finalPat : ("Hồ sơ: " + fileName));
        dto.setPatientAge(finalAge);
        dto.setPatientGender(finalGender);
        dto.setHospitalName(finalHospital);
        dto.setDepartmentName(finalDept);
        dto.setOrderingDoctor(finalDoc);
        dto.setTestDate(finalDate);
        dto.setSidCode(finalSid);
        dto.setDeviceModel(finalDev);
        dto.setClinicalSummary(clinicalSummary);
        dto.setPlainLanguageExplanation(plainExplanation);
        dto.setIndicators(indicators != null ? indicators : Collections.emptyList());
        dto.setRecommendedSpecialtySlug(specialtySlug);
        dto.setRecommendedSpecialtyName(specialtyName);
        dto.setDoctorRecommendationReason(ragResult.getDoctorRecommendationReason());
        dto.setMatchedDoctors(matchedDoctors != null ? matchedDoctors : Collections.emptyList());
        dto.setSuggestedQuestions(suggestedQuestions != null ? suggestedQuestions : Collections.emptyList());
        dto.setCriticalPanic(isCriticalPanic);

        return dto;
    }

    private static final Pattern DIACRITICS_PATTERN = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private static String stripAccents(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD);
        return DIACRITICS_PATTERN.matcher(n).replaceAll("").replace('đ', 'd').replace('Đ', 'D');
    }
}
