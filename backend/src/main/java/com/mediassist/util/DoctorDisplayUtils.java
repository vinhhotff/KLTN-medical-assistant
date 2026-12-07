package com.mediassist.util;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Shared formatting and sanitization helpers for doctor public display fields
 * (deduplicating repeated leading academic titles and blocking deprecated storage URLs).
 */
public final class DoctorDisplayUtils {

    private static final List<String> LEGACY_BLOCKED_AVATAR_SUBSTRINGS = List.of(
            "supabase.co",
            "photo-1594824813576-a4c330df3d85"
    );

    private DoctorDisplayUtils() {
    }

    /**
     * Sanitize avatar URL: strip blanks and block legacy deprecated Supabase URLs
     * or known broken third-party portrait links so clients fall back to local clinical SVGs.
     */
    public static String sanitizeAvatarUrl(String avatarUrl) {
        if (avatarUrl == null || avatarUrl.isBlank()) {
            return null;
        }
        String trimmed = avatarUrl.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        for (String blocked : LEGACY_BLOCKED_AVATAR_SUBSTRINGS) {
            if (lower.contains(blocked)) {
                return null;
            }
        }
        return trimmed;
    }

    /**
     * Remove duplicate leading academic title from fullName when both academicTitle
     * and fullName carry the prefix (e.g., "BS.CKII" + "BS.CKII Le Hoang Quan" -> "Le Hoang Quan").
     */
    public static String stripDuplicateAcademicTitle(String fullName, String academicTitle) {
        if (fullName == null) {
            return "";
        }
        String current = fullName.trim();
        if (current.isEmpty() || academicTitle == null || academicTitle.isBlank()) {
            return current;
        }

        List<String> tokens = Arrays.stream(academicTitle.trim().split("[\\s.]+"))
                .map(String::trim)
                .filter(t -> !t.isEmpty())
                .collect(Collectors.toList());
        if (tokens.isEmpty()) {
            return current;
        }

        String tokenPattern = tokens.stream()
                .map(Pattern::quote)
                .collect(Collectors.joining("[\\s.]*"));
        Pattern prefixPattern = Pattern.compile(
                "^[\\s.]*" + tokenPattern + "\\.?(?:\\s+|$)",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
        );

        while (true) {
            Matcher matcher = prefixPattern.matcher(current);
            if (!matcher.find()) {
                break;
            }
            String stripped = current.substring(matcher.end()).trim();
            if (stripped.isEmpty() || stripped.equals(current)) {
                break;
            }
            current = stripped;
        }
        return current;
    }

    public static String formatTitleAndName(String academicTitle, String fullName) {
        return formatTitleAndName(academicTitle, fullName, "BS");
    }

    public static String formatTitleAndName(String academicTitle, String fullName, String fallbackTitle) {
        String effectiveTitle = (academicTitle != null && !academicTitle.isBlank())
                ? academicTitle.trim()
                : (fallbackTitle != null ? fallbackTitle.trim() : "");
        String cleanName = stripDuplicateAcademicTitle(fullName, effectiveTitle);
        if (effectiveTitle.isEmpty()) {
            return cleanName;
        }
        if (cleanName.isEmpty()) {
            return effectiveTitle;
        }
        return effectiveTitle + " " + cleanName;
    }
}
