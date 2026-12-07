package com.mediassist.service;

import com.mediassist.model.entity.PatientProfile;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Builds strictly PII-free clinical context blocks from a {@link PatientProfile}
 * for AI triage / RAG prompts and extracts canonical Vietnamese city/province labels.
 */
public class PatientClinicalContextBuilder {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private static final Set<String> GENERAL_PLACEHOLDERS = Set.of(
            "chua ghi nhan",
            "chua xac dinh",
            "chua co",
            "chua ro",
            "khong",
            "khong co",
            "khong ro",
            "khong biet",
            "khong co di ung",
            "khong di ung",
            "none",
            "n/a",
            "na",
            "nil",
            "null",
            "unknown",
            "-",
            "--",
            "."
    );

    private static final Set<String> BLOOD_GROUP_PLACEHOLDERS = Set.of(
            "chua xac dinh",
            "chua ghi nhan",
            "chua ro",
            "khong",
            "khong ro",
            "none",
            "n/a",
            "na",
            "unknown",
            "-",
            "--"
    );

    public record PatientClinicalContext(
            String promptBlock,
            List<String> activeItems,
            String profileLocation
    ) {
        public PatientClinicalContext {
            promptBlock = promptBlock != null ? promptBlock : "";
            activeItems = activeItems != null ? List.copyOf(activeItems) : List.of();
        }

        public boolean hasClinicalContext() {
            return promptBlock != null && !promptBlock.isBlank();
        }
    }

    /**
     * Extracts strictly PII-free clinical attributes (age, gender, blood group, allergies, medical history)
     * from the patient profile. Never includes fullName, phone, email, citizenId, healthInsuranceNumber,
     * patientCode, or street address in {@code promptBlock} or {@code activeItems}.
     */
    public static PatientClinicalContext fromProfile(PatientProfile profile) {
        if (profile == null) {
            return new PatientClinicalContext("", List.of(), null);
        }

        List<String> lines = new ArrayList<>();
        List<String> activeItems = new ArrayList<>();

        LocalDate dob = profile.getDateOfBirth();
        if (dob != null) {
            LocalDate today = LocalDate.now();
            if (!dob.isAfter(today)) {
                int age = Period.between(dob, today).getYears();
                lines.add("Tuổi: " + age);
                activeItems.add("Tuổi");
            }
        }

        String normalizedGender = normalizeGender(profile.getGender());
        if (normalizedGender != null) {
            lines.add("Giới tính: " + normalizedGender);
            activeItems.add("Giới tính");
        }

        String bloodGroup = cleanNonPlaceholder(profile.getBloodGroup(), BLOOD_GROUP_PLACEHOLDERS);
        if (bloodGroup != null) {
            lines.add("Nhóm máu: " + bloodGroup);
            activeItems.add("Nhóm máu");
        }

        String allergies = cleanNonPlaceholder(profile.getAllergies(), GENERAL_PLACEHOLDERS);
        if (allergies != null) {
            lines.add("Dị ứng: " + allergies);
            activeItems.add("Dị ứng");
        }

        String medicalHistory = cleanNonPlaceholder(profile.getMedicalHistory(), GENERAL_PLACEHOLDERS);
        if (medicalHistory != null) {
            lines.add("Tiền sử bệnh lý: " + medicalHistory);
            activeItems.add("Tiền sử bệnh");
        }

        String promptBlock = lines.isEmpty() ? "" : String.join("; ", lines);
        String profileLocation = (profile.getAddress() != null && !profile.getAddress().isBlank())
                ? profile.getAddress().trim()
                : null;

        return new PatientClinicalContext(promptBlock, activeItems, profileLocation);
    }

    /**
     * Extracts a clean canonical Vietnam city or province name from a raw address string
     * using accent-insensitive matching. Returns the trimmed address if unrecognized, or {@code null} if blank.
     */
    public static String extractCityLabel(String address) {
        if (address == null || address.isBlank()) {
            return null;
        }
        String trimmed = address.trim();
        String norm = normalizeAscii(trimmed);

        if (norm.contains("quy nhon") || norm.contains("qui nhon")) return "Quy Nhơn";
        if (norm.contains("binh dinh")) return "Bình Định";
        if (norm.contains("ho chi minh") || norm.contains("tp.hcm") || norm.contains("tphcm")
                || containsWord(norm, "hcm") || norm.contains("sai gon")) {
            return "TP. Hồ Chí Minh";
        }
        if (norm.contains("ha noi") || norm.contains("hanoi")) return "Hà Nội";
        if (norm.contains("da nang") || norm.contains("danang")) return "Đà Nẵng";
        if (norm.contains("can tho")) return "Cần Thơ";
        if (norm.contains("hai phong")) return "Hải Phòng";
        if (norm.contains("nha trang")) return "Nha Trang";
        if (norm.contains("khanh hoa")) return "Khánh Hòa";
        if (norm.contains("thua thien hue") || containsWord(norm, "hue")) return "Huế";
        if (norm.contains("da lat") || norm.contains("dalat")) return "Đà Lạt";
        if (norm.contains("lam dong")) return "Lâm Đồng";
        if (norm.contains("binh duong") || norm.contains("thu dau mot")) return "Bình Dương";
        if (norm.contains("pleiku")) return "Pleiku";
        if (norm.contains("gia lai")) return "Gia Lai";
        if (norm.contains("hoi an")) return "Hội An";
        if (norm.contains("tam ky")) return "Tam Kỳ";
        if (norm.contains("quang nam")) return "Quảng Nam";
        if (norm.contains("bien hoa")) return "Biên Hòa";
        if (norm.contains("dong nai")) return "Đồng Nai";
        if (norm.contains("vung tau") || norm.contains("ba ria")) return "Vũng Tàu";
        if (norm.contains("thanh hoa")) return "Thanh Hóa";
        if (norm.contains("tp vinh") || norm.contains("tp. vinh") || norm.contains("thanh pho vinh")
                || (containsWord(norm, "vinh")
                && !norm.contains("vinh long")
                && !norm.contains("vinh phuc")
                && !norm.contains("vinh yen")
                && !norm.contains("tra vinh")
                && !norm.contains("vinhomes"))) {
            return "Vinh";
        }
        if (norm.contains("nghe an")) return "Nghệ An";
        if (norm.contains("ha long")) return "Hạ Long";
        if (norm.contains("quang ninh")) return "Quảng Ninh";

        // District-level fallbacks for Hà Nội & TP. Hồ Chí Minh
        if (norm.contains("dong da") || norm.contains("hoan kiem") || norm.contains("cau giay")
                || norm.contains("ba dinh") || norm.contains("hai ba trung")) {
            return "Hà Nội";
        }
        if (containsWord(norm, "quan 1") || containsWord(norm, "quan 3") || containsWord(norm, "quan 5")
                || containsWord(norm, "quan 10") || norm.contains("binh thanh") || norm.contains("thu duc")) {
            return "TP. Hồ Chí Minh";
        }

        return trimmed;
    }

    private static String normalizeGender(String rawGender) {
        if (rawGender == null || rawGender.isBlank()) {
            return null;
        }
        String norm = normalizeAscii(rawGender);
        return switch (norm) {
            case "male", "nam" -> "Nam";
            case "female", "nu" -> "Nữ";
            case "other", "khac" -> "Khác";
            default -> null;
        };
    }

    private static String cleanNonPlaceholder(String rawValue, Set<String> placeholders) {
        if (rawValue == null || rawValue.isBlank()) {
            return null;
        }
        String trimmed = rawValue.trim();
        String norm = normalizeAscii(trimmed);
        if (norm.isEmpty() || placeholders.contains(norm)) {
            return null;
        }
        return trimmed;
    }

    static String normalizeAscii(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }
        String decomposed = Normalizer.normalize(input.trim(), Normalizer.Form.NFD);
        String stripped = COMBINING_MARKS.matcher(decomposed).replaceAll("");
        return stripped
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static boolean containsWord(String text, String word) {
        int idx = text.indexOf(word);
        while (idx >= 0) {
            boolean startOk = (idx == 0) || !Character.isLetterOrDigit(text.charAt(idx - 1));
            int end = idx + word.length();
            boolean endOk = (end == text.length()) || !Character.isLetterOrDigit(text.charAt(end));
            if (startOk && endOk) {
                return true;
            }
            idx = text.indexOf(word, idx + 1);
        }
        return false;
    }
}
