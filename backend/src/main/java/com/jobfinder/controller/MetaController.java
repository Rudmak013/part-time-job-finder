package com.jobfinder.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.jobfinder.dto.SearchDtos.WordCount;
import com.jobfinder.model.JobPosting;
import com.jobfinder.service.CrawlService;
import com.jobfinder.service.FrequencyService;
import com.jobfinder.service.JobIndexService;
import com.jobfinder.service.SearchService;

/** Health check, filter values for the search form, portal hiring status and dataset statistics. */
@RestController
public class MetaController {

    private final JobIndexService indexService;
    private final FrequencyService frequency;
    private final CrawlService crawls;

    public MetaController(JobIndexService indexService, FrequencyService frequency, CrawlService crawls) {
        this.indexService = indexService;
        this.frequency = frequency;
        this.crawls = crawls;
    }

    /** 200 UP once the data is loaded; 503 STARTING before that, so a host does not send users to a half-started app. */
    @GetMapping("/api/health")
    public org.springframework.http.ResponseEntity<Map<String, Object>> health() {
        JobIndexService.Snapshot s = indexService.current();
        boolean ready = com.jobfinder.config.DataInitializer.isReady();
        return org.springframework.http.ResponseEntity.status(ready ? 200 : 503)
                .body(Map.of("status", ready ? "UP" : "STARTING", "jobsIndexed", s.jobs.size(), "indexBuiltAt", s.builtAt.toString()));
    }

    /** Distinct values (with counts) for the filter drop-downs. */
    @GetMapping("/api/meta/filters")
    public Map<String, Object> filters() {
        List<JobPosting> jobs = indexService.current().jobs;
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("companies", countBy(jobs, "company"));
        out.put("cities", countBy(jobs, "city"));
        out.put("categories", countBy(jobs, "category"));
        out.put("jobTypes", countBy(jobs, "jobType"));
        out.put("sorts", List.of("relevance", "title", "company", "location", "posted"));
        return out;
    }

    private static Map<String, Integer> countBy(List<JobPosting> jobs, String facet) {
        Map<String, Integer> counts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (JobPosting j : jobs) {
            for (String v : SearchService.facetValues(j, facet)) {
                counts.merge(v, 1, Integer::sum);
            }
        }
        return counts;
    }

    @GetMapping("/api/portals")
    public List<Map<String, Object>> portals() {
        return crawls.portalStatus();
    }

    @GetMapping("/api/stats/dataset")
    public Map<String, Object> dataset(@RequestParam(defaultValue = "20") int top) {
        JobIndexService.Snapshot s = indexService.current();
        List<WordCount> words = frequency.datasetTopWords(Math.max(1, Math.min(top, 100)));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("jobs", s.jobs.size());
        out.put("indexedWords", s.index.getUniqueWordCount());
        out.put("spellVocabulary", s.spellChecker.vocabularySize());
        out.put("completionVocabulary", s.completer.vocabularySize());
        out.put("completionTreeBalanced", s.completer.isBalanced());
        out.put("indexBuildMillis", s.buildMillis);
        out.put("topWords", words);
        return out;
    }
}
