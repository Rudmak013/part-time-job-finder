package com.jobfinder.algorithms.search;

/**
 * Knuth-Morris-Pratt string matching.
 *
 * Origin: Mahima Ahmed Priotee, Assignment 3 Task 4 (kmpMatch / failureFunction in
 * SearchFrequencyTracker.java). Same algorithm, moved into its own class so the search
 * service can use it for exact-phrase searches and for searching the search history.
 *
 * Time: O(m) to build the failure table, O(n) to scan the text; the text index never moves back.
 */
public final class KmpMatcher {

    private KmpMatcher() {
    }

    /** First index of {@code pattern} in {@code text}, 0 for an empty pattern, -1 if absent. */
    public static int indexOf(String text, String pattern) {
        if (pattern.isEmpty()) {
            return 0;
        }
        int[] failure = failureFunction(pattern);
        int textIndex = 0;
        int patternIndex = 0;
        while (textIndex < text.length()) {
            if (text.charAt(textIndex) == pattern.charAt(patternIndex)) {
                if (patternIndex == pattern.length() - 1) {
                    return textIndex - patternIndex;
                }
                textIndex++;
                patternIndex++;
            } else if (patternIndex > 0) {
                patternIndex = failure[patternIndex - 1];
            } else {
                textIndex++;
            }
        }
        return -1;
    }

    public static boolean contains(String text, String pattern) {
        return indexOf(text, pattern) >= 0;
    }

    /** Builds the KMP failure table in linear time. */
    static int[] failureFunction(String pattern) {
        int[] failure = new int[pattern.length()];
        int prefixLength = 0;
        int patternIndex = 1;
        while (patternIndex < pattern.length()) {
            if (pattern.charAt(patternIndex) == pattern.charAt(prefixLength)) {
                failure[patternIndex] = ++prefixLength;
                patternIndex++;
            } else if (prefixLength > 0) {
                prefixLength = failure[prefixLength - 1];
            } else {
                failure[patternIndex] = 0;
                patternIndex++;
            }
        }
        return failure;
    }
}
