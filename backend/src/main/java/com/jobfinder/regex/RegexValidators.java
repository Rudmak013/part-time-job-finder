package com.jobfinder.regex;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Data validation with regular expressions: registration fields, search input and crawled data.
 *
 * The A4 email rule set (two upper-case letters, an underscore, ...) was an exercise and would
 * reject most real addresses, so registration uses a practical address pattern instead. The
 * phone pattern follows the North American format from A4 (area code and exchange start 2-9).
 */
public final class RegexValidators {

    // local@domain.tld : local part 1-64 of letters, digits and . _ % + - that does not start or end with a period
    // and has no "..", then domain labels (no leading/trailing hyphen) joined by periods, 2-24 letter TLD
    public static final Pattern EMAIL = Pattern.compile(
            "^(?=.{6,254}$)(?=[^@]{1,64}@)[A-Za-z0-9_%+-]+(?:\\.[A-Za-z0-9_%+-]+)*"
            + "@(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\\.)+[A-Za-z]{2,24}$");

    // 8-64 characters, at least one lower-case, upper-case, digit and symbol, no spaces
    public static final Pattern PASSWORD = Pattern.compile(
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s])\\S{8,64}$");

    // Names: letters (accents allowed), spaces, apostrophes, hyphens and periods, 2-60 characters
    public static final Pattern NAME = Pattern.compile("^(?=.{2,60}$)\\p{L}[\\p{L} .'-]*\\p{L}\\.?$");

    // Canadian/US phone: optional +1, area code and exchange starting 2-9, separators space . -
    public static final Pattern PHONE = Pattern.compile(
            "^(?:\\+?1[ .-]?)?(?:\\([2-9]\\d{2}\\)|[2-9]\\d{2})[ .-]?[2-9]\\d{2}[ .-]?\\d{4}$");

    // Search text: letters, digits, spaces and a few symbols used in job titles, 1-100 characters
    public static final Pattern SEARCH_QUERY = Pattern.compile("^[\\p{L}\\p{N} '\"&.,/+()#-]{1,100}$");

    // Word-completion prefix: letters and digits only
    public static final Pattern PREFIX = Pattern.compile("^[\\p{L}\\p{N}]{1,40}$");

    // http(s) URL with a host name
    public static final Pattern URL = Pattern.compile(
            "^https?://[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)+(?::\\d{1,5})?(?:[/?#][^\\s]*)?$", Pattern.CASE_INSENSITIVE);

    // Canadian postal code A9A 9A9
    public static final Pattern POSTAL_CODE = Pattern.compile("^[ABCEGHJ-NPRSTVXY]\\d[ABCEGHJ-NPRSTV-Z] ?\\d[ABCEGHJ-NPRSTV-Z]\\d$",
            Pattern.CASE_INSENSITIVE);

    // ISO date YYYY-MM-DD (calendar check done separately)
    public static final Pattern ISO_DATE = Pattern.compile("^\\d{4}-(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01])$");

    private RegexValidators() {
    }

    /**
     * Endings an email domain may have (the last part after the final period). Made-up or unusual
     * endings such as ".india" or ".cam" are refused; "name@x.co.uk" ends in "uk" and is accepted.
     */
    public static final Set<String> STANDARD_TLDS = Set.of(
            "com", "ca", "org", "net", "edu", "gov", "mil", "int", "info", "biz", "io", "co", "me",
            "us", "uk", "in", "au", "nz", "ie", "de", "fr");

    /** Address pattern only (any ending). Used for the admin accounts listed in ADMIN_EMAILS. */
    public static boolean isEmailFormat(String v) { return v != null && EMAIL.matcher(v.trim()).matches(); }

    /** True when the domain ends in one of STANDARD_TLDS. */
    public static boolean hasStandardDomain(String v) {
        if (v == null || v.lastIndexOf('.') < 0) return false;
        String t = v.trim();
        return STANDARD_TLDS.contains(t.substring(t.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT));
    }

    /** A genuine-looking address: right format and a standard domain ending (.com, .ca, .org ...). */
    public static boolean isValidEmail(String v) { return isEmailFormat(v) && hasStandardDomain(v); }
    public static boolean isValidPassword(String v) { return v != null && PASSWORD.matcher(v).matches(); }
    public static boolean isValidName(String v) { return v != null && NAME.matcher(v.trim()).matches(); }
    public static boolean isValidPhone(String v) { return v != null && PHONE.matcher(v.trim()).matches(); }
    public static boolean isValidSearchQuery(String v) { return v != null && !v.isBlank() && SEARCH_QUERY.matcher(v.trim()).matches(); }
    public static boolean isValidPrefix(String v) { return v != null && PREFIX.matcher(v.trim()).matches(); }
    public static boolean isValidUrl(String v) { return v != null && URL.matcher(v.trim()).matches(); }
    public static boolean isValidPostalCode(String v) { return v != null && POSTAL_CODE.matcher(v.trim()).matches(); }

    private static final Pattern WEB_ADDRESS = Pattern.compile("^(?:https?://|www\\.)\\S+$", Pattern.CASE_INSENSITIVE);
    private static final Pattern PRICE = Pattern.compile("^\\$\\s?\\d{1,6}(?:[.,]\\d{1,2})?(?:\\s?(?:/|per|an|a)\\s?(?:h|hr|hour))?$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern ONLY_NUMBERS = Pattern.compile("^[\\d\\s().+/-]+$");

    /**
     * What the search text is, when it is clearly not a job keyword: "email", "web address",
     * "phone number", "postal code", "date", "pay amount" or "number". Null for normal search text.
     * Checked in this order because the patterns overlap (an email contains a domain, a phone is all digits).
     */
    public static String nonKeywordType(String v) {
        if (v == null || v.isBlank()) return null;
        String t = v.trim();
        if (isEmailFormat(t)) return "email";
        if (WEB_ADDRESS.matcher(t).matches() || isValidUrl(t)) return "web address";
        if (isValidPhone(t)) return "phone number";
        if (isValidPostalCode(t)) return "postal code";
        if (ISO_DATE.matcher(t).matches() || TextExtractor.isRealCalendarDate(t)) return "date";
        if (PRICE.matcher(t).matches()) return "pay amount";
        if (ONLY_NUMBERS.matcher(t).matches()) return "number";
        return null;
    }

    private static final Pattern LETTER_WORD = Pattern.compile("^\\p{L}{2,}$");
    private static final Pattern MIXED_LETTERS_DIGITS = Pattern.compile("^(?=.*\\p{L})(?=.*\\d)[\\p{L}\\d]+$");

    /** A real word: letters only, at least 2. "barista" yes; "1g3", "n9a" (postal code halves), "04332" no. */
    public static boolean isLetterWord(String token) { return token != null && LETTER_WORD.matcher(token).matches(); }

    /** Letters and digits mixed in one token, like "1g3" or "ig3": store numbers and postal-code pieces, never a job keyword. */
    public static boolean isMixedLettersDigits(String token) { return token != null && MIXED_LETTERS_DIGITS.matcher(token).matches(); }

    /** Plain-language reasons a password fails, for the registration form. */
    public static List<String> passwordProblems(String password) {
        List<String> problems = new ArrayList<>();
        if (password == null || password.length() < 8) problems.add("at least 8 characters");
        if (password != null && password.length() > 64) problems.add("at most 64 characters");
        if (password == null || !password.matches(".*[a-z].*")) problems.add("a lower-case letter");
        if (password == null || !password.matches(".*[A-Z].*")) problems.add("an upper-case letter");
        if (password == null || !password.matches(".*\\d.*")) problems.add("a digit");
        if (password == null || !password.matches(".*[^A-Za-z0-9\\s].*")) problems.add("a symbol");
        if (password != null && password.matches(".*\\s.*")) problems.add("no spaces");
        return problems;
    }

    /** Validates one value by type name; used by the regex demo endpoint. */
    public static boolean validate(String type, String value) {
        return switch (type.toLowerCase()) {
            case "email" -> isValidEmail(value);
            case "password" -> isValidPassword(value);
            case "name" -> isValidName(value);
            case "phone" -> isValidPhone(value);
            case "url" -> isValidUrl(value);
            case "postal", "postalcode" -> isValidPostalCode(value);
            case "date" -> value != null && ISO_DATE.matcher(value.trim()).matches()
                    && TextExtractor.isRealCalendarDate(value.trim());
            case "search", "query" -> isValidSearchQuery(value);
            case "prefix" -> isValidPrefix(value);
            default -> throw new IllegalArgumentException("Unknown validation type: " + type
                    + " (use email, password, name, phone, url, postal, date, search or prefix)");
        };
    }
}
