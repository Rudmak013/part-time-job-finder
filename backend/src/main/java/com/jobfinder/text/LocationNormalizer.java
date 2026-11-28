package com.jobfinder.text;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns the different location formats written by the five crawlers into "City, ON".
 *
 * Examples from the dataset:
 *   "SANDWICH ST S, Amhertsburg, Ontario"                       -> Amherstburg, ON
 *   "93 WYANDOTTE STREET EAST, WINDSOR ON N9A 3H1, Canada"       -> Windsor, ON
 *   "2000 Talbot Road West, Windsor, ON, N9A 6S4"                -> Windsor, ON
 *   "Markham, Ontario"                                           -> Markham, ON
 * The regular expressions recognise the province and the Canadian postal code.
 */
public final class LocationNormalizer {

    public record Location(String city, String province) {
        public String display() {
            if (city == null || city.isBlank()) {
                return province == null ? "" : province;
            }
            return province == null ? city : city + ", " + province;
        }
    }

    // A9A 9A9 Canadian postal code
    public static final Pattern POSTAL_CODE = Pattern.compile("\\b[A-Za-z]\\d[A-Za-z] ?\\d[A-Za-z]\\d\\b");
    // "WINDSOR ON N9A 3H1" -> city before the province code
    private static final Pattern CITY_THEN_PROVINCE = Pattern.compile("^([A-Za-z .'-]+?)\\s+(ON|ONTARIO)\\b.*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern PROVINCE_ONLY = Pattern.compile("^(ON|ONTARIO)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern HAS_DIGIT = Pattern.compile("\\d");

    // Spelling fixes for known crawler typos (the dataset spells Amherstburg "Amhertsburg")
    private static final Map<String, String> FIXES = Map.of("amhertsburg", "Amherstburg");

    private LocationNormalizer() {
    }

    public static Location normalize(String raw) {
        if (TextNormalizer.isMissing(raw)) {
            return new Location("", null);
        }
        String[] parts = raw.split(",");
        String city = null;
        String province = null;
        for (int i = 0; i < parts.length; i++) {
            String part = POSTAL_CODE.matcher(parts[i]).replaceAll("").trim();
            if (part.isEmpty() || part.equalsIgnoreCase("canada")) {
                continue;
            }
            if (PROVINCE_ONLY.matcher(part).matches()) {
                province = "ON";
                if (city == null && i > 0) {
                    city = lastCityCandidate(parts, i);
                }
                continue;
            }
            Matcher m = CITY_THEN_PROVINCE.matcher(part);
            if (m.matches() && !HAS_DIGIT.matcher(m.group(1)).find()) {
                city = m.group(1).trim();
                province = "ON";
            }
        }
        if (city == null) {
            // No province found: use the last part without digits
            for (int i = parts.length - 1; i >= 0; i--) {
                String p = POSTAL_CODE.matcher(parts[i]).replaceAll("").trim();
                if (!p.isEmpty() && !HAS_DIGIT.matcher(p).find() && !p.equalsIgnoreCase("canada")) {
                    city = p;
                    break;
                }
            }
        }
        return new Location(titleCase(fix(city)), province);
    }

    private static String lastCityCandidate(String[] parts, int provinceIndex) {
        for (int j = provinceIndex - 1; j >= 0; j--) {
            String p = parts[j].trim();
            if (!p.isEmpty() && !HAS_DIGIT.matcher(p).find()) {
                return p;
            }
        }
        return null;
    }

    private static String fix(String city) {
        if (city == null) {
            return "";
        }
        return FIXES.getOrDefault(city.toLowerCase(Locale.ROOT), city);
    }

    static String titleCase(String s) {
        if (s == null || s.isBlank()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String w : s.trim().toLowerCase(Locale.ROOT).split("\\s+")) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
    }
}
