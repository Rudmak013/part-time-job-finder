package com.jobfinder.algorithms.spell;

import java.util.ArrayList;
import java.util.List;

/**
 * Spell checker built from the words of all job postings.
 *
 * Origin: Nilang Jotaniya, Assignment 3 Task 1 (SpellChecker.java + VocabularyBuilder.java).
 * His console program is turned into a reusable class with the same steps:
 *   1. unique words are collected in his cuckoo hash table (O(1) duplicate check),
 *   2. those words are inserted into his trie (O(L) exact lookup),
 *   3. for an unknown word, his edit distance (dynamic programming, O(n*m)) is computed
 *      against every vocabulary word, words within MAX_EDIT_DISTANCE are kept,
 *   4. the suggestions are ordered with his merge sort (distance, then A-Z).
 */
public class SpellChecker {

    public static final int MAX_EDIT_DISTANCE = 2;
    public static final int MAX_SUGGESTIONS = 10;

    private final CuckooHashTable uniqueWords = new CuckooHashTable(101);
    private final VocabularyTrie vocabulary = new VocabularyTrie();
    // All words in one list so suggestion search does not walk the trie every time
    private List<String> allWords = List.of();

    /** Builds the vocabulary from already-normalized tokens. */
    public SpellChecker(Iterable<String> tokens) {
        for (String token : tokens) {
            if (isWord(token)) {
                uniqueWords.add(token);
            }
        }
        for (String word : uniqueWords.getAllWords()) {
            vocabulary.insert(word);
        }
        allWords = vocabulary.getAllWords();
    }

    // Numbers are not useful spelling suggestions
    private static boolean isWord(String token) {
        return token != null && token.length() > 1 && token.chars().anyMatch(Character::isLetter);
    }

    public boolean isCorrect(String word) {
        return word != null && vocabulary.contains(word.toLowerCase().trim());
    }

    /** Suggestions for a word, closest first. Empty when the word is already correct. */
    public List<SuggestionMergeSort.Suggestion> suggest(String word, int limit) {
        List<SuggestionMergeSort.Suggestion> result = new ArrayList<>();
        if (word == null || word.isBlank() || isCorrect(word)) {
            return result;
        }
        String input = word.toLowerCase().trim();
        List<SuggestionMergeSort.Suggestion> candidates = new ArrayList<>();
        for (String candidate : allWords) {
            // Cheap length filter: the distance is at least the length difference
            if (Math.abs(candidate.length() - input.length()) > MAX_EDIT_DISTANCE) {
                continue;
            }
            int distance = EditDistance.calculate(input, candidate);
            if (distance > 0 && distance <= MAX_EDIT_DISTANCE) {
                candidates.add(new SuggestionMergeSort.Suggestion(candidate, distance));
            }
        }
        SuggestionMergeSort.Suggestion[] sorted = candidates.toArray(new SuggestionMergeSort.Suggestion[0]);
        SuggestionMergeSort.sort(sorted);
        int count = Math.min(sorted.length, Math.max(0, Math.min(limit, MAX_SUGGESTIONS)));
        for (int i = 0; i < count; i++) {
            result.add(sorted[i]);
        }
        return result;
    }

    public int vocabularySize() {
        return uniqueWords.size();
    }
}
