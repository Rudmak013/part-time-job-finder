package com.jobfinder.algorithms.frequency;

// Origin: Rudra Patel, Assignment 2 Task 5 (keyword counts of one page in an AVL tree).
// Copied unchanged apart from the package line.

import java.util.ArrayList;
import java.util.List;

// AVL tree that stores how many times each keyword appears on one page.
// Insert and lookup are O(log n), n = distinct keywords.
public class KeywordAVLTree {

    private static class Node {
        String word;
        int count;
        int height;   // leaf = 1
        Node left, right;

        Node(String word) {
            this.word = word;
            this.count = 1;
            this.height = 1;
        }
    }

    private Node root;
    private int distinctWords = 0;
    private int totalWords = 0;

    // add one occurrence of a word
    public void add(String word) {
        root = insert(root, word);
        totalWords++;
    }

    // count of the word on this page, 0 if not found
    public int getCount(String word) {
        Node cur = root;
        while (cur != null) {
            int cmp = word.compareTo(cur.word);
            if (cmp == 0) {
                return cur.count;
            }
            cur = (cmp < 0) ? cur.left : cur.right;
        }
        return 0;
    }

    public int distinctWords() {
        return distinctWords;
    }

    public int totalWords() {
        return totalWords;
    }

    public int height() {
        return height(root);
    }

    // in-order traversal gives the words in alphabetical order
    public List<KeywordCount> toList() {
        List<KeywordCount> out = new ArrayList<>(distinctWords);
        inOrder(root, out);
        return out;
    }

    private void inOrder(Node node, List<KeywordCount> out) {
        if (node == null) {
            return;
        }
        inOrder(node.left, out);
        out.add(new KeywordCount(node.word, node.count));
        inOrder(node.right, out);
    }

    // BST insert, then rebalance on the way back up
    private Node insert(Node node, String word) {
        if (node == null) {
            distinctWords++;
            return new Node(word);
        }
        int cmp = word.compareTo(node.word);
        if (cmp == 0) {
            node.count++;   // already in the tree, just count it
            return node;
        } else if (cmp < 0) {
            node.left = insert(node.left, word);
        } else {
            node.right = insert(node.right, word);
        }
        updateHeight(node);
        return rebalance(node);
    }

    // the 4 AVL cases
    private Node rebalance(Node node) {
        int balance = balanceOf(node);
        if (balance > 1) {
            if (balanceOf(node.left) < 0) {
                node.left = rotateLeft(node.left);   // left-right case
            }
            return rotateRight(node);                 // left-left case
        }
        if (balance < -1) {
            if (balanceOf(node.right) > 0) {
                node.right = rotateRight(node.right); // right-left case
            }
            return rotateLeft(node);                  // right-right case
        }
        return node;
    }

    private Node rotateRight(Node y) {
        Node x = y.left;
        y.left = x.right;
        x.right = y;
        updateHeight(y);
        updateHeight(x);
        return x;
    }

    private Node rotateLeft(Node x) {
        Node y = x.right;
        x.right = y.left;
        y.left = x;
        updateHeight(x);
        updateHeight(y);
        return y;
    }

    private int height(Node node) {
        return (node == null) ? 0 : node.height;
    }

    private int balanceOf(Node node) {
        return (node == null) ? 0 : height(node.left) - height(node.right);
    }

    private void updateHeight(Node node) {
        node.height = 1 + Math.max(height(node.left), height(node.right));
    }
}
