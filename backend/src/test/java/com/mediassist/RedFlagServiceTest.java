package com.mediassist;

import com.mediassist.service.RedFlagService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class RedFlagServiceTest {

    private RedFlagService redFlagService;

    @BeforeEach
    void setUp() {
        redFlagService = new RedFlagService();
    }

    @Test
    @DisplayName("Should detect Acute Coronary Syndrome red-flag")
    void testDetectCoronarySyndrome() {
        String symptoms = "Tôi bị đau thắt ngực dữ dội, cảm giác đè nặng lồng ngực lan ra tay trái";
        Optional<String> alert = redFlagService.evaluateRedFlag(symptoms);

        assertTrue(alert.isPresent());
        assertTrue(alert.get().contains("Hội chứng Mạch vành"));
        assertTrue(alert.get().contains("115"));
    }

    @Test
    @DisplayName("Should detect Acute Stroke FAST signs")
    void testDetectStroke() {
        String symptoms = "Bố tôi tự nhiên bị méo miệng và nói ngọng khi vừa ngủ dậy";
        Optional<String> alert = redFlagService.evaluateRedFlag(symptoms);

        assertTrue(alert.isPresent());
        assertTrue(alert.get().contains("ĐỘT QUỴ KHẨN CẤP"));
        assertTrue(alert.get().contains("FAST"));
    }

    @Test
    @DisplayName("Should detect Anaphylaxis danger signs")
    void testDetectAnaphylaxis() {
        String symptoms = "Sau khi uống thuốc kháng sinh tôi bị sốc phản vệ và phù môi mắt";
        Optional<String> alert = redFlagService.evaluateRedFlag(symptoms);

        assertTrue(alert.isPresent());
        assertTrue(alert.get().contains("SỐC PHẢN VỆ"));
    }

    @Test
    @DisplayName("Should return empty for non-emergency routine symptoms")
    void testRoutineSymptomsSafe() {
        String symptoms = "Tôi bị mụn trứng cá và ngứa nhẹ ở vùng cằm vài ngày nay";
        Optional<String> alert = redFlagService.evaluateRedFlag(symptoms);

        assertTrue(alert.isEmpty());
    }

    @Test
    @DisplayName("Should handle empty or blank inputs gracefully")
    void testEmptyInput() {
        assertTrue(redFlagService.evaluateRedFlag(null).isEmpty());
        assertTrue(redFlagService.evaluateRedFlag("   ").isEmpty());
    }

    @Test
    @DisplayName("Should detect severe hemorrhage and loss of consciousness red-flags")
    void testDetectSevereHemorrhageAndUnconscious() {
        Optional<String> hematemesis = redFlagService.evaluateRedFlag("Bệnh nhân nôn ra máu tươi kèm choáng váng");
        Optional<String> unconscious = redFlagService.evaluateRedFlag("Người nhà đột ngột bất tỉnh co giật kéo dài");

        assertTrue(hematemesis.isPresent());
        assertTrue(hematemesis.get().contains("115"));
        assertTrue(unconscious.isPresent());
        assertTrue(unconscious.get().contains("NGUY KỊCH"));
    }

    @Test
    @DisplayName("Should normalize unaccented Vietnamese đ/Đ emergency phrases without losing detection")
    void testDetectUnaccentedVietnameseNormalizedRedFlag() {
        Optional<String> unaccentedStroke = redFlagService.evaluateRedFlag("nguoi nha dot ngot meo mieng va te nua nguoi");

        assertTrue(unaccentedStroke.isPresent());
        assertTrue(unaccentedStroke.get().contains("ĐỘT QUỴ KHẨN CẤP"));
    }

    @Test
    @DisplayName("Should suppress 115 false alarm when red-flag phrase is negated by Vietnamese NegEx")
    void testNegatedChestPainDoesNotTriggerFalseAlarm() {
        Optional<String> alert = redFlagService.evaluateRedFlag(
                "Tôi bị ho nhẹ 2 ngày, hoàn toàn không đau ngực dữ dội và không khó thở"
        );
        assertTrue(alert.isEmpty(), "Negated red-flag clause must not trigger 115 emergency");
    }

    @Test
    @DisplayName("Should still trigger 115 when fever is negated but affirmed chest pain is present")
    void testNegatedFeverWithAffirmedChestPainStillTriggers115() {
        Optional<String> alert = redFlagService.evaluateRedFlag(
                "Tôi không bị sốt nhưng đang đau ngực dữ dội lan tay trái"
        );
        assertTrue(alert.isPresent());
        assertTrue(alert.get().contains("115"));
    }

    @Test
    @DisplayName("Should still trigger 115 for emergency phrase containing 'không' internally (chảy máu không cầm)")
    void testUncontrolledBleedingPhraseWithKhongInsideStillTriggers115() {
        Optional<String> alert = redFlagService.evaluateRedFlag(
                "Bệnh nhân bị chảy máu không cầm sau tai nạn"
        );
        assertTrue(alert.isPresent());
        assertTrue(alert.get().contains("115"));
    }
}
