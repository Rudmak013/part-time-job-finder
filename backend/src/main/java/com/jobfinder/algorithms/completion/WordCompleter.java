package com.jobfinder.algorithms.completion;

import java.util.ArrayList;
import java.util.List;

/**
 * Word completion: the top K vocabulary words that start with a prefix, most frequent first.
 *
 * Origin: Meetkumar Gajjar, Assignment 2 Task 2 (WordCompletionMain.java). Same steps as his
 * console program:
 *   1. every token of the dataset is inserted into his AVL tree, which counts frequencies
 *      (O(log n) per insert, the tree stays balanced with the four rotations),
 *   2. withPrefix() walks only the part of the tree in the prefix range,
 *   3. a bounded min-heap of size K keeps the best K candidates (O(c log K) for c matches),
 *   4. the K kept words are printed best first.
 */
public class WordCompleter {

    private final WordFrequencyAVL tree = new WordFrequencyAVL();

    public WordCompleter(Iterable<String> tokens) {
        for (String token : tokens) {
            tree.insert(token);
        }
    }

    public List<WordSuggestion> complete(String prefix, int k) {
        List<WordSuggestion> ranked = new ArrayList<>();
        if (prefix == null || prefix.isBlank() || k <= 0) {
            return ranked;
        }
        SuggestionMinHeap heap = new SuggestionMinHeap(k);
        for (WordSuggestion candidate : tree.withPrefix(prefix.trim().toLowerCase())) {
            heap.offer(candidate);
        }
        while (!heap.isEmpty()) {
            ranked.add(heap.removeMin());
        }
        // removeMin gives worst first; reverse to best first
        ranked.sort((a, b) -> SuggestionMinHeap.compareBest(b, a));
        return ranked;
    }

    public int frequencyOf(String word) {
        return tree.search(word);
    }

    public int vocabularySize() {
        return tree.size();
    }

    public boolean isBalanced() {
        return tree.isBalanced();
    }
}
