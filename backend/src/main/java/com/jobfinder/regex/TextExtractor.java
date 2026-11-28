package com.jobfinder.regex;

// Origin: Rudra Patel, Assignment 4 Tasks 3-7 (pattern finding). Copied unchanged apart from the
// package line; PatternFinder uses it for dates, URLs, phones, emails and prices in job text.

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/*
 * Tasks 3 to 7: finding patterns in free text.
 *   Task 3  dates in the format YYYY-MM-DD   findDates()
 *   Task 4  URLs                             findUrls()
 *   Task 5  phone numbers                    findPhoneNumbers()
 *   Task 6  email addresses                  findEmails()
 *   Task 7  prices ($12.34, 12.34 CAD ...)   findPrices()
 *
 * Unlike Tasks 1 and 2, these regexes do not test a whole string. They are used with
 * Matcher.find(), which scans the text from left to right and returns every part of
 * the text that matches. Lookbehind (?<! ) and lookahead (?! ) at both ends make sure
 * a match is not just the middle of a longer word or number.
 */
public class TextExtractor {

    // ---------------- Task 3: dates YYYY-MM-DD ----------------
    static final String[][] DATE_PARTS = {
        {"(?<![0-9])",                    "no digit right before the year"},
        {"[0-9]{4}",                      "YYYY: four digits"},
        {"-(?:0[1-9]|1[0-2])",            "-MM: month 01 to 12"},
        {"-(?:0[1-9]|[12][0-9]|3[01])",   "-DD: day 01 to 31"},
        {"(?![0-9])",                     "no digit right after the day"}
    };

    // ---------------- Task 4: URLs ----------------
    static final String[][] URL_PARTS = {
        {"\\b(?:https?://|www\\.)",              "starts with http://, https:// or www."},
        {"[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)+",   "host name: labels joined by periods"},
        {"(?::[0-9]{1,5})?",                     "optional port, e.g. :8080"},
        {"(?:[/?#][^\\s<>\"']*",                 "optional path, query or #fragment"},
        {"(?<![.,;:!?)\\]]))?",                  "...that does not end with . , ; : ! ? ) ]"}
    };

    // ---------------- Task 5: phone numbers ----------------
    static final String[][] PHONE_PARTS = {
        {"(?<![\\w+.-])",                        "not inside a longer number or word"},
        {"(?:\\+?1[ .-]?)?",                     "optional country code +1 or 1"},
        {"(?:\\([2-9][0-9]{2}\\)[ .-]?",         "area code in ( ), first digit 2-9"},
        {"|[2-9][0-9]{2}[ .-])",                 "or area code + separator"},
        {"[2-9][0-9]{2}",                        "central office code, first digit 2-9"},
        {"[ .-][0-9]{4}",                        "separator + 4-digit line number"},
        {"(?![\\w-])",                           "not followed by more digits or letters"}
    };

    // ---------------- Task 6: email addresses ----------------
    static final String[][] EMAIL_PARTS = {
        {"(?<![\\w.%+-])",                           "not inside a longer word"},
        {"[A-Za-z0-9_%+-]+(?:\\.[A-Za-z0-9_%+-]+)*",  "local part, single periods only"},
        {"@",                                        "the @ symbol"},
        {"[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*",        "domain labels joined by periods"},
        {"\\.[A-Za-z]{2,}",                          "top-level domain: 2+ letters"},
        {"(?![\\w-])",                               "nothing word-like right after"}
    };

    // ---------------- Task 7: prices ----------------
    // AMOUNT is the number part of a price: 17 | 17.50 | 1,250 | 1,250.00
    // It is written once and put into PRICE_PARTS wherever the word AMOUNT appears.
    static final String[][] AMOUNT_PARTS = {
        {"(?:[0-9]{1,3}(?:,[0-9]{3})+",   "AMOUNT: 1,250 (commas between groups of 3)"},
        {"|[0-9]+)",                      "or plain digits, e.g. 17"},
        {"(?:\\.[0-9]{2})?",              "optional cents, e.g. .50"},
        {"(?![0-9]|\\.[0-9])",            "the number does not continue"}
    };
    static final String[][] PRICE_PARTS = {
        {"(?<![\\w.,$])",                  "not inside a longer number or word"},
        {"(?:(?:CA|C|US)?\\$ ?AMOUNT",     "$12.34, C$12.34, CA$12, US$12"},
        {"(?: ?(?:CAD|USD)\\b)?",          "...optionally followed by CAD/USD"},
        {"|(?:CAD|USD) ?AMOUNT",           "or CAD 12.34 / USD 12.34"},
        {"|AMOUNT ?(?:CAD|USD)\\b)",       "or 12.34 CAD / 12.34 USD"}
    };

    private static final Pattern DATE_PATTERN = Pattern.compile(join(DATE_PARTS));
    // URLs: the scheme (http/HTTPS/www) is matched without caring about upper/lower case
    private static final Pattern URL_PATTERN = Pattern.compile(join(URL_PARTS), Pattern.CASE_INSENSITIVE);
    private static final Pattern PHONE_PATTERN = Pattern.compile(join(PHONE_PARTS));
    private static final Pattern EMAIL_PATTERN = Pattern.compile(join(EMAIL_PARTS));
    private static final Pattern PRICE_PATTERN =
            Pattern.compile(join(PRICE_PARTS).replace("AMOUNT", join(AMOUNT_PARTS)));

    // Strict calendar check used after the regex: 2026-02-30 has the right format but is not a real day
    private static final DateTimeFormatter ISO_STRICT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    // Joins the regex pieces into one regex
    static String join(String[][] parts) {
        StringBuilder sb = new StringBuilder();
        for (String[] part : parts) {
            sb.append(part[0]);
        }
        return sb.toString();
    }

    // Task 3
    public static List<String> findDates(String text) {
        return findAll(DATE_PATTERN, text);
    }

    // Task 3 (extra): true if a found date also exists in the calendar (leap years, 30-day months)
    public static boolean isRealCalendarDate(String date) {
        try {
            LocalDate.parse(date, ISO_STRICT);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    // Task 4
    public static List<String> findUrls(String text) {
        return findAll(URL_PATTERN, text);
    }

    // Task 5
    public static List<String> findPhoneNumbers(String text) {
        return findAll(PHONE_PATTERN, text);
    }

    // Task 6
    public static List<String> findEmails(String text) {
        return findAll(EMAIL_PATTERN, text);
    }

    // Task 7
    public static List<String> findPrices(String text) {
        return findAll(PRICE_PATTERN, text);
    }

    /*
     * Shared by Tasks 3-7: returns every match of the pattern, in the order they
     * appear in the text. find() continues from the end of the previous match, so
     * the whole text is scanned once and matches never overlap.
     */
    private static List<String> findAll(Pattern pattern, String text) {
        List<String> found = new ArrayList<>();
        Matcher m = pattern.matcher(text);
        while (m.find()) {
            found.add(m.group());
        }
        return found;
    }
}
