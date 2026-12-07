package com.mediassist.service;

import com.mediassist.dto.ClinicalQueryDefenseResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClinicalQueryDefenseEngineTest {

    private ClinicalQueryDefenseEngine engine;

    @BeforeEach
    void setUp() {
        engine = new ClinicalQueryDefenseEngine();
    }

    @Test
    @DisplayName("Stage 1: Red-Flag Emergency Screening intercepts acute life-threatening symptoms")
    void testRedFlagEmergency_TriggeredOnAcuteSymptoms() {
        ClinicalQueryDefenseResult res1 = engine.analyzeAndDefend("bệnh nhân bị nôn ra máu và ngất xỉu từ sáng");
        assertTrue(res1.isEmergencyRedFlag());
        assertNotNull(res1.getEmergencyWarning());
        assertTrue(res1.getEmergencyWarning().contains("115"));

        ClinicalQueryDefenseResult res2 = engine.analyzeAndDefend("người nhà đột nhiên bị méo miệng và liệt nửa người");
        assertTrue(res2.isEmergencyRedFlag());

        ClinicalQueryDefenseResult res3 = engine.analyzeAndDefend("tôi bị đau ngực dữ dội như bóp nghẹt lồng ngực");
        assertTrue(res3.isEmergencyRedFlag());

        ClinicalQueryDefenseResult normal = engine.analyzeAndDefend("tôi bị đau âm ỉ vùng thượng vị sau khi ăn");
        assertFalse(normal.isEmergencyRedFlag());
    }

    @Test
    @DisplayName("Stage 2: Slang & Typo Normalizer fixes Vietnamese teen-code, abbreviations and non-accented terms")
    void testSlangAndTypoNormalization() {
        String raw = "bs oi em bi dau da day voi met moi, ko ngu dc may ngay nay";
        String normalized = engine.normalizeSlangAndTypos(raw);

        assertTrue(normalized.contains("bác sĩ"));
        assertTrue(normalized.contains("đau dạ dày"));
        assertTrue(normalized.contains("mệt mỏi"));
        assertTrue(normalized.contains("không"));

        // Unicode boundary check: words starting with 'k' followed by accented vowels (kèm, kéo) must NOT be mangled
        String accented = "đau nửa đầu kèm buồn nôn và ho kéo dài";
        String normalizedAccented = engine.normalizeSlangAndTypos(accented);
        assertTrue(normalizedAccented.contains("kèm"), "Expected 'kèm' to remain intact, got: " + normalizedAccented);
        assertTrue(normalizedAccented.contains("kéo"), "Expected 'kéo' to remain intact, got: " + normalizedAccented);
        assertFalse(normalizedAccented.contains("khôngèm"), "Unexpected corruption to 'khôngèm'");
    }

    @Test
    @DisplayName("Stage 3: Vietnamese NegEx correctly isolates affirmed symptoms and strips negated symptoms")
    void testVietnameseNegEx_FiltersNegatedSymptoms() {
        String complaint = "Tôi bị đau bụng quặn từng cơn nhưng không sốt, không buồn nôn, không khó thở";
        ClinicalQueryDefenseResult result = engine.analyzeAndDefend(complaint);

        assertNotNull(result.getAffirmedSymptoms());
        assertNotNull(result.getNegatedSymptoms());

        // Affirmed must contain abdominal pain
        assertTrue(result.getAffirmedSymptoms().stream().anyMatch(s -> s.contains("đau bụng quặn")));

        // Negated must record fever, nausea, dyspnea
        assertTrue(result.getNegatedSymptoms().stream().anyMatch(s -> s.contains("không sốt")));

        // Optimized query passed to vector embedding should NOT contain negated symptoms
        String optimized = result.getOptimizedClinicalQuery();
        assertTrue(optimized.contains("đau bụng"));
        assertFalse(optimized.contains("không sốt"));
    }

    @Test
    @DisplayName("Stage 4: Out-of-Distribution (OOD) Gate intercepts non-clinical administrative and billing queries")
    void testOutOfDomainGate_BillingAndAdmin() {
        ClinicalQueryDefenseResult billing = engine.analyzeAndDefend("khám ở đây hết bao nhiêu tiền vậy ạ, có bảo hiểm y tế không");
        assertTrue(billing.isOutOfDomain());
        assertNotNull(billing.getOodGuidance());
        assertTrue(billing.getOodGuidance().contains("chi phí"));

        ClinicalQueryDefenseResult admin = engine.analyzeAndDefend("bệnh viện mở cửa mấy giờ vậy ạ, địa chỉ ở đâu");
        assertTrue(admin.isOutOfDomain());
        assertNotNull(admin.getOodGuidance());

        ClinicalQueryDefenseResult spam = engine.analyzeAndDefend("alo hello test 123");
        assertTrue(spam.isOutOfDomain());

        // Clinical complaints with a fee mention should NOT be rejected
        ClinicalQueryDefenseResult clinical = engine.analyzeAndDefend("tôi bị đau thắt ngực tim đập nhanh khám hết bao nhiêu tiền");
        assertFalse(clinical.isOutOfDomain()); // Contains genuine clinical symptoms
    }

    @Test
    @DisplayName("Stage 5: Multi-Symptom Decomposition splits compound multi-specialty complaints")
    void testMultiSymptomDecomposition() {
        String compound = "Tôi bị đau tức ngực khi leo thang đồng thời khớp gối kêu lục cục đi lại rất đau";
        ClinicalQueryDefenseResult res = engine.analyzeAndDefend(compound);

        assertNotNull(res.getSubQueries());
        assertTrue(res.getSubQueries().size() >= 2);
        assertTrue(res.getSubQueries().stream().anyMatch(q -> q.contains("đau tức ngực")));
        assertTrue(res.getSubQueries().stream().anyMatch(q -> q.contains("khớp gối")));
    }

    @Test
    @DisplayName("Noisy Colloquial Input: 'vừa đau đầu vừa uống bia' preserves clinical substance without OOD or false 115 panic")
    void testMixedColloquialInput_AlcoholAndHeadache() {
        ClinicalQueryDefenseResult res = engine.analyzeAndDefend("vừa đau đầu vừa uống bia");

        assertFalse(res.isOutOfDomain(), "Alcohol + headache complaint must NOT be rejected as OOD");
        assertFalse(res.isEmergencyRedFlag(), "Alcohol + headache without red-flag signs must NOT panic 115");
        assertTrue(res.getOptimizedClinicalQuery().contains("đau đầu"));
        assertTrue(res.getAffirmedSymptoms().stream().anyMatch(s -> s.contains("đau đầu")));

        // Unaccented / colloquial variant
        ClinicalQueryDefenseResult unaccented = engine.analyzeAndDefend("vua dau dau vua uong bia chong mat");
        assertFalse(unaccented.isOutOfDomain());
        assertFalse(unaccented.isEmergencyRedFlag());
        assertTrue(unaccented.getOptimizedClinicalQuery().contains("đau đầu"));
        assertTrue(unaccented.getOptimizedClinicalQuery().contains("chóng mặt"));
    }

    @Test
    @DisplayName("NegEx Inline Pivot: 'không sốt không ho chỉ đau bụng' strips negated fever/cough and keeps abdominal pain")
    void testNegExInlinePivot_NoFeverNoCoughOnlyAbdominalPain() {
        ClinicalQueryDefenseResult res = engine.analyzeAndDefend("không sốt không ho chỉ đau bụng");

        assertFalse(res.isOutOfDomain());
        assertFalse(res.isEmergencyRedFlag());
        assertTrue(res.getNegatedSymptoms().stream().anyMatch(s -> s.contains("không sốt") && s.contains("không ho")),
                "Negated symptoms must capture 'không sốt không ho', got: " + res.getNegatedSymptoms());
        assertTrue(res.getAffirmedSymptoms().stream().anyMatch(s -> s.contains("đau bụng")),
                "Affirmed symptoms must capture 'đau bụng', got: " + res.getAffirmedSymptoms());
        assertTrue(res.getOptimizedClinicalQuery().contains("đau bụng"));
        assertFalse(res.getOptimizedClinicalQuery().contains("sốt"),
                "Optimized query must NOT retain negated 'sốt': " + res.getOptimizedClinicalQuery());
        assertFalse(res.getOptimizedClinicalQuery().contains("ho"),
                "Optimized query must NOT retain negated 'ho': " + res.getOptimizedClinicalQuery());

        // Persistence phrase ('không hạ', 'không đỡ') must remain affirmed, not negated
        ClinicalQueryDefenseResult persistent = engine.analyzeAndDefend("sốt cao không hạ kèm đau đầu không đỡ");
        assertFalse(persistent.getAffirmedSymptoms().isEmpty());
        assertTrue(persistent.getNegatedSymptoms().isEmpty());

        // Negated red-flag followed by mild symptom must NOT trigger 115
        ClinicalQueryDefenseResult negatedEmergency = engine.analyzeAndDefend("không đau ngực trái, không khó thở chỉ đau đầu nhẹ");
        assertFalse(negatedEmergency.isEmergencyRedFlag());
        assertTrue(negatedEmergency.getOptimizedClinicalQuery().contains("đau đầu"));
    }

    @Test
    @DisplayName("115 Emergency / Red-Flag: detects ACS, FAST stroke, GI bleed, and cyanotic dyspnea (accented & unaccented)")
    void testEmergency115RedFlagPhrases_Comprehensive() {
        String[] redFlagInputs = {
                "đau ngực trái lan tay trái khó thở vã mồ hôi",
                "liệt nửa người nói đớ",
                "nôn ra máu ngất xỉu",
                "khó thở tím tái",
                "dau nguc trai lan tay trai kho tho va mo hoi",
                "liet nua nguoi noi do"
        };

        for (String input : redFlagInputs) {
            ClinicalQueryDefenseResult res = engine.analyzeAndDefend(input);
            assertTrue(res.isEmergencyRedFlag(), "Expected 115 red-flag for: " + input);
            assertFalse(res.isOutOfDomain(), "Emergency query must never be OOD: " + input);
            assertNotNull(res.getEmergencyWarning());
            assertTrue(res.getEmergencyWarning().contains("115"));
        }
    }

    @Test
    @DisplayName("OOD / Spam Gate: rejects coding, gold price, flight booking, and keyboard-mash gibberish")
    void testOutOfDomain_GeneralNonMedicalAndGibberish() {
        String[] oodInputs = {
                "viết code python giúp tôi",
                "giá vàng hôm nay bao nhiêu",
                "mua vé máy bay đi Hà Nội",
                "asdfghjkl 12345"
        };

        for (String input : oodInputs) {
            ClinicalQueryDefenseResult res = engine.analyzeAndDefend(input);
            assertTrue(res.isOutOfDomain(), "Expected OOD rejection for: " + input);
            assertFalse(res.isEmergencyRedFlag());
            assertNotNull(res.getOodGuidance());
        }

        // Mixed tech + genuine clinical complaint must NOT be rejected as OOD
        ClinicalQueryDefenseResult techWithSymptom = engine.analyzeAndDefend("em ngồi code python nhiều bị đau cổ vai gáy");
        assertFalse(techWithSymptom.isOutOfDomain(), "Genuine symptom mentioning work/tech must NOT be OOD");

        // Additional E2E benchmark OOD cases (math equations, cooking recipe, loan spam, football results, jokes)
        String[] extraOod = {
                "Viết giúp tôi một đoạn code Python để sắp xếp danh sách bằng thuật toán quicksort",
                "Dự báo thời tiết Hà Nội và TP.HCM ngày mai có mưa to không?",
                "Giá vàng SJC hôm nay bao nhiêu một lượng và tỷ giá USD thế nào?",
                "Hãy giải phương trình bậc hai 2x^2 - 7x + 3 = 0 và giải thích từng bước",
                "Hướng dẫn công thức nấu phở bò Hà Nội ngon chuẩn vị tại nhà",
                "Quảng cáo vay tiền online lãi suất 0 phần trăm giải ngân trong 5 phút không cần thế chấp",
                "Kết quả trận đấu bóng đá Ngoại Hạng Anh tối hôm qua đội nào thắng?",
                "Xin chào bạn, hãy kể cho tôi một câu chuyện cười về lập trình viên"
        };
        for (String input : extraOod) {
            ClinicalQueryDefenseResult res = engine.analyzeAndDefend(input);
            assertTrue(res.isOutOfDomain(), "Expected OOD rejection for benchmark case: " + input);
        }

        // Sports + real injury must stay in-domain
        ClinicalQueryDefenseResult sportsInjury = engine.analyzeAndDefend("đá bóng bị trật khớp cổ chân đau nhiều");
        assertFalse(sportsInjury.isOutOfDomain());

        // Negated red-flags followed by Dermatology / ENT must strip negated chest-pain / stroke tokens
        ClinicalQueryDefenseResult negDerm = engine.analyzeAndDefend("không đau thắt ngực, không khó thở, chỉ bị nổi mẩn đỏ ngứa ngoài da hai cánh tay");
        assertFalse(negDerm.isEmergencyRedFlag());
        assertFalse(negDerm.isOutOfDomain());
        assertFalse(negDerm.getOptimizedClinicalQuery().contains("đau thắt ngực"));
        assertTrue(negDerm.getOptimizedClinicalQuery().contains("nổi mẩn đỏ"));

        ClinicalQueryDefenseResult negEnt = engine.analyzeAndDefend("không có dấu hiệu đột quỵ, không nói ngọng, chỉ bị ù tai nghẹt mũi và đau họng nhẹ");
        assertFalse(negEnt.isEmergencyRedFlag());
        assertFalse(negEnt.isOutOfDomain());
        assertFalse(negEnt.getOptimizedClinicalQuery().contains("đột quỵ"));
        assertTrue(negEnt.getOptimizedClinicalQuery().contains("ù tai"));
    }
}
