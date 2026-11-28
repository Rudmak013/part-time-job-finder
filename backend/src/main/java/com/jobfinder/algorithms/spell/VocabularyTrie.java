
package com.jobfinder.algorithms.spell;

// Origin: Nilang Jotaniya, Assignment 3 Task 1 (Trie.java). Renamed to VocabularyTrie in the
// final project so it is not confused with the inverted-index trie; logic unchanged.

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * A Trie-based vocabulary structure used by the job-search application.
 *
 * Each word is represented as a sequence of connected character nodes.
 * The structure supports inserting words, checking complete words,
 * finding words from a given prefix, and retrieving the full vocabulary.
 */
public class VocabularyTrie {

    /**
     * Represents an individual position in the Trie.
     *
     * The children map stores the next possible characters.
     * The endOfWord flag distinguishes a complete word from a prefix.
     */
    private static class TrieNode {

        // Stores the character-to-node relationships for this position.
        private Map<Character, TrieNode> children;

        // True when a complete vocabulary word finishes at this node.
        private boolean endOfWord;

        public TrieNode() {

            /*
             * TreeMap keeps child characters in sorted order.
             * This allows the Trie to generate alphabetical suggestions
             * without requiring a separate sorting operation.
             */
            children = new TreeMap<>();

            // A newly created node does not represent a complete word.
            endOfWord = false;
        }
    }

    // The root represents the starting point of every stored word.
    private final TrieNode root;

    /**
     * Creates an empty Trie with a root node.
     */
    public VocabularyTrie() {
        root = new TrieNode();
    }

    /**
     * Adds a word character by character.
     *
     * Existing character paths are reused. New nodes are created only
     * when the required character does not already exist.
     *
     */ 
    public void insert(String word) {

        // Ignore null or empty input because it cannot form a valid word.
        if (word == null || word.isBlank()) {
            return;
        }

        // Normalize input so that searches are case-insensitive.
        word = word.toLowerCase().trim();

        TrieNode current = root;

        // Follow or create one node for every character in the word.
        for (char character : word.toCharArray()) {

            if (!current.children.containsKey(character)) {
                current.children.put(character, new TrieNode());
            }

            current = current.children.get(character);
        }

        /*
         * Mark the final node as a complete word.
         * Without this flag, the Trie would only know that the
         * character sequence exists, not that it forms a full word.
         */
        current.endOfWord = true;
    }

    /**
     * Determines whether the supplied input is a complete stored word.
     */
    public boolean contains(String word) {

        if (word == null || word.isBlank()) {
            return false;
        }

        // Locate the node representing the final character.
        TrieNode current = findNode(word.toLowerCase().trim());

        /*
         * Finding a node alone is insufficient: it might represent
         * only a prefix of another word.
         */
        return current != null && current.endOfWord;
    }

    /**
     * Follows an existing character sequence from the root.
     *
     * This helper is shared by exact-word searches and prefix completion.
     *
     */ 
    private TrieNode findNode(String prefix) {

        TrieNode current = root;

        for (char character : prefix.toCharArray()) {

            // Move to the node associated with the next character.
            current = current.children.get(character);

            // A missing child means the requested sequence is absent.
            if (current == null) {
                return null;
            }
        }

        return current;
    }

    /**
     * Finds complete vocabulary words that begin with a given prefix.
     *
     * The results are produced alphabetically because each node's
     * children are stored in a TreeMap.
     *
     */
    public List<String> complete(String prefix, int limit) {

        List<String> suggestions = new ArrayList<>();

        // Invalid prefixes and non-positive limits produce no results.
        if (prefix == null || prefix.isBlank() || limit <= 0) {
            return suggestions;
        }

        prefix = prefix.toLowerCase().trim();

        // First locate the node from which matching words can be explored.
        TrieNode current = findNode(prefix);

        if (current == null) {
            return suggestions;
        }

        /*
         * Start collecting words from the matching prefix node.
         * StringBuilder avoids repeatedly creating new strings
         * while exploring different branches of the Trie.
         */
        collectWords(
                current,
                new StringBuilder(prefix),
                suggestions,
                limit
        );

        return suggestions;
    }

    /**
     * Explores the Trie below a prefix and records complete words.
     *
     * This method uses recursive depth-first traversal. It stops
     * exploring once the requested number of suggestions is reached.
     *
     */
    private void collectWords(
            TrieNode node,
            StringBuilder word,
            List<String> suggestions,
            int limit) {

        // Stop early instead of traversing branches after reaching the limit.
        if (suggestions.size() >= limit) {
            return;
        }

        /*
         * A word is added only when the current path ends at a
         * node marked as a complete vocabulary entry.
         */
        if (node.endOfWord) {

            suggestions.add(word.toString());

            // No additional traversal is needed when the limit is reached.
            if (suggestions.size() >= limit) {
                return;
            }
        }

        // Visit child nodes in alphabetical character order.
        for (Map.Entry<Character, TrieNode> entry :
                node.children.entrySet()) {

            // Extend the current path by one character.
            word.append(entry.getKey());

            // Explore the newly selected branch.
            collectWords(
                    entry.getValue(),
                    word,
                    suggestions,
                    limit
            );

            /*
             * Backtracking: remove the character just explored.
             * This restores the previous prefix before another
             * child branch is visited.
             */
            word.deleteCharAt(word.length() - 1);

            // Avoid unnecessary traversal after collecting enough words.
            if (suggestions.size() >= limit) {
                return;
            }
        }
    }

    /**
     * Retrieves every complete word currently stored in the Trie.
     *
     */
    public List<String> getAllWords() {

        List<String> words = new ArrayList<>();

        // Begin a complete traversal from the root node.
        collectAllWords(
                root,
                new StringBuilder(),
                words
        );

        return words;
    }

    /**
     * Recursively visits the Trie and collects complete vocabulary words.
     *
     * Unlike prefix completion, this traversal has no result limit.
     *
     */
    private void collectAllWords(
            TrieNode node,
            StringBuilder currentWord,
            List<String> words) {

        // Record the current path only when it represents a full word.
        if (node.endOfWord) {
            words.add(currentWord.toString());
        }

        // Explore every available child to cover the entire vocabulary.
        for (Map.Entry<Character, TrieNode> entry :
                node.children.entrySet()) {

            currentWord.append(entry.getKey());

            // Continue traversal through the selected child node.
            collectAllWords(
                    entry.getValue(),
                    currentWord,
                    words
            );

            // Restore the previous path before examining another child.
            currentWord.deleteCharAt(currentWord.length() - 1);
        }
    }
}
