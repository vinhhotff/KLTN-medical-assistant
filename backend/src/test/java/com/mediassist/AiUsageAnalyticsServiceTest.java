package com.mediassist;

import com.mediassist.dto.AiTraceItemDto;
import com.mediassist.dto.AiUsageStatsDto;
import com.mediassist.model.entity.AiTokenUsage;
import com.mediassist.repository.AiTokenUsageRepository;
import com.mediassist.service.AiUsageAnalyticsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiUsageAnalyticsServiceTest {

    @Mock
    private AiTokenUsageRepository aiTokenUsageRepository;

    @InjectMocks
    private AiUsageAnalyticsService aiUsageAnalyticsService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(aiUsageAnalyticsService, "vndPerUsdRate", new BigDecimal("25000"));
    }

    @Test
    @DisplayName("calculateCost: accurately computes USD cost based on standard Gemini rates")
    void testCalculateCost() {
        // 1000 prompt tokens = $0.00125, 1000 completion tokens = $0.00500 => Total = $0.006250
        BigDecimal cost = aiUsageAnalyticsService.calculateCost(1000, 1000);
        assertEquals(new BigDecimal("0.006250"), cost);
    }

    @Test
    @DisplayName("recordUsage: successfully creates and saves an AiTokenUsage entity")
    void testRecordUsage() {
        when(aiTokenUsageRepository.save(any(AiTokenUsage.class))).thenAnswer(i -> i.getArgument(0));

        aiUsageAnalyticsService.recordUsage(
                AiTokenUsage.ServiceType.TRIAGE,
                "gemini-2.5-flash",
                500,
                200,
                AiTokenUsage.RequestStatus.SUCCESS,
                null,
                null
        );

        verify(aiTokenUsageRepository, times(1)).save(any(AiTokenUsage.class));
    }

    @Test
    @DisplayName("getUsageStats: aggregates metrics into DTO with USD/VND conversions and error rate")
    void testGetUsageStats() {
        Object[] aggregateMock = new Object[]{ 15000L, new BigDecimal("0.052500"), 40L };
        when(aiTokenUsageRepository.findAggregateStats(any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(aggregateMock);

        List<Object[]> dailyMock = List.of(
                new Object[]{ "2026-10-01", 7000L, new BigDecimal("0.024500") },
                new Object[]{ "2026-10-02", 8000L, new BigDecimal("0.028000") }
        );
        when(aiTokenUsageRepository.findDailyStats(any(LocalDateTime.class))).thenReturn(dailyMock);

        List<Object[]> serviceMock = List.of(
                new Object[]{ "TRIAGE", 10000L, new BigDecimal("0.035000"), 30L },
                new Object[]{ "DOCUMENT_ANALYSIS", 5000L, new BigDecimal("0.017500"), 10L }
        );
        when(aiTokenUsageRepository.findStatsByServiceType(any(LocalDateTime.class))).thenReturn(serviceMock);

        List<Object[]> errorMock = List.of(
                new Object[]{ "SUCCESS", 38L },
                new Object[]{ "ERROR", 2L }
        );
        when(aiTokenUsageRepository.findErrorRateStats(any(LocalDateTime.class))).thenReturn(errorMock);

        AiUsageStatsDto stats = aiUsageAnalyticsService.getUsageStats(30);

        assertNotNull(stats);
        assertEquals(40L, stats.getTotalRequests());
        assertEquals(15000L, stats.getTotalTokens());
        assertEquals(new BigDecimal("0.052500"), stats.getTotalCostUsd());
        // 0.052500 * 25000 = 1312.5 => 1313 VND
        assertEquals(new BigDecimal("1313"), stats.getTotalCostVnd());
        assertEquals(5.0, stats.getErrorRatePercent()); // 2 / 40 = 5.0%

        assertEquals(2, stats.getDailyStats().size());
        assertEquals(2, stats.getServiceStats().size());
    }

    @Test
    @DisplayName("calculateCost: boundary case 0 tokens returns zero USD cost")
    void testCalculateCost_ZeroTokens() {
        BigDecimal cost = aiUsageAnalyticsService.calculateCost(0, 0);
        assertEquals(new BigDecimal("0.000000"), cost);
    }

    @Test
    @DisplayName("recordUsage: defaults blank model to gemini-2.5-flash, null status to SUCCESS, and swallows persistence errors")
    void testRecordUsage_DefaultsAndSwallowsRepositoryFailure() {
        when(aiTokenUsageRepository.save(any(AiTokenUsage.class))).thenThrow(new RuntimeException("DB timeout"));

        assertDoesNotThrow(() -> aiUsageAnalyticsService.recordUsage(
                AiTokenUsage.ServiceType.DOCUMENT_ANALYSIS,
                "   ",
                1200,
                300,
                null,
                null,
                null
        ));

        verify(aiTokenUsageRepository).save(argThat(u ->
                "gemini-2.5-flash".equals(u.getModelName())
                        && u.getRequestStatus() == AiTokenUsage.RequestStatus.SUCCESS
                        && u.getTotalTokens() == 1500));
    }

    @Test
    @DisplayName("getUsageStats: empty stats window and non-positive days safely return zeroed FinOps DTO")
    void testGetUsageStats_EmptyAndInvalidDaysWindow() {
        when(aiTokenUsageRepository.findAggregateStats(any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(new Object[]{ null, null, null });
        when(aiTokenUsageRepository.findDailyStats(any(LocalDateTime.class))).thenReturn(List.of());
        when(aiTokenUsageRepository.findStatsByServiceType(any(LocalDateTime.class))).thenReturn(List.of());
        when(aiTokenUsageRepository.findErrorRateStats(any(LocalDateTime.class))).thenReturn(List.of());

        AiUsageStatsDto stats = aiUsageAnalyticsService.getUsageStats(0);

        assertNotNull(stats);
        assertEquals(0L, stats.getTotalRequests());
        assertEquals(0L, stats.getTotalTokens());
        assertEquals(BigDecimal.ZERO, stats.getTotalCostUsd());
        assertEquals(BigDecimal.ZERO, stats.getTotalCostVnd());
        assertEquals(0.0, stats.getErrorRatePercent());
        assertTrue(stats.getDailyStats().isEmpty());
        assertTrue(stats.getServiceStats().isEmpty());
    }

    @Test
    @DisplayName("getUsageStats: combines ERROR and TIMEOUT counts when calculating rounded error rate percentage")
    void testGetUsageStats_IncludesTimeoutInErrorRate() {
        Object[] aggregateMock = new Object[]{ 8000L, new BigDecimal("0.020000"), 15L };
        when(aiTokenUsageRepository.findAggregateStats(any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(aggregateMock);
        when(aiTokenUsageRepository.findDailyStats(any(LocalDateTime.class))).thenReturn(List.of());
        when(aiTokenUsageRepository.findStatsByServiceType(any(LocalDateTime.class))).thenReturn(List.of());
        when(aiTokenUsageRepository.findErrorRateStats(any(LocalDateTime.class))).thenReturn(List.of(
                new Object[]{ "SUCCESS", 11L },
                new Object[]{ "ERROR", 2L },
                new Object[]{ "TIMEOUT", 2L }
        ));

        AiUsageStatsDto stats = aiUsageAnalyticsService.getUsageStats(7);

        // 4 / 15 = 26.666... -> 26.7%
        assertEquals(26.7, stats.getErrorRatePercent());
        assertEquals(new BigDecimal("500"), stats.getTotalCostVnd());
    }

    @Test
    @DisplayName("calculateCost(modelName): charges $0 for OpenRouter :free and deterministic offline models")
    void testCalculateCost_ZeroCostForFreeAndOfflineModels() {
        assertEquals(new BigDecimal("0.000000"),
                aiUsageAnalyticsService.calculateCost("google/gemma-4-26b-a4b-it:free", 1000, 500));
        assertEquals(new BigDecimal("0.000000"),
                aiUsageAnalyticsService.calculateCost("openrouter/free", 800, 400));
        assertEquals(new BigDecimal("0.000000"),
                aiUsageAnalyticsService.calculateCost("local-deterministic-engine (Safe Offline Fallback)", 300, 200));
        assertEquals(new BigDecimal("0.006250"),
                aiUsageAnalyticsService.calculateCost("gemini-3-flash-preview", 1000, 1000));
    }

    @Test
    @DisplayName("recordUsageWithTrace & getRecentTraces: stores and returns rotation chain, error details, and zero cost for free pool")
    void testRecordUsageWithTraceAndGetRecentTraces() {
        when(aiTokenUsageRepository.save(any(AiTokenUsage.class))).thenAnswer(i -> i.getArgument(0));

        aiUsageAnalyticsService.recordUsageWithTrace(
                AiTokenUsage.ServiceType.TRIAGE,
                "google/gemma-4-26b-a4b-it:free",
                400,
                200,
                "PROVIDER_API",
                AiTokenUsage.RequestStatus.FALLBACK,
                true,
                2150L,
                "gemini-3-flash-preview [429] → google/gemma-4-26b-a4b-it:free [OK]",
                "gemini-3-flash-preview: HTTP 429",
                "Đau ngực trái âm ỉ",
                null,
                null
        );

        verify(aiTokenUsageRepository).save(argThat(u ->
                "PROVIDER_API".equals(u.getTokenSource())
                        && Boolean.TRUE.equals(u.getFallbackUsed())
                        && Long.valueOf(2150L).equals(u.getLatencyMs())
                        && new BigDecimal("0.000000").equals(u.getCostUsd())
                        && u.getRotationTrace().contains("[429]")));

        AiTokenUsage saved = new AiTokenUsage();
        saved.setServiceType(AiTokenUsage.ServiceType.TRIAGE);
        saved.setModelName("google/gemma-4-26b-a4b-it:free");
        saved.setTotalTokens(600);
        saved.setCostUsd(BigDecimal.ZERO);
        saved.setRequestStatus(AiTokenUsage.RequestStatus.FALLBACK);
        saved.setTokenSource("PROVIDER_API");
        saved.setFallbackUsed(true);
        saved.setRotationTrace("gemini-3-flash-preview [429] → google/gemma-4-26b-a4b-it:free [OK]");

        when(aiTokenUsageRepository.findRecentTraces(any(), eq(AiTokenUsage.RequestStatus.FALLBACK), isNull(), eq(true), any()))
                .thenReturn(List.of(saved));

        List<AiTraceItemDto> traces = aiUsageAnalyticsService.getRecentTraces(30, "FALLBACK", "ALL", true, 50);
        assertEquals(1, traces.size());
        assertEquals("PROVIDER_API", traces.get(0).getTokenSource());
        assertTrue(traces.get(0).isFallbackUsed());
    }
}
