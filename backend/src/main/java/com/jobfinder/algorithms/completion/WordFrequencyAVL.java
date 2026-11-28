package com.jobfinder.algorithms.completion;

// Origin: Meetkumar Gajjar, Assignment 2 Task 2 (word completion). Copied unchanged apart from
// the package line; compareBest is made public so the completion service can use it.

import java.util.ArrayList;
import java.util.List;

/** AVL map from lowercase words to their occurrence counts. */
public final class WordFrequencyAVL {
    static final class Node {
        final String word;
        int frequency;
        int height = 1;
        Node left;
        Node right;
        Node(String word) { this.word = word; this.frequency = 1; }
    }

    private Node root;
    private int size;

    public void insert(String word) {
        if (word == null || word.isEmpty()) return;
        root = insert(root, word.toLowerCase());
    }

    private Node insert(Node node, String word) {
        if (node == null) { size++; return new Node(word); }
        int cmp = word.compareTo(node.word);
        if (cmp == 0) { node.frequency++; return node; }
        if (cmp < 0) node.left = insert(node.left, word);
        else node.right = insert(node.right, word);
        updateHeight(node);
        int balance = balance(node);
        if (balance > 1 && word.compareTo(node.left.word) < 0) return rotateRight(node); // LL
        if (balance < -1 && word.compareTo(node.right.word) > 0) return rotateLeft(node); // RR
        if (balance > 1 && word.compareTo(node.left.word) > 0) { node.left = rotateLeft(node.left); return rotateRight(node); } // LR
        if (balance < -1 && word.compareTo(node.right.word) < 0) { node.right = rotateRight(node.right); return rotateLeft(node); } // RL
        return node;
    }

    public int search(String word) {
        if (word == null) return 0;
        Node node = root;
        String key = word.toLowerCase();
        while (node != null) {
            int cmp = key.compareTo(node.word);
            if (cmp == 0) return node.frequency;
            node = cmp < 0 ? node.left : node.right;
        }
        return 0;
    }

    public int size() { return size; }

    /** Collects matching words, pruning subtrees that are lexically before the prefix range. */
    public List<WordSuggestion> withPrefix(String prefix) {
        List<WordSuggestion> result = new ArrayList<>();
        if (prefix != null) collect(root, prefix.toLowerCase(), result);
        return result;
    }

    private void collect(Node node, String prefix, List<WordSuggestion> result) {
        if (node == null) return;
        int cmp = node.word.compareTo(prefix);
        if (cmp < 0) {
            collect(node.right, prefix, result);
            return;
        }
        collect(node.left, prefix, result);
        if (node.word.startsWith(prefix)) {
            result.add(new WordSuggestion(node.word, node.frequency));
            collect(node.right, prefix, result);
        }
        // If node sorts after the prefix without matching it, every right descendant does too.
    }

    private static int height(Node n) { return n == null ? 0 : n.height; }
    private static int balance(Node n) { return n == null ? 0 : height(n.left) - height(n.right); }
    private static void updateHeight(Node n) { n.height = 1 + Math.max(height(n.left), height(n.right)); }
    private static Node rotateRight(Node y) {
        Node x = y.left, middle = x.right;
        x.right = y; y.left = middle;
        updateHeight(y); updateHeight(x); return x;
    }
    private static Node rotateLeft(Node x) {
        Node y = x.right, middle = y.left;
        y.left = x; x.right = middle;
        updateHeight(x); updateHeight(y); return y;
    }

    /** Structural invariant check used by the self-test harness. */
    public boolean isBalanced() { return check(root) >= 0; }
    private int check(Node n) {
        if (n == null) return 0;
        int l = check(n.left), r = check(n.right);
        if (l < 0 || r < 0 || Math.abs(l - r) > 1 || n.height != 1 + Math.max(l, r)) return -1;
        return n.height;
    }
}
