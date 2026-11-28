package com.jobfinder.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.PriorityQueue;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.jobfinder.algorithms.frequency.BoyerMoore;
import com.jobfinder.dto.JobSummary;
import com.jobfinder.model.JobPosting;
import com.jobfinder.model.Preferences;
import com.jobfinder.model.SearchHistoryEntry;
import com.jobfinder.text.TextNormalizer;

/**
 * Recommendation system: ranks jobs for a user from their preferences and search history.
 *
 * Score of a job (each part is explained back to the user as a "reason"):
 *   City is a filter, not a score: when the user picked a city, only jobs in that city
 *   are considered at all (a strong keyword match elsewhere must not outrank it).
 *   +4  located in the preferred city (always true when a city is set; shown as a reason)
 *   +3  has a preferred job type (e.g. Part-time)
 *   +2  in a preferred category
 *   +2  from a preferred company
 *   +2  each preference keyword found (Boyer-Moore count, at most 3 per keyword)
 *   +1  each of the user's 3 most frequent past search words found
 *   +1  states an hourly wage at or above the minimum wanted; -2 if it states a lower wage
 * Only jobs with a positive score are kept. The best K are found with a size-K min-heap
 * (java.util.PriorityQueue): O(n log K) instead of sorting all n jobs.
 */
@Service
public class RecommendationService {

    public record Recommendation(JobSummary job, int score, List<String> reasons) {
    }

    private record Scored(int position, int score, List<String> reasons) {
    }

    private final JobIndexService indexService;
    private final SearchFrequencyService searchFrequency;

    public RecommendationService(JobIndexService indexService, SearchFrequencyService searchFrequency) {
        this.indexService = indexService;
        this.searchFrequency = searchFrequency;
    }

    public List<Recommendation> recommend(String userId, Preferences prefs, int k) {
        int limit = k <= 0 ? 10 : Math.min(k, 50);
        JobIndexService.Snapshot snap = indexService.current();

        Set<String> keywords = new LinkedHashSet<>();
        for (String kw : prefs.getKeywords()) {
            String joined = String.join(" ", TextNormalizer.tokenizeAll(kw));
            if (!joined.isBlank()) {
                keywords.add(joined);
            }
        }
        Set<String> historyWords = new LinkedHashSet<>();
        if (userId != null) {
            List<SearchHistoryEntry> history = new ArrayList<>(searchFrequency.historyOf(userId));
            history.sort((a, b) -> Integer.compare(b.getCount(), a.getCount()));
            for (SearchHistoryEntry e : history) {
                for (String w : TextNormalizer.tokenize(e.getNormalizedQuery())) {
                    if (historyWords.size() < 3 && !keywords.contains(w)) {
                        historyWords.add(w);
                    }
                }
            }
        }
        List<BoyerMoore> keywordMatchers = keywords.stream().map(BoyerMoore::new).toList();
        List<BoyerMoore> historyMatchers = historyWords.stream().map(BoyerMoore::new).toList();

        PriorityQueue<Scored> best = new PriorityQueue<>((a, b) -> a.score() != b.score()
                ? Integer.compare(a.score(), b.score()) : Integer.compare(b.position(), a.position()));
        String city = prefs.getCity() == null ? "" : prefs.getCity().trim();
        for (int i = 0; i < snap.jobs.size(); i++) {
            if (!city.isEmpty() && !city.equalsIgnoreCase(snap.jobs.get(i).getCity())) {
                continue;   // outside the chosen city
            }
            Scored s = score(i, snap.jobs.get(i), snap.tokenText.get(i), prefs, keywordMatchers, historyMatchers);
            if (s.score() <= 0) {
                continue;
            }
            best.offer(s);
            if (best.size() > limit) {
                best.poll();   // drop the weakest of the K+1
            }
        }
        List<Scored> ordered = new ArrayList<>(best);
        ordered.sort((a, b) -> a.score() != b.score() ? Integer.compare(b.score(), a.score()) : Integer.compare(a.position(), b.position()));
        List<Recommendation> result = new ArrayList<>();
        for (Scored s : ordered) {
            result.add(new Recommendation(JobSummary.of(snap.jobs.get(s.position())), s.score(), s.reasons()));
        }
        return result;
    }

    private Scored score(int pos, JobPosting job, String tokenText, Preferences p,
                         List<BoyerMoore> keywordMatchers, List<BoyerMoore> historyMatchers) {
        int score = 0;
        List<String> reasons = new ArrayList<>();
        if (p.getCity() != null && !p.getCity().isBlank() && p.getCity().trim().equalsIgnoreCase(job.getCity())) {
            score += 4;
            reasons.add("in " + job.getCity());
        }
        String type = job.getJobType() == null ? "" : job.getJobType().toLowerCase(Locale.ROOT);
        for (String t : p.getJobTypes()) {
            if (!t.isBlank() && type.contains(t.toLowerCase(Locale.ROOT))) {
                score += 3;
                reasons.add(job.getJobType());
                break;
            }
        }
        if (p.getCategories().stream().anyMatch(c -> c.equalsIgnoreCase(job.getCategory()))) {
            score += 2;
            reasons.add("category " + job.getCategory());
        }
        if (p.getCompanies().stream().anyMatch(c -> c.equalsIgnoreCase(job.getCompany()) || c.equalsIgnoreCase(job.getSourcePortal()))) {
            score += 2;
            reasons.add("at " + job.getCompany());
        }
        for (BoyerMoore bm : keywordMatchers) {
            int n = Math.min(bm.countWholeWordOccurrences(tokenText), 3);
            if (n > 0) {
                score += 2 * n;
                reasons.add("mentions \"" + bm.getPattern() + "\"" + (n > 1 ? " x" + n : ""));
            }
        }
        for (BoyerMoore bm : historyMatchers) {
            if (bm.countWholeWordOccurrences(tokenText) > 0) {
                score += 1;
                reasons.add("you searched \"" + bm.getPattern() + "\"");
            }
        }
        if (p.getMinHourlyWage() != null && job.getHourlyWage() != null) {
            if (job.getHourlyWage() >= p.getMinHourlyWage()) {
                score += 1;
                reasons.add(String.format("pays $%.2f/h", job.getHourlyWage()));
            } else {
                score -= 2;
            }
        }
        return new Scored(pos, score, reasons);
    }
}
