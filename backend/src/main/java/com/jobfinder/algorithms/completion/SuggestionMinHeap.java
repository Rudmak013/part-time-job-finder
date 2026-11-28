package com.jobfinder.algorithms.completion;

// Origin: Meetkumar Gajjar, Assignment 2 Task 2 (word completion). Copied unchanged apart from
// the package line; compareBest is made public so the completion service can use it.

import java.util.ArrayList;
import java.util.List;

/** Fixed-capacity min-heap whose root is the least desirable retained suggestion. */
public final class SuggestionMinHeap {
    private final int capacity;
    private final List<WordSuggestion> items = new ArrayList<>();

    public SuggestionMinHeap(int capacity) { this.capacity = Math.max(0, capacity); }
    public int size() { return items.size(); }
    public boolean isEmpty() { return items.isEmpty(); }

    public void offer(WordSuggestion candidate) {
        if (capacity == 0) return;
        if (items.size() < capacity) {
            items.add(candidate); siftUp(items.size() - 1);
        } else if (compareBest(candidate, items.get(0)) > 0) {
            items.set(0, candidate); siftDown(0);
        }
    }

    public WordSuggestion removeMin() {
        if (items.isEmpty()) return null;
        WordSuggestion min = items.get(0), last = items.remove(items.size() - 1);
        if (!items.isEmpty()) { items.set(0, last); siftDown(0); }
        return min;
    }

    /** Positive means a is better (higher frequency, then alphabetically earlier). */
    public static int compareBest(WordSuggestion a, WordSuggestion b) {
        int byFrequency = Integer.compare(a.getFrequency(), b.getFrequency());
        return byFrequency != 0 ? byFrequency : b.getWord().compareTo(a.getWord());
    }
    private void siftUp(int i) {
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (compareBest(items.get(i), items.get(parent)) >= 0) break;
            swap(i, parent); i = parent;
        }
    }
    private void siftDown(int i) {
        while (true) {
            int left = 2 * i + 1, right = left + 1, least = i;
            if (left < items.size() && compareBest(items.get(left), items.get(least)) < 0) least = left;
            if (right < items.size() && compareBest(items.get(right), items.get(least)) < 0) least = right;
            if (least == i) return;
            swap(i, least); i = least;
        }
    }
    private void swap(int a, int b) { WordSuggestion tmp = items.get(a); items.set(a, items.get(b)); items.set(b, tmp); }
}
