package com.jobfinder.algorithms.frequency;

// Origin: Darshan Desai, Assignment 2 Task 3 (frequency count with his own chained hash table
// and heap sort). Used in the final project for dataset-wide keyword statistics. Unchanged
// apart from the package line.

/**
 * Holds one word together with how many times it was found.
 * Objects of this class are produced by WordHashTable and then
 * sorted by HeapSorter so the most frequent words come first.
 */
public class WordFrequency {

    private final String word;
    private final int count;

    public WordFrequency(String word, int count) {
        this.word = word;
        this.count = count;
    }

    public String getWord() {
        return word;
    }

    public int getCount() {
        return count;
    }
}