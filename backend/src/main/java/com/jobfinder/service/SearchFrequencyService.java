package com.jobfinder.service;

import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.jobfinder.algorithms.search.SearchFrequencyTable;
import com.jobfinder.model.SearchHistoryEntry;
import com.jobfinder.repository.SearchHistoryRepository;

/**
 * Search frequency and search history.
 *
 * Mahima's design (A3 Task 4): a HashMap of normalized query -> count, updated on every
 * search, top searches sorted by count, and a persistent log so counts survive restarts.
 * Here the HashMap is SearchFrequencyTable (all users together) and the log is the
 * searchHistory collection in MongoDB (one document per user and query; anonymous searches
 * are stored under "anonymous").
 */
@Service
public class SearchFrequencyService {

    private static final Logger log = LoggerFactory.getLogger(SearchFrequencyService.class);

    private final SearchHistoryRepository repository;
    private final SearchFrequencyTable global = new SearchFrequencyTable();
    /** Normalized queries whose last search matched no job at all (typos, closed roles): kept out of "most searched". */
    private final java.util.Set<String> noMatches = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public SearchFrequencyService(SearchHistoryRepository repository) {
        this.repository = repository;
    }

    /** Rebuilds the global counts from MongoDB (called at start-up). */
    public synchronized void loadFromDatabase() {
        SearchFrequencyTable fresh = new SearchFrequencyTable();
        java.util.Map<String, Integer> sums = new java.util.HashMap<>();
        java.util.Map<String, String> display = new java.util.HashMap<>();
        for (SearchHistoryEntry e : repository.findAll()) {
            sums.merge(e.getNormalizedQuery(), e.getCount(), Integer::sum);
            display.putIfAbsent(e.getNormalizedQuery(), e.getDisplayQuery());
            if (e.getLastResultCount() == 0) {
                noMatches.add(e.getNormalizedQuery());
            } else {
                noMatches.remove(e.getNormalizedQuery());
            }
        }
        sums.forEach((q, c) -> fresh.put(display.get(q), c));
        synchronized (global) {
            for (SearchFrequencyTable.SearchCount sc : fresh.top(Integer.MAX_VALUE)) {
                global.put(sc.query(), sc.frequency());
            }
        }
        log.info("Loaded search frequencies for {} distinct queries", fresh.size());
    }

    /**
     * Counts one search. resultCount = jobs the words matched before any filter.
     * Returns how many times this query has now been searched (all users).
     */
    public int record(String query, String userId, int resultCount) {
        int globalCount = global.increment(query);
        String owner = userId == null ? SearchHistoryEntry.ANONYMOUS : userId;
        String normalized = SearchFrequencyTable.normalize(query);
        if (resultCount == 0) {
            noMatches.add(normalized);
        } else {
            noMatches.remove(normalized);
        }
        try {
            saveEntry(owner, normalized, query, resultCount);
        } catch (DuplicateKeyException race) {
            // Two identical searches at the same moment: the other one created the entry, so update it
            saveEntry(owner, normalized, query, resultCount);
        } catch (RuntimeException dbDown) {
            // History is not critical: the search result is still returned, the failure is logged
            log.warn("Search history not saved for '{}': {}", normalized, dbDown.getClass().getSimpleName());
        }
        return globalCount;
    }

    private void saveEntry(String owner, String normalized, String query, int resultCount) {
        Instant now = Instant.now();
        SearchHistoryEntry entry = repository.findByUserIdAndNormalizedQuery(owner, normalized).orElseGet(() -> {
            SearchHistoryEntry e = new SearchHistoryEntry();
            e.setUserId(owner);
            e.setNormalizedQuery(normalized);
            e.setDisplayQuery(query.trim());
            e.setFirstSearchedAt(now);
            return e;
        });
        entry.setCount(entry.getCount() + 1);
        entry.setLastResultCount(resultCount);
        entry.setLastSearchedAt(now);
        repository.save(entry);
    }

    public int globalCount(String query) {
        return global.frequencyOf(query);
    }

    /** A popular search needs at least this many searches, so one-off searches are not shown as "popular". */
    public static final int MIN_POPULAR_COUNT = 2;

    /**
     * Most searched queries that still find jobs and read like real job searches: searched at least twice,
     * every word made of letters only (no "1g3"-style postal-code or store-number pieces) and not an
     * email, phone number, postal code or other non-keyword input.
     */
    public List<SearchFrequencyTable.SearchCount> top(int limit) {
        return global.top(Integer.MAX_VALUE).stream()
                .filter(sc -> !noMatches.contains(SearchFrequencyTable.normalize(sc.query())))
                .filter(sc -> sc.frequency() >= MIN_POPULAR_COUNT)
                .filter(sc -> isSensibleQuery(sc.query()))
                .limit(limit).toList();
    }

    static boolean isSensibleQuery(String query) {
        if (query == null || com.jobfinder.regex.RegexValidators.nonKeywordType(query) != null) {
            return false;
        }
        String q = query.replace("\"", " ").trim();
        String[] words = q.toLowerCase(java.util.Locale.ROOT).split("[\\s,]+");
        if (words.length == 0 || q.isEmpty()) {
            return false;
        }
        boolean hasRealWord = false;
        for (String w : words) {
            String core = w.replaceAll("^[^\\p{L}\\d]+|[^\\p{L}\\d]+$", "");
            if (core.isEmpty()) continue;
            if (!core.matches("[\\p{L}'&.-]+")) return false;          // digits anywhere -> not a job search
            if (core.replaceAll("[^\\p{L}]", "").length() >= 3) hasRealWord = true;
        }
        return hasRealWord;
    }

    /** Past queries containing the text (KMP), all users. */
    public List<SearchFrequencyTable.SearchCount> findContaining(String text) {
        return global.containing(text);
    }

    public List<SearchHistoryEntry> historyOf(String userId) {
        return repository.findByUserIdOrderByLastSearchedAtDesc(userId);
    }

    public void clearHistory(String userId) {
        repository.deleteByUserId(userId);
    }
}
