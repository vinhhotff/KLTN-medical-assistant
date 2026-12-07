package com.mediassist.service;

import com.mediassist.dto.AiTraceItemDto;
import com.mediassist.dto.AiUsageStatsDto;
import com.mediassist.dto.AiUsageStatsDto.DailyStatDto;
import com.mediassist.dto.AiUsageStatsDto.ServiceStatDto;
import com.mediassist.model.entity.AiTokenUsage;
import com.mediassist.model.entity.AiTokenUsage.RequestStatus;
import com.mediassist.model.entity.AiTokenUsage.ServiceType;
import com.mediassist.model.entity.Appointment;
import com.mediassist.model.entity.User;
import com.mediassist.repository.AiTokenUsageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AiUsageAnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(AiUsageAnalyticsService.class);

    public static final BigDecimal PROMPT_USD_PER_1K = new BigDecimal("0.00125");
    public static final BigDecimal COMPLETION_USD_PER_1K = new BigDecimal("0.005");

    private final AiTokenUsageRepository aiTokenUsageRepository;

    @Value("${app.ai.cost.vnd-per-usd:25000}")
    private BigDecimal vndPerUsdRate;

    public AiUsageAnalyticsService(AiTokenUsageRepository aiTokenUsageRepository) {
        this.aiTokenUsageRepository = aiTokenUsageRepository;
    }

    /**
     * Calculates cost based on standard Gemini Flash pricing:
     * $0.00125 per 1,000 prompt tokens, $0.005 per 1,000 completion tokens.
     */
    public BigDecimal calculateCost(int promptTokens, int completionTokens) {
        BigDecimal promptCost = BigDecimal.valueOf(Math.max(0, promptTokens))
                .multiply(new BigDecimal("0.00000125")); // $0.00125 / 1000
        BigDecimal completionCost = BigDecimal.valueOf(Math.max(0, completionTokens))
                .multiply(new BigDecimal("0.000005")); // $0.005 / 1000
        return promptCost.add(completionCost).setScale(6, RoundingMode.HALF_UP);
    }

    /**
     * Model-aware costing: OpenRouter :free models and local deterministic offline fallbacks cost $0.
     */
    public BigDecimal calculateCost(String modelName, int promptTokens, int completionTokens) {
        if (isZeroCostModel(modelName)) {
            return BigDecimal.ZERO.setScale(6, RoundingMode.HALF_UP);
        }
        return calculateCost(promptTokens, completionTokens);
    }

    public boolean isZeroCostModel(String modelName) {
        if (modelName == null || modelName.isBlank()) return false;
        String lower = modelName.toLowerCase(Locale.ROOT);
        return lower.contains(":free")
                || lower.equals("openrouter/free")
                || lower.contains("openrouter/free")
                || lower.contains("deterministic")
                || lower.contains("offline")
                || lower.contains("localruleengine");
    }

    /**
     * Records a single token usage event (backwards-compatible 7-arg signature).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordUsage(ServiceType serviceType, String modelName, int promptTokens,
                            int completionTokens, RequestStatus status, User user, Appointment appointment) {
        String resolvedModel = modelName != null && !modelName.isBlank() ? modelName : "gemini-2.5-flash";
        String tokenSource = isZeroCostModel(resolvedModel) && promptTokens == 0 && completionTokens == 0
                ? "LOCAL_ZERO"
                : "ESTIMATED";
        recordUsageWithTrace(
                serviceType, resolvedModel, promptTokens, completionTokens, tokenSource,
                status, false, null, null, null, null, user, appointment
        );
    }

    /**
     * Records a single AI execution event together with latency, token source, rotation chain, error details, and PII-masked prompt preview.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordUsageWithTrace(ServiceType serviceType, String modelName, int promptTokens,
                                     int completionTokens, String tokenSource, RequestStatus status,
                                     boolean fallbackUsed, Long latencyMs, String rotationTrace,
                                     String errorMessage, String promptPreview, User user, Appointment appointment) {
        try {
            String resolvedModel = modelName != null && !modelName.isBlank() ? modelName : "gemini-2.5-flash";
            int safePrompt = Math.max(0, promptTokens);
            int safeCompletion = Math.max(0, completionTokens);

            AiTokenUsage usage = new AiTokenUsage();
            usage.setServiceType(serviceType);
            usage.setModelName(truncate(resolvedModel, 100));
            usage.setPromptTokens(safePrompt);
            usage.setCompletionTokens(safeCompletion);
            usage.setTotalTokens(safePrompt + safeCompletion);
            usage.setCostUsd(calculateCost(resolvedModel, safePrompt, safeCompletion));
            usage.setRequestStatus(status != null ? status : RequestStatus.SUCCESS);
            usage.setTokenSource(tokenSource != null && !tokenSource.isBlank() ? truncate(tokenSource, 30) : "ESTIMATED");
            usage.setFallbackUsed(fallbackUsed);
            usage.setLatencyMs(latencyMs);
            usage.setRotationTrace(rotationTrace);
            usage.setErrorMessage(errorMessage);
            usage.setPromptPreview(truncate(promptPreview, 300));
            usage.setUser(user);
            usage.setAppointment(appointment);
            usage.setCreatedAt(LocalDateTime.now());

            aiTokenUsageRepository.save(usage);
            log.info("📊 [AI FINOPS] Recorded {} token usage: model={}, tokens={} ({}), ${} USD ({}, fallback={})",
                    serviceType, usage.getModelName(), usage.getTotalTokens(), usage.getTokenSource(),
                    usage.getCostUsd(), usage.getRequestStatus(), fallbackUsed);
        } catch (Exception ex) {
            log.warn("⚠️ Failed to record AI token usage: {}", ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<AiTraceItemDto> getRecentTraces(int days, String status, String serviceType,
                                                boolean onlyRotated, int limit) {
        int windowDays = days > 0 ? days : 30;
        int cappedLimit = Math.max(1, Math.min(limit > 0 ? limit : 50, 100));
        LocalDateTime from = LocalDateTime.now().minusDays(windowDays);

        RequestStatus parsedStatus = parseEnum(RequestStatus.class, status);
        ServiceType parsedService = parseEnum(ServiceType.class, serviceType);

        List<AiTokenUsage> rows = aiTokenUsageRepository.findRecentTraces(
                from, parsedStatus, parsedService, onlyRotated, PageRequest.of(0, cappedLimit)
        );
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyList();
        }
        return rows.stream().map(AiTraceItemDto::fromEntity).toList();
    }

    public Map<String, Object> getPricingSummary() {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("promptUsdPer1k", PROMPT_USD_PER_1K);
        summary.put("completionUsdPer1k", COMPLETION_USD_PER_1K);
        summary.put("vndPerUsdRate", vndPerUsdRate != null ? vndPerUsdRate : new BigDecimal("25000"));
        summary.put("freeModelsZeroCost", true);
        summary.put("offlineZeroCost", true);
        return summary;
    }

    /**
     * Aggregates usage statistics over the specified number of days.
     */
    @Transactional(readOnly = true)
    public AiUsageStatsDto getUsageStats(int days) {
        int windowDays = days > 0 ? days : 30;
        LocalDateTime from = LocalDateTime.now().minusDays(windowDays);
        LocalDateTime to = LocalDateTime.now();

        // 1. Aggregate totals
        Object[] aggregate = aiTokenUsageRepository.findAggregateStats(from, to);
        Long totalTokens = 0L;
        BigDecimal totalCostUsd = BigDecimal.ZERO;
        Long totalRequests = 0L;

        if (aggregate != null && aggregate.length > 0) {
            Object rowObj = aggregate[0];
            Object[] row = (rowObj instanceof Object[]) ? (Object[]) rowObj : aggregate;
            if (row.length >= 3) {
                if (row[0] != null) totalTokens = ((Number) row[0]).longValue();
                if (row[1] != null) totalCostUsd = new BigDecimal(row[1].toString()).setScale(6, RoundingMode.HALF_UP);
                if (row[2] != null) totalRequests = ((Number) row[2]).longValue();
            }
        }

        BigDecimal rate = vndPerUsdRate != null ? vndPerUsdRate : new BigDecimal("25000");
        BigDecimal totalCostVnd = totalCostUsd.multiply(rate).setScale(0, RoundingMode.HALF_UP);

        // 2. Daily Stats
        List<Object[]> dailyRows = aiTokenUsageRepository.findDailyStats(from);
        List<DailyStatDto> dailyStats = new ArrayList<>();
        if (dailyRows != null) {
            for (Object[] r : dailyRows) {
                String date = r[0] != null ? r[0].toString() : "";
                Long tokens = r[1] != null ? ((Number) r[1]).longValue() : 0L;
                BigDecimal cost = r[2] != null ? new BigDecimal(r[2].toString()).setScale(6, RoundingMode.HALF_UP) : BigDecimal.ZERO;
                dailyStats.add(new DailyStatDto(date, tokens, cost));
            }
        }

        // 3. Service Type Stats
        List<Object[]> serviceRows = aiTokenUsageRepository.findStatsByServiceType(from);
        List<ServiceStatDto> serviceStats = new ArrayList<>();
        if (serviceRows != null) {
            for (Object[] r : serviceRows) {
                String service = r[0] != null ? r[0].toString() : "UNKNOWN";
                Long tokens = r[1] != null ? ((Number) r[1]).longValue() : 0L;
                BigDecimal cost = r[2] != null ? new BigDecimal(r[2].toString()).setScale(6, RoundingMode.HALF_UP) : BigDecimal.ZERO;
                Long count = r[3] != null ? ((Number) r[3]).longValue() : 0L;
                serviceStats.add(new ServiceStatDto(service, tokens, cost, count));
            }
        }

        // 4. Error Rate (count real ERROR / TIMEOUT, plus keep backwards compat)
        List<Object[]> errorRows = aiTokenUsageRepository.findErrorRateStats(from);
        long errorCount = 0L;
        if (errorRows != null) {
            for (Object[] r : errorRows) {
                String statusStr = r[0] != null ? r[0].toString() : "";
                long count = r[1] != null ? ((Number) r[1]).longValue() : 0L;
                if ("ERROR".equalsIgnoreCase(statusStr) || "TIMEOUT".equalsIgnoreCase(statusStr)) {
                    errorCount += count;
                }
            }
        }

        Double errorRatePercent = 0.0;
        if (totalRequests > 0) {
            errorRatePercent = ((double) errorCount / totalRequests) * 100.0;
            errorRatePercent = Math.round(errorRatePercent * 10.0) / 10.0;
        }

        return new AiUsageStatsDto(
                totalRequests,
                totalTokens,
                totalCostUsd,
                totalCostVnd,
                errorRatePercent,
                dailyStats,
                serviceStats
        );
    }

    private <E extends Enum<E>> E parseEnum(Class<E> enumType, String raw) {
        if (raw == null || raw.isBlank() || "ALL".equalsIgnoreCase(raw.trim())) {
            return null;
        }
        try {
            return Enum.valueOf(enumType, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private String truncate(String val, int maxLen) {
        if (val == null) return null;
        return val.length() > maxLen ? val.substring(0, Math.max(0, maxLen - 3)) + "..." : val;
    }
}
