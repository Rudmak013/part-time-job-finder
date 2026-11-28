package com.jobfinder.regex;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finding patterns in job text with regular expressions.
 *
 * Job-specific patterns (wages, employment types, shifts, posting age, postal codes) are new
 * for the final project; dates, URLs, phones, emails and prices reuse Rudra's A4 TextExtractor.
 * Results are used to fill missing fields of crawled postings (job type, wage) and are shown
 * on the job page.
 */
public final class PatternFinder {

    // $16.55/hour, $17 per hour, $15.50 - $18.00 an hour, 16.55/hr, $2,000/month
    public static final Pattern WAGE = Pattern.compile(
            "(?i)(?<![\\w.])\\$?\\s?(\\d{1,3}(?:,\\d{3})*(?:\\.\\d{1,2})?)"
            + "(?:\\s?(?:-|to|\\u2013)\\s?\\$?\\s?(\\d{1,3}(?:,\\d{3})*(?:\\.\\d{1,2})?))?"
            + "\\s?(?:/|per|an|a)\\s?(hour|hr|h|year|yr|annum|month|week)\\b");

    // Part-time, PT, full time, seasonal, temporary, casual, permanent
    public static final Pattern JOB_TYPE = Pattern.compile(
            "(?i)\\b(part[- ]?time|full[- ]?time|seasonal|temporary|casual|permanent|contract|internship|\\bPT\\b|\\bFT\\b)\\b");

    // Overnight, weekend, evening, morning, day shift
    public static final Pattern SHIFT = Pattern.compile(
            "(?i)\\b(overnight|weekends?|evenings?|mornings?|nights?|day shift|afternoons?|flexible hours)\\b");

    // "Posted 3 months ago", "Posted a month ago", "Posted 5 days ago", "Posted today"
    public static final Pattern POSTED_AGO = Pattern.compile(
            "(?i)posted\\s+(today|yesterday|(an?|\\d+)\\s+(day|week|month|year)s?\\s+ago)");

    // Canadian postal code inside text
    public static final Pattern POSTAL_CODE = Pattern.compile("\\b[A-Za-z]\\d[A-Za-z] ?\\d[A-Za-z]\\d\\b");

    private PatternFinder() {
    }

    /** All pattern groups found in a text, for the job page and the regex demo endpoint. */
    public static Map<String, List<String>> findAll(String text) {
        String t = text == null ? "" : text;
        Map<String, List<String>> found = new LinkedHashMap<>();
        found.put("wages", findWages(t));
        found.put("jobTypes", findJobTypes(t));
        found.put("shifts", distinct(SHIFT, t));
        found.put("postedAgo", distinct(POSTED_AGO, t));
        found.put("postalCodes", distinct(POSTAL_CODE, t));
        found.put("dates", TextExtractor.findDates(t));
        found.put("urls", TextExtractor.findUrls(t));
        found.put("phones", TextExtractor.findPhoneNumbers(t));
        found.put("emails", TextExtractor.findEmails(t));
        found.put("prices", TextExtractor.findPrices(t));
        return found;
    }

    public static List<String> findWages(String text) {
        List<String> wages = new ArrayList<>();
        Matcher m = WAGE.matcher(text == null ? "" : text);
        while (m.find()) {
            wages.add(m.group().trim());
        }
        return wages;
    }

    /** Lowest hourly wage mentioned in the text, or null. Yearly/monthly amounts are ignored. */
    public static Double lowestHourlyWage(String text) {
        Double lowest = null;
        Matcher m = WAGE.matcher(text == null ? "" : text);
        while (m.find()) {
            String unit = m.group(3).toLowerCase(Locale.ROOT);
            if (!unit.startsWith("h")) {
                continue;
            }
            try {
                double value = Double.parseDouble(m.group(1).replace(",", ""));
                // Sanity bounds so "5/h" in a URL or "300/hour" typos are not taken as wages
                if (value >= 10 && value <= 100 && (lowest == null || value < lowest)) {
                    lowest = value;
                }
            } catch (NumberFormatException ignored) {
                // not a number; skip
            }
        }
        return lowest;
    }

    /** Employment types normalized to "Part-time", "Full-time", "Seasonal", ... */
    public static List<String> findJobTypes(String text) {
        Set<String> types = new LinkedHashSet<>();
        Matcher m = JOB_TYPE.matcher(text == null ? "" : text);
        while (m.find()) {
            types.add(normalizeJobType(m.group(1)));
        }
        return new ArrayList<>(types);
    }

    public static String normalizeJobType(String raw) {
        String s = raw.toLowerCase(Locale.ROOT).replace(" ", "-");
        if (s.equals("pt") || s.startsWith("part")) return "Part-time";
        if (s.equals("ft") || s.startsWith("full")) return "Full-time";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static List<String> distinct(Pattern p, String text) {
        Set<String> out = new LinkedHashSet<>();
        Matcher m = p.matcher(text);
        while (m.find()) {
            out.add(m.group().trim().toLowerCase(Locale.ROOT));
        }
        return new ArrayList<>(out);
    }
}
