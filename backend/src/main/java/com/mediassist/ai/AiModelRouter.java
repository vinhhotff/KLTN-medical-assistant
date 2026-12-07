package com.mediassist.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class AiModelRouter {

    private static final Logger log = LoggerFactory.getLogger(AiModelRouter.class);

    private final GeminiAiProvider geminiAiProvider;
    private final OpenRouterAiProvider openRouterAiProvider;
    private final DeterministicFallbackAiProvider deterministicFallbackAiProvider;

    private volatile boolean geminiRuntimeEnabled = true;
    private volatile boolean openRouterRuntimeEnabled = true;
    private volatile boolean forceOfflineLlm = false;

    @Value("${app.ai.openrouter.models:openrouter/free,google/gemma-4-26b-a4b-it:free,google/gemma-4-31b-it:free,nvidia/nemotron-3.5-lightning:free}")
    private String configuredModels;

    public AiModelRouter(GeminiAiProvider geminiAiProvider,
                         OpenRouterAiProvider openRouterAiProvider,
                         DeterministicFallbackAiProvider deterministicFallbackAiProvider) {
        this.geminiAiProvider = geminiAiProvider;
        this.openRouterAiProvider = openRouterAiProvider;
        this.deterministicFallbackAiProvider = deterministicFallbackAiProvider;
    }

    public boolean isGeminiRuntimeEnabled() {
        return geminiRuntimeEnabled;
    }

    public void setGeminiRuntimeEnabled(boolean geminiRuntimeEnabled) {
        this.geminiRuntimeEnabled = geminiRuntimeEnabled;
    }

    public boolean isOpenRouterRuntimeEnabled() {
        return openRouterRuntimeEnabled;
    }

    public void setOpenRouterRuntimeEnabled(boolean openRouterRuntimeEnabled) {
        this.openRouterRuntimeEnabled = openRouterRuntimeEnabled;
    }

    public boolean isForceOfflineLlm() {
        return forceOfflineLlm;
    }

    public void setForceOfflineLlm(boolean forceOfflineLlm) {
        this.forceOfflineLlm = forceOfflineLlm;
    }

    public boolean isGeminiConfigured() {
        return geminiAiProvider != null && geminiAiProvider.isAvailable();
    }

    public boolean isOpenRouterConfigured() {
        return openRouterAiProvider != null && openRouterAiProvider.isAvailable();
    }

    public boolean isGeminiActive() {
        return !forceOfflineLlm && geminiRuntimeEnabled && isGeminiConfigured();
    }

    public boolean isOpenRouterActive() {
        return !forceOfflineLlm && openRouterRuntimeEnabled && isOpenRouterConfigured();
    }

    public String getGeminiModelName() {
        return geminiAiProvider != null ? geminiAiProvider.getDefaultModel() : "gemini-3-flash-preview";
    }

    public String getLlmModeLabel() {
        if (forceOfflineLlm || (!isGeminiActive() && !isOpenRouterActive())) {
            return "OFFLINE";
        }
        if (isGeminiActive() && isOpenRouterActive()) {
            return "ONLINE";
        }
        return "DEGRADED";
    }

    public List<String> getModelRotationPool() {
        if (configuredModels == null || configuredModels.isBlank()) {
            return List.of(
                    "openrouter/free",
                    "google/gemma-4-26b-a4b-it:free",
                    "google/gemma-4-31b-it:free",
                    "nvidia/nemotron-3.5-lightning:free"
            );
        }
        return Arrays.stream(configuredModels.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
    }

    public boolean canProcessVision() {
        return isGeminiActive() || isOpenRouterActive();
    }

    public String extractTextWithVision(byte[] imageBytes, String contentType, String fileName) {
        // Priority 1: Google Gemini Flash Vision
        if (isGeminiActive()) {
            try {
                log.info("🌟 [PRIORITY 1 - VISION] Routing OCR to Google Gemini Flash...");
                String ocrResult = geminiAiProvider.extractTextWithVision(imageBytes, contentType, fileName);
                if (ocrResult != null && !ocrResult.isBlank()) {
                    return ocrResult;
                }
            } catch (Exception e) {
                log.warn("Gemini Vision failed for {}: {}. Falling back to OpenRouter vision models...", fileName, e.getMessage());
            }
        }

        // Priority 2: OpenRouter Vision Fallback Pool
        if (isOpenRouterActive()) {
            return openRouterAiProvider.extractTextWithVision(imageBytes, contentType, fileName);
        }

        return "";
    }

    public ClinicalAiResult routeClinicalAnalysis(String systemPrompt, String userPrompt) {
        return routeWithTrace(false, systemPrompt, userPrompt);
    }

    public ClinicalAiResult routeTriageAnalysis(String systemPrompt, String userPrompt) {
        return routeWithTrace(true, systemPrompt, userPrompt);
    }

    private ClinicalAiResult routeWithTrace(boolean isTriage, String systemPrompt, String userPrompt) {
        long startedAt = System.currentTimeMillis();
        List<String> steps = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        String geminiModel = getGeminiModelName();
        String flowLabel = isTriage ? "TRIAGE" : "CLINICAL";

        // Priority 1: Google Gemini Flash (Direct REST)
        if (isGeminiActive()) {
            try {
                log.info("🌟 [PRIORITY 1 - {}] Routing to Google Gemini Flash...", flowLabel);
                ClinicalAiResult result = isTriage
                        ? geminiAiProvider.generateTriageAnalysis(systemPrompt, userPrompt, null)
                        : geminiAiProvider.generateClinicalAnalysis(systemPrompt, userPrompt, null);
                if (result != null) {
                    steps.add(geminiModel + " [OK]");
                    attachTrace(result, startedAt, steps, errors, false);
                    return result;
                }
                steps.add(geminiModel + " [EMPTY]");
                errors.add(geminiModel + ": empty response");
            } catch (AiProviderOverloadedException e) {
                log.warn("Google Gemini {} overloaded (HTTP {}): {}. Rotating to OpenRouter...",
                        flowLabel, e.getStatusCode(), e.getMessage());
                steps.add(geminiModel + " [" + e.getStatusCode() + "]");
                errors.add(geminiModel + ": HTTP " + e.getStatusCode() + " " + compactError(e.getMessage()));
            } catch (Exception e) {
                log.warn("Google Gemini {} failed: {}. Rotating to OpenRouter...", flowLabel, e.getMessage());
                steps.add(geminiModel + " [ERR]");
                errors.add(geminiModel + ": " + compactError(e.getMessage()));
            }
        } else if (forceOfflineLlm) {
            steps.add(geminiModel + " [FORCED_OFFLINE]");
        } else if (!geminiRuntimeEnabled) {
            steps.add(geminiModel + " [ADMIN_DISABLED]");
        }

        // Priority 2: OpenRouter Free Models Pool
        if (isOpenRouterActive()) {
            List<String> pool = getModelRotationPool();
            for (String modelId : pool) {
                try {
                    log.info("Routing {} to OpenRouter model: '{}'...", flowLabel, modelId);
                    ClinicalAiResult result = isTriage
                            ? openRouterAiProvider.generateTriageAnalysis(systemPrompt, userPrompt, modelId)
                            : openRouterAiProvider.generateClinicalAnalysis(systemPrompt, userPrompt, modelId);
                    if (result != null) {
                        steps.add(modelId + " [OK]");
                        attachTrace(result, startedAt, steps, errors, true);
                        return result;
                    }
                    steps.add(modelId + " [EMPTY]");
                    errors.add(modelId + ": empty response");
                } catch (AiProviderOverloadedException e) {
                    log.warn("Model '{}' {} rate limited (HTTP {}). Rotating to next model...",
                            modelId, flowLabel, e.getStatusCode());
                    steps.add(modelId + " [" + e.getStatusCode() + "]");
                    errors.add(modelId + ": HTTP " + e.getStatusCode() + " " + compactError(e.getMessage()));
                } catch (Exception e) {
                    log.warn("Model '{}' {} failed: {}. Rotating...", modelId, flowLabel, e.getMessage());
                    steps.add(modelId + " [ERR]");
                    errors.add(modelId + ": " + compactError(e.getMessage()));
                }
            }
            log.warn("All remote OpenRouter models exhausted for {}. Falling back to offline engine.", flowLabel);
        } else if (forceOfflineLlm) {
            steps.add("openrouter [FORCED_OFFLINE]");
        } else if (!openRouterRuntimeEnabled) {
            steps.add("openrouter [ADMIN_DISABLED]");
        } else {
            log.info("Remote AI providers not configured for {}. Using Local Deterministic Safe Engine.", flowLabel);
            steps.add("openrouter [UNCONFIGURED]");
        }

        // Priority 3: Local Deterministic Fallback
        ClinicalAiResult fallback = isTriage
                ? deterministicFallbackAiProvider.generateTriageAnalysis(systemPrompt, userPrompt, "deterministic-offline")
                : deterministicFallbackAiProvider.generateClinicalAnalysis(systemPrompt, userPrompt, "deterministic-offline");
        if (fallback == null) {
            fallback = new ClinicalAiResult();
            fallback.setModelUsed("local-deterministic-engine (Safe Offline Fallback)");
            fallback.setProvider("LocalRuleEngine");
        }
        steps.add("local-deterministic-engine [FALLBACK]");
        attachTrace(fallback, startedAt, steps, errors, true);
        return fallback;
    }

    private void attachTrace(ClinicalAiResult result, long startedAt,
                             List<String> steps, List<String> errors, boolean fallbackUsed) {
        long latency = Math.max(0L, System.currentTimeMillis() - startedAt);
        result.setLatencyMs(latency);
        result.setRotationTrace(String.join(" → ", steps));
        result.setFallbackUsed(fallbackUsed || !errors.isEmpty());
        if (!errors.isEmpty()) {
            String joined = String.join(" | ", errors);
            result.setErrorMessage(joined.length() > 600 ? joined.substring(0, 597) + "..." : joined);
        }
    }

    private String compactError(String msg) {
        if (msg == null || msg.isBlank()) return "failed";
        String clean = msg.replaceAll("\\s+", " ").trim();
        return clean.length() > 140 ? clean.substring(0, 137) + "..." : clean;
    }
}
