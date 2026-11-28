package com.jobfinder.algorithms.completion;

// Origin: Meetkumar Gajjar, Assignment 2 Task 2 (word completion). Copied unchanged apart from
// the package line; compareBest is made public so the completion service can use it.

/** A vocabulary word and its observed occurrence count. */
public final class WordSuggestion {
    private final String word;
    private final int frequency;

    public WordSuggestion(String word, int frequency) {
        this.word = word;
        this.frequency = frequency;
    }

    public String getWord() { return word; }
    public int getFrequency() { return frequency; }
}
