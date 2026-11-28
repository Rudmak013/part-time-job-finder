package com.jobfinder.algorithms.frequency;

// Origin: Rudra Patel, Assignment 3 Task 5. Used only to show how many comparisons Boyer-Moore saves.

/*
 * COMP 8547 Assignment 3 - Task 5
 *
 * NaiveMatcher: the simple "brute force" string search.
 * It is NOT used for ranking. It is only here so the program can show, on the
 * real job data, how many character comparisons Boyer-Moore saves.
 *
 * How it works: try every start position 0 .. n-m in the text, and compare the
 * pattern left to right until a mismatch or a full match. After each attempt the
 * pattern always moves by exactly ONE position (no skipping).
 *
 * Time: O(n * m) in the worst case, about O(n) comparisons on normal text.
 */
public class NaiveMatcher {

    private long comparisons;   // character comparisons made by the last search

    // Counts all occurrences of the keyword in the text (case-insensitive)
    public int countOccurrences(String text, String keyword) {
        String t = text.toLowerCase();
        String p = keyword.toLowerCase();
        int n = t.length();
        int m = p.length();
        int count = 0;
        comparisons = 0;

        for (int start = 0; start <= n - m; start++) {
            int k = 0;
            while (k < m) {
                comparisons++;
                if (t.charAt(start + k) != p.charAt(k)) {
                    break;
                }
                k++;
            }
            if (k == m) {
                count++;   // all m characters matched
            }
        }
        return count;
    }

    public long getComparisons() {
        return comparisons;
    }
}
