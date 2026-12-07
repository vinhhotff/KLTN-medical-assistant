package com.mediassist.dto.clinical;

import java.util.List;
import java.util.Map;

/**
 * Summary telemetry of verified medical ontology & pgvector Knowledge Base readiness
 * for Capstone Council verification and Clinical RAG Governance.
 */
public class ClinicalOntologySummaryDto {

    private String standardName;
    private String version;
    private List<String> authorities;
    private int totalIcd10Count;
    private int totalLabIndicatorCount;
    private int totalTriageGuidelineCount;
    private int totalKnowledgeChunks;
    private int vectorizedKnowledgeChunks;
    private int vectorizedDoctorProfiles;
    private int vectorDimension;
    private boolean hnswIndexActive;
    private int specialtiesCount;
    private String embeddingEngine;
    private Map<String, Integer> chunksByType;

    public ClinicalOntologySummaryDto() {}

    public String getStandardName() { return standardName; }
    public void setStandardName(String standardName) { this.standardName = standardName; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public List<String> getAuthorities() { return authorities; }
    public void setAuthorities(List<String> authorities) { this.authorities = authorities; }

    public int getTotalIcd10Count() { return totalIcd10Count; }
    public void setTotalIcd10Count(int totalIcd10Count) { this.totalIcd10Count = totalIcd10Count; }

    public int getTotalLabIndicatorCount() { return totalLabIndicatorCount; }
    public void setTotalLabIndicatorCount(int totalLabIndicatorCount) { this.totalLabIndicatorCount = totalLabIndicatorCount; }

    public int getTotalTriageGuidelineCount() { return totalTriageGuidelineCount; }
    public void setTotalTriageGuidelineCount(int totalTriageGuidelineCount) { this.totalTriageGuidelineCount = totalTriageGuidelineCount; }

    public int getTotalKnowledgeChunks() { return totalKnowledgeChunks; }
    public void setTotalKnowledgeChunks(int totalKnowledgeChunks) { this.totalKnowledgeChunks = totalKnowledgeChunks; }

    public int getVectorizedKnowledgeChunks() { return vectorizedKnowledgeChunks; }
    public void setVectorizedKnowledgeChunks(int vectorizedKnowledgeChunks) { this.vectorizedKnowledgeChunks = vectorizedKnowledgeChunks; }

    public int getVectorizedDoctorProfiles() { return vectorizedDoctorProfiles; }
    public void setVectorizedDoctorProfiles(int vectorizedDoctorProfiles) { this.vectorizedDoctorProfiles = vectorizedDoctorProfiles; }

    public int getVectorDimension() { return vectorDimension; }
    public void setVectorDimension(int vectorDimension) { this.vectorDimension = vectorDimension; }

    public boolean isHnswIndexActive() { return hnswIndexActive; }
    public void setHnswIndexActive(boolean hnswIndexActive) { this.hnswIndexActive = hnswIndexActive; }

    public int getSpecialtiesCount() { return specialtiesCount; }
    public void setSpecialtiesCount(int specialtiesCount) { this.specialtiesCount = specialtiesCount; }

    public String getEmbeddingEngine() { return embeddingEngine; }
    public void setEmbeddingEngine(String embeddingEngine) { this.embeddingEngine = embeddingEngine; }

    public Map<String, Integer> getChunksByType() { return chunksByType; }
    public void setChunksByType(Map<String, Integer> chunksByType) { this.chunksByType = chunksByType; }
}
