package com.jobfinder.algorithms.frequency;

// Origin: Darshan Desai, Assignment 2 Task 3 (frequency count with his own chained hash table
// and heap sort). Used in the final project for dataset-wide keyword statistics. Unchanged
// apart from the package line.

/**
 * Heap sort for WordFrequency arrays.
 *
 * Goal: highest count first. When two words have the same count,
 * they are ordered alphabetically so the output is always the same.
 *
 * How it works:
 *  1. Build a MIN-heap, so the "smallest" word (lowest count) is at the root.
 *  2. Repeatedly swap the root with the last unsorted position and shrink the heap.
 *     The smallest items are pushed to the back one by one, which leaves the
 *     array in DESCENDING order of frequency.
 *
 * Time complexity: O(n log n). Extra memory: O(1) (sorting is done in place).
 */
public class HeapSorter {

    /** Sorts the array in place: most frequent word at index 0. */
    public static void sortByFrequencyDesc(WordFrequency[] items) {
        int n = items.length;

        // Phase 1: build the min-heap, starting from the last parent node
        for (int i = n / 2 - 1; i >= 0; i--) {
            siftDown(items, n, i);
        }

        // Phase 2: move the current minimum to the end, then repair the heap
        for (int end = n - 1; end > 0; end--) {
            swap(items, 0, end);
            siftDown(items, end, 0);
        }
    }

    /**
     * Pushes the item at 'index' down until both children are not smaller,
     * restoring the min-heap property for the first 'heapSize' elements.
     */
    private static void siftDown(WordFrequency[] items, int heapSize, int index) {
        while (true) {
            int left = 2 * index + 1;
            int right = 2 * index + 2;
            int smallest = index;

            if (left < heapSize && isLower(items[left], items[smallest])) {
                smallest = left;
            }
            if (right < heapSize && isLower(items[right], items[smallest])) {
                smallest = right;
            }
            if (smallest == index) {
                return; // heap property holds
            }
            swap(items, index, smallest);
            index = smallest;
        }
    }

    /**
     * Returns true if 'a' should appear AFTER 'b' in the final ranking:
     * a lower count, or the same count but a word later in the alphabet.
     */
    private static boolean isLower(WordFrequency a, WordFrequency b) {
        if (a.getCount() != b.getCount()) {
            return a.getCount() < b.getCount();
        }
        return a.getWord().compareTo(b.getWord()) > 0;
    }

    private static void swap(WordFrequency[] items, int i, int j) {
        WordFrequency temp = items[i];
        items[i] = items[j];
        items[j] = temp;
    }
}