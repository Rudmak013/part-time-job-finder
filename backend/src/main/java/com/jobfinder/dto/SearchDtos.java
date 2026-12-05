package com.jobfinder.dto;

import java.util.List;
import java.util.Map;

/** Request and response shapes of the search API. */
public final class SearchDtos {

    private SearchDtos() {
    }

    public record SearchRequest(String q, String mode, String company, String city, String jobType, String category,
                                String sort, int page, int size) {
    }

    /** One ranked result: the job, its rank score and the Boyer-Moore count of each keyword. */
    public record SearchHit(JobSummary job, int score, int totalOccurrences, int keywordsMatched,
                            Map<String, Integer> occurrences) {
    }

    public record Suggestion(String word, int distance) {
    }

    public record SearchResponse(String query, List<String> terms, boolean phrase, String mode, String sort,
                                 int total, int page, int size, List<SearchHit> results,
                                 Map<String, List<Suggestion>> corrections, String didYouMean,
                                 Integer didYouMeanResults, int timesSearched, long elapsedMicros,
                                 long boyerMooreComparisons,
                                 Map<String, Map<String, Integer>> facets,
                                 List<Relaxation> relaxations, Pipeline pipeline,
                                 NotAKeyword notAKeyword) {
    }

    /** The search text was recognised by a regex as something other than a job keyword (type: email, phone number, postal code ...). */
    public record NotAKeyword(String type, String value) {
    }

    /** What each step of the search did, so the page can show every feature working on this one query. */
    public record Pipeline(boolean queryPassedRegex, int indexedJobs, int indexedWords,
                           Map<String, Integer> postings, int matchedBeforeFilters, int afterFilters,
                           String rankFormula) {
    }

    /** "Remove filter X to see N jobs", shown when a search finds nothing. */
    public record Relaxation(String filter, String value, int total) {
    }

    public record CompletionItem(String word, int frequency) {
    }

    public record SpellResult(String word, boolean correct, List<Suggestion> suggestions) {
    }

    public record FrequencyResult(String jobId, String title, String company, String url, String word,
                                  int wholeWordCount, int substringCount, long boyerMooreComparisons,
                                  long naiveComparisons, int totalWords, int distinctWords,
                                  List<WordCount> topWords) {
    }

    public record WordCount(String word, int count) {
    }

    public record TopSearch(String query, int count) {
    }
}
