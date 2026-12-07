package com.mediassist.dto.clinical;

import java.util.UUID;

/**
 * Verified Clinical Knowledge Chunk retrieved from PostgreSQL pgvector (HNSW 1536-d).
 * Grounded in WHO ICD-10, LOINC / Decision 3280/QD-BYT, and Ministry of Health Triage Guidelines.
 */
public class ClinicalKnowledgeChunkDto {

    private UUID id;
    private String chunkCode;
    private String chunkType;
    private String codeRef;
    private String title;
    private String specialtySlug;
    private String specialtyName;
    private String urgencyHint;
    private String content;
    private String sourceAuthority;
    private boolean hasEmbedding;
    private double similarityScore;

    public ClinicalKnowledgeChunkDto() {}

    public ClinicalKnowledgeChunkDto(UUID id, String chunkCode, String chunkType, String codeRef,
                                     String title, String specialtySlug, String specialtyName,
                                     String urgencyHint, String content, String sourceAuthority,
                                     boolean hasEmbedding, double similarityScore) {
        this.id = id;
        this.chunkCode = chunkCode;
        this.chunkType = chunkType;
        this.codeRef = codeRef;
        this.title = title;
        this.specialtySlug = specialtySlug;
        this.specialtyName = specialtyName;
        this.urgencyHint = urgencyHint;
        this.content = content;
        this.sourceAuthority = sourceAuthority;
        this.hasEmbedding = hasEmbedding;
        this.similarityScore = similarityScore;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getChunkCode() { return chunkCode; }
    public void setChunkCode(String chunkCode) { this.chunkCode = chunkCode; }

    public String getChunkType() { return chunkType; }
    public void setChunkType(String chunkType) { this.chunkType = chunkType; }

    public String getCodeRef() { return codeRef; }
    public void setCodeRef(String codeRef) { this.codeRef = codeRef; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getSpecialtySlug() { return specialtySlug; }
    public void setSpecialtySlug(String specialtySlug) { this.specialtySlug = specialtySlug; }

    public String getSpecialtyName() { return specialtyName; }
    public void setSpecialtyName(String specialtyName) { this.specialtyName = specialtyName; }

    public String getUrgencyHint() { return urgencyHint; }
    public void setUrgencyHint(String urgencyHint) { this.urgencyHint = urgencyHint; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getSourceAuthority() { return sourceAuthority; }
    public void setSourceAuthority(String sourceAuthority) { this.sourceAuthority = sourceAuthority; }

    public boolean isHasEmbedding() { return hasEmbedding; }
    public void setHasEmbedding(boolean hasEmbedding) { this.hasEmbedding = hasEmbedding; }

    public double getSimilarityScore() { return similarityScore; }
    public void setSimilarityScore(double similarityScore) { this.similarityScore = similarityScore; }
}
