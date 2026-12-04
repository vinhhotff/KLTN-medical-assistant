package com.mediassist.service;

import com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto;
import com.mediassist.dto.clinical.ClinicalOntologySummaryDto;
import com.mediassist.dto.clinical.Icd10DiagnosisDto;
import com.mediassist.dto.clinical.LabIndicatorDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Strict Vector-RAG Clinical Knowledge Base Service.
 * 1. Seeds and maintains verified medical ontology chunks (WHO ICD-10, LOINC & QĐ 3280/QĐ-BYT,
 *    and Ministry of Health Triage Guidelines) inside PostgreSQL pgvector (1536-d).
 * 2. Performs high-precision cosine similarity retrieval via HNSW index before LLM synthesis,
 *    ensuring LLM answers are grounded in verified medical sources and paired with doctor matching.
 */
@Service
public class ClinicalKnowledgeRagService {

    private static final Logger log = LoggerFactory.getLogger(ClinicalKnowledgeRagService.class);

    private static final String AUTHORITY_ICD10 = "WHO ICD-10 & Danh mục Bệnh Bộ Y Tế Việt Nam";
    private static final String AUTHORITY_LOINC = "LOINC v2.76 & Quyết định 3280/QĐ-BYT Bộ Y Tế";
    private static final String AUTHORITY_GUIDELINE = "Hướng dẫn Phân luồng Khám chữa bệnh Bộ Y Tế & WHO Clinical Triage";

    private final JdbcTemplate jdbcTemplate;
    private final EmbeddingService embeddingService;
    private final ClinicalOntologyService clinicalOntologyService;

    public ClinicalKnowledgeRagService(JdbcTemplate jdbcTemplate,
                                       EmbeddingService embeddingService,
                                       ClinicalOntologyService clinicalOntologyService) {
        this.jdbcTemplate = jdbcTemplate;
        this.embeddingService = embeddingService;
        this.clinicalOntologyService = clinicalOntologyService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        try {
            syncAndVectorizeKnowledgeBase();
        } catch (Exception e) {
            log.warn("⚠️ [KNOWLEDGE RAG] Deferred startup vector sync (will retry on demand): {}", e.getMessage());
        }
    }

    /**
     * Builds canonical medical knowledge chunks from verified JSON ontologies + official triage guidelines,
     * upserts them into PostgreSQL, and vectorizes missing 1536-d embeddings via EmbeddingService.
     */
    public int syncAndVectorizeKnowledgeBase() {
        if (jdbcTemplate == null || clinicalOntologyService == null) {
            return 0;
        }

        // Verify table exists (gracefully skip in H2 unit tests without V31)
        try {
            jdbcTemplate.queryForObject("SELECT COUNT(*) FROM clinical_knowledge_chunks", Integer.class);
        } catch (Exception e) {
            log.debug("[KNOWLEDGE RAG] clinical_knowledge_chunks table not present yet: {}", e.getMessage());
            return 0;
        }

        List<ClinicalKnowledgeChunkDto> canonicalChunks = buildCanonicalKnowledgeChunks();
        String upsertSql = """
                INSERT INTO clinical_knowledge_chunks
                    (chunk_code, chunk_type, code_ref, title, specialty_slug, specialty_name, urgency_hint, content, source_authority)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (chunk_code) DO UPDATE SET
                    chunk_type = EXCLUDED.chunk_type,
                    code_ref = EXCLUDED.code_ref,
                    title = EXCLUDED.title,
                    specialty_slug = EXCLUDED.specialty_slug,
                    specialty_name = EXCLUDED.specialty_name,
                    urgency_hint = EXCLUDED.urgency_hint,
                    content = EXCLUDED.content,
                    source_authority = EXCLUDED.source_authority,
                    embedding = CASE
                        WHEN clinical_knowledge_chunks.content IS DISTINCT FROM EXCLUDED.content
                        THEN NULL
                        ELSE clinical_knowledge_chunks.embedding
                    END,
                    updated_at = CURRENT_TIMESTAMP
                """;

        for (ClinicalKnowledgeChunkDto chunk : canonicalChunks) {
            jdbcTemplate.update(
                    upsertSql,
                    chunk.getChunkCode(),
                    chunk.getChunkType(),
                    chunk.getCodeRef(),
                    chunk.getTitle(),
                    chunk.getSpecialtySlug(),
                    chunk.getSpecialtyName(),
                    chunk.getUrgencyHint(),
                    chunk.getContent(),
                    chunk.getSourceAuthority()
            );
        }

        int newlyVectorized = backfillMissingEmbeddings();
        log.info("🧬 [KNOWLEDGE RAG] Synced {} verified medical knowledge chunks ({} newly vectorized into 1536-d pgvector).",
                canonicalChunks.size(), newlyVectorized);
        return canonicalChunks.size();
    }

    /**
     * Generates 1536-d vector embeddings for any clinical_knowledge_chunks rows that lack embeddings.
     */
    public int backfillMissingEmbeddings() {
        if (jdbcTemplate == null || embeddingService == null) {
            return 0;
        }
        List<Map<String, Object>> missingRows = jdbcTemplate.queryForList(
                "SELECT id, chunk_type, code_ref, title, specialty_name, content FROM clinical_knowledge_chunks WHERE embedding IS NULL"
        );
        if (missingRows.isEmpty()) {
            return 0;
        }

        int count = 0;
        for (Map<String, Object> row : missingRows) {
            UUID id = UUID.fromString(String.valueOf(row.get("id")));
            String docText = String.format("%s %s %s %s %s",
                    safeStr(row.get("chunk_type")),
                    safeStr(row.get("code_ref")),
                    safeStr(row.get("title")),
                    safeStr(row.get("specialty_name")),
                    safeStr(row.get("content")));

            float[] vec = embeddingService.generateEmbedding(docText);
            if (vec != null && vec.length == EmbeddingService.EMBEDDING_DIM) {
                String vectorSql = embeddingService.toVectorSqlString(vec);
                jdbcTemplate.update(
                        "UPDATE clinical_knowledge_chunks SET embedding = CAST(? AS vector), updated_at = CURRENT_TIMESTAMP WHERE id = ?",
                        vectorSql,
                        id
                );
                count++;
            }
        }
        return count;
    }

    /**
     * Strict Vector-RAG Retrieval:
     * Queries pgvector HNSW cosine index to retrieve Top-K verified medical knowledge chunks
     * matching patient symptoms, combined with hybrid lexical signal refinement.
     */
    @Transactional(readOnly = true)
    public List<ClinicalKnowledgeChunkDto> retrieveRelevantKnowledge(String query, int limit) {
        if (query == null || query.isBlank()) {
            return Collections.emptyList();
        }
        int effectiveLimit = Math.max(1, Math.min(limit, 10));

        if (jdbcTemplate != null && embeddingService != null) {
            try {
                float[] queryVec = embeddingService.generateEmbedding(query);
                String vectorSql = embeddingService.toVectorSqlString(queryVec);

                try {
                    jdbcTemplate.execute("SET LOCAL hnsw.ef_search = 100");
                } catch (Exception ignored) {
                }

                String sql = """
                        SELECT id, chunk_code, chunk_type, code_ref, title, specialty_slug, specialty_name,
                               urgency_hint, content, source_authority,
                               (1 - (embedding <=> CAST(? AS vector))) AS similarity_score
                        FROM clinical_knowledge_chunks
                        WHERE embedding IS NOT NULL
                        ORDER BY embedding <=> CAST(? AS vector) ASC
                        LIMIT ?
                        """;

                int candidatePool = Math.max(15, effectiveLimit * 4);
                List<ClinicalKnowledgeChunkDto> candidates = jdbcTemplate.query(
                        sql,
                        (rs, rowNum) -> {
                            UUID id = UUID.fromString(rs.getString("id"));
                            double rawSim = Math.max(0.0, Math.min(1.0, rs.getDouble("similarity_score")));
                            return new ClinicalKnowledgeChunkDto(
                                    id,
                                    rs.getString("chunk_code"),
                                    rs.getString("chunk_type"),
                                    rs.getString("code_ref"),
                                    rs.getString("title"),
                                    rs.getString("specialty_slug"),
                                    rs.getString("specialty_name"),
                                    rs.getString("urgency_hint"),
                                    rs.getString("content"),
                                    rs.getString("source_authority"),
                                    true,
                                    rawSim
                            );
                        },
                        vectorSql, vectorSql, candidatePool
                );

                if (!candidates.isEmpty()) {
                    return rerankChunksHybrid(candidates, query, effectiveLimit);
                }
            } catch (Exception e) {
                log.warn("⚠️ [KNOWLEDGE RAG] pgvector query unavailable, falling back to ontology lexical search: {}", e.getMessage());
            }
        }

        return lexicalFallbackChunks(query, effectiveLimit);
    }

    /**
     * Lists chunks for Council Showcase & Knowledge Governance Explorer UI.
     */
    public List<ClinicalKnowledgeChunkDto> listKnowledgeChunks(String chunkType, String specialtySlug, String query) {
        String typeFilter = (chunkType != null) ? chunkType.trim().toUpperCase() : "";
        String specFilter = (specialtySlug != null) ? specialtySlug.trim().toLowerCase() : "";
        String textQuery = (query != null) ? query.trim().toLowerCase() : "";

        if (jdbcTemplate != null) {
            try {
                StringBuilder sql = new StringBuilder("""
                        SELECT id, chunk_code, chunk_type, code_ref, title, specialty_slug, specialty_name,
                               urgency_hint, content, source_authority, (embedding IS NOT NULL) AS has_embedding
                        FROM clinical_knowledge_chunks
                        WHERE 1 = 1
                        """);
                List<Object> params = new ArrayList<>();

                if (!typeFilter.isBlank() && !"ALL".equals(typeFilter)) {
                    sql.append(" AND chunk_type = ?");
                    params.add(typeFilter);
                }
                if (!specFilter.isBlank() && !"all".equals(specFilter)) {
                    sql.append(" AND LOWER(specialty_slug) = ?");
                    params.add(specFilter);
                }
                if (!textQuery.isBlank()) {
                    String like = "%" + textQuery + "%";
                    sql.append(" AND (LOWER(title) LIKE ? OR LOWER(code_ref) LIKE ? OR LOWER(content) LIKE ? OR LOWER(specialty_name) LIKE ?)");
                    params.add(like);
                    params.add(like);
                    params.add(like);
                    params.add(like);
                }
                sql.append(" ORDER BY chunk_type ASC, code_ref ASC, chunk_code ASC");

                return jdbcTemplate.query(
                        sql.toString(),
                        (rs, rowNum) -> new ClinicalKnowledgeChunkDto(
                                UUID.fromString(rs.getString("id")),
                                rs.getString("chunk_code"),
                                rs.getString("chunk_type"),
                                rs.getString("code_ref"),
                                rs.getString("title"),
                                rs.getString("specialty_slug"),
                                rs.getString("specialty_name"),
                                rs.getString("urgency_hint"),
                                rs.getString("content"),
                                rs.getString("source_authority"),
                                rs.getBoolean("has_embedding"),
                                1.0
                        ),
                        params.toArray()
                );
            } catch (Exception e) {
                log.debug("[KNOWLEDGE RAG] Falling back to in-memory chunk listing: {}", e.getMessage());
            }
        }

        // In-memory fallback (used in isolated unit tests without Postgres)
        return buildCanonicalKnowledgeChunks().stream()
                .filter(c -> typeFilter.isBlank() || "ALL".equals(typeFilter) || typeFilter.equals(c.getChunkType()))
                .filter(c -> specFilter.isBlank() || "all".equals(specFilter) || specFilter.equalsIgnoreCase(c.getSpecialtySlug()))
                .filter(c -> textQuery.isBlank()
                        || safeLower(c.getTitle()).contains(textQuery)
                        || safeLower(c.getCodeRef()).contains(textQuery)
                        || safeLower(c.getContent()).contains(textQuery)
                        || safeLower(c.getSpecialtyName()).contains(textQuery))
                .collect(Collectors.toList());
    }

    /**
     * Returns comprehensive verified ontology & pgvector KB statistics for Council presentation.
     */
    public ClinicalOntologySummaryDto getOntologySummary() {
        ClinicalOntologySummaryDto dto = new ClinicalOntologySummaryDto();
        dto.setStandardName("WHO ICD-10 VN & LOINC / QĐ 3280/QĐ-BYT");
        dto.setVersion("2026.1-pgvector");
        dto.setAuthorities(List.of(AUTHORITY_ICD10, AUTHORITY_LOINC, AUTHORITY_GUIDELINE));
        dto.setVectorDimension(EmbeddingService.EMBEDDING_DIM);
        dto.setEmbeddingEngine(embeddingService != null ? embeddingService.getActiveEngineDescription() : "N/A");

        int icd10Count = clinicalOntologyService != null ? clinicalOntologyService.searchIcd10(null, null).size() : 0;
        int labCount = clinicalOntologyService != null ? clinicalOntologyService.searchLabIndicators(null, null).size() : 0;
        int guideCount = buildTriageGuidelineChunks().size();

        dto.setTotalIcd10Count(icd10Count);
        dto.setTotalLabIndicatorCount(labCount);
        dto.setTotalTriageGuidelineCount(guideCount);
        dto.setSpecialtiesCount(12);

        Map<String, Integer> byType = new LinkedHashMap<>();
        byType.put("ICD10_DISEASE", icd10Count);
        byType.put("LOINC_LAB", labCount);
        byType.put("TRIAGE_GUIDELINE", guideCount);

        int totalChunks = icd10Count + labCount + guideCount;
        int vectorizedChunks = 0;
        int vectorizedDoctors = 0;
        boolean hnswActive = false;

        if (jdbcTemplate != null) {
            try {
                Integer dbTotal = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM clinical_knowledge_chunks", Integer.class);
                Integer dbVec = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM clinical_knowledge_chunks WHERE embedding IS NOT NULL", Integer.class);
                Integer dbDocsVec = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM doctor_profiles WHERE is_verified = true AND bio_embedding IS NOT NULL", Integer.class);
                Integer idxCount = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM pg_indexes WHERE tablename = 'clinical_knowledge_chunks' AND indexname = 'idx_clinical_knowledge_hnsw_cosine'",
                        Integer.class);

                if (dbTotal != null && dbTotal > 0) totalChunks = dbTotal;
                if (dbVec != null) vectorizedChunks = dbVec;
                if (dbDocsVec != null) vectorizedDoctors = dbDocsVec;
                hnswActive = idxCount != null && idxCount > 0;

                List<Map<String, Object>> grouped = jdbcTemplate.queryForList(
                        "SELECT chunk_type, COUNT(*) AS cnt FROM clinical_knowledge_chunks GROUP BY chunk_type");
                if (!grouped.isEmpty()) {
                    Map<String, Integer> dbByType = new LinkedHashMap<>();
                    for (Map<String, Object> r : grouped) {
                        dbByType.put(String.valueOf(r.get("chunk_type")), ((Number) r.get("cnt")).intValue());
                    }
                    byType = dbByType;
                }
            } catch (Exception e) {
                log.debug("[KNOWLEDGE RAG] Summary DB telemetry unavailable: {}", e.getMessage());
            }
        }

        dto.setTotalKnowledgeChunks(totalChunks);
        dto.setVectorizedKnowledgeChunks(vectorizedChunks);
        dto.setVectorizedDoctorProfiles(vectorizedDoctors);
        dto.setHnswIndexActive(hnswActive);
        dto.setChunksByType(byType);
        return dto;
    }

    /**
     * Builds the complete canonical medical corpus from static JSON ontologies + official triage guidelines.
     */
    public List<ClinicalKnowledgeChunkDto> buildCanonicalKnowledgeChunks() {
        List<ClinicalKnowledgeChunkDto> chunks = new ArrayList<>();

        if (clinicalOntologyService != null) {
            for (Icd10DiagnosisDto d : clinicalOntologyService.searchIcd10(null, null)) {
                String symptomsJoined = (d.getCommonSymptoms() != null && !d.getCommonSymptoms().isEmpty())
                        ? String.join(", ", d.getCommonSymptoms())
                        : "Cần bác sĩ khai thác thêm triệu chứng lâm sàng";
                String urgency = (d.getUrgencyHint() != null && !d.getUrgencyHint().isBlank())
                        ? d.getUrgencyHint().trim().toUpperCase()
                        : "ROUTINE";
                String guidance = (d.getInitialGuidance() != null && !d.getInitialGuidance().isBlank())
                        ? " | Hướng dẫn xử trí ban đầu: " + d.getInitialGuidance().trim()
                        : "";
                String content = String.format(
                        "Mã WHO ICD-10: %s | Tên bệnh: %s (%s) | Chương bệnh: %s | Chuyên khoa tiếp nhận: %s | Mức độ khẩn cấp tham chiếu: %s | Triệu chứng điển hình: %s%s.",
                        d.getCode(), d.getNameVi(), d.getNameEn(), d.getChapter(),
                        d.getSpecialtyName(), urgency, symptomsJoined, guidance
                );
                chunks.add(new ClinicalKnowledgeChunkDto(
                        null,
                        "ICD10-" + d.getCode().toUpperCase(),
                        "ICD10_DISEASE",
                        d.getCode().toUpperCase(),
                        d.getNameVi(),
                        d.getSpecialtySlug(),
                        d.getSpecialtyName(),
                        urgency,
                        content,
                        AUTHORITY_ICD10,
                        false,
                        0.0
                ));
            }

            for (LabIndicatorDto lab : clinicalOntologyService.searchLabIndicators(null, null)) {
                String criticalInfo = (lab.getCriticalLow() != null || lab.getCriticalHigh() != null)
                        ? String.format("Ngưỡng nguy kịch: thấp < %s, cao > %s %s",
                                lab.getCriticalLow() != null ? lab.getCriticalLow() : "N/A",
                                lab.getCriticalHigh() != null ? lab.getCriticalHigh() : "N/A",
                                lab.getUnit())
                        : "Theo dõi biến thiên chỉ số định kỳ";
                String specName = MedicalDocumentAnalysisService.getSpecialtyDisplayName(lab.getTargetSpecialty());
                String content = String.format(
                        "Mã LOINC: %s (%s) | Chỉ số xét nghiệm: %s (%s) | Nhóm: %s | Đơn vị: %s | Tham chiếu chuẩn: %s | %s | Ý nghĩa lâm sàng: %s.",
                        lab.getLoincCode(), lab.getId(), lab.getNameVi(), lab.getNameEn(),
                        lab.getCategory(), lab.getUnit(), lab.getRefRangeText(), criticalInfo, lab.getClinicalRelevance()
                );
                chunks.add(new ClinicalKnowledgeChunkDto(
                        null,
                        "LOINC-" + lab.getId().toUpperCase(),
                        "LOINC_LAB",
                        lab.getLoincCode(),
                        lab.getNameVi() + " (" + lab.getUnit() + ")",
                        lab.getTargetSpecialty(),
                        specName,
                        "ROUTINE",
                        content,
                        AUTHORITY_LOINC,
                        false,
                        0.0
                ));
            }
        }

        chunks.addAll(buildTriageGuidelineChunks());
        return chunks;
    }

    private List<ClinicalKnowledgeChunkDto> buildTriageGuidelineChunks() {
        return List.of(
                guideline("GUIDE-CARDIOLOGY", "CH-TIM-MACH", "Hướng dẫn Phân luồng Triệu chứng Tim Mạch",
                        "cardiology", "Cardiology (Tim Mạch)", "URGENT",
                        "Biểu hiện đau thắt ngực, hồi hộp đánh trống ngực, tim đập nhanh, khó thở khi gắng sức, tăng huyết áp dao động, phù hai chân hoặc choáng ngất. Cần đo huyết áp, điện tâm đồ (ECG), siêu âm tim. Dấu hiệu đau ngực dữ dội lan tay trái/hàm kèm vã mồ hôi lạnh phải gọi cấp cứu 115 ngay."),
                guideline("GUIDE-NEUROLOGY", "CH-THAN-KINH", "Hướng dẫn Phân luồng Triệu chứng Thần Kinh",
                        "neurology", "Neurology (Thần Kinh)", "URGENT",
                        "Biểu hiện đau đầu kéo dài, đau nửa đầu Migraine, chóng mặt tiền đình, rối loạn giấc ngủ, tê bì yếu tay chân, rối loạn trí nhớ. Quy tắc FAST cảnh báo đột quỵ: méo miệng, yếu liệt nửa người, nói ngọng đột ngột phải cấp cứu 115 ngay."),
                guideline("GUIDE-PULMONOLOGY", "CH-HO-HAP", "Hướng dẫn Phân luồng Triệu chứng Hô Hấp & Phổi",
                        "pulmonology", "Pulmonology (Hô Hấp & Phổi)", "URGENT",
                        "Biểu hiện ho khan hoặc ho có đờm kéo dài, khò khè, tức ngực nhẹ, khó thở khi nằm hoặc gắng sức, sốt kèm đau ngực kiểu màng phổi. Nên nghỉ ngơi phòng thoáng, uống đủ nước ấm, theo dõi SpO2; khó thở tím tái môi đầu chi cần cấp cứu."),
                guideline("GUIDE-GASTROENTEROLOGY", "CH-TIEU-HOA", "Hướng dẫn Phân luồng Triệu chứng Tiêu Hóa - Gan Mật",
                        "gastroenterology", "Gastroenterology (Tiêu Hóa - Gan Mật)", "ROUTINE",
                        "Biểu hiện đau thượng vị, ợ hơi ợ chua trào ngược dạ dày thực quản (GERD), đầy bụng khó tiêu, tiêu chảy, táo bón, vàng da, men gan tăng (AST/ALT). Đau bụng cấp dữ dội hố chậu phải, nôn ra máu hoặc đi ngoài phân đen cần khám cấp cứu ngay."),
                guideline("GUIDE-ENDOCRINOLOGY", "CH-NOI-TIET", "Hướng dẫn Phân luồng Triệu chứng Nội Tiết & Đái Tháo Đường",
                        "endocrinology", "Endocrinology & Diabetes (Nội Tiết & Đái Tháo Đường)", "ROUTINE",
                        "Biểu hiện khát nước nhiều, tiểu nhiều ban đêm, sụt cân không rõ nguyên nhân, mệt mỏi kéo dài, run tay tim nhanh (cường giáp) hoặc chỉ số Glucose lúc đói / HbA1c vượt ngưỡng chuẩn."),
                guideline("GUIDE-NEPHROLOGY", "CH-THAN-TIET-NIEU", "Hướng dẫn Phân luồng Triệu chứng Thận - Tiết Niệu",
                        "nephrology", "Nephrology & Urology (Thận - Tiết Niệu)", "URGENT",
                        "Biểu hiện tiểu buốt, tiểu rắt, tiểu ra máu, đau quặn vùng thắt lưng lan xuống hố chậu (nghi sỏi thận), phù mặt buổi sáng, chỉ số Creatinine / eGFR suy giảm."),
                guideline("GUIDE-ORTHOPEDICS", "CH-CO-XUONG-KHOP", "Hướng dẫn Phân luồng Triệu chứng Cơ Xương Khớp",
                        "orthopedics", "Orthopedics (Cơ Xương Khớp & Chấn Thương Chỉnh Hình)", "ROUTINE",
                        "Biểu hiện đau nhức khớp gối, cứng khớp buổi sáng, đau cột sống thắt lưng lan xuống chân (thoát vị đĩa đệm chèn ép rễ thần kinh), sưng đau khớp ngón chân cái (nghi Gout tăng Acid Uric), hạn chế vận động sau chấn thương."),
                guideline("GUIDE-DERMATOLOGY", "CH-DA-LIEU", "Hướng dẫn Phân luồng Triệu chứng Da Liễu",
                        "dermatology", "Dermatology (Da Liễu)", "ROUTINE",
                        "Biểu hiện phát ban, nổi mề đay ngứa rát, mụn nước phồng rộp, chàm viêm da cơ địa, rụng tóc, tổn thương da đổi màu. Cần cảnh giác nếu nổi mề đay toàn thân kèm sưng môi mí mắt hoặc khó thở (nguy cơ phản vệ)."),
                guideline("GUIDE-PEDIATRICS", "CH-NHI-KHOA", "Hướng dẫn Phân luồng Triệu chứng Nhi Khoa",
                        "pediatrics", "Pediatrics (Nhi Khoa)", "URGENT",
                        "Trẻ em sốt cao, ho thở nhanh rút lõm lồng ngực, nôn trớ, tiêu chảy mất nước, quấy khóc bỏ bú hoặc phát ban nghi sốt xuất huyết / tay chân miệng. Cần theo dõi sát thân nhiệt, bù nước điện giải Oresol và thăm khám Nhi khoa sớm."),
                guideline("GUIDE-OBSTETRICS", "CH-SAN-PHU-KHOA", "Hướng dẫn Phân luồng Triệu chứng Sản Phụ Khoa",
                        "obstetrics-gynecology", "Obstetrics & Gynecology (Sản Phụ Khoa)", "URGENT",
                        "Rối loạn kinh nguyệt, đau bụng dưới, khí hư bất thường hoặc thai phụ ra huyết âm đạo, đau bụng từng cơn, phù tăng huyết áp thai kỳ, giảm cử động thai cần đi khám Sản Phụ khoa khẩn cấp."),
                guideline("GUIDE-ENT", "CH-TAI-MUI-HONG", "Hướng dẫn Phân luồng Triệu chứng Tai Mũi Họng",
                        "ent", "Otolaryngology (Tai Mũi Họng)", "ROUTINE",
                        "Nghẹt mũi kéo dài, đau nhức vùng trán gò má (viêm xoang), đau họng nuốt vướng (viêm amidan), ù tai đau tai chảy dịch, khàn tiếng kéo dài."),
                guideline("GUIDE-GENERAL", "CH-NOI-TONG-QUAT", "Hướng dẫn Phân luồng Triệu chứng Nội Tổng Quát",
                        "general-internal-medicine", "General Internal Medicine (Nội Tổng Quát)", "ROUTINE",
                        "Triệu chứng toàn thân chưa khu trú: sốt nhẹ kéo dài, mệt mỏi, chán ăn, suy nhược cơ thể, kiểm tra sức khỏe định kỳ hoặc rối loạn nhiều cơ quan phối hợp. Khuyến nghị khám Nội Tổng Quát để bác sĩ sàng lọc xét nghiệm cơ bản."),
                guideline("PROTO-ACS", "CH-CAP-CUU-TIM", "Phác đồ Cấp cứu Hội chứng Mạch vành Cấp (ACS)",
                        "cardiology", "Cardiology (Tim Mạch)", "EMERGENCY",
                        "Đau thắt ngực dữ dội sau xương ức đè nặng bóp nghẹt kéo dài trên 15 phút, đau lan vai trái hàm dưới hoặc sau lưng, kèm vã mồ hôi lạnh, khó thở tụt huyết áp, buồn nôn. Yêu cầu gọi 115 ngay lập tức, đo ECG trong 10 phút và định lượng Troponin T hs / CK-MB."),
                guideline("PROTO-HYPERTENSIVE-CRISIS", "CH-THA-KHAN", "Phác đồ Xử trí Cơn Tăng Huyết Áp Khẩn cấp",
                        "cardiology", "Cardiology (Tim Mạch)", "EMERGENCY",
                        "Huyết áp đo được tăng kịch phát >= 180/120 mmHg kèm đau đầu dữ dội, nhìn mờ, đau ngực, khó thở hoặc yếu liệt. Cần nghỉ ngơi tuyệt đối, không tự ý nhai/uống thuốc hạ áp tác dụng quá nhanh tại nhà, đến cơ sở cấp cứu hoặc Tim mạch ngay."),
                guideline("PROTO-STROKE-FAST", "CH-FAST-DOT-QUY", "Quy tắc FAST Nhận diện Sớm Đột quỵ Não Cấp",
                        "neurology", "Neurology (Thần Kinh)", "EMERGENCY",
                        "Méo miệng xệ một bên mặt khi cười (Face), yếu hoặc rơi rũ một bên tay/chân đột ngột (Arm), nói ngọng nói đớt hoặc không hiểu lời nói (Speech), khởi phát đột ngột mất thăng bằng. Giờ vàng cấp cứu 115 trong 3-4.5 giờ đầu để can thiệp tái thông mạch não."),
                guideline("PROTO-RESP-DISTRESS", "CH-SUY-HO-HAP", "Phác đồ Cảnh báo Cơn Hen Phế Quản & Suy Hô Hấp Cấp",
                        "pulmonology", "Pulmonology (Hô Hấp & Phổi)", "EMERGENCY",
                        "Khó thở dữ dội thở nhanh co kéo cơ liên sườn hõm ức, nói từng từ ngắn, thở rít khò khè liên tục không đáp ứng thuốc xịt giãn phế quản, tím môi đầu chi hoặc SpO2 < 92%. Cần hỗ trợ oxy và chuyển Cấp cứu Hô hấp khẩn."),
                guideline("PROTO-GI-BLEED", "CH-XUAT-HUYET-TH", "Phác đồ Cảnh báo Xuất huyết Tiêu hóa & Bụng Ngoại khoa",
                        "gastroenterology", "Gastroenterology (Tiêu Hóa - Gan Mật)", "EMERGENCY",
                        "Nôn ra máu đỏ tươi hoặc dịch nâu bã cà phê, đi ngoài phân đen sệt mùi khắm như bã cà phê, hoa mắt chóng mặt tụt huyết áp; hoặc đau bụng cấp hố chậu phải/thượng vị dữ dội cứng thành bụng kèm sốt. Ngưng ăn uống và đi cấp cứu ngay."),
                guideline("PROTO-GLYCEMIC-CRISIS", "CH-DUONG-HUYET-CAP", "Phác đồ Xử trí Hạ Đường Huyết & Nhiễm Toan Ceton (DKA)",
                        "endocrinology", "Endocrinology & Diabetes (Nội Tiết & Đái Tháo Đường)", "EMERGENCY",
                        "Hạ đường huyết (< 3.9 mmol/L): run tay vã mồ hôi đói cồn cào lơ mơ — nếu còn tỉnh uống ngay 15g đường nhanh; Tăng đường huyết nặng (> 16.5 mmol/L) kèm khát dữ dội tiểu nhiều thở nhanh mùi ceton buồn nôn đau bụng cần cấp cứu Nội tiết ngay."),
                guideline("PROTO-RENAL-COLIC", "CH-CON-DAU-QUAN-THAN", "Phác đồ Đau Quặn Thận & Nhiễm Khuẩn Tiết Niệu Trên",
                        "nephrology", "Nephrology & Urology (Thận - Tiết Niệu)", "URGENT",
                        "Cơn đau quặn dữ dội vùng hông lưng một bên lan xuống bẹn bộ phận sinh dục, tiểu buốt tiểu rắt tiểu ra máu, buồn nôn nôn ói; nếu kèm sốt cao rét run hoặc bí tiểu vô niệu cần khám Thận - Tiết niệu cấp cứu trong ngày."),
                guideline("PROTO-LUMBAR-REDFLAG", "CH-CHEN-EP-TUY", "Phác đồ Dấu hiệu Cờ đỏ Cột sống & Chèn ép Đuôi Ngựa",
                        "orthopedics", "Orthopedics (Cơ Xương Khớp & Chấn Thương Chỉnh Hình)", "URGENT",
                        "Đau thắt lưng cấp dữ dội lan dọc mặt sau mông đùi cẳng chân (đau thần kinh tọa) kèm tê bì vùng yên ngựa, yếu liệt rũ bàn chân hoặc rối loạn đại tiểu tiện (bí tiểu, són phân). Cần khám Cơ Xương Khớp / Ngoại Thần Kinh chụp MRI khẩn."),
                guideline("PROTO-ANAPHYLAXIS", "CH-PHAN-VE", "Phác đồ Sơ cứu Phản vệ & Dị ứng Nặng (Thông tư 51/2017/TT-BYT)",
                        "dermatology", "Dermatology (Da Liễu)", "EMERGENCY",
                        "Sau tiếp xúc thuốc, ong đốt hoặc thực phẩm xuất hiện nổi mày đay ngứa nhanh toàn thân kèm phù môi lưỡi thanh quản, khàn tiếng, thở rít khó thở, đau quặn bụng hoặc tụt huyết áp choáng ngất. Phản vệ nguy kịch cần gọi 115 cấp cứu ngay."),
                guideline("PROTO-PED-FEVER", "CH-NHI-SOT-CO-GIAT", "Phác đồ Cảnh báo Sốt cao, Tay Chân Miệng & Sốt Xuất Huyết ở Trẻ em",
                        "pediatrics", "Pediatrics (Nhi Khoa)", "URGENT",
                        "Trẻ sốt cao >= 39 độ C khó hạ, giật mình chới với (cảnh báo Tay Chân Miệng độ 2b), co giật toàn thân, nổi ban chấm xuất huyết, nôn mọi thứ, li bì bỏ bú hoặc thở nhanh rút lõm ngực. Cần đưa trẻ đến bệnh viện Nhi ngay lập tức."),
                guideline("PROTO-OB-REDFLAG", "CH-SAN-CAP-CUU", "Phác đồ Cờ đỏ Thai kỳ & Cấp cứu Sản Phụ Khoa",
                        "obstetrics-gynecology", "Obstetrics & Gynecology (Sản Phụ Khoa)", "EMERGENCY",
                        "Thai phụ ra máu âm đạo đỏ tươi hoặc bầm, đau bụng dưới từng cơn hoặc đau một bên hạ vị lệch hố chậu (nghi thai ngoài tử cung vỡ), rỉ ối vỡ ối, đau đầu nhìn mờ tăng huyết áp (tiền sản giật) hoặc thai máy yếu rõ rệt. Đến cấp cứu Sản khoa ngay."),
                guideline("PROTO-ENT-AIRWAY", "CH-TMH-DUONG-THO", "Phác đồ Khó thở Thanh quản & Dị vật Đường thở Tai Mũi Họng",
                        "ent", "Otolaryngology (Tai Mũi Họng)", "URGENT",
                        "Khàn tiếng mất tiếng đột ngột kèm khó thở rít thì hít vào, nuốt đau dữ dội không nuốt được nước bọt (viêm nắp thanh môn / áp xe quanh amidan), hóc dị vật xương cá mắc họng hoặc chảy máu cam ồ ạt không cầm sau 20 phút. Cần khám Tai Mũi Họng cấp cứu.")
        );
    }

    private ClinicalKnowledgeChunkDto guideline(String chunkCode, String codeRef, String title,
                                                String specialtySlug, String specialtyName,
                                                String urgencyHint, String content) {
        return new ClinicalKnowledgeChunkDto(
                null, chunkCode, "TRIAGE_GUIDELINE", codeRef, title,
                specialtySlug, specialtyName, urgencyHint, content, AUTHORITY_GUIDELINE, false, 0.0
        );
    }

    private List<ClinicalKnowledgeChunkDto> rerankChunksHybrid(List<ClinicalKnowledgeChunkDto> candidates, String query, int limit) {
        String normalizedQuery = embeddingService.stripAccents(query.toLowerCase());
        Set<String> queryTokens = Arrays.stream(normalizedQuery.split("[^a-z0-9]+"))
                .filter(t -> t.length() >= 2)
                .collect(Collectors.toSet());

        for (ClinicalKnowledgeChunkDto c : candidates) {
            String searchable = embeddingService.stripAccents(
                    (safeStr(c.getTitle()) + " " + safeStr(c.getCodeRef()) + " " + safeStr(c.getSpecialtyName()) + " " + safeStr(c.getContent())).toLowerCase()
            );
            long matchCount = queryTokens.stream().filter(searchable::contains).count();
            double lexicalRatio = queryTokens.isEmpty() ? 0.0 : (double) matchCount / queryTokens.size();

            // Hybrid fusion: 65% pgvector cosine similarity + 35% lexical evidence precision
            double fused = (0.65 * c.getSimilarityScore()) + (0.35 * Math.min(1.0, lexicalRatio * 1.4));
            if ("TRIAGE_GUIDELINE".equals(c.getChunkType()) && lexicalRatio > 0.15) {
                fused += 0.05;
            }
            c.setSimilarityScore(Math.round(Math.min(1.0, fused) * 1000.0) / 1000.0);
        }

        return candidates.stream()
                .sorted(Comparator.comparingDouble(ClinicalKnowledgeChunkDto::getSimilarityScore).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    private List<ClinicalKnowledgeChunkDto> lexicalFallbackChunks(String query, int limit) {
        String normalizedQuery = embeddingService != null
                ? embeddingService.stripAccents(query.toLowerCase())
                : query.toLowerCase();
        Set<String> tokens = Arrays.stream(normalizedQuery.split("[^a-z0-9]+"))
                .filter(t -> t.length() >= 2)
                .collect(Collectors.toSet());

        List<ClinicalKnowledgeChunkDto> all = buildCanonicalKnowledgeChunks();
        for (ClinicalKnowledgeChunkDto c : all) {
            String hay = (safeStr(c.getTitle()) + " " + safeStr(c.getCodeRef()) + " " + safeStr(c.getSpecialtyName()) + " " + safeStr(c.getContent())).toLowerCase();
            if (embeddingService != null) {
                hay = embeddingService.stripAccents(hay);
            }
            String finalHay = hay;
            long hits = tokens.stream().filter(finalHay::contains).count();
            double score = tokens.isEmpty() ? 0.0 : (double) hits / tokens.size();
            c.setSimilarityScore(Math.round(score * 1000.0) / 1000.0);
        }
        return all.stream()
                .filter(c -> c.getSimilarityScore() > 0.0)
                .sorted(Comparator.comparingDouble(ClinicalKnowledgeChunkDto::getSimilarityScore).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    private static String safeStr(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static String safeLower(String s) {
        return s == null ? "" : s.toLowerCase();
    }
}
