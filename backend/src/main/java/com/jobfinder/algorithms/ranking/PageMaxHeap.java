package com.jobfinder.algorithms.ranking;

import java.util.ArrayList;
import java.util.List;

/**
 * Max-heap of jobs by rank score, stored in an array list.
 * Children of i are 2i+1 and 2i+2, parent is (i-1)/2.
 *
 * Origin: Rudra Patel, Assignment 2 Task 5 (PageMaxHeap.java). Same insert / extractMax /
 * ordering rule; the element type changed from WebPage to RankedJob.
 *
 * Use in the final project: page ranking. All matching jobs are inserted (O(n log n) total,
 * O(log n) each) and the best k are extracted (O(k log n)), so only the requested page of
 * results is ever fully ordered.
 */
public class PageMaxHeap {

    private final List<RankedJob> heap = new ArrayList<>();

    public int size() {
        return heap.size();
    }

    public boolean isEmpty() {
        return heap.isEmpty();
    }

    // add at the end and move up, O(log n)
    public void insert(RankedJob job) {
        heap.add(job);
        int i = heap.size() - 1;
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (!higher(heap.get(i), heap.get(parent))) {
                break;
            }
            swap(i, parent);
            i = parent;
        }
    }

    // remove the top job, put the last one at the root and move it down, O(log n)
    public RankedJob extractMax() {
        if (heap.isEmpty()) {
            return null;
        }
        RankedJob top = heap.get(0);
        RankedJob last = heap.remove(heap.size() - 1);
        if (!heap.isEmpty()) {
            heap.set(0, last);
            int i = 0;
            while (true) {
                int left = 2 * i + 1;
                int right = left + 1;
                int best = i;
                if (left < heap.size() && higher(heap.get(left), heap.get(best))) {
                    best = left;
                }
                if (right < heap.size() && higher(heap.get(right), heap.get(best))) {
                    best = right;
                }
                if (best == i) {
                    break;
                }
                swap(i, best);
                i = best;
            }
        }
        return top;
    }

    /** Removes and returns the best {@code k} jobs, best first. */
    public List<RankedJob> extractTop(int k) {
        List<RankedJob> top = new ArrayList<>();
        while (top.size() < k && !heap.isEmpty()) {
            top.add(extractMax());
        }
        return top;
    }

    // higher score first; on a tie, more matched words, then title A-Z, then original order
    static boolean higher(RankedJob a, RankedJob b) {
        if (a.getScore() != b.getScore()) {
            return a.getScore() > b.getScore();
        }
        if (a.getKeywordsMatched() != b.getKeywordsMatched()) {
            return a.getKeywordsMatched() > b.getKeywordsMatched();
        }
        int byTitle = a.getTitle().compareToIgnoreCase(b.getTitle());
        if (byTitle != 0) {
            return byTitle < 0;
        }
        return a.getIndex() < b.getIndex();
    }

    private void swap(int i, int j) {
        RankedJob t = heap.get(i);
        heap.set(i, heap.get(j));
        heap.set(j, t);
    }
}
