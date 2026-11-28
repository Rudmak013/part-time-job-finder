package com.jobfinder.algorithms.index;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Inverted index: word -> ids of the job postings that contain it, stored in a trie.
 *
 * Origin: Darshan Desai, Assignment 3 Task 6 (inverted_idx.java). The final project keeps
 * his trie-based design and adds multi-word queries:
 *   - searchAny(words): union of the postings lists (OR), used by the main search
 *   - searchAll(words): intersection of the postings lists (AND)
 * Documents are given to the index already tokenized by the shared TextNormalizer, so
 * the index, spell checker and word completion all use the same tokens.
 *
 * Why it is fast: a query of q words costs O(sum of word lengths + size of the result),
 * instead of scanning every posting's full text.
 */
public class InvertedIndex {

    private final IndexTrie trie = new IndexTrie();
    private final Set<Integer> documents = new HashSet<>();

    /** Indexes one document. Adding the same id twice is ignored (as in the original). */
    public void addDocument(int documentId, List<String> tokens) {
        if (!documents.add(documentId)) {
            return;
        }
        for (String token : tokens) {
            trie.insert(token, documentId);
        }
    }

    /** Documents containing this one word, in id order. */
    public Set<Integer> search(String word) {
        return new TreeSet<>(trie.search(word));
    }

    /** Documents containing at least one of the words (OR). */
    public Set<Integer> searchAny(List<String> words) {
        Set<Integer> result = new TreeSet<>();
        for (String word : words) {
            result.addAll(trie.search(word));
        }
        return result;
    }

    /** Documents containing every one of the words (AND). Starts from the shortest list. */
    public Set<Integer> searchAll(List<String> words) {
        if (words.isEmpty()) {
            return new TreeSet<>();
        }
        List<Set<Integer>> lists = words.stream().map(trie::search).sorted((a, b) -> a.size() - b.size()).toList();
        Set<Integer> result = new LinkedHashSet<>(lists.get(0));
        for (int i = 1; i < lists.size() && !result.isEmpty(); i++) {
            result.retainAll(lists.get(i));
        }
        return new TreeSet<>(result);
    }

    public int getDocumentCount() {
        return documents.size();
    }

    public int getUniqueWordCount() {
        return trie.countWords();
    }
}
