package com.jobfinder.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.jobfinder.algorithms.frequency.BoyerMoore;
import com.jobfinder.algorithms.ranking.PageMaxHeap;
import com.jobfinder.algorithms.ranking.RankedJob;
import com.jobfinder.algorithms.ranking.ResultSorter;
import com.jobfinder.algorithms.search.KmpMatcher;
import com.jobfinder.algorithms.spell.SuggestionMergeSort;
import com.jobfinder.dto.JobSummary;
import com.jobfinder.dto.SearchDtos.NotAKeyword;
import com.jobfinder.dto.SearchDtos.Pipeline;
import com.jobfinder.dto.SearchDtos.Relaxation;
import com.jobfinder.dto.SearchDtos.SearchHit;
import com.jobfinder.dto.SearchDtos.SearchRequest;
import com.jobfinder.dto.SearchDtos.SearchResponse;
import com.jobfinder.dto.SearchDtos.Suggestion;
import com.jobfinder.exception.ValidationException;
import com.jobfinder.model.JobPosting;
import com.jobfinder.regex.RegexValidators;
import com.jobfinder.text.TextNormalizer;

/**
 * The search pipeline that ties the members' features together:
 *
 *   1. validate the query with a regular expression                        (regex validation)
 *   2. tokenize it with the shared normalizer
 *   3. check each word against the vocabulary, suggest corrections           (Nilang: spell checking)
 *   4. look the words up in the inverted index (OR or AND)                   (Darshan: inverted index)
 *   5. "quoted text" is an exact phrase, confirmed with KMP                  (Mahima: KMP)
 *   6. filter by company / city / job type / category
 *   7. count every keyword in every candidate with Boyer-Moore              (Rudra: frequency count)
 *   8. rank with the max heap: score = 2 x distinct keywords + occurrences  (Rudra: page ranking)
 *   9. optional re-sort by title, company, city or posting age (merge sort) (Rudra: result sorting)
 *  10. record the query and its count                                       (Mahima: search frequency)
 */
@Service
public class SearchService {

    public static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> SORTS = Set.of("relevance", "title", "company", "location", "posted");

    private final JobIndexService indexService;
    private final SearchFrequencyService searchFrequency;

    public SearchService(JobIndexService indexService, SearchFrequencyService searchFrequency) {
        this.indexService = indexService;
        this.searchFrequency = searchFrequency;
    }

    public SearchResponse search(SearchRequest req, String userId, boolean record) {
        long start = System.nanoTime();
        String sort = req.sort() == null || req.sort().isBlank() ? "relevance" : req.sort().toLowerCase(Locale.ROOT);
        if (!SORTS.contains(sort)) {
            throw new ValidationException("Unknown sort '" + req.sort() + "'", Map.of("sort", "use one of " + SORTS));
        }
        String mode = "all".equalsIgnoreCase(req.mode()) ? "all" : "any";
        int size = req.size() <= 0 ? 20 : Math.min(req.size(), MAX_PAGE_SIZE);
        int page = Math.max(req.page(), 0);
        JobIndexService.Snapshot snap = indexService.current();

        String q = req.q() == null ? "" : req.q().trim();
        boolean browse = q.isEmpty();
        boolean phrase = false;
        String phraseText = null;
        List<String> terms = List.of();
        Map<String, List<Suggestion>> corrections = new LinkedHashMap<>();
        List<Integer> candidates = new ArrayList<>();

        if (browse) {
            for (int i = 0; i < snap.jobs.size(); i++) {
                candidates.add(i);
            }
        } else if (RegexValidators.nonKeywordType(q) != null) {
            // An email, phone number, postal code, web address, date, pay amount or bare number is not a job
            // keyword (recognised with regex): no keyword search, no "did you mean", not counted in popular
            // searches. The page tells the user what it looks like and where it belongs.
            String type = RegexValidators.nonKeywordType(q);
            String shown = q;
            if (type.equals("postal code")) {
                String pc = q.toUpperCase(Locale.ROOT).replace(" ", "");
                shown = pc.substring(0, 3) + " " + pc.substring(3);
            }
            return new SearchResponse(q, List.of(), false, mode, sort, 0, page, size, List.of(), Map.of(), null, null,
                    0, (System.nanoTime() - start) / 1000, 0, Map.of(), List.of(), null, new NotAKeyword(type, shown));
        } else {
            if (!RegexValidators.isValidSearchQuery(q)) {
                throw new ValidationException("The search text has characters that are not allowed or is longer than 100 characters",
                        Map.of("q", "letters, digits, spaces and ' \" & . , / + ( ) # - only, 1-100 characters"));
            }
            phrase = q.length() > 2 && q.startsWith("\"") && q.endsWith("\"");
            terms = TextNormalizer.tokenize(phrase ? q.substring(1, q.length() - 1) : q);
            if (terms.isEmpty()) {
                throw new ValidationException("Please enter at least one keyword (common words like 'the' or 'and' are ignored)",
                        Map.of("q", "no searchable words"));
            }
            for (String term : terms) {
                if (!snap.spellChecker.isCorrect(term) && snap.index.search(term).isEmpty()) {
                    // Only real words are suggested ("1g3" is a postal-code piece, not a correction for "ig3"),
                    // and a typed letter+digit mix like "ig3" gets no suggestion at all.
                    List<Suggestion> s = new ArrayList<>();
                    if (!RegexValidators.isMixedLettersDigits(term)) {
                        for (SuggestionMergeSort.Suggestion sg : snap.spellChecker.suggest(term, 10)) {
                            if (RegexValidators.isLetterWord(sg.getWord()) && s.size() < 5) {
                                s.add(new Suggestion(sg.getWord(), sg.getDistance()));
                            }
                        }
                    }
                    corrections.put(term, s);
                }
            }
            candidates.addAll(mode.equals("all") ? snap.index.searchAll(terms) : snap.index.searchAny(terms));
            if (phrase) {
                phraseText = String.join(" ", terms);
                List<Integer> kept = new ArrayList<>();
                for (int pos : candidates) {
                    if (KmpMatcher.contains(snap.tokenText.get(pos), phraseText)) {
                        kept.add(pos);
                    }
                }
                candidates = kept;
            }
        }

        int matchedBeforeFilters = candidates.size();

        // Facet counts (like Indeed's filter counts): each drop-down counts the jobs that would match
        // if that one filter were changed, with the query and all the OTHER filters still applied.
        Map<String, Map<String, Integer>> facets = facetCounts(snap, candidates, req);

        // Filters
        List<Integer> filtered = new ArrayList<>();
        for (int pos : candidates) {
            if (matchesFilters(snap.jobs.get(pos), req)) {
                filtered.add(pos);
            }
        }

        // Frequency count (Boyer-Moore, one matcher per keyword, built once) and rank
        List<RankedJob> ranked = new ArrayList<>();
        long comparisons = 0;
        if (browse) {
            for (int pos : filtered) {
                JobPosting j = snap.jobs.get(pos);
                ranked.add(new RankedJob(pos, j.getTitle(), j.getCompany()));
            }
            if (sort.equals("relevance")) {
                sort = "title";   // nothing to rank by without keywords
            }
        } else {
            BoyerMoore[] matchers = new BoyerMoore[terms.size()];
            for (int i = 0; i < terms.size(); i++) {
                matchers[i] = new BoyerMoore(terms.get(i));
            }
            PageMaxHeap heap = new PageMaxHeap();
            for (int pos : filtered) {
                JobPosting j = snap.jobs.get(pos);
                RankedJob r = new RankedJob(pos, j.getTitle(), j.getCompany());
                String text = snap.tokenText.get(pos);
                for (int i = 0; i < matchers.length; i++) {
                    r.addCount(terms.get(i), matchers[i].countWholeWordOccurrences(text));
                    comparisons += matchers[i].getComparisons();
                }
                heap.insert(r);
            }
            ranked = heap.extractTop(heap.size());
        }
        if (!sort.equals("relevance")) {
            ResultSorter.sort(ranked, comparatorFor(sort, snap));
        }

        int total = ranked.size();
        int from = Math.min(page * size, total);
        int to = Math.min(from + size, total);
        List<SearchHit> hits = new ArrayList<>();
        for (RankedJob r : ranked.subList(from, to)) {
            hits.add(new SearchHit(JobSummary.of(snap.jobs.get(r.getIndex())), r.getScore(), r.getTotalOccurrences(),
                    r.getKeywordsMatched(), r.getOccurrencesPerKeyword()));
        }

        // "Did you mean": only when nothing was found and a correction exists
        String didYouMean = null;
        Integer didYouMeanResults = null;
        if (!browse && total == 0 && !corrections.isEmpty()) {
            List<String> fixed = new ArrayList<>();
            for (String term : terms) {
                List<Suggestion> s = corrections.get(term);
                fixed.add(s == null || s.isEmpty() ? term : s.get(0).word());
            }
            if (!fixed.equals(terms)) {
                didYouMean = String.join(" ", fixed);
                didYouMeanResults = (mode.equals("all") ? snap.index.searchAll(fixed) : snap.index.searchAny(fixed)).size();
            }
        }

        // Nothing found with filters on: tell the user how many jobs each filter is hiding.
        List<Relaxation> relaxations = new ArrayList<>();
        if (total == 0) {
            for (String f : FACETS) {
                String v = filterValue(req, f);
                if (notBlank(v)) {
                    int n = facets.get(f).values().stream().mapToInt(Integer::intValue).sum();
                    if (n > 0) {
                        relaxations.add(new Relaxation(f, v, n));
                    }
                }
            }
        }

        int timesSearched = 0;
        if (!browse && record) {
            timesSearched = searchFrequency.record(q, userId, matchedBeforeFilters);
        } else if (!browse) {
            timesSearched = searchFrequency.globalCount(q);
        }
        Map<String, Integer> postings = new LinkedHashMap<>();
        for (String term : terms) {
            postings.put(term, snap.index.search(term).size());
        }
        Pipeline pipeline = new Pipeline(!browse, snap.index.getDocumentCount(), snap.index.getUniqueWordCount(),
                postings, matchedBeforeFilters, filtered.size(), "2 x keywords matched + total occurrences");
        long micros = (System.nanoTime() - start) / 1000;
        return new SearchResponse(q, terms, phrase, mode, sort, total, page, size, hits, corrections, didYouMean,
                didYouMeanResults, timesSearched, micros, comparisons, facets, relaxations, pipeline, null);
    }

    static final List<String> FACETS = List.of("company", "city", "category", "jobType");

    private static String filterValue(SearchRequest req, String facet) {
        return switch (facet) {
            case "company" -> req.company();
            case "city" -> req.city();
            case "category" -> req.category();
            default -> req.jobType();
        };
    }

    /** The facet values of a job. "Full-time, Part-time" counts once as Full-time and once as Part-time. */
    public static List<String> facetValues(JobPosting j, String facet) {
        String v = switch (facet) {
            case "company" -> j.getSourcePortal();
            case "city" -> j.getCity();
            case "category" -> j.getCategory();
            default -> j.getJobType();
        };
        if (v == null || v.isBlank()) {
            return List.of();
        }
        if (!facet.equals("jobType")) {
            return List.of(v.trim());
        }
        List<String> parts = new ArrayList<>();
        for (String p : v.split(",")) {
            if (!p.isBlank()) {
                parts.add(p.trim());
            }
        }
        return parts;
    }

    private static SearchRequest without(SearchRequest r, String facet) {
        return new SearchRequest(r.q(), r.mode(),
                facet.equals("company") ? null : r.company(),
                facet.equals("city") ? null : r.city(),
                facet.equals("jobType") ? null : r.jobType(),
                facet.equals("category") ? null : r.category(),
                r.sort(), r.page(), r.size());
    }

    /** One pass per facet over the query's candidates: O(4 n). Values are sorted A-Z. */
    static Map<String, Map<String, Integer>> facetCounts(JobIndexService.Snapshot snap, List<Integer> candidates, SearchRequest req) {
        Map<String, Map<String, Integer>> out = new LinkedHashMap<>();
        for (String f : FACETS) {
            SearchRequest others = without(req, f);
            Map<String, Integer> counts = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            for (int pos : candidates) {
                JobPosting j = snap.jobs.get(pos);
                if (!matchesFilters(j, others)) {
                    continue;
                }
                for (String v : facetValues(j, f)) {
                    counts.merge(v, 1, Integer::sum);
                }
            }
            out.put(f, counts);
        }
        return out;
    }

    static boolean matchesFilters(JobPosting j, SearchRequest req) {
        if (notBlank(req.company()) && !equalsAny(req.company(), j.getCompany(), j.getSourcePortal())) {
            return false;
        }
        if (notBlank(req.city()) && !req.city().trim().equalsIgnoreCase(j.getCity())) {
            return false;
        }
        if (notBlank(req.jobType())) {
            String wanted = req.jobType().trim().toLowerCase(Locale.ROOT);
            String have = j.getJobType() == null ? "" : j.getJobType().toLowerCase(Locale.ROOT);
            if (!have.contains(wanted)) {
                return false;
            }
        }
        if (notBlank(req.category()) && !req.category().trim().equalsIgnoreCase(j.getCategory())) {
            return false;
        }
        return true;
    }

    private static boolean equalsAny(String wanted, String... values) {
        for (String v : values) {
            if (v != null && v.equalsIgnoreCase(wanted.trim())) {
                return true;
            }
        }
        return false;
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private static Comparator<RankedJob> comparatorFor(String sort, JobIndexService.Snapshot snap) {
        return switch (sort) {
            case "title" -> Comparator.comparing(r -> snap.jobs.get(r.getIndex()).getTitle(), String.CASE_INSENSITIVE_ORDER);
            case "company" -> Comparator.comparing(r -> snap.jobs.get(r.getIndex()).getCompany(), String.CASE_INSENSITIVE_ORDER);
            case "location" -> Comparator.comparing(r -> nullToEmpty(snap.jobs.get(r.getIndex()).getCity()), String.CASE_INSENSITIVE_ORDER);
            case "posted" -> Comparator.comparingInt(r -> PostedAge.days(snap.jobs.get(r.getIndex()).getPostedDate()));
            default -> (a, b) -> 0;
        };
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
