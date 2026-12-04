package com.mediassist.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto;
import com.mediassist.dto.clinical.ClinicalOntologySummaryDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ClinicalKnowledgeRagServiceTest {

    private ClinicalOntologyService ontologyService;
    private EmbeddingService embeddingService;
    private ClinicalKnowledgeRagService knowledgeRagService;

    @BeforeEach
    void setUp() {
        ontologyService = new ClinicalOntologyService(new ObjectMapper());
        ontologyService.initOntologies();
        embeddingService = new EmbeddingService(new ObjectMapper());
        knowledgeRagService = new ClinicalKnowledgeRagService(null, embeddingService, ontologyService);
    }

    @Test
    @DisplayName("Should build canonical verified chunks from ICD-10, LOINC, and MOH Triage Guidelines")
    void testBuildCanonicalKnowledgeChunks() {
        List<ClinicalKnowledgeChunkDto> chunks = knowledgeRagService.buildCanonicalKnowledgeChunks();
        assertNotNull(chunks);
        assertTrue(chunks.size() >= 68, "Should combine ICD-10 (>=36), LOINC (>=24), and 12 Triage Guidelines");

        long icdCount = chunks.stream().filter(c -> "ICD10_DISEASE".equals(c.getChunkType())).count();
        long loincCount = chunks.stream().filter(c -> "LOINC_LAB".equals(c.getChunkType())).count();
        long guideCount = chunks.stream().filter(c -> "TRIAGE_GUIDELINE".equals(c.getChunkType())).count();

        assertEquals(120, icdCount);
        assertEquals(45, loincCount);
        assertEquals(24, guideCount);
        assertEquals(189, chunks.size());
        assertTrue(chunks.stream().anyMatch(c -> "pediatrics".equals(c.getSpecialtySlug()) && "ICD10_DISEASE".equals(c.getChunkType())));
        assertTrue(chunks.stream().anyMatch(c -> "I21.9".equals(c.getCodeRef()) && "EMERGENCY".equals(c.getUrgencyHint())));
        assertTrue(chunks.stream().anyMatch(c -> "B08.4".equals(c.getCodeRef()) && "URGENT".equals(c.getUrgencyHint())
                && c.getContent().contains("Hướng dẫn xử trí ban đầu:")));
        assertTrue(chunks.stream().allMatch(c -> c.getSourceAuthority() != null && !c.getSourceAuthority().isBlank()));
    }

    @Test
    @DisplayName("Should filter knowledge chunks by type, specialty, and keyword")
    void testListKnowledgeChunksFilters() {
        List<ClinicalKnowledgeChunkDto> cardioGuides =
                knowledgeRagService.listKnowledgeChunks("TRIAGE_GUIDELINE", "cardiology", null);
        assertEquals(3, cardioGuides.size());
        assertEquals("CH-TIM-MACH", cardioGuides.get(0).getCodeRef());

        List<ClinicalKnowledgeChunkDto> hba1c =
                knowledgeRagService.listKnowledgeChunks("LOINC_LAB", null, "HbA1c");
        assertFalse(hba1c.isEmpty());
        assertEquals("endocrinology", hba1c.get(0).getSpecialtySlug());
    }

    @Test
    @DisplayName("Should retrieve relevant gastroenterology knowledge chunks for epigastric acid reflux symptoms")
    void testRetrieveRelevantKnowledgeFallback() {
        List<ClinicalKnowledgeChunkDto> retrieved =
                knowledgeRagService.retrieveRelevantKnowledge("đau thượng vị ợ hơi ợ chua trào ngược", 5);
        assertNotNull(retrieved);
        assertFalse(retrieved.isEmpty());
        assertTrue(retrieved.stream().anyMatch(c -> "gastroenterology".equalsIgnoreCase(c.getSpecialtySlug())));
        assertTrue(retrieved.get(0).getSimilarityScore() > 0.0);
    }

    @Test
    @DisplayName("Should aggregate complete ontology summary for Council Showcase")
    void testGetOntologySummary() {
        ClinicalOntologySummaryDto summary = knowledgeRagService.getOntologySummary();
        assertNotNull(summary);
        assertEquals(1536, summary.getVectorDimension());
        assertEquals(24, summary.getTotalTriageGuidelineCount());
        assertEquals(120, summary.getTotalIcd10Count());
        assertEquals(45, summary.getTotalLabIndicatorCount());
        assertEquals(189, summary.getTotalKnowledgeChunks());
        assertEquals(3, summary.getAuthorities().size());
    }

    @Test
    @DisplayName("Null or blank query returns empty chunk list safely without error")
    void testRetrieveRelevantKnowledge_NullOrBlankReturnsEmpty() {
        assertTrue(knowledgeRagService.retrieveRelevantKnowledge(null, 5).isEmpty());
        assertTrue(knowledgeRagService.retrieveRelevantKnowledge("   ", 5).isEmpty());
    }

    @Test
    @DisplayName("List filter handles ALL/all case-insensitively and locates ICD-10 B08.4 Hand-Foot-Mouth Disease")
    void testListKnowledgeChunks_AllAndSpecificIcdCodeRef() {
        List<ClinicalKnowledgeChunkDto> all = knowledgeRagService.listKnowledgeChunks("ALL", "all", null);
        assertEquals(189, all.size());

        List<ClinicalKnowledgeChunkDto> b084 = knowledgeRagService.listKnowledgeChunks(null, null, "B08.4");
        assertEquals(1, b084.size());
        assertEquals("ICD10-B08.4", b084.get(0).getChunkCode());
        assertEquals("pediatrics", b084.get(0).getSpecialtySlug());
        assertEquals("URGENT", b084.get(0).getUrgencyHint());
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("pgvector HNSW retrieval executes ef_search=100, fuses cosine + lexical scores, and clamps limit [1..10]")
    void testRetrieveRelevantKnowledge_VectorHnswHybridRerank() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        ClinicalKnowledgeRagService pgRag = new ClinicalKnowledgeRagService(jdbc, embeddingService, ontologyService);

        ClinicalKnowledgeChunkDto icdB084 = new ClinicalKnowledgeChunkDto(
                UUID.randomUUID(), "ICD10-B08.4", "ICD10_DISEASE", "B08.4",
                "Bệnh tay chân miệng", "pediatrics", "Pediatrics (Nhi Khoa)", "URGENT",
                "Mã WHO ICD-10: B08.4 | Triệu chứng: sốt cao, loét miệng, mụn nước lòng bàn tay bàn chân.",
                "WHO ICD-10", true, 0.88
        );
        ClinicalKnowledgeChunkDto guidePed = new ClinicalKnowledgeChunkDto(
                UUID.randomUUID(), "GUIDE-PEDIATRICS", "TRIAGE_GUIDELINE", "CH-NHI-KHOA",
                "Hướng dẫn Phân luồng Triệu chứng Nhi Khoa", "pediatrics", "Pediatrics (Nhi Khoa)", "URGENT",
                "Trẻ em sốt phát ban tay chân miệng.",
                "BYT", true, 0.80
        );

        when(jdbc.query(contains("FROM clinical_knowledge_chunks"), any(RowMapper.class), anyString(), anyString(), eq(40)))
                .thenReturn(new java.util.ArrayList<>(List.of(guidePed, icdB084)));

        List<ClinicalKnowledgeChunkDto> results = pgRag.retrieveRelevantKnowledge("sốt loét miệng mụn nước lòng bàn tay B08.4", 25);

        verify(jdbc).execute("SET LOCAL hnsw.ef_search = 100");
        assertEquals(2, results.size());
        assertTrue(results.get(0).getSimilarityScore() >= results.get(1).getSimilarityScore());
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("pgvector query failure gracefully falls back to in-memory lexical scoring")
    void testRetrieveRelevantKnowledge_PostgresExceptionFallsBackToLexical() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.query(contains("FROM clinical_knowledge_chunks"), any(RowMapper.class), anyString(), anyString(), anyInt()))
                .thenThrow(new RuntimeException("pgvector connection refused"));
        ClinicalKnowledgeRagService pgRag = new ClinicalKnowledgeRagService(jdbc, embeddingService, ontologyService);

        List<ClinicalKnowledgeChunkDto> fallback = pgRag.retrieveRelevantKnowledge("đau thượng vị ợ chua", 5);

        assertFalse(fallback.isEmpty());
        assertTrue(fallback.stream().anyMatch(c -> "gastroenterology".equals(c.getSpecialtySlug())));
    }

    @Test
    @DisplayName("syncAndVectorizeKnowledgeBase upserts all 189 chunks and backfills missing 1536-d vectors")
    void testSyncAndVectorizeKnowledgeBase_UpsertsAll189ChunksAndBackfills() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject("SELECT COUNT(*) FROM clinical_knowledge_chunks", Integer.class)).thenReturn(0);
        UUID missingRowId = UUID.randomUUID();
        when(jdbc.queryForList(contains("WHERE embedding IS NULL"))).thenReturn(List.of(Map.of(
                "id", missingRowId.toString(),
                "chunk_type", "ICD10_DISEASE",
                "code_ref", "B08.4",
                "title", "Bệnh tay chân miệng",
                "specialty_name", "Pediatrics",
                "content", "Sốt, loét miệng, mụn nước"
        )));

        ClinicalKnowledgeRagService pgRag = new ClinicalKnowledgeRagService(jdbc, embeddingService, ontologyService);
        int synced = pgRag.syncAndVectorizeKnowledgeBase();

        assertEquals(189, synced);
        verify(jdbc, times(189)).update(contains("INSERT INTO clinical_knowledge_chunks"), any(), any(), any(), any(), any(), any(), any(), any(), any());
        verify(jdbc).update(contains("SET embedding = CAST(? AS vector)"), startsWith("["), eq(missingRowId));
    }

    @Test
    @DisplayName("syncAndVectorizeKnowledgeBase returns 0 safely when V31 table does not exist yet")
    void testSyncAndVectorizeKnowledgeBase_MissingTableReturnsZero() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject("SELECT COUNT(*) FROM clinical_knowledge_chunks", Integer.class))
                .thenThrow(new RuntimeException("relation clinical_knowledge_chunks does not exist"));

        ClinicalKnowledgeRagService pgRag = new ClinicalKnowledgeRagService(jdbc, embeddingService, ontologyService);
        assertEquals(0, pgRag.syncAndVectorizeKnowledgeBase());
    }

    @Test
    @DisplayName("getOntologySummary populates live DB telemetry (189/189 chunks, 36 vectorized doctors, HNSW active)")
    void testGetOntologySummary_WithLiveDbTelemetry() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject("SELECT COUNT(*) FROM clinical_knowledge_chunks", Integer.class)).thenReturn(189);
        when(jdbc.queryForObject("SELECT COUNT(*) FROM clinical_knowledge_chunks WHERE embedding IS NOT NULL", Integer.class)).thenReturn(189);
        when(jdbc.queryForObject("SELECT COUNT(*) FROM doctor_profiles WHERE is_verified = true AND bio_embedding IS NOT NULL", Integer.class)).thenReturn(36);
        when(jdbc.queryForObject(contains("idx_clinical_knowledge_hnsw_cosine"), eq(Integer.class))).thenReturn(1);
        when(jdbc.queryForList(contains("GROUP BY chunk_type"))).thenReturn(List.of(
                Map.of("chunk_type", "ICD10_DISEASE", "cnt", 120),
                Map.of("chunk_type", "LOINC_LAB", "cnt", 45),
                Map.of("chunk_type", "TRIAGE_GUIDELINE", "cnt", 24)
        ));

        ClinicalKnowledgeRagService pgRag = new ClinicalKnowledgeRagService(jdbc, embeddingService, ontologyService);
        ClinicalOntologySummaryDto summary = pgRag.getOntologySummary();

        assertEquals(189, summary.getTotalKnowledgeChunks());
        assertEquals(189, summary.getVectorizedKnowledgeChunks());
        assertEquals(36, summary.getVectorizedDoctorProfiles());
        assertTrue(summary.isHnswIndexActive());
        assertEquals(120, summary.getChunksByType().get("ICD10_DISEASE"));
        assertEquals(45, summary.getChunksByType().get("LOINC_LAB"));
        assertEquals(24, summary.getChunksByType().get("TRIAGE_GUIDELINE"));
    }
}
