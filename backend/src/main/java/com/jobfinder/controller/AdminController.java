package com.jobfinder.controller;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.jobfinder.exception.ValidationException;
import com.jobfinder.model.CrawlRun;
import com.jobfinder.service.CrawlService;
import com.jobfinder.service.JobImportService;
import com.jobfinder.service.JobImportService.ImportReport;
import com.jobfinder.service.JobIndexService;

/** Admin only (role ADMIN): start crawls, see crawl runs, import a crawled CSV, rebuild the search structures. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final long MAX_UPLOAD = 10L * 1024 * 1024;

    private final CrawlService crawls;
    private final JobImportService importer;
    private final JobIndexService indexService;

    public AdminController(CrawlService crawls, JobImportService importer, JobIndexService indexService) {
        this.crawls = crawls;
        this.importer = importer;
        this.indexService = indexService;
    }

    /** Starts the crawler of one portal in the background; poll GET /api/admin/crawls/{id} for the result. */
    @PostMapping("/crawls/{portal}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CrawlRun startCrawl(@PathVariable String portal) {
        return crawls.start(portal);
    }

    @GetMapping("/crawls")
    public List<CrawlRun> recentCrawls() {
        return crawls.recent();
    }

    @GetMapping("/crawls/{id}")
    public CrawlRun crawl(@PathVariable String id) {
        return crawls.get(id);
    }

    /** Upload a CSV in the group's combined format (for example one written by CrawlerCli on a laptop). */
    @PostMapping("/import")
    public ImportReport importCsv(@RequestParam("file") MultipartFile file,
                                  @RequestParam(required = false) String company,
                                  @RequestParam(defaultValue = "false") boolean replace) throws IOException {
        if (file.isEmpty()) {
            throw new ValidationException("The file is empty", Map.of("file", "empty"));
        }
        if (file.getSize() > MAX_UPLOAD) {
            throw new ValidationException("The file is larger than 10 MB", Map.of("file", "too large"));
        }
        String name = file.getOriginalFilename() == null ? "upload.csv" : file.getOriginalFilename();
        if (!name.toLowerCase().endsWith(".csv")) {
            throw new ValidationException("Only .csv files can be imported", Map.of("file", "must be .csv"));
        }
        try (InputStreamReader r = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8)) {
            return importer.importCsv(r, name, company, replace);
        }
    }

    @PostMapping("/reindex")
    public Map<String, Object> reindex() {
        JobIndexService.Snapshot s = indexService.rebuild();
        return Map.of("jobs", s.jobs.size(), "indexedWords", s.index.getUniqueWordCount(), "buildMillis", s.buildMillis);
    }
}
