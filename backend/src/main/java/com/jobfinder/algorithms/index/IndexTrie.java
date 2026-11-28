package com.jobfinder.algorithms.index;

import java.util.Collections;
import java.util.Set;

/**
 * Trie that maps every indexed word to the set of documents containing it.
 *
 * Origin: Darshan Desai, Assignment 3 Task 6 (trie.java). Same insert/search logic;
 * search now returns an empty set instead of null so callers cannot hit a NullPointerException.
 *
 * Time: insert and search are O(L), L = length of the word, independent of how many
 * documents are indexed.
 */
public class IndexTrie {

    private final IndexTrieNode root = new IndexTrieNode();

    /** Adds {@code word} with the id of the document it appears in. */
    public void insert(String word, int documentId) {
        if (word == null || word.isEmpty()) {
            return;
        }
        IndexTrieNode current = root;
        for (char ch : word.toLowerCase().toCharArray()) {
            current = current.children.computeIfAbsent(ch, c -> new IndexTrieNode());
        }
        current.endOfWord = true;
        current.documentIds.add(documentId);
    }

    /** Ids of the documents containing exactly this word (empty if the word is not indexed). */
    public Set<Integer> search(String word) {
        if (word == null || word.isEmpty()) {
            return Collections.emptySet();
        }
        IndexTrieNode current = root;
        for (char ch : word.toLowerCase().toCharArray()) {
            current = current.children.get(ch);
            if (current == null) {
                return Collections.emptySet();
            }
        }
        return current.endOfWord ? Collections.unmodifiableSet(current.documentIds) : Collections.emptySet();
    }

    /** Number of distinct words stored (counts end-of-word nodes recursively). */
    public int countWords() {
        return countWords(root);
    }

    private int countWords(IndexTrieNode node) {
        int count = node.endOfWord ? 1 : 0;
        for (IndexTrieNode child : node.children.values()) {
            count += countWords(child);
        }
        return count;
    }
}
