package com.mediassist.dto;

import com.mediassist.model.entity.TriageUrgencyLevel;

import java.util.List;
import java.util.UUID;

public class TriageResponse {

    private UUID sessionId;
    private boolean isEmergency;
    private String emergencyAlert;
    private TriageUrgencyLevel urgencyLevel;
    private String primarySpecialtySlug;
    private String primarySpecialtyName;
    private String sbarSummary;
    private String aiAdvice;
    private List<String> clarifyingQuestions;
    private List<DoctorMatchDto> matchedDoctors;
    private String modelUsed;
    private String doctorRecommendationReason;

    // PII Privacy Safeguard Metadata (Decree 13/2023/ND-CP & HIPAA)
    private boolean piiProtected;
    private int piiEntitiesCount;
    private List<String> piiMaskedTypes;

    // Clinical Scope / Relevance Guard
    private boolean medicalRelated = true;

    // Patient Clinical Profile & Geo Context Metadata
    private boolean profileContextUsed;
    private List<String> profileContextItems;
    private String appliedLocation;

    // Linked OCR document metadata when triage is combined with uploaded lab/Rx OCR
    private UUID linkedDocumentId;
    private String linkedDocumentName;

    public TriageResponse() {}

    public boolean isMedicalRelated() { return medicalRelated; }
    public void setMedicalRelated(boolean medicalRelated) { this.medicalRelated = medicalRelated; }

    public boolean isPiiProtected() { return piiProtected; }
    public void setPiiProtected(boolean piiProtected) { this.piiProtected = piiProtected; }

    public int getPiiEntitiesCount() { return piiEntitiesCount; }
    public void setPiiEntitiesCount(int piiEntitiesCount) { this.piiEntitiesCount = piiEntitiesCount; }

    public List<String> getPiiMaskedTypes() { return piiMaskedTypes; }
    public void setPiiMaskedTypes(List<String> piiMaskedTypes) { this.piiMaskedTypes = piiMaskedTypes; }

    public UUID getSessionId() { return sessionId; }
    public void setSessionId(UUID sessionId) { this.sessionId = sessionId; }

    public boolean isEmergency() { return isEmergency; }
    public void setEmergency(boolean emergency) { isEmergency = emergency; }

    public String getEmergencyAlert() { return emergencyAlert; }
    public void setEmergencyAlert(String emergencyAlert) { this.emergencyAlert = emergencyAlert; }

    public TriageUrgencyLevel getUrgencyLevel() { return urgencyLevel; }
    public void setUrgencyLevel(TriageUrgencyLevel urgencyLevel) { this.urgencyLevel = urgencyLevel; }

    public String getPrimarySpecialtySlug() { return primarySpecialtySlug; }
    public void setPrimarySpecialtySlug(String primarySpecialtySlug) { this.primarySpecialtySlug = primarySpecialtySlug; }

    public String getPrimarySpecialtyName() { return primarySpecialtyName; }
    public void setPrimarySpecialtyName(String primarySpecialtyName) { this.primarySpecialtyName = primarySpecialtyName; }

    public String getSbarSummary() { return sbarSummary; }
    public void setSbarSummary(String sbarSummary) { this.sbarSummary = sbarSummary; }

    public String getAiAdvice() { return aiAdvice; }
    public void setAiAdvice(String aiAdvice) { this.aiAdvice = aiAdvice; }

    public List<String> getClarifyingQuestions() { return clarifyingQuestions; }
    public void setClarifyingQuestions(List<String> clarifyingQuestions) { this.clarifyingQuestions = clarifyingQuestions; }

    public List<DoctorMatchDto> getMatchedDoctors() { return matchedDoctors; }
    public void setMatchedDoctors(List<DoctorMatchDto> matchedDoctors) { this.matchedDoctors = matchedDoctors; }

    public String getModelUsed() { return modelUsed; }
    public void setModelUsed(String modelUsed) { this.modelUsed = modelUsed; }

    public String getDoctorRecommendationReason() { return doctorRecommendationReason; }
    public void setDoctorRecommendationReason(String doctorRecommendationReason) { this.doctorRecommendationReason = doctorRecommendationReason; }

    public boolean isProfileContextUsed() { return profileContextUsed; }
    public void setProfileContextUsed(boolean profileContextUsed) { this.profileContextUsed = profileContextUsed; }

    public List<String> getProfileContextItems() { return profileContextItems; }
    public void setProfileContextItems(List<String> profileContextItems) { this.profileContextItems = profileContextItems; }

    public String getAppliedLocation() { return appliedLocation; }
    public void setAppliedLocation(String appliedLocation) { this.appliedLocation = appliedLocation; }

    public UUID getLinkedDocumentId() { return linkedDocumentId; }
    public void setLinkedDocumentId(UUID linkedDocumentId) { this.linkedDocumentId = linkedDocumentId; }

    public String getLinkedDocumentName() { return linkedDocumentName; }
    public void setLinkedDocumentName(String linkedDocumentName) { this.linkedDocumentName = linkedDocumentName; }
}
