package com.jobfinder.text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * One set of token rules for the whole project, so the crawler output, the inverted index,
 * the spell checker, word completion and frequency counting all see the same words.
 *
 * Rules (combined from the members' assignment tokenizers):
 *   - lower case; curly apostrophes become straight ones (Rudra, A3 JobPage)
 *   - an apostrophe inside a word is removed, so "McDonald's" becomes "mcdonalds"
 *     (Darshan, A3 inverted index normalized company names the same way)
 *   - words are runs of letters or digits, accented letters included (Meet, A2 VocabularyLoader)
 *   - "Not specified" / "N/A" placeholders written by the crawlers are not text
 *   - stop words are skipped for indexing (Darshan, A2 WordTokenizer list)
 */
public final class TextNormalizer {

    public static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "and", "the", "of", "to", "in", "on", "for", "with",
            "at", "by", "or", "is", "are", "be", "as", "from", "this", "that");

    private TextNormalizer() {
    }

    /** True for empty values and the crawlers' placeholders. */
    public static boolean isMissing(String value) {
        if (value == null) {
            return true;
        }
        String v = value.trim();
        return v.isEmpty() || v.equalsIgnoreCase("not specified") || v.equalsIgnoreCase("n/a")
                || v.equalsIgnoreCase("na") || v.equalsIgnoreCase("none");
    }

    /** Lower-cases and unifies apostrophes; keeps all other characters (used for Boyer-Moore text). */
    public static String clean(String text) {
        if (text == null) {
            return "";
        }
        return text.replace('‘', '\'').replace('’', '\'').replace(' ', ' ').toLowerCase(Locale.ROOT);
    }

    /** All tokens, stop words included (used for frequency and completion). */
    public static List<String> tokenizeAll(String text) {
        List<String> tokens = new ArrayList<>();
        String s = clean(text);
        StringBuilder token = new StringBuilder();
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            int len = Character.charCount(cp);
            if (Character.isLetterOrDigit(cp)) {
                token.appendCodePoint(cp);
            } else if (cp == '\'' && token.length() > 0 && i + len < s.length()
                    && Character.isLetterOrDigit(s.codePointAt(i + len))) {
                // apostrophe inside a word: drop it and keep building the same word
            } else {
                flush(token, tokens);
            }
            i += len;
        }
        flush(token, tokens);
        return tokens;
    }

    /** Tokens without stop words (used for indexing and query terms). */
    public static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        for (String t : tokenizeAll(text)) {
            if (!STOP_WORDS.contains(t)) {
                tokens.add(t);
            }
        }
        return tokens;
    }

    private static void flush(StringBuilder token, List<String> tokens) {
        if (token.length() > 0) {
            tokens.add(token.toString());
            token.setLength(0);
        }
    }
}
