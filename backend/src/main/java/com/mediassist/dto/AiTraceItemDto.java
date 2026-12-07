package com.mediassist.dto;

import com.mediassist.model.entity.AiTokenUsage;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Execution trace DTO representing one AI FinOps call (model chosen, token source,
 * cost, latency, rotation chain, error detail, and PII-masked prompt preview).
 */
public class AiTraceItemDto {

    private UUID id;
    private String serviceType;
    private String modelName;
    private Integer promptTokens;
    private Integer completionTokens;
    private Integer totalTokens;
    private String tokenSource;
    private BigDecimal costUsd;
    private String requestStatus;
    private boolean fallbackUsed;
    private Long latencyMs;
    private String rotationTrace;
    private String errorMessage;
    private String promptPreview;
    private String userEmail;
    private LocalDateTime createdAt;

    public AiTraceItemDto() {}

    public static AiTraceItemDto fromEntity(AiTokenUsage e) {
        AiTraceItemDto dto = new AiTraceItemDto();
        dto.setId(e.getId());
        dto.setServiceType(e.getServiceType() != null ? e.getServiceType().name() : null);
        dto.setModelName(e.getModelName());
        dto.setPromptTokens(e.getPromptTokens());
        dto.setCompletionTokens(e.getCompletionTokens());
        dto.setTotalTokens(e.getTotalTokens());
        dto.setTokenSource(e.getTokenSource());
        dto.setCostUsd(e.getCostUsd());
        dto.setRequestStatus(e.getRequestStatus() != null ? e.getRequestStatus().name() : null);
        dto.setFallbackUsed(Boolean.TRUE.equals(e.getFallbackUsed()));
        dto.setLatencyMs(e.getLatencyMs());
        dto.setRotationTrace(e.getRotationTrace());
        dto.setErrorMessage(e.getErrorMessage());
        dto.setPromptPreview(e.getPromptPreview());
        dto.setUserEmail(e.getUser() != null ? e.getUser().getEmail() : null);
        dto.setCreatedAt(e.getCreatedAt());
        return dto;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }

    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }

    public Integer getPromptTokens() { return promptTokens; }
    public void setPromptTokens(Integer promptTokens) { this.promptTokens = promptTokens; }

    public Integer getCompletionTokens() { return completionTokens; }
    public void setCompletionTokens(Integer completionTokens) { this.completionTokens = completionTokens; }

    public Integer getTotalTokens() { return totalTokens; }
    public void setTotalTokens(Integer totalTokens) { this.totalTokens = totalTokens; }

    public String getTokenSource() { return tokenSource; }
    public void setTokenSource(String tokenSource) { this.tokenSource = tokenSource; }

    public BigDecimal getCostUsd() { return costUsd; }
    public void setCostUsd(BigDecimal costUsd) { this.costUsd = costUsd; }

    public String getRequestStatus() { return requestStatus; }
    public void setRequestStatus(String requestStatus) { this.requestStatus = requestStatus; }

    public boolean isFallbackUsed() { return fallbackUsed; }
    public void setFallbackUsed(boolean fallbackUsed) { this.fallbackUsed = fallbackUsed; }

    public Long getLatencyMs() { return latencyMs; }
    public void setLatencyMs(Long latencyMs) { this.latencyMs = latencyMs; }

    public String getRotationTrace() { return rotationTrace; }
    public void setRotationTrace(String rotationTrace) { this.rotationTrace = rotationTrace; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public String getPromptPreview() { return promptPreview; }
    public void setPromptPreview(String promptPreview) { this.promptPreview = promptPreview; }

    public String getUserEmail() { return userEmail; }
    public void setUserEmail(String userEmail) { this.userEmail = userEmail; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
