package com.jobfinder.algorithms.frequency;

// Origin: Rudra Patel, Assignment 3 Task 5 (Boyer-Moore with bad character + good suffix rules).
// Copied unchanged apart from the package line.

import java.util.HashMap;
import java.util.Map;

public class BoyerMoore {

    // The keyword we are looking for (stored in lower case)
    private final String pattern;
    private final int m;   // pattern length

    // Bad character table: character -> index of its LAST occurrence in the pattern.
    // A HashMap is used instead of an int[256] array because job text can contain
    // characters outside ASCII (for example accented letters such as "é").
    // Characters that are not in the map are treated as "not in the pattern" (-1).
    private final Map<Character, Integer> lastOccurrence = new HashMap<>();

    // Good suffix table: goodSuffixShift[j] = how far to slide the pattern when
    // the mismatch happens at pattern position j-1 (so pattern[j..m-1] already matched).
    // goodSuffixShift[0] is used after a full match.
    private final int[] goodSuffixShift;

    // Number of character comparisons made by the last search.
    // Not needed for the ranking itself; it is printed to show how much work
    // Boyer-Moore saves compared with the naive method.
    private long comparisons;

    public BoyerMoore(String keyword) {
        if (keyword == null || keyword.isEmpty()) {
            throw new IllegalArgumentException("Keyword must not be empty");
        }
        this.pattern = keyword.toLowerCase();
        this.m = pattern.length();
        this.goodSuffixShift = new int[m + 1];
        buildBadCharacterTable();
        buildGoodSuffixTable();
    }

    /*
     * Bad character rule pre-processing. Time O(m).
     * We scan the pattern from left to right, so if a character appears several
     * times, the map ends up holding its right-most (last) position.
     * Example: pattern "cashier" -> c=0, a=1, s=2, h=3, i=4, e=5, r=6
     */
    private void buildBadCharacterTable() {
        for (int i = 0; i < m; i++) {
            lastOccurrence.put(pattern.charAt(i), i);
        }
    }

    // Last position of character c in the pattern, or -1 if c is not in the pattern
    private int lastIndexOf(char c) {
        Integer pos = lastOccurrence.get(c);
        return pos == null ? -1 : pos;
    }

    /*
     * Good suffix rule pre-processing. Time O(m).
     *
     * borderStart[i] = start position of the widest "border" of the suffix pattern[i..m-1].
     * (A border is a piece that is both a proper prefix and a suffix of that string.)
     *
     * Step 1 (case: the matched suffix appears again somewhere else in the pattern):
     *   Walk the pattern from right to left. When the character in front of a border
     *   is different from the character in front of the suffix, that border is a
     *   place the pattern can slide to, so we record the shift for it.
     *
     * Step 2 (case: only part of the matched suffix appears, at the start of the pattern):
     *   For positions that got no shift in step 1, use the widest border of the whole
     *   pattern, i.e. slide so that a prefix of the pattern lines up with the end of
     *   the matched part.
     */
    private void buildGoodSuffixTable() {
        int[] borderStart = new int[m + 1];

        // ---- Step 1 ----
        int i = m;          // start of the current suffix (empty suffix at the beginning)
        int j = m + 1;      // start of the widest border of that suffix
        borderStart[i] = j;
        while (i > 0) {
            // While the border cannot be extended to the left, fall back to a smaller border.
            // Each time this happens we found a valid shift for position j.
            while (j <= m && pattern.charAt(i - 1) != pattern.charAt(j - 1)) {
                if (goodSuffixShift[j] == 0) {
                    goodSuffixShift[j] = j - i;   // keep the first (= smallest, safest) shift
                }
                j = borderStart[j];
            }
            // The characters are equal (or no border is left): extend suffix and border by one
            i--;
            j--;
            borderStart[i] = j;
        }

        // ---- Step 2 ----
        j = borderStart[0];   // widest border of the whole pattern
        for (i = 0; i <= m; i++) {
            if (goodSuffixShift[i] == 0) {
                goodSuffixShift[i] = j;
            }
            // When we move past the border, switch to the next smaller border
            if (i == j) {
                j = borderStart[j];
            }
        }
    }

    /*
     * Counts every occurrence of the keyword in the text (overlapping matches included).
     * This is the plain Boyer-Moore search.
     *
     * Time: best case O(n / m) (big jumps), worst case O(n * m) for very repetitive
     * text (e.g. text "aaaa..." and pattern "aaa"). For normal English job text it is
     * sub-linear in practice. Extra space: O(1) besides the tables.
     */
    public int countOccurrences(String text) {
        return search(text.toLowerCase(), false);
    }

    /*
     * Counts only occurrences that are whole words: the character before and the
     * character after the match must not be a letter or a digit.
     * So the keyword "cook" matches "Cook" and "line cook," but NOT "cooking".
     * Boyer-Moore still finds the candidate matches; the boundary test is O(1) per match.
     */
    public int countWholeWordOccurrences(String text) {
        return search(text.toLowerCase(), true);
    }

    /*
     * The Boyer-Moore search loop.
     *   shift = where the pattern currently starts in the text
     *   j     = position in the pattern that we are comparing (goes right to left)
     */
    private int search(String text, boolean wholeWordsOnly) {
        int n = text.length();
        int count = 0;
        comparisons = 0;

        int shift = 0;
        while (shift <= n - m) {
            // Compare from the LAST character of the pattern towards the first
            int j = m - 1;
            while (j >= 0) {
                comparisons++;
                if (pattern.charAt(j) != text.charAt(shift + j)) {
                    break;   // mismatch at pattern position j
                }
                j--;
            }

            if (j < 0) {
                // j went past the first character: the whole pattern matched at "shift"
                if (!wholeWordsOnly || isWholeWord(text, shift)) {
                    count++;
                }
                // Slide by the good suffix shift for a full match. This still allows
                // overlapping matches (e.g. "ana" is found twice in "banana").
                shift += goodSuffixShift[0];
            } else {
                // Mismatch: compute both rules and take the larger jump
                char bad = text.charAt(shift + j);
                int badCharShift = j - lastIndexOf(bad);   // can be <= 0, so the max below matters
                int goodSufShift = goodSuffixShift[j + 1];
                shift += Math.max(badCharShift, goodSufShift);
            }
        }
        return count;
    }

    // True if the match at text[start .. start+m-1] is not part of a longer word
    private boolean isWholeWord(String text, int start) {
        int end = start + m;   // first character after the match
        boolean leftOk = start == 0 || !Character.isLetterOrDigit(text.charAt(start - 1));
        boolean rightOk = end == text.length() || !Character.isLetterOrDigit(text.charAt(end));
        return leftOk && rightOk;
    }

    public long getComparisons() {
        return comparisons;
    }

    public String getPattern() {
        return pattern;
    }

    /*
     * Text description of both pre-computed tables, used by option 2 in the menu
     * so the tables can be shown (and explained) in the report screenshots.
     */
    public String describeTables() {
        StringBuilder sb = new StringBuilder();
        sb.append("Pattern: \"").append(pattern).append("\" (length ").append(m).append(")\n");

        sb.append("Bad character table (character -> last index in pattern):\n  ");
        // print in pattern order, each distinct character once
        StringBuilder seen = new StringBuilder();
        for (int i = 0; i < m; i++) {
            char c = pattern.charAt(i);
            if (seen.indexOf(String.valueOf(c)) >= 0) {
                continue;
            }
            seen.append(c);
            sb.append("'").append(c == ' ' ? "space" : String.valueOf(c)).append("'=")
              .append(lastOccurrence.get(c)).append("  ");
        }
        sb.append("\n  any other character = -1 (pattern jumps past it)\n");

        sb.append("Good suffix shift table (mismatch at pattern index j -> shift goodSuffixShift[j+1]):\n");
        for (int j = 0; j < m; j++) {
            String matched = pattern.substring(j + 1);
            sb.append(String.format("  j=%-2d char '%s'  matched suffix \"%s\" -> shift %d%n",
                    j, pattern.charAt(j), matched, goodSuffixShift[j + 1]));
        }
        sb.append("  after a full match -> shift ").append(goodSuffixShift[0]).append('\n');
        return sb.toString();
    }
}
