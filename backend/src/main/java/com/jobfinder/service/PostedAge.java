package com.jobfinder.service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Converts "Posted 3 months ago" style text into an approximate age in days for sorting (unknown = last). */
public final class PostedAge {

    private static final Pattern AGO = Pattern.compile("(?i)(an?|\\d+)\\s+(day|week|month|year)s?\\s+ago");

    private PostedAge() {
    }

    public static int days(String posted) {
        if (posted == null) {
            return Integer.MAX_VALUE;
        }
        String p = posted.toLowerCase();
        if (p.contains("today") || p.contains("just")) {
            return 0;
        }
        if (p.contains("yesterday")) {
            return 1;
        }
        Matcher m = AGO.matcher(posted);
        if (!m.find()) {
            return Integer.MAX_VALUE;
        }
        int n = m.group(1).toLowerCase().startsWith("a") ? 1 : Integer.parseInt(m.group(1));
        return switch (m.group(2).toLowerCase()) {
            case "day" -> n;
            case "week" -> n * 7;
            case "month" -> n * 30;
            default -> n * 365;
        };
    }
}
