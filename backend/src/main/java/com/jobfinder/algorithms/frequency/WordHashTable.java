package com.jobfinder.algorithms.frequency;

// Origin: Darshan Desai, Assignment 2 Task 3 (frequency count with his own chained hash table
// and heap sort). Used in the final project for dataset-wide keyword statistics. Unchanged
// apart from the package line.

/**
 * A hash table written from scratch (no java.util.HashMap) that maps
 * a word to the number of times it occurs.
 *
 * Collision handling: separate chaining. Every bucket is a small linked
 * list, so two words that land in the same bucket are both kept.
 *
 * Resizing: when (stored words / number of buckets) goes above 0.75,
 * the bucket array is doubled and every word is re-inserted. This keeps
 * the chains short, so insert and lookup stay O(1) on average.
 */
public class WordHashTable {

    /** One entry in a bucket's linked list. */
    private static class Node {
        String word;
        int count;
        Node next;

        Node(String word, int count, Node next) {
            this.word = word;
            this.count = count;
            this.next = next;
        }
    }

    private static final int DEFAULT_CAPACITY = 16;
    private static final double MAX_LOAD_FACTOR = 0.75;

    private Node[] buckets;      // the array of chains
    private int uniqueWords;     // number of different words stored
    private int totalWords;      // sum of all counts (every occurrence)

    public WordHashTable() {
        buckets = new Node[DEFAULT_CAPACITY];
    }

    /**
     * Polynomial rolling hash: h = h * 31 + character.
     * The sign bit is removed so the result is never negative,
     * then the value is reduced to a valid bucket index.
     */
    private int bucketIndex(String word, int tableLength) {
        int hash = 0;
        for (int i = 0; i < word.length(); i++) {
            hash = 31 * hash + word.charAt(i);
        }
        return (hash & 0x7fffffff) % tableLength;
    }

    /** Adds one occurrence of the word (inserts it with count 1 if new). */
    public void increment(String word) {
        add(word, 1);
    }

    /** Adds 'amount' occurrences of the word (used when merging tables). */
    public void add(String word, int amount) {
        int index = bucketIndex(word, buckets.length);

        // Walk the chain: if the word already exists, just raise its count
        for (Node node = buckets[index]; node != null; node = node.next) {
            if (node.word.equals(word)) {
                node.count += amount;
                totalWords += amount;
                return;
            }
        }

        // Word not found: insert a new node at the head of the chain
        buckets[index] = new Node(word, amount, buckets[index]);
        uniqueWords++;
        totalWords += amount;

        // Grow the table if the chains are getting too long on average
        if ((double) uniqueWords / buckets.length > MAX_LOAD_FACTOR) {
            resize();
        }
    }

    /** Returns how many times the word occurred (0 if never seen). */
    public int getCount(String word) {
        int index = bucketIndex(word, buckets.length);
        for (Node node = buckets[index]; node != null; node = node.next) {
            if (node.word.equals(word)) {
                return node.count;
            }
        }
        return 0;
    }

    /** True if the word is stored in the table. */
    public boolean contains(String word) {
        return getCount(word) > 0;
    }

    /** Doubles the bucket array and re-inserts every node. */
    private void resize() {
        Node[] oldBuckets = buckets;
        buckets = new Node[oldBuckets.length * 2];

        for (Node head : oldBuckets) {
            Node node = head;
            while (node != null) {
                Node nextNode = node.next;            // remember the rest of the old chain
                int newIndex = bucketIndex(node.word, buckets.length);
                node.next = buckets[newIndex];        // move node to its new bucket
                buckets[newIndex] = node;
                node = nextNode;
            }
        }
    }

    /** Copies every (word, count) pair into an array so it can be sorted. */
    public WordFrequency[] toArray() {
        WordFrequency[] result = new WordFrequency[uniqueWords];
        int position = 0;
        for (Node head : buckets) {
            for (Node node = head; node != null; node = node.next) {
                result[position++] = new WordFrequency(node.word, node.count);
            }
        }
        return result;
    }

    public int getUniqueWords() {
        return uniqueWords;
    }

    public int getTotalWords() {
        return totalWords;
    }
}