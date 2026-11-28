package com.jobfinder.algorithms.search;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Search frequency: how many times each query has been searched.
 *
 * Origin: Mahima Ahmed Priotee, Assignment 3 Task 4 (SearchCount, incrementSearchCount,
 * searchFrequencyOf and printTopSearches in SearchFrequencyTracker.java). Same idea: a HashMap
 * keyed by the lower-case query keeps the first spelling and the count; top searches are sorted
 * by count, then query text. In the final project the counts are also saved in MongoDB
 * (see SearchFrequencyService) so they survive restarts, like her query-log CSV did.
 */
public class SearchFrequencyTable {

    /** A query's first display spelling and its current search frequency. */
    public record SearchCount(String query, int frequency) {
    }

    private final Map<String, SearchCount> counts = new HashMap<>();

    public static String normalize(String query) {
        return query.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    /** Increments the case-insensitive count, keeping the first spelling. Returns the new count. */
    public synchronized int increment(String query) {
        String display = query.trim().replaceAll("\\s+", " ");
        String key = normalize(display);
        SearchCount previous = counts.get(key);
        int next = previous == null ? 1 : previous.frequency() + 1;
        counts.put(key, new SearchCount(previous == null ? display : previous.query(), next));
        return next;
    }

    /** Sets a count directly (used when loading saved counts at start-up). */
    public synchronized void put(String query, int frequency) {
        counts.put(normalize(query), new SearchCount(query, frequency));
    }

    public synchronized int frequencyOf(String query) {
        SearchCount count = counts.get(normalize(query));
        return count == null ? 0 : count.frequency();
    }

    /** Most searched queries, highest count first, ties by query text. */
    public synchronized List<SearchCount> top(int limit) {
        List<SearchCount> list = new ArrayList<>(counts.values());
        list.sort((first, second) -> {
            int byFrequency = Integer.compare(second.frequency(), first.frequency());
            return byFrequency != 0 ? byFrequency : first.query().compareToIgnoreCase(second.query());
        });
        return list.subList(0, Math.min(Math.max(limit, 0), list.size()));
    }

    /** Past queries that contain {@code text}, found with KMP. */
    public synchronized List<SearchCount> containing(String text) {
        String pattern = normalize(text);
        List<SearchCount> result = new ArrayList<>();
        for (Map.Entry<String, SearchCount> e : counts.entrySet()) {
            if (KmpMatcher.contains(e.getKey(), pattern)) {
                result.add(e.getValue());
            }
        }
        result.sort((a, b) -> Integer.compare(b.frequency(), a.frequency()));
        return result;
    }

    public synchronized int size() {
        return counts.size();
    }
}
