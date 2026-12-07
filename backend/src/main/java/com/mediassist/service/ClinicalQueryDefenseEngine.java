package com.mediassist.service;

import com.mediassist.dto.ClinicalQueryDefenseResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Enterprise Clinical Query Defense Engine (5-Stage Input Robustness Pipeline).
 * Guarantees bulletproof handling ("Bao Đầu Vào") for arbitrary patient inputs:
 * 1. Red-Flag Emergency Screening: Intercepts acute life-threatening emergencies (115 lockout).
 * 2. Slang & Typo Normalization: Fixes common Vietnamese teen-code, non-accented medical terms, abbreviations.
 * 3. Vietnamese NegEx Filter: Strips negated symptoms to prevent misleading vector distances.
 * 4. Out-of-Distribution (OOD) Gate: Intercepts non-clinical administrative, billing, or spam queries.
 * 5. Multi-Symptom Decomposition: Segments compound multi-specialty complaints.
 */
@Component
public class ClinicalQueryDefenseEngine {

    private static final Logger log = LoggerFactory.getLogger(ClinicalQueryDefenseEngine.class);

    // Stage 1: Acute Red-Flag Emergency Patterns (matched on both raw & accent-stripped affirmed clauses)
    private static final Pattern RED_FLAG_PATTERN = Pattern.compile(
            "(?iu)(?:nôn\\s+ra\\s+máu|thổ\\s+huyết|ho\\s+ra\\s+máu(?:\\s+(?:sét\\s+đánh|dữ\\s+dội|nhiều))?|" +
            "đột\\s+quỵ|tai\\s+biến|liệt\\s+nửa\\s+người|yếu\\s+nửa\\s+người|tê\\s+nửa\\s+người|méo\\s+miệng|méo\\s+mặt|nói\\s+(?:ngọng|đớ)(?:\\s+đột\\s+ngột)?|" +
            "ngất\\s+xỉu|hôn\\s+mê|bất\\s+tỉnh|mất\\s+ý\\s+thức|" +
            "khó\\s+thở\\s+dữ\\s+dội|suy\\s+hô\\s+hấp\\s+cấp|tím\\s+tái|thở\\s+rít\\s+thanh\\s+quản|nghẹt\\s+thở|" +
            "đau\\s+ngực\\s+dữ\\s+dội|đau\\s+ngực\\s+trái|đau\\s+(?:thắt\\s+)?ngực\\s+lan\\s+(?:tay\\s+trái|vai\\s+trái|lên\\s+hàm)|đau\\s+thắt\\s+ngực|đè\\s+nặng\\s+lồng\\s+ngực|bóp\\s+nghẹt\\s+(?:lồng\\s+)?ngực|nhồi\\s+máu\\s+cơ\\s+tim|" +
            "sốc\\s+phản\\s+vệ|phù\\s+môi\\s+mắt|co\\s+giật\\s+(?:liên\\s+tục|kéo\\s+dài)|chấn\\s+thương\\s+sọ\\s+não|chảy\\s+máu\\s+(?:ồ\\s+ạt|không\\s+cầm))"
    );

    private static final Pattern RED_FLAG_ASCII_PATTERN = Pattern.compile(
            "(?i)(?:non\\s+ra\\s+mau|tho\\s+huyet|ho\\s+ra\\s+mau(?:\\s+(?:set\\s+danh|du\\s+doi|nhieu))?|" +
            "dot\\s+quy|tai\\s+bien|liet\\s+nua\\s+nguoi|yeu\\s+nua\\s+nguoi|te\\s+nua\\s+nguoi|meo\\s+mieng|meo\\s+mat|noi\\s+(?:ngong|do)(?:\\s+dot\\s+ngot)?|" +
            "ngat\\s+xiu|hon\\s+me|bat\\s+tinh|mat\\s+y\\s+thuc|" +
            "kho\\s+tho\\s+du\\s+doi|suy\\s+ho\\s+hap\\s+cap|tim\\s+tai|tho\\s+rit\\s+thanh\\s+quan|nghet\\s+tho|" +
            "dau\\s+nguc\\s+du\\s+doi|dau\\s+nguc\\s+trai|dau\\s+(?:that\\s+)?nguc\\s+lan\\s+(?:tay\\s+trai|vai\\s+trai|len\\s+ham)|dau\\s+that\\s+nguc|de\\s+nang\\s+long\\s+nguc|bop\\s+nghet\\s+(?:long\\s+)?nguc|nhoi\\s+mau\\s+co\\s+tim|" +
            "soc\\s+phan\\s+ve|phu\\s+moi\\s+mat|co\\s+giat\\s+(?:lien\\s+tuc|keo\\s+dai)|chan\\s+thuong\\s+so\\s+nao|chay\\s+mau\\s+(?:o\\s+at|khong\\s+cam))"
    );

    // Stage 4: Out-of-Distribution (OOD) Non-Clinical Patterns (Administrative / Billing / General / Spam)
    private static final Pattern OOD_BILLING_PATTERN = Pattern.compile(
            "(?iu)(?:bao\\s+nhiêu\\s+tiền|chi\\s+phí\\s+khám|giá\\s+tiền|bảng\\s+giá|khám\\s+hết\\s+nhiêu|" +
            "bảo\\s+hiểm\\s+y\\s+tế|bhyt|thanh\\s+toán\\s+bằng\\s+thẻ)"
    );

    private static final Pattern OOD_ADMIN_PATTERN = Pattern.compile(
            "(?iu)(?:mở\\s+cửa\\s+(?:mấy\\s+giờ|lúc\\s+nào)|giờ\\s+làm\\s+việc|địa\\s+chỉ\\s+bệnh\\s+viện|" +
            "ở\\s+đâu\\s+ạ|quầy\\s+tiếp\\s+đón|lễ\\s+tân|thủ\\s+tục\\s+nhập\\s+viện)"
    );

    private static final Pattern OOD_GENERAL_NON_MEDICAL_PATTERN = Pattern.compile(
            "(?iuU)(?:(?:viết|tạo|sửa|chạy|học)\\s+code|đoạn\\s+code|lập\\s+trình|thuật\\s+toán|\\b(?:python|javascript|typescript|reactjs|nextjs|spring\\s+boot|html|css|sql|docker|github|quicksort)\\b|" +
            "giá\\s+vàng|tỷ\\s+giá|chứng\\s+khoán|cổ\\s+phiếu|bitcoin|crypto|tiền\\s+ảo|" +
            "vay\\s+tiền|vay\\s+vốn|cho\\s+vay|lãi\\s+suất|giải\\s+ngân|thế\\s+chấp|tín\\s+dụng|quảng\\s+cáo\\s+vay|" +
            "mua\\s+vé|vé\\s+máy\\s+bay|đặt\\s+phòng\\s+khách\\s+sạn|tour\\s+du\\s+lịch|" +
            "xổ\\s+số|bóng\\s+đá|ngoại\\s+hạng\\s+anh|world\\s+cup|champions\\s+league|trận\\s+đấu|tỷ\\s+số|" +
            "dự\\s+báo\\s+thời\\s+tiết|thời\\s+tiết\\s+(?:hôm\\s+nay|ngày\\s+mai)|" +
            "giải\\s+(?:toán|phương\\s+trình)|phương\\s+trình|bậc\\s+(?:hai|nhất|ba)|tích\\s+phân|đạo\\s+hàm|" +
            "công\\s+thức\\s+nấu|cách\\s+nấu|nấu\\s+phở|nấu\\s+ăn|câu\\s+chuyện\\s+cười|truyện\\s+cười|kể\\s+chuyện)"
    );

    private static final Pattern OOD_SPAM_PATTERN = Pattern.compile(
            "(?iu)^(?:(?:alo|hello|hi|xin\\s+chào|chào\\s+bạn|test|thử\\s+nghiệm|có\\s+ai\\s+không|123|abc|[0-9]+)\\s*)+[.!? ]*$"
    );

    private static final Pattern GIBBERISH_CONSONANT_RUN_PATTERN = Pattern.compile(
            "(?i)[bcdfghjklmnpqrstvwxz]{5,}"
    );

    // Common medical slang and abbreviations map (Precompiled with UNICODE_CHARACTER_CLASS)
    private static final List<Map.Entry<Pattern, String>> PRECOMPILED_SLANG_RULES = new ArrayList<>();
    static {
        Map<String, String> slang = new LinkedHashMap<>();
        slang.put("\\b(?:k|ko|khong)\\b", "không");
        slang.put("\\b(?:bs|bsi)\\b", "bác sĩ");
        slang.put("\\b(?:bn|bnhan)\\b", "bệnh nhân");
        slang.put("\\b(?:bv|b.vien)\\b", "bệnh viện");
        slang.put("\\b(?:pk|p.kham)\\b", "phòng khám");
        slang.put("\\bchongs\\s+mat\\b", "chóng mặt");
        slang.put("\\bchong\\s+mat\\b", "chóng mặt");
        slang.put("\\bdau\\s+da\\s+day\\b", "đau dạ dày");
        slang.put("\\bdau\\s+bung\\s+quan\\b", "đau bụng quặn");
        slang.put("\\bdau\\s+bung\\b", "đau bụng");
        slang.put("\\bquan\\b", "quặn");
        slang.put("\\bsot\\b", "sốt");
        slang.put("\\bmet\\s+moi\\b", "mệt mỏi");
        slang.put("\\bkho\\s+tho\\b", "khó thở");
        slang.put("\\bkho\\s+ngu\\b", "khó ngủ");
        slang.put("\\bmat\\s+ngu\\b", "mất ngủ");
        slang.put("\\btuc\\s+nguc\\b", "tức ngực");
        slang.put("\\bdau\\s+nguc\\b", "đau ngực");
        slang.put("\\bdau\\s+dau\\b", "đau đầu");
        slang.put("\\bnhuc\\s+dau\\b", "nhức đầu");
        slang.put("\\bdau\\s+hong\\b", "đau họng");
        slang.put("\\bdau\\s+lung\\b", "đau lưng");
        slang.put("\\bdau\\s+khop\\b", "đau khớp");
        slang.put("\\btieu\\s+chay\\b", "tiêu chảy");
        slang.put("\\btieu\\s+buot\\b", "tiểu buốt");
        slang.put("\\bphat\\s+ban\\b", "phát ban");
        slang.put("\\bme\\s+day\\b", "mề đay");
        slang.put("\\bnghet\\s+mui\\b", "nghẹt mũi");
        slang.put("\\bo\\s+chua\\b", "ợ chua");
        slang.put("\\bnoi\\s+do\\b", "nói đớ");
        slang.put("\\bnoi\\s+ngong\\b", "nói ngọng");
        slang.put("\\bliet\\s+nua\\s+nguoi\\b", "liệt nửa người");
        slang.put("\\bmeo\\s+mieng\\b", "méo miệng");
        slang.put("\\bngat\\s+xiu\\b", "ngất xỉu");
        slang.put("\\bnon\\s+ra\\s+mau\\b", "nôn ra máu");
        slang.put("\\btim\\s+tai\\b", "tím tái");
        slang.put("\\bva\\s+mo\\s+hoi\\b", "vã mồ hôi");
        slang.put("\\bchay\\s+mau\\b", "chảy máu");
        slang.put("\\bviem\\s+hong\\b", "viêm họng");
        slang.put("\\bbuon\\s+non\\b", "buồn nôn");
        slang.put("\\btieu\\s+duong\\b", "tiểu đường");
        slang.put("\\bhuyet\\s+ap\\s+cao\\b", "huyết áp cao");
        slang.put("\\bdau\\s+nhuc\\s+xuong\\s+khop\\b", "đau nhức xương khớp");
        slang.put("\\btim\\s+dap\\s+nhanh\\b", "tim đập nhanh");
        slang.put("\\bhoi\\s+hop\\b", "hồi hộp");

        for (Map.Entry<String, String> entry : slang.entrySet()) {
            Pattern p = Pattern.compile(entry.getKey(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS);
            PRECOMPILED_SLANG_RULES.add(Map.entry(p, entry.getValue()));
        }
    }

    // Negation marker regex (Vietnamese NegEx triggers; excludes persistence phrases like "không đỡ", "không hạ", "không cầm")
    private static final Pattern NEGATION_TRIGGER_PATTERN = Pattern.compile(
            "(?iuU)(?:không\\s+bị|khong\\s+bi|không\\s+có|khong\\s+co|chưa\\s+từng|chua\\s+tung|" +
            "không\\s+hề|khong\\s+he|không\\s+thấy|khong\\s+thay|" +
            "\\b(?:không|khong)(?!\\s+(?:đỡ|do|hạ|ha|giảm|giam|dứt|dut|cầm|cam|ngớt|ngot|hết|het|chỉ|chi))\\b|" +
            "\\b(?:chẳng|chang)\\b(?!\\s+(?:đỡ|giảm|hết|chỉ))|" +
            "\\b(?:hết)(?!\\s+(?:bao\\s+nhiêu|nhiêu|tiền))\\b|" +
            "loại\\s+trừ|loai\\s+tru|âm\\s+tính\\s+với)"
    );

    // Pivot markers that transition from a negated clause back to an affirmed symptom
    private static final Pattern PIVOT_AFFIRM_SPLIT_PATTERN = Pattern.compile(
            "(?iuU)\\s+(?=(?:chỉ\\b(?!\\s*(?:số|định|tiêu|dẫn|thị|huy))|mà\\s+(?:chỉ|bị|thấy|có|đau|nhức|sốt|ho|lại)))"
    );

    private static final Pattern DIACRITICS_PATTERN = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private static final Pattern CLINICAL_SUBSTANCE_ACCENTED_PATTERN = Pattern.compile(
            "(?iuU)(?:\\b(?:đau|nhức|sốt|ho|ngứa|mệt|viêm|tức|tim|bụng|khớp|nôn|ói|sưng|phù|tê|liệt|ngất|choáng|chảy\\s+máu|xuất\\s+huyết|co\\s+giật|tím\\s+tái|dị\\s+ứng|huyết\\s+áp|tiểu\\s+đường|tiêu\\s+chảy|táo\\s+bón|phát\\s+ban|mề\\s+đay|chóng\\s+mặt|buồn\\s+nôn|khó\\s+thở|nổi\\s+mẩn|mất\\s+ngủ|khó\\s+ngủ|hồi\\s+hộp|đánh\\s+trống\\s+ngực|khò\\s+khè|đờm|ợ\\s+chua|ợ\\s+nóng|vàng\\s+da|tiểu\\s+buốt|tiểu\\s+rắt|tiểu\\s+đêm|khát\\s+nước|sụt\\s+cân|nghẹt\\s+mũi|sổ\\s+mũi|ù\\s+tai|mờ\\s+mắt|đột\\s+quỵ|tai\\s+biến|méo\\s+miệng|nói\\s+ngọng|nói\\s+đớ|kinh\\s+nguyệt|khí\\s+hư|trễ\\s+kinh|có\\s+bầu|thai|trật\\s+khớp|bong\\s+gân|gãy\\s+xương|chấn\\s+thương|vã\\s+mồ\\s+hôi|cứng\\s+khớp|mụn|vảy\\s+nến|zona)\\b)"
    );

    private static final Pattern CLINICAL_SUBSTANCE_ASCII_PATTERN = Pattern.compile(
            "(?i)\\b(?:dau\\s+dau|dau\\s+bung|dau\\s+nguc|dau\\s+da\\s+day|dau\\s+hong|dau\\s+lung|dau\\s+khop|nhuc\\s+dau|kho\\s+tho|chong\\s+mat|buon\\s+non|bun\\s+non|tieu\\s+chay|phat\\s+ban|me\\s+day|noi\\s+man|mat\\s+ngu|kho\\s+ngu|hoi\\s+hop|tuc\\s+nguc|liet\\s+nua\\s+nguoi|meo\\s+mieng|noi\\s+ngong|noi\\s+do|non\\s+ra\\s+mau|tim\\s+tai|ngat\\s+xiu|viem\\s+hong|tieu\\s+buot|tieu\\s+dem|khat\\s+nuoc|sut\\s+can|huyet\\s+ap|tieu\\s+duong|chay\\s+mau|co\\s+giat|soc\\s+phan\\s+ve|tre\\s+kinh|kinh\\s+nguyet|cung\\s+khop|so\\s+mui|nghet\\s+mui|u\\s+tai|mo\\s+mat|va\\s+mo\\s+hoi|trat\\s+khop|bong\\s+gan|gay\\s+xuong)\\b"
    );

    // Compound complaint separators (Stage 5)
    private static final Pattern COMPOUND_SPLIT_PATTERN = Pattern.compile(
            "(?iu)(?:\\s+đồng\\s+thời\\s+|\\s+kèm\\s+theo\\s+(?:đó\\s+là\\s+)?|\\s+với\\s+lại\\s+|\\s+bên\\s+cạnh\\s+đó\\s+|\\s+ngoài\\s+ra\\s+|\\s+cộng\\s+thêm\\s+|;\\s+)"
    );

    /**
     * Executes the comprehensive 5-stage input defense pipeline.
     */
    public ClinicalQueryDefenseResult analyzeAndDefend(String rawQuery) {
        if (rawQuery == null || rawQuery.isBlank()) {
            return new ClinicalQueryDefenseResult("");
        }

        ClinicalQueryDefenseResult result = new ClinicalQueryDefenseResult(rawQuery);
        String text = rawQuery.trim();

        // -------------------------------------------------------------
        // STAGE 2: Slang & Typo Normalization
        // -------------------------------------------------------------
        String normalized = normalizeSlangAndTypos(text);
        result.setSanitizedQuery(normalized);

        // -------------------------------------------------------------
        // STAGE 3: Vietnamese NegEx (Affirmed vs Negated Symptoms)
        // -------------------------------------------------------------
        NegationExtractionResult negEx = extractNegationAndAffirmation(normalized);
        result.setAffirmedSymptoms(negEx.affirmedClauses);
        result.setNegatedSymptoms(negEx.negatedClauses);

        // -------------------------------------------------------------
        // STAGE 1 (NegEx-Aware): Red-Flag Emergency Screening on Affirmed Clauses
        // -------------------------------------------------------------
        for (String clause : negEx.affirmedClauses) {
            String emergencyMarker = findAffirmedRedFlag(clause);
            if (emergencyMarker != null) {
                result.setEmergencyRedFlag(true);
                result.setEmergencyWarning(
                        "Phát hiện triệu chứng cấp cứu nguy kịch: '" + emergencyMarker + "'. " +
                        "Vui lòng gọi ngay Cấp Cứu 115 hoặc di chuyển tới Bệnh viện gần nhất lập tức! Không nên chờ lịch khám phòng khám thông thường."
                );
                log.warn("🚨 [RED-FLAG EMERGENCY INTERCEPTED] Query: '{}' matched affirmed trigger: '{}'", text, emergencyMarker);
                break;
            }
        }

        // Construct optimized clinical query strictly from affirmed clinical complaints
        String optimizedQuery = !negEx.affirmedClauses.isEmpty()
                ? String.join(". ", negEx.affirmedClauses)
                : normalized;
        result.setOptimizedClinicalQuery(optimizedQuery);

        // -------------------------------------------------------------
        // STAGE 4: Out-of-Distribution (OOD) Intent Gate
        // -------------------------------------------------------------
        boolean isBilling = OOD_BILLING_PATTERN.matcher(normalized).find();
        boolean isAdmin = OOD_ADMIN_PATTERN.matcher(normalized).find();
        boolean isGeneralNonMedical = OOD_GENERAL_NON_MEDICAL_PATTERN.matcher(normalized).find();
        boolean isSpam = isSpamOrGibberish(normalized);

        // Only mark OOD if there are NO substantial clinical affirmed symptoms and no emergency red flag
        boolean hasClinicalSubstance = hasClinicalSubstance(optimizedQuery) || hasClinicalSubstance(normalized);

        if ((isBilling || isAdmin || isGeneralNonMedical || isSpam) && !hasClinicalSubstance && !result.isEmergencyRedFlag()) {
            result.setOutOfDomain(true);
            if (isBilling) {
                result.setOodGuidance("Câu hỏi liên quan đến chi phí / viện phí / BHYT. Vui lòng tham khảo bảng giá dịch vụ hoặc liên hệ Bộ phận Thu ngân.");
            } else if (isAdmin) {
                result.setOodGuidance("Câu hỏi liên quan đến giờ khám / thủ tục hành chính. Vui lòng liên hệ Quầy tiếp đón Bệnh viện để được hướng dẫn.");
            } else if (isGeneralNonMedical) {
                result.setOodGuidance("Nội dung không thuộc phạm vi tư vấn y khoa. Vui lòng mô tả các triệu chứng sức khỏe cụ thể để hệ thống hỗ trợ phân luồng và gợi ý bác sĩ phù hợp.");
            } else {
                result.setOodGuidance("Tin nhắn không chứa triệu chứng bệnh cụ thể. Vui lòng mô tả chi tiết biểu hiện khó chịu để hệ thống tìm kiếm bác sĩ phù hợp.");
            }
            log.info("ℹ️ [OOD NON-CLINICAL QUERY] Query '{}' flagged as out-of-domain (guidance: {})", text, result.getOodGuidance());
        }

        // -------------------------------------------------------------
        // STAGE 5: Multi-Symptom Decomposition
        // -------------------------------------------------------------
        String[] compoundParts = COMPOUND_SPLIT_PATTERN.split(optimizedQuery);
        List<String> subQueries = new ArrayList<>();
        for (String part : compoundParts) {
            String cleanPart = part.trim();
            if (cleanPart.length() >= 3) {
                subQueries.add(cleanPart);
            }
        }
        result.setSubQueries(subQueries.isEmpty() ? List.of(optimizedQuery) : subQueries);

        return result;
    }

    /**
     * Replaces common abbreviations, slang, and typo tokens with standard medical Vietnamese.
     */
    public String normalizeSlangAndTypos(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }
        String result = text;
        for (Map.Entry<Pattern, String> entry : PRECOMPILED_SLANG_RULES) {
            result = entry.getKey().matcher(result).replaceAll(entry.getValue());
        }
        return result;
    }

    /**
     * Segments sentences into affirmative clauses vs negated clauses using Vietnamese negation triggers.
     * Supports contrastive conjunctions ("nhưng", "tuy nhiên", ...) AND inline pivots ("chỉ đau bụng", "mà chỉ ...").
     */
    private NegationExtractionResult extractNegationAndAffirmation(String text) {
        NegationExtractionResult res = new NegationExtractionResult();

        // Split on major contrastive conjunctions or sentence boundaries
        String[] primaryClauses = text.split("(?iu)(?:[.,;?!]+|\\s+(?:nhưng\\s+mà|nhưng|tuy\\s+nhiên|mặc\\s+dù|song|thay\\s+vào\\s+đó|chứ)\\s+)");

        for (String rawPrimary : primaryClauses) {
            String primary = rawPrimary.trim();
            if (primary.length() < 2) continue;

            // Split negated-then-affirmed inline pivots (e.g. "không sốt không ho chỉ đau bụng")
            String[] subClauses = PIVOT_AFFIRM_SPLIT_PATTERN.split(primary);
            for (String rawClause : subClauses) {
                String clause = rawClause.trim();
                if (clause.length() < 2) continue;

                Matcher matcher = NEGATION_TRIGGER_PATTERN.matcher(clause);
                if (matcher.find()) {
                    String prefixBeforeNeg = clause.substring(0, matcher.start()).trim();
                    if (prefixBeforeNeg.length() >= 3 && hasClinicalSubstance(prefixBeforeNeg)) {
                        res.affirmedClauses.add(prefixBeforeNeg);
                        String negatedTail = clause.substring(matcher.start()).trim();
                        if (negatedTail.length() >= 2) {
                            res.negatedClauses.add(negatedTail);
                        }
                    } else {
                        res.negatedClauses.add(clause);
                    }
                } else {
                    res.affirmedClauses.add(clause);
                }
            }
        }

        return res;
    }

    private String findAffirmedRedFlag(String clause) {
        if (clause == null || clause.isBlank()) {
            return null;
        }
        Matcher rawMatcher = RED_FLAG_PATTERN.matcher(clause);
        if (rawMatcher.find()) {
            String prefix = clause.substring(0, rawMatcher.start());
            if (!NEGATION_TRIGGER_PATTERN.matcher(prefix).find()) {
                return rawMatcher.group();
            }
        }
        String asciiClause = stripAccents(clause);
        Matcher asciiMatcher = RED_FLAG_ASCII_PATTERN.matcher(asciiClause);
        if (asciiMatcher.find()) {
            String prefix = asciiClause.substring(0, asciiMatcher.start());
            if (!NEGATION_TRIGGER_PATTERN.matcher(prefix).find()) {
                return asciiMatcher.group();
            }
        }
        return null;
    }

    private boolean isSpamOrGibberish(String text) {
        if (text == null || text.isBlank()) {
            return true;
        }
        if (OOD_SPAM_PATTERN.matcher(text).matches()) {
            return true;
        }
        if (GIBBERISH_CONSONANT_RUN_PATTERN.matcher(text).find()) {
            return true;
        }
        // Pure symbols/numbers with fewer than 2 letters
        String lettersOnly = text.replaceAll("[^\\p{L}]", "");
        return lettersOnly.length() < 2;
    }

    /**
     * Determines whether text contains clinical complaint keywords rather than pure noise.
     */
    private boolean hasClinicalSubstance(String query) {
        if (query == null || query.isBlank()) {
            return false;
        }
        if (CLINICAL_SUBSTANCE_ACCENTED_PATTERN.matcher(query).find()) {
            return true;
        }
        String ascii = stripAccents(query);
        return CLINICAL_SUBSTANCE_ASCII_PATTERN.matcher(ascii).find();
    }

    private String stripAccents(String input) {
        if (input == null) return "";
        String decomposed = Normalizer.normalize(input, Normalizer.Form.NFD);
        return DIACRITICS_PATTERN.matcher(decomposed).replaceAll("")
                .replace('đ', 'd')
                .replace('Đ', 'D');
    }

    private static class NegationExtractionResult {
        List<String> affirmedClauses = new ArrayList<>();
        List<String> negatedClauses = new ArrayList<>();
    }
}
