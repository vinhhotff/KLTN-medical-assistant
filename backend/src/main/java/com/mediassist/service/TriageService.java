package com.mediassist.service;

import com.mediassist.common.AppException;
import com.mediassist.dto.DoctorMatchDto;
import com.mediassist.dto.TriageRequest;
import com.mediassist.dto.TriageResponse;
import com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto;
import com.mediassist.model.entity.*;
import com.mediassist.repository.PatientProfileRepository;
import com.mediassist.repository.SpecialtyRepository;
import com.mediassist.repository.TriageSessionRepository;
import com.mediassist.repository.UserRepository;
import com.mediassist.util.DoctorDisplayUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TriageService {

    private static final Logger log = LoggerFactory.getLogger(TriageService.class);

    private final RedFlagService redFlagService;
    private final DoctorSemanticSearchService doctorSemanticSearchService;
    private final TriageSessionRepository triageSessionRepository;
    private final SpecialtyRepository specialtyRepository;
    private final UserRepository userRepository;
    private final ClinicalRagService clinicalRagService;

    private final AiUsageAnalyticsService aiUsageAnalyticsService;
    private final ClinicalSafetyGuardrailService clinicalSafetyGuardrailService;
    private ClinicalKnowledgeRagService clinicalKnowledgeRagService;
    private PatientProfileRepository patientProfileRepository;

    public TriageService(RedFlagService redFlagService,
                         DoctorSemanticSearchService doctorSemanticSearchService,
                         TriageSessionRepository triageSessionRepository,
                         SpecialtyRepository specialtyRepository,
                         UserRepository userRepository,
                         ClinicalRagService clinicalRagService,
                         AiUsageAnalyticsService aiUsageAnalyticsService) {
        this(redFlagService, doctorSemanticSearchService, triageSessionRepository,
                specialtyRepository, userRepository, clinicalRagService, aiUsageAnalyticsService,
                new ClinicalSafetyGuardrailService());
    }

    @Autowired
    public TriageService(RedFlagService redFlagService,
                         DoctorSemanticSearchService doctorSemanticSearchService,
                         TriageSessionRepository triageSessionRepository,
                         SpecialtyRepository specialtyRepository,
                         UserRepository userRepository,
                         ClinicalRagService clinicalRagService,
                         AiUsageAnalyticsService aiUsageAnalyticsService,
                         ClinicalSafetyGuardrailService clinicalSafetyGuardrailService) {
        this.redFlagService = redFlagService;
        this.doctorSemanticSearchService = doctorSemanticSearchService;
        this.triageSessionRepository = triageSessionRepository;
        this.specialtyRepository = specialtyRepository;
        this.userRepository = userRepository;
        this.clinicalRagService = clinicalRagService;
        this.aiUsageAnalyticsService = aiUsageAnalyticsService;
        this.clinicalSafetyGuardrailService = clinicalSafetyGuardrailService != null
                ? clinicalSafetyGuardrailService
                : new ClinicalSafetyGuardrailService();
    }

    @Autowired(required = false)
    public void setClinicalKnowledgeRagService(ClinicalKnowledgeRagService clinicalKnowledgeRagService) {
        this.clinicalKnowledgeRagService = clinicalKnowledgeRagService;
    }

    @Autowired(required = false)
    public void setPatientProfileRepository(PatientProfileRepository patientProfileRepository) {
        this.patientProfileRepository = patientProfileRepository;
    }

    public TriageResponse assessSymptoms(TriageRequest request, String userEmail) {
        if (request == null || request.getSymptoms() == null || request.getSymptoms().isBlank()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "INVALID_INPUT", "Mô tả triệu chứng không được để trống");
        }
        String symptoms = request.getSymptoms().trim();
        if (symptoms.length() > 2000) {
            throw new AppException(HttpStatus.BAD_REQUEST, "INPUT_TOO_LONG", "Mô tả triệu chứng không được vượt quá 2000 ký tự.");
        }
        if (symptoms.length() < 3) {
            throw new AppException(HttpStatus.BAD_REQUEST, "INPUT_TOO_SHORT", "Vui lòng mô tả triệu chứng cụ thể hơn (tối thiểu 3 ký tự).");
        }
        // Sanitize: strip HTML tags and control characters
        symptoms = symptoms.replaceAll("<[^>]*>", "").replaceAll("[\\x00-\\x08\\x0B-\\x0C\\x0E-\\x1F]", " ").trim();
        log.info("🩺 Performing AI symptom triage for: '{}'", symptoms);

        User patientUser = null;
        if (userEmail != null && !userEmail.isBlank()) {
            patientUser = userRepository.findByEmail(userEmail).orElse(null);
        }

        PatientProfile patientProfile = null;
        if (patientUser != null && patientProfileRepository != null) {
            patientProfile = patientProfileRepository.findByUserId(patientUser.getId()).orElse(null);
        }
        PatientClinicalContextBuilder.PatientClinicalContext patientContext =
                PatientClinicalContextBuilder.fromProfile(patientProfile);

        // 1. HARD RULE: Check Emergency Red Flags (Zero LLM latency)
        Optional<String> redFlag = redFlagService.evaluateRedFlag(symptoms);
        if (redFlag.isPresent()) {
            return handleEmergency(symptoms, redFlag.get(), patientUser);
        }

        String effectiveLocation = null;
        if (request.getLocation() != null && !request.getLocation().isBlank()) {
            effectiveLocation = request.getLocation().trim();
        } else if (request.getLatitude() == null && request.getLongitude() == null) {
            effectiveLocation = patientContext.profileLocation();
        }

        boolean hasPatientLocation = (request.getLatitude() != null && request.getLongitude() != null)
                || (effectiveLocation != null && !effectiveLocation.isBlank());

        // 2a. Strict Vector-RAG Clinical Knowledge Retrieval (pgvector HNSW over WHO ICD-10, LOINC, MOH Guidelines)
        List<ClinicalKnowledgeChunkDto> evidenceSources = (clinicalKnowledgeRagService != null)
                ? clinicalKnowledgeRagService.retrieveRelevantKnowledge(symptoms, 5)
                : Collections.emptyList();
        log.info("📚 [STRICT VECTOR-RAG] Retrieved {} verified clinical knowledge chunks from pgvector",
                evidenceSources != null ? evidenceSources.size() : 0);

        // 2b. Pre-RAG Semantic Retrieval: Seed candidate query with Top-1 V31 clinical guideline specialty when available
        //     so Gemini evaluates genuine in-specialty doctor profiles rather than skewed cross-specialty candidates.
        String preRagQuery = symptoms;
        if (evidenceSources != null && !evidenceSources.isEmpty()) {
            ClinicalKnowledgeChunkDto leadEvidence = evidenceSources.get(0);
            if (leadEvidence.getSpecialtySlug() != null && !leadEvidence.getSpecialtySlug().isBlank()) {
                String leadSpecName = (leadEvidence.getSpecialtyName() != null && !leadEvidence.getSpecialtyName().isBlank())
                        ? leadEvidence.getSpecialtyName()
                        : MedicalDocumentAnalysisService.getSpecialtyDisplayName(leadEvidence.getSpecialtySlug());
                preRagQuery = buildFocusedTriageDoctorQuery(leadEvidence.getSpecialtySlug(), leadSpecName, symptoms);
            }
        }
        List<DoctorMatchDto> preRagCandidates = hasPatientLocation
                ? doctorSemanticSearchService.searchDoctors(preRagQuery, 4, request.getLatitude(), request.getLongitude(), effectiveLocation)
                : doctorSemanticSearchService.searchDoctors(preRagQuery, 4);
        log.info("🧠 [PRE-RAG] Found {} doctor candidates from pgvector for specialty-aware search", preRagCandidates != null ? preRagCandidates.size() : 0);

        // 3. Strict Vector-RAG Synthesis: LLM paraphrases & formats verified evidence + recommends matched doctor
        List<DoctorMatchDto> safePreRagDoctors = preRagCandidates != null ? preRagCandidates : Collections.emptyList();
        List<String> conversationHistory = request.getConversationHistory();
        boolean hasConversationHistory = conversationHistory != null
                && conversationHistory.stream().anyMatch(h -> h != null && !h.isBlank());
        List<ClinicalKnowledgeChunkDto> safeEvidence = evidenceSources != null ? evidenceSources : Collections.emptyList();
        com.mediassist.ai.ClinicalAiResult ragResult;
        if (patientContext.hasClinicalContext() || hasConversationHistory) {
            ragResult = clinicalRagService.performTriageRagAnalysis(
                    symptoms,
                    null,
                    safePreRagDoctors,
                    safeEvidence,
                    patientContext.promptBlock(),
                    conversationHistory
            );
        } else if (!safeEvidence.isEmpty()) {
            ragResult = clinicalRagService.performTriageRagAnalysis(symptoms, null, safePreRagDoctors, safeEvidence);
        } else {
            ragResult = clinicalRagService.performTriageRagAnalysis(symptoms, safePreRagDoctors);
        }

        boolean isMedical = ragResult.isMedicalRelated();

        // Ground deterministic offline fallback in retrieved pgvector evidence when LLM providers are unavailable
        boolean isOfflineFallback = ragResult.getModelUsed() != null
                && ragResult.getModelUsed().contains("local-deterministic-engine");
        if (isMedical && isOfflineFallback && evidenceSources != null && !evidenceSources.isEmpty()) {
            ClinicalKnowledgeChunkDto topEvidence = evidenceSources.get(0);
            if (topEvidence.getSpecialtySlug() != null && !topEvidence.getSpecialtySlug().isBlank()) {
                ragResult.setRecommendedSpecialtySlug(topEvidence.getSpecialtySlug());
                ragResult.setRecommendedSpecialtyName(topEvidence.getSpecialtyName() != null
                        ? topEvidence.getSpecialtyName()
                        : MedicalDocumentAnalysisService.getSpecialtyDisplayName(topEvidence.getSpecialtySlug()));
            }
            if (topEvidence.getUrgencyHint() != null && !topEvidence.getUrgencyHint().isBlank()) {
                ragResult.setUrgencyLevel(topEvidence.getUrgencyHint());
            }
            String backgroundDetail = String.format("Đối soát pgvector ghi nhận tài liệu [%s] %s (%s).",
                    topEvidence.getCodeRef(),
                    topEvidence.getTitle(),
                    topEvidence.getSourceAuthority());
            if (patientContext.hasClinicalContext()) {
                backgroundDetail = "Hồ sơ nền: " + patientContext.promptBlock() + ". " + backgroundDetail;
            }
            ragResult.setSbarSummary(String.format("""
                    • Situation (Tình huống): Bệnh nhân mô tả triệu chứng "%s".
                    • Background (Chứng cứ Vector DB): %s
                    • Assessment (Định hướng chuyên khoa): Chuyên khoa mục tiêu %s (mức độ: %s).
                    • Recommendation (Khuyến nghị): Theo dõi diễn tiến, không tự ý dùng thuốc và đặt lịch khám chuyên khoa bên dưới để bác sĩ chẩn đoán chính xác.""",
                    symptoms,
                    backgroundDetail,
                    ragResult.getRecommendedSpecialtyName(),
                    ragResult.getUrgencyLevel()
            ));
            String extractedGuidance = "";
            if (topEvidence.getContent() != null) {
                int gIdx = topEvidence.getContent().indexOf("Hướng dẫn xử trí ban đầu: ");
                if (gIdx >= 0) {
                    extractedGuidance = " " + topEvidence.getContent().substring(gIdx + "Hướng dẫn xử trí ban đầu: ".length()).trim();
                }
            }
            ragResult.setAiAdvice(String.format(
                    "Dựa trên định hướng chuyên khoa %s (%s - %s):%s Hãy kết nối với Bác sĩ chuyên khoa được hệ thống đề xuất bên dưới để được thăm khám trực tiếp.",
                    ragResult.getRecommendedSpecialtyName(),
                    topEvidence.getCodeRef(),
                    topEvidence.getTitle(),
                    extractedGuidance.isEmpty() ? " Vui lòng nghỉ ngơi, theo dõi sinh hiệu và không tự ý dùng thuốc." : extractedGuidance
            ));
        }

        String specialtySlug;
        String specialtyName;
        TriageUrgencyLevel urgency;
        String sbar;
        String aiAdvice;
        List<String> clarifyingQuestions;
        List<DoctorMatchDto> matchedDoctors;

        if (!isMedical) {
            log.info("ℹ️ [OFF-TOPIC GUARD] Query '{}' identified as non-medical / off-topic. Suppressing doctor matching.", symptoms);
            specialtySlug = null;
            specialtyName = "Không thuộc phạm vi y tế";
            urgency = TriageUrgencyLevel.ROUTINE;
            sbar = (ragResult.getSbarSummary() != null && !ragResult.getSbarSummary().isBlank())
                    ? ragResult.getSbarSummary()
                    : "• Situation: Yêu cầu không thuộc phạm vi triệu chứng y khoa lâm sàng.\n• Assessment: Chưa ghi nhận triệu chứng bệnh lý bất thường.\n• Recommendation: Vui lòng cung cấp mô tả về các dấu hiệu sức khỏe để hệ thống phân luồng.";
            aiAdvice = (ragResult.getAiAdvice() != null && !ragResult.getAiAdvice().isBlank())
                    ? ragResult.getAiAdvice()
                    : "Chào bạn! Tôi là Trợ lý Phân luồng Lâm sàng MediAssist-AI. Câu hỏi hoặc nội dung bạn vừa nhập không liên quan đến triệu chứng sức khỏe hay vấn đề y tế. Xin vui lòng mô tả các biểu hiện sức khỏe bạn đang gặp phải (ví dụ: sốt, đau ngực, đau đầu, mệt mỏi...) để tôi có thể hỗ trợ phân loại mức độ khẩn cấp và kết nối bạn với Bác sĩ chuyên khoa phù hợp.";
            clarifyingQuestions = (ragResult.getClarifyingQuestions() != null && !ragResult.getClarifyingQuestions().isEmpty())
                    ? ragResult.getClarifyingQuestions()
                    : List.of("Bạn có đang gặp bất kỳ biểu hiện khó chịu hoặc triệu chứng sức khỏe nào không?",
                              "Bạn cần được tư vấn về vấn đề y tế hoặc chuyên khoa cụ thể nào?");
            matchedDoctors = Collections.emptyList();
            ragResult.setRecommendedDoctorId(null);
            ragResult.setDoctorRecommendationReason(null);
        } else {
            // 4. Derive specialty and urgency strictly from AI reasoning
            specialtySlug = (ragResult.getRecommendedSpecialtySlug() != null && !ragResult.getRecommendedSpecialtySlug().isBlank())
                    ? ragResult.getRecommendedSpecialtySlug().toLowerCase().trim()
                    : "general-internal-medicine";
            specialtyName = (ragResult.getRecommendedSpecialtyName() != null && !ragResult.getRecommendedSpecialtyName().isBlank())
                    ? ragResult.getRecommendedSpecialtyName()
                    : MedicalDocumentAnalysisService.getSpecialtyDisplayName(specialtySlug);

            urgency = parseUrgencyLevel(ragResult.getUrgencyLevel());

            // 4a. Clinical Guideline Urgency Floor: prevent online LLM from downgrading URGENT V31 guideline chunks to ROUTINE
            if (urgency == TriageUrgencyLevel.ROUTINE && evidenceSources != null && !evidenceSources.isEmpty()) {
                ClinicalKnowledgeChunkDto topEvidence = evidenceSources.get(0);
                if (topEvidence.getSpecialtySlug() != null
                        && topEvidence.getSpecialtySlug().equalsIgnoreCase(specialtySlug)
                        && parseUrgencyLevel(topEvidence.getUrgencyHint()) == TriageUrgencyLevel.URGENT) {
                    urgency = TriageUrgencyLevel.URGENT;
                }
            }

            sbar = (ragResult.getSbarSummary() != null && !ragResult.getSbarSummary().isBlank())
                    ? ragResult.getSbarSummary()
                    : buildFallbackSbarSummary(symptoms, urgency, specialtyName, patientContext);

            aiAdvice = (ragResult.getAiAdvice() != null && !ragResult.getAiAdvice().isBlank())
                    ? ragResult.getAiAdvice()
                    : buildFallbackClinicalAdvice(urgency, specialtyName);

            clarifyingQuestions = (ragResult.getClarifyingQuestions() != null && !ragResult.getClarifyingQuestions().isEmpty())
                    ? ragResult.getClarifyingQuestions()
                    : (ragResult.getSuggestedQuestions() != null && !ragResult.getSuggestedQuestions().isEmpty()
                            ? ragResult.getSuggestedQuestions()
                            : defaultClarifyingQuestions());

            // 4b. Layer 2 Clinical Safety Guardrail: Zero-Prescription & Dosage Output Filter
            sbar = clinicalSafetyGuardrailService.sanitizePatientAdvice(sbar).sanitizedText();
            aiAdvice = clinicalSafetyGuardrailService.sanitizePatientAdvice(aiAdvice).sanitizedText();
            clarifyingQuestions = clinicalSafetyGuardrailService.sanitizeClarifyingQuestions(clarifyingQuestions);
            if (clarifyingQuestions == null || clarifyingQuestions.isEmpty()) {
                clarifyingQuestions = defaultClarifyingQuestions();
            }

            // 5. Focused pgvector Doctor Retrieval based on AI-reasoned specialty (clean query, no noise)
            String focusedDoctorQuery = buildFocusedTriageDoctorQuery(specialtySlug, specialtyName, symptoms);
            matchedDoctors = hasPatientLocation
                    ? doctorSemanticSearchService.searchDoctors(focusedDoctorQuery, 4, request.getLatitude(), request.getLongitude(), effectiveLocation)
                    : doctorSemanticSearchService.searchDoctors(focusedDoctorQuery, 4);

            // Fallback to pre-RAG candidates if focused search yields nothing
            if ((matchedDoctors == null || matchedDoctors.isEmpty()) && preRagCandidates != null && !preRagCandidates.isEmpty()) {
                matchedDoctors = preRagCandidates;
            }

            // Clinical specialty relevance filter: suppress severely divergent doctors (< 0.35)
            // Ensures patients are never shown unrelated specialties (e.g. Ob/Gyn or Gastro for Neurology)
            if (matchedDoctors != null && !matchedDoctors.isEmpty()) {
                List<DoctorMatchDto> qualified = matchedDoctors.stream()
                        .filter(d -> d.getSimilarityScore() >= 0.35)
                        .collect(Collectors.toList());
                if (!qualified.isEmpty()) {
                    matchedDoctors = qualified;
                }
            }

            if (matchedDoctors != null && !matchedDoctors.isEmpty()) {
                matchedDoctors = new ArrayList<>(matchedDoctors);
                UUID aiPreferredDoctorId = ragResult.getRecommendedDoctorId();
                // Align AI-selected doctor to index 0 ONLY when no location filter is active,
                // score is competitive with the WHRF top hit, and the override does not demote an in-specialty doctor
                // in favor of an unrelated specialty (e.g., Pulmonology overriding Cardiology).
                if (!hasPatientLocation && aiPreferredDoctorId != null && matchedDoctors.size() > 1) {
                    int recIdx = -1;
                    for (int i = 0; i < matchedDoctors.size(); i++) {
                        if (aiPreferredDoctorId.equals(matchedDoctors.get(i).getDoctorId())) {
                            recIdx = i;
                            break;
                        }
                    }
                    if (recIdx > 0) {
                        DoctorMatchDto currentTop = matchedDoctors.get(0);
                        DoctorMatchDto recDoc = matchedDoctors.get(recIdx);
                        boolean topMatchesTarget = matchesTargetSpecialty(currentTop, specialtySlug, specialtyName);
                        boolean recMatchesTarget = matchesTargetSpecialty(recDoc, specialtySlug, specialtyName);
                        boolean closeEnoughScore = recDoc.getSimilarityScore() >= currentTop.getSimilarityScore() - 0.08;
                        if (closeEnoughScore && (!topMatchesTarget || recMatchesTarget)) {
                            matchedDoctors.remove(recIdx);
                            matchedDoctors.add(0, recDoc);
                        } else {
                            log.info("🛡️ [TRIAGE RANK GUARD] Rejected cross-specialty/low-score AI doctor override '{}' (score={}) for target '{}'; keeping '{}'",
                                    recDoc.getFullName(), recDoc.getSimilarityScore(), specialtySlug, currentTop.getFullName());
                        }
                    }
                }

                for (DoctorMatchDto doc : matchedDoctors) {
                    doc.setAiRecommended(false);
                    doc.setAiRecommendationReason(null);
                }

                DoctorMatchDto top = matchedDoctors.get(0);
                top.setAiRecommended(true);

                String aiReason = ragResult.getDoctorRecommendationReason();
                boolean isMeta = MedicalDocumentAnalysisService.isMetaComplaint(aiReason);
                boolean topChangedFromAiChoice = aiPreferredDoctorId != null && !aiPreferredDoctorId.equals(top.getDoctorId());
                boolean mentionsOtherCandidate = mentionsDifferentDoctor(aiReason, top, matchedDoctors, safePreRagDoctors);

                String finalReason;
                if (aiReason == null || aiReason.isBlank() || isMeta || topChangedFromAiChoice || mentionsOtherCandidate) {
                    finalReason = buildClinicalTriageRecommendationReason(top, specialtyName, symptoms);
                } else {
                    finalReason = clinicalSafetyGuardrailService.sanitizePatientAdvice(aiReason).sanitizedText();
                }

                top.setAiRecommendationReason(finalReason);
                ragResult.setRecommendedDoctorId(top.getDoctorId());
                ragResult.setDoctorRecommendationReason(finalReason);
            }
        }

        // 6. Persist Triage Session
        TriageSession session = new TriageSession();
        session.setUser(patientUser);
        if (patientUser != null) {
            session.setPatientName(patientUser.getFullName());
        }
        session.setSymptomsText(symptoms);
        session.setEmergency(false);
        session.setUrgencyLevel(urgency);
        session.setPrimarySpecialty(specialtySlug);
        session.setSbarSummary(sbar);
        session.setAiAdvice(aiAdvice);
        session = triageSessionRepository.save(session);

        // 7. Build Response DTO
        TriageResponse response = new TriageResponse();
        response.setSessionId(session.getId());
        response.setEmergency(false);
        response.setEmergencyAlert(null);
        response.setMedicalRelated(isMedical);
        response.setUrgencyLevel(urgency);
        response.setPrimarySpecialtySlug(specialtySlug);
        response.setPrimarySpecialtyName(specialtyName);
        response.setSbarSummary(sbar);
        response.setAiAdvice(aiAdvice);
        response.setClarifyingQuestions(clarifyingQuestions);
        response.setMatchedDoctors(matchedDoctors);
        response.setModelUsed(ragResult.getModelUsed());
        response.setDoctorRecommendationReason(ragResult.getDoctorRecommendationReason());
        response.setPiiProtected(ragResult.isPiiProtected());
        response.setPiiEntitiesCount(ragResult.getPiiEntitiesCount());
        response.setProfileContextUsed(patientContext.hasClinicalContext());
        response.setProfileContextItems(patientContext.activeItems());
        response.setAppliedLocation(effectiveLocation != null
                ? PatientClinicalContextBuilder.extractCityLabel(effectiveLocation)
                : (request.getLatitude() != null ? "Vị trí GPS" : null));
        // 7. Record AI FinOps Token Usage & Execution Trace
        try {
            String usedModel = ragResult.getModelUsed() != null ? ragResult.getModelUsed() : "gemini-3-flash-preview";
            boolean offlineModel = isOfflineFallback;
            int promptTokens = ragResult.getPromptTokens() != null
                    ? ragResult.getPromptTokens()
                    : (offlineModel ? 0 : Math.max(80, (symptoms.length() / 4) + 120));
            int completionTokens = ragResult.getCompletionTokens() != null
                    ? ragResult.getCompletionTokens()
                    : (offlineModel ? 0 : Math.max(120, ((sbar != null ? sbar.length() : 0) + (aiAdvice != null ? aiAdvice.length() : 0)) / 4));
            String tokenSource = ragResult.getTokenSource() != null
                    ? ragResult.getTokenSource()
                    : (offlineModel ? "LOCAL_ZERO" : "ESTIMATED");
            boolean rotatedOrFallback = ragResult.isFallbackUsed() || offlineModel;
            com.mediassist.model.entity.AiTokenUsage.RequestStatus traceStatus = rotatedOrFallback
                    ? com.mediassist.model.entity.AiTokenUsage.RequestStatus.FALLBACK
                    : com.mediassist.model.entity.AiTokenUsage.RequestStatus.SUCCESS;
            String safePreview = ragResult.getPromptPreview() != null ? ragResult.getPromptPreview() : response.getAppliedLocation();

            aiUsageAnalyticsService.recordUsageWithTrace(
                    com.mediassist.model.entity.AiTokenUsage.ServiceType.TRIAGE,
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
                    patientUser,
                    null
            );
        } catch (Exception ex) {
            log.warn("⚠️ Failed to record triage AI token usage: {}", ex.getMessage());
        }

        return response;
    }

    private TriageResponse handleEmergency(String symptoms, String emergencyMsg, User patientUser) {
        TriageSession session = new TriageSession();
        session.setUser(patientUser);
        if (patientUser != null) session.setPatientName(patientUser.getFullName());
        session.setSymptomsText(symptoms);
        session.setEmergency(true);
        session.setUrgencyLevel(TriageUrgencyLevel.EMERGENCY);
        session.setPrimarySpecialty("emergency");
        session.setSbarSummary("S (Situation): Cảnh báo dấu hiệu nguy kịch tức thời.\nA (Assessment): Nghi ngờ đột quỵ não hoặc hội chứng mạch vành cấp.\nR (Recommendation): Kích hoạt quy trình gọi 115 hoặc đưa người bệnh đến khoa Cấp cứu gần nhất ngay lập tức.");
        session.setAiAdvice(emergencyMsg);
        session = triageSessionRepository.save(session);

        TriageResponse res = new TriageResponse();
        res.setSessionId(session.getId());
        res.setEmergency(true);
        res.setEmergencyAlert(emergencyMsg);
        res.setUrgencyLevel(TriageUrgencyLevel.EMERGENCY);
        res.setPrimarySpecialtySlug("emergency");
        res.setPrimarySpecialtyName("Cấp Cứu Hồi Sức 115");
        res.setSbarSummary(session.getSbarSummary());
        res.setAiAdvice(emergencyMsg);
        res.setClarifyingQuestions(List.of("Bệnh nhân có còn tỉnh táo hay không?", "Người bệnh có đang ở một mình không?"));
        res.setMatchedDoctors(Collections.emptyList());
        return res;
    }

    private TriageUrgencyLevel parseUrgencyLevel(String raw) {
        if (raw != null) {
            String clean = raw.trim().toUpperCase();
            if (clean.contains("EMERGENCY")) return TriageUrgencyLevel.EMERGENCY;
            if (clean.contains("URGENT")) return TriageUrgencyLevel.URGENT;
            if (clean.contains("ROUTINE")) return TriageUrgencyLevel.ROUTINE;
        }
        return TriageUrgencyLevel.ROUTINE;
    }

    private String buildFallbackSbarSummary(String symptoms, TriageUrgencyLevel urgency, String specialtyName,
                                            PatientClinicalContextBuilder.PatientClinicalContext patientContext) {
        String background = (patientContext != null && patientContext.hasClinicalContext())
                ? String.format("Hồ sơ nền: %s. Diễn biến triệu chứng ghi nhận ở mức độ [%s].", patientContext.promptBlock(), urgency)
                : String.format("Diễn biến triệu chứng ghi nhận ở mức độ [%s].", urgency);
        return String.format("""
                • Situation (Tình huống): Bệnh nhân ghi nhận các triệu chứng lâm sàng: "%s".
                • Background (Tiền sử): %s
                • Assessment (Đánh giá): Định hướng tham khảo ban đầu thuộc chuyên khoa [%s].
                • Recommendation (Khuyến nghị): Theo dõi diễn tiến sinh hiệu, nghỉ ngơi tại chỗ, tránh tự ý dùng thuốc và nên đặt hẹn khám chuyên khoa để được bác sĩ chẩn đoán chính xác.""",
                symptoms, background, specialtyName
        );
    }

    private String buildFallbackClinicalAdvice(TriageUrgencyLevel urgency, String specialtyName) {
        if (urgency == TriageUrgencyLevel.URGENT) {
            return String.format("Các triệu chứng bạn đang gặp phải có dấu hiệu cấp tính cần được bác sĩ chuyên khoa %s thăm khám sớm. Hãy nghỉ ngơi, giữ cơ thể ổn định và liên hệ đặt lịch khám ưu tiên.", specialtyName);
        }
        return String.format("Tình trạng của bạn có thể theo dõi và đặt lịch hẹn khám tư vấn theo lịch trình bình thường với chuyên khoa %s. Đừng quên ghi chép lại tần suất xuất hiện triệu chứng để trao đổi với bác sĩ trong buổi khám.", specialtyName);
    }

    private List<String> defaultClarifyingQuestions() {
        return List.of(
                "Triệu chứng này bắt đầu xuất hiện từ bao giờ (mấy ngày qua)?",
                "Bạn đã từng sử dụng thuốc gì hoặc có tiền sử bệnh nền mạn tính nào trước đây không?",
                "Triệu chứng có tăng lên khi gắng sức, thay đổi tư thế hoặc theo thời điểm cụ thể trong ngày không?"
        );
    }

    /**
     * Builds a clean, focused query for pgvector doctor search in triage context.
     * Avoids polluting the embedding with long free-text symptom descriptions
     * which would create noise across the 1536-d vector space.
     */
    private String buildFocusedTriageDoctorQuery(String specialtySlug, String specialtyName, String symptoms) {
        StringBuilder query = new StringBuilder();
        query.append("Bác sĩ chuyên khoa ").append(specialtyName).append(". ");
        query.append(specialtySlug).append(". ");

        // Extract only the first 80 chars of symptoms to provide minimal context
        // without overwhelming the domain-specific semantic boost
        if (symptoms != null && !symptoms.isBlank()) {
            String briefSymptoms = symptoms.length() > 80 ? symptoms.substring(0, 80) : symptoms;
            query.append("Triệu chứng: ").append(briefSymptoms).append(". ");
        }

        query.append("Tư vấn chẩn đoán và điều trị chuyên khoa ").append(specialtySlug).append(".");
        return query.toString();
    }

    /**
     * Builds a professional clinical recommendation reason for the top matched doctor
     * in triage context, tied to the patient's specialty and symptoms.
     */
    private String buildClinicalTriageRecommendationReason(DoctorMatchDto doctor, String specialtyName, String symptoms) {
        String titleAndName = DoctorDisplayUtils.formatTitleAndName(doctor.getAcademicTitle(), doctor.getFullName(), "BS.");
        String hospital = doctor.getHospitalAffiliation() != null ? " (" + doctor.getHospitalAffiliation() + ")" : "";

        // Extract brief symptom essence (max 60 chars for reason text)
        String briefSymptom = "";
        if (symptoms != null && !symptoms.isBlank()) {
            briefSymptom = symptoms.length() > 60 ? symptoms.substring(0, 60) + "..." : symptoms;
        }

        return String.format(
                "Đề xuất %s%s thuộc chuyên khoa %s vì bệnh nhân mô tả triệu chứng \"%s\", phù hợp với lĩnh vực chuyên sâu và kinh nghiệm %d năm của bác sĩ.",
                titleAndName, hospital, specialtyName, briefSymptom, doctor.getYearsOfExperience());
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
        for (String token : targetName.split("[()/,\\-]+")) {
            String trimmed = token.trim();
            if (trimmed.length() >= 4 && docSpecs.contains(trimmed)) {
                return true;
            }
        }
        return false;
    }

    private boolean mentionsDifferentDoctor(
            String reason,
            DoctorMatchDto top,
            List<DoctorMatchDto> postDoctors,
            List<DoctorMatchDto> preDoctors) {
        if (reason == null || reason.isBlank() || top == null || top.getFullName() == null) {
            return false;
        }
        String normReason = stripAccents(reason).toLowerCase(Locale.ROOT);
        String normTopName = stripAccents(top.getFullName()).toLowerCase(Locale.ROOT);
        if (!normTopName.isBlank() && normReason.contains(normTopName)) {
            return false;
        }
        List<DoctorMatchDto> allCandidates = new ArrayList<>();
        if (postDoctors != null) allCandidates.addAll(postDoctors);
        if (preDoctors != null) allCandidates.addAll(preDoctors);
        for (DoctorMatchDto candidate : allCandidates) {
            if (candidate == null || candidate.getFullName() == null) continue;
            if (candidate.getDoctorId() != null && candidate.getDoctorId().equals(top.getDoctorId())) continue;
            String normOther = stripAccents(candidate.getFullName()).toLowerCase(Locale.ROOT);
            if (normOther.length() >= 4 && normReason.contains(normOther)) {
                return true;
            }
        }
        return false;
    }

    private String stripAccents(String input) {
        if (input == null) return "";
        return Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D');
    }
}
