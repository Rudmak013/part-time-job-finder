package com.jobfinder.algorithms.index;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * One node of the inverted-index trie.
 *
 * Origin: Darshan Desai, Assignment 3 Task 6 (trie_node.java). Renamed to Java naming
 * conventions for the final project; the structure is unchanged.
 */
public class IndexTrieNode {

    // Child node for each next character of a word
    final Map<Character, IndexTrieNode> children = new HashMap<>();

    // True when a complete indexed word ends at this node
    boolean endOfWord;

    // Ids of the job postings that contain the word ending here (the "postings list")
    final Set<Integer> documentIds = new HashSet<>();
}
