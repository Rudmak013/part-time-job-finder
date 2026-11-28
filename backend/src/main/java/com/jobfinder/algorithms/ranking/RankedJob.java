package com.jobfinder.algorithms.ranking;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One candidate job for the current search, with its frequency counts and rank score.
 *
 * Replaces WebPage (Rudra, A2) and JobPage (Rudra, A3): those classes held the page fields
 * plus the scores of the current search. In the final project the job fields live in
 * JobPosting, and this class only holds a reference (index) plus the search scores.
 */
public class RankedJob {

    // Position of the job in the search engine's job list (stable tie-breaker)
    private final int index;
    private final String title;
    private final String company;

    // Boyer-Moore whole-word count of each query keyword in this job's text
    private final Map<String, Integer> occurrencesPerKeyword = new LinkedHashMap<>();
    private int totalOccurrences;
    private int keywordsMatched;
    private int score;

    public RankedJob(int index, String title, String company) {
        this.index = index;
        this.title = title == null ? "" : title;
        this.company = company == null ? "" : company;
    }

    /** Records the count for one keyword and updates the totals. */
    public void addCount(String keyword, int count) {
        occurrencesPerKeyword.merge(keyword, count, Integer::sum);
        totalOccurrences += count;
        if (count > 0 && occurrencesPerKeyword.get(keyword) == count) {
            keywordsMatched++;
        }
        score = 2 * keywordsMatched + totalOccurrences;
    }

    /** Extra points (used by recommendations for preference matches). */
    public void addBonus(int points) {
        score += points;
    }

    public int getIndex() { return index; }
    public String getTitle() { return title; }
    public String getCompany() { return company; }
    public Map<String, Integer> getOccurrencesPerKeyword() { return occurrencesPerKeyword; }
    public int getTotalOccurrences() { return totalOccurrences; }
    public int getKeywordsMatched() { return keywordsMatched; }
    public int getScore() { return score; }
}
