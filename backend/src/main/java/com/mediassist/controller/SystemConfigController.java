package com.mediassist.controller;

import com.mediassist.ai.AiModelRouter;
import com.mediassist.common.ApiResponse;
import com.mediassist.service.DoctorSemanticSearchService;
import com.mediassist.service.EmbeddingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * System Configuration & AI Engine Interactive Control API.
 * Provides live runtime inspection and toggles across both:
 * 1. Vector Embedding engine (Online Neural text-embedding-3-small vs Offline Hashing)
 * 2. LLM Synthesis router (Google Gemini direct, OpenRouter pool, or full Offline Rule Engine)
 */
@RestController
@RequestMapping("/api/v1/system")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "System Configuration & AI Testing", description = "Endpoints for live AI Engine status & interactive runtime controls")
public class SystemConfigController {

    private static final Logger log = LoggerFactory.getLogger(SystemConfigController.class);

    private final EmbeddingService embeddingService;
    private final DoctorSemanticSearchService doctorSemanticSearchService;
    private final AiModelRouter aiModelRouter;

    public SystemConfigController(EmbeddingService embeddingService,
                                  DoctorSemanticSearchService doctorSemanticSearchService) {
        this(embeddingService, doctorSemanticSearchService, null);
    }

    @Autowired
    public SystemConfigController(EmbeddingService embeddingService,
                                  DoctorSemanticSearchService doctorSemanticSearchService,
                                  AiModelRouter aiModelRouter) {
        this.embeddingService = embeddingService;
        this.doctorSemanticSearchService = doctorSemanticSearchService;
        this.aiModelRouter = aiModelRouter;
    }

    @GetMapping("/ai-mode")
    @Operation(summary = "Lấy trạng thái hiện tại của động cơ Vector AI Embedding & LLM Router")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAiModeStatus() {
        return ResponseEntity.ok(ApiResponse.success(buildStatusPayload()));
    }

    @PostMapping("/ai-mode/toggle")
    @Operation(summary = "Bật/Tắt giả lập ngắt kết nối API Key để kiểm thử chế độ Offline vs Online trực tiếp trên UI")
    public ResponseEntity<ApiResponse<Map<String, Object>>> toggleAiMode(
            @RequestParam(name = "forceOffline", required = false) Boolean forceOffline) {

        boolean targetState = (forceOffline != null)
                ? forceOffline
                : !embeddingService.isForceOfflineSimulation();

        embeddingService.setForceOfflineSimulation(targetState);
        doctorSemanticSearchService.invalidateCache();

        log.info("🔀 [AI ENGINE TOGGLE] Mode switched: forceOffline = {}", targetState);

        Map<String, Object> status = buildStatusPayload();
        status.put("message", targetState
                ? "Đã giả lập TẮT API Key thành công! Hệ thống chuyển sang Unsupervised Feature Hashing (Không phụ thuộc mạng)."
                : "Đã BẬT lại chế độ Neural AI thành công! Hệ thống kết nối Mạng nơ-ron Transformer trực tuyến.");

        return ResponseEntity.ok(ApiResponse.success(status));
    }

    @PostMapping("/ai-mode/control")
    @Operation(summary = "Chủ động bật/tắt từng tầng AI (Gemini, OpenRouter, Vector Embedding, hoặc Offline toàn bộ)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> controlAiEngines(
            @RequestBody(required = false) Map<String, Boolean> body) {
        if (body != null) {
            if (body.containsKey("allOffline") && body.get("allOffline") != null) {
                boolean offline = body.get("allOffline");
                embeddingService.setForceOfflineSimulation(offline);
                doctorSemanticSearchService.invalidateCache();
                if (aiModelRouter != null) {
                    aiModelRouter.setForceOfflineLlm(offline);
                }
            }
            if (body.containsKey("forceOfflineEmbedding") && body.get("forceOfflineEmbedding") != null) {
                embeddingService.setForceOfflineSimulation(body.get("forceOfflineEmbedding"));
                doctorSemanticSearchService.invalidateCache();
            }
            if (aiModelRouter != null) {
                if (body.containsKey("forceOfflineLlm") && body.get("forceOfflineLlm") != null) {
                    aiModelRouter.setForceOfflineLlm(body.get("forceOfflineLlm"));
                }
                if (body.containsKey("geminiEnabled") && body.get("geminiEnabled") != null) {
                    aiModelRouter.setGeminiRuntimeEnabled(body.get("geminiEnabled"));
                }
                if (body.containsKey("openRouterEnabled") && body.get("openRouterEnabled") != null) {
                    aiModelRouter.setOpenRouterRuntimeEnabled(body.get("openRouterEnabled"));
                }
            }
        }

        Map<String, Object> status = buildStatusPayload();
        log.info("🎛️ [AI CONTROL] Updated runtime AI configuration: llmMode={}, geminiActive={}, openRouterActive={}, embeddingOnline={}",
                status.get("llmMode"), status.get("geminiActive"), status.get("openRouterActive"), status.get("onlineNeuralActive"));
        status.put("message", "Đã cập nhật cấu hình vận hành AI thành công.");
        return ResponseEntity.ok(ApiResponse.success(status));
    }

    @PostMapping("/ai-mode/sync-vectors")
    @Operation(summary = "Đồng bộ hóa lại vector embedding cho toàn bộ bác sĩ với động cơ AI hiện tại")
    public ResponseEntity<ApiResponse<Map<String, Object>>> syncDoctorVectors() {
        doctorSemanticSearchService.syncAllDoctorEmbeddings();
        Map<String, Object> status = buildStatusPayload();
        status.put("message", "Đã đồng bộ hóa vector thành công cho toàn bộ bác sĩ từ CSDL.");
        return ResponseEntity.ok(ApiResponse.success(status));
    }

    private Map<String, Object> buildStatusPayload() {
        Map<String, Object> status = new LinkedHashMap<>();
        boolean isForcedOffline = embeddingService.isForceOfflineSimulation();
        boolean isOnlineNeural = embeddingService.isOnlineNeuralActive();

        status.put("forcedOfflineSimulation", isForcedOffline);
        status.put("onlineNeuralActive", isOnlineNeural);
        status.put("activeEngineDescription", embeddingService.getActiveEngineDescription());
        status.put("vectorDimensions", EmbeddingService.EMBEDDING_DIM);
        status.put("modelName", isOnlineNeural ? "openai/text-embedding-3-small" : "unsupervised-feature-hashing");
        status.put("statusLabel", isForcedOffline
                ? "Chế Độ Test Offline (Tắt API Key)"
                : (isOnlineNeural ? "Neural AI Trực Tuyến (Online Mode)" : "Cục Bộ Unsupervised Hashing"));

        if (aiModelRouter != null) {
            status.put("llmMode", aiModelRouter.getLlmModeLabel());
            status.put("forceOfflineLlm", aiModelRouter.isForceOfflineLlm());
            status.put("geminiConfigured", aiModelRouter.isGeminiConfigured());
            status.put("geminiEnabled", aiModelRouter.isGeminiRuntimeEnabled());
            status.put("geminiActive", aiModelRouter.isGeminiActive());
            status.put("geminiModel", aiModelRouter.getGeminiModelName());
            status.put("openRouterConfigured", aiModelRouter.isOpenRouterConfigured());
            status.put("openRouterEnabled", aiModelRouter.isOpenRouterRuntimeEnabled());
            status.put("openRouterActive", aiModelRouter.isOpenRouterActive());
            status.put("openRouterModels", aiModelRouter.getModelRotationPool());
        } else {
            status.put("llmMode", "UNKNOWN");
            status.put("forceOfflineLlm", false);
            status.put("geminiConfigured", false);
            status.put("geminiEnabled", true);
            status.put("geminiActive", false);
            status.put("geminiModel", "gemini-3-flash-preview");
            status.put("openRouterConfigured", false);
            status.put("openRouterEnabled", true);
            status.put("openRouterActive", false);
            status.put("openRouterModels", List.of());
        }
        return status;
    }
}
