package com.mediassist.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto;
import com.mediassist.dto.clinical.ClinicalOntologySummaryDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClinicalKnowledgeRagServiceTest {

    private ClinicalKnowledgeRagService knowledgeRagService;

    @BeforeEach
    void setUp() {
        ClinicalOntologyService ontologyService = new ClinicalOntologyService(new ObjectMapper());
        ontologyService.initOntologies();
        EmbeddingService embeddingService = new EmbeddingService(new ObjectMapper());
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

        assertEquals(60, icdCount);
        assertEquals(30, loincCount);
        assertEquals(12, guideCount);
        assertEquals(102, chunks.size());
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
        assertEquals(1, cardioGuides.size());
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
        assertEquals(12, summary.getTotalTriageGuidelineCount());
        assertEquals(60, summary.getTotalIcd10Count());
        assertEquals(30, summary.getTotalLabIndicatorCount());
        assertEquals(102, summary.getTotalKnowledgeChunks());
        assertEquals(3, summary.getAuthorities().size());
    }
}
