package com.jobfinder.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.jobfinder.dto.SearchDtos.FrequencyResult;
import com.jobfinder.dto.SearchDtos.SearchRequest;
import com.jobfinder.dto.SearchDtos.SearchResponse;
import com.jobfinder.dto.UserDtos.ApplyInfo;
import com.jobfinder.exception.NotFoundException;
import com.jobfinder.model.ApplyFeedback;
import com.jobfinder.model.JobPosting;
import com.jobfinder.regex.PatternFinder;
import com.jobfinder.regex.TextExtractor;
import com.jobfinder.repository.JobPostingRepository;
import com.jobfinder.security.CurrentUser;
import com.jobfinder.service.ExportService;
import com.jobfinder.service.FrequencyService;
import com.jobfinder.service.SavedJobService;
import com.jobfinder.service.RecentJobsService;
import com.jobfinder.service.SearchService;

/** Job search, job details, word frequency per page, regex patterns per page, apply info and CSV export. */
@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private static final int EXPORT_LIMIT = 500;

    private final SearchService search;
    private final FrequencyService frequency;
    private final ExportService export;
    private final SavedJobService saved;
    private final JobPostingRepository jobs;
    private final RecentJobsService recent;

    public JobController(SearchService search, FrequencyService frequency, ExportService export, SavedJobService saved,
                         JobPostingRepository jobs, RecentJobsService recent) {
        this.recent = recent;
        this.search = search;
        this.frequency = frequency;
        this.export = export;
        this.saved = saved;
        this.jobs = jobs;
    }

    /** GET /api/jobs/recent?limit=12: home page feed (new since the user's last application, or latest). */
    @GetMapping("/recent")
    public RecentJobsService.RecentFeed recent(@RequestParam(defaultValue = "12") int limit) {
        return recent.feed(CurrentUser.idOrNull(), limit);
    }

    /** GET /api/jobs?q=barista&mode=any&city=Windsor&sort=relevance&page=0&size=20 */
    @GetMapping
    public SearchResponse search(@RequestParam(required = false) String q,
                                 @RequestParam(required = false) String mode,
                                 @RequestParam(required = false) String company,
                                 @RequestParam(required = false) String city,
                                 @RequestParam(required = false) String jobType,
                                 @RequestParam(required = false) String category,
                                 @RequestParam(required = false) String sort,
                                 @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "20") int size) {
        return search.search(new SearchRequest(q, mode, company, city, jobType, category, sort, page, size),
                CurrentUser.idOrNull(), true);
    }

    /** Same search as GET /api/jobs, returned as a CSV download (up to 500 rows). Not counted as a new search. */
    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<String> exportCsv(@RequestParam(required = false) String q,
                                            @RequestParam(required = false) String mode,
                                            @RequestParam(required = false) String company,
                                            @RequestParam(required = false) String city,
                                            @RequestParam(required = false) String jobType,
                                            @RequestParam(required = false) String category,
                                            @RequestParam(required = false) String sort) {
        SearchResponse r = search.search(new SearchRequest(q, mode, company, city, jobType, category, sort, 0, EXPORT_LIMIT),
                CurrentUser.idOrNull(), false);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"job-search-results.csv\"")
                .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                .body(export.toCsv(r.results()));
    }

    /** Word frequency for a URL: GET /api/jobs/frequency?url=...&word=barista */
    @GetMapping("/frequency")
    public List<FrequencyResult> frequencyByUrl(@RequestParam String url,
                                                @RequestParam(required = false) String word,
                                                @RequestParam(defaultValue = "10") int top) {
        return frequency.forUrl(url, word, Math.min(top, 50));
    }

    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable String id) {
        JobPosting job = find(id);
        String userId = CurrentUser.idOrNull();
        return Map.of("job", job, "saved", userId != null && saved.isSaved(userId, id));
    }

    @GetMapping("/{id}/frequency")
    public FrequencyResult frequency(@PathVariable String id,
                                     @RequestParam(required = false) String word,
                                     @RequestParam(defaultValue = "10") int top) {
        return frequency.forJob(id, word, Math.min(top, 50));
    }

    /** Regex pattern finding on one posting: wages, job types, shifts, posted-ago, postal codes, emails, phones, URLs, dates. */
    @GetMapping("/{id}/patterns")
    public Map<String, Object> patterns(@PathVariable String id) {
        JobPosting job = find(id);
        String text = String.join(" \n ", nz(job.getTitle()), nz(job.getJobType()), nz(job.getLocation()),
                nz(job.getPostedDate()), nz(job.getDescription()));
        Map<String, Object> out = new java.util.LinkedHashMap<>(PatternFinder.findAll(text));
        out.put("emails", TextExtractor.findEmails(text));
        out.put("phoneNumbers", TextExtractor.findPhoneNumbers(text));
        out.put("urls", TextExtractor.findUrls(text));
        out.put("dates", TextExtractor.findDates(text));
        out.put("prices", TextExtractor.findPrices(text));
        out.put("lowestHourlyWage", PatternFinder.lowestHourlyWage(text));
        return out;
    }

    /** Data for the apply pop-up: the official link plus the feedback choices shown when the user comes back. */
    @GetMapping("/{id}/apply")
    public ApplyInfo apply(@PathVariable String id) {
        JobPosting job = find(id);
        List<String> options = java.util.Arrays.stream(ApplyFeedback.Response.values()).map(Enum::name).toList();
        return new ApplyInfo(job.getId(), job.getTitle(), job.getCompany(), job.getLocation(), job.getSourceUrl(),
                "You will apply on " + job.getSourcePortal() + "'s own careers site. This app does not submit applications.",
                options);
    }

    private JobPosting find(String id) {
        return jobs.findById(id).orElseThrow(() -> new NotFoundException("No job with id " + id));
    }

    private static String nz(String s) {
        return s == null || s.equalsIgnoreCase("Not specified") ? "" : s;
    }
}
