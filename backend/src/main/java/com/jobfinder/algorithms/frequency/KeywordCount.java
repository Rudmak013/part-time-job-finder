package com.jobfinder.algorithms.frequency;

// Origin: Rudra Patel, Assignment 2 Task 5. Made a public record-like class for the REST API.

// A keyword and its count on one page (used for sorting)
public class KeywordCount {
    final String word;
    final int count;

    KeywordCount(String word, int count) {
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
