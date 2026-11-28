package com.jobfinder.algorithms.ranking;

import java.util.Comparator;
import java.util.List;

/**
 * Result sorting with merge sort.
 *
 * Origin: Rudra Patel, Assignment 3 Task 5 (mergeSort / merge in PageRanker.java). The
 * algorithm is the same; the comparison is now passed in, so the same merge sort sorts
 * search results by relevance, title, company, location or posting date.
 *
 * Why merge sort: O(n log n) in every case and stable, so jobs that compare equal keep
 * their relevance order when the user sorts by another field.
 */
public final class ResultSorter {

    private ResultSorter() {
    }

    public static <T> void sort(List<T> items, Comparator<? super T> order) {
        @SuppressWarnings("unchecked")
        T[] arr = (T[]) items.toArray();
        @SuppressWarnings("unchecked")
        T[] temp = (T[]) new Object[arr.length];
        mergeSort(arr, temp, 0, arr.length - 1, order);
        for (int i = 0; i < arr.length; i++) {
            items.set(i, arr[i]);
        }
    }

    // Recursive merge sort on arr[left..right]; temp is allocated once by the caller
    private static <T> void mergeSort(T[] arr, T[] temp, int left, int right, Comparator<? super T> order) {
        if (left >= right) {
            return;   // 0 or 1 element: already sorted
        }
        int mid = left + (right - left) / 2;   // avoids int overflow
        mergeSort(arr, temp, left, mid, order);
        mergeSort(arr, temp, mid + 1, right, order);
        merge(arr, temp, left, mid, right, order);
    }

    // Merges the sorted halves arr[left..mid] and arr[mid+1..right]
    private static <T> void merge(T[] arr, T[] temp, int left, int mid, int right, Comparator<? super T> order) {
        for (int i = left; i <= right; i++) {
            temp[i] = arr[i];
        }
        int a = left;
        int b = mid + 1;
        int out = left;
        while (a <= mid && b <= right) {
            // "<= 0" takes from the LEFT half on ties -> stable sort
            if (order.compare(temp[a], temp[b]) <= 0) {
                arr[out++] = temp[a++];
            } else {
                arr[out++] = temp[b++];
            }
        }
        while (a <= mid) {
            arr[out++] = temp[a++];
        }
    }
}
