package com.jobfinder.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.jobfinder.repository.JobPostingRepository;
import com.jobfinder.service.JobImportService;
import com.jobfinder.service.JobIndexService;
import com.jobfinder.service.SearchFrequencyService;

/**
 * On start-up: imports the group's combined CSV when the jobs collection is empty, loads stored search
 * counts into the frequency table, and builds the search structures (inverted index, spell checker, completer).
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final JobPostingRepository jobs;
    private final JobImportService importer;
    private final JobIndexService indexService;
    private final SearchFrequencyService searchFrequency;
    private final boolean importOnStart;
    private final String crawlImportDir;

    public DataInitializer(JobPostingRepository jobs, JobImportService importer, JobIndexService indexService,
                           SearchFrequencyService searchFrequency,
                           @Value("${app.import-dataset-on-start:true}") boolean importOnStart,
                           @Value("${app.crawl-import-dir:crawl-output}") String crawlImportDir) {
        this.crawlImportDir = crawlImportDir;
        this.jobs = jobs;
        this.importer = importer;
        this.indexService = indexService;
        this.searchFrequency = searchFrequency;
        this.importOnStart = importOnStart;
    }

    /**
     * CSV files that CrawlerCli wrote into crawl-output/ are imported as fresh crawls: new and changed jobs
     * are stored, and jobs of that site that are no longer posted are removed. Each file is renamed to
     * .imported afterwards so it is loaded only once.
     */
    void importFreshCrawls() {
        java.nio.file.Path dir = java.nio.file.Path.of(crawlImportDir);
        if (crawlImportDir.isBlank() || !java.nio.file.Files.isDirectory(dir)) {
            return;
        }
        try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.list(dir)) {
            for (java.nio.file.Path f : files.filter(p -> p.toString().toLowerCase().endsWith(".csv")).sorted().toList()) {
                try {
                    JobImportService.ImportReport r = importer.importFile(f, null, true);
                    log.info("Fresh crawl {}: {} rows, {} new, {} updated, {} rejected, {} closed jobs removed", r.source(),
                            r.rowsRead(), r.inserted(), r.updated(), r.rejected(), r.removed());
                    java.nio.file.Files.move(f, f.resolveSibling(f.getFileName() + ".imported"),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (RuntimeException | java.io.IOException e) {
                    log.warn("Could not import {}: {}", f.getFileName(), e.getMessage());
                }
            }
        } catch (java.io.IOException e) {
            log.warn("Could not read {}: {}", dir, e.getMessage());
        }
    }

    /**
     * Jobs stored before categories were worked out from titles still say "Not specified".
     * Give them a category from their title once; jobs that already have one are not touched.
     */
    void backfillCategories() {
        java.util.List<com.jobfinder.model.JobPosting> changed = new java.util.ArrayList<>();
        for (com.jobfinder.model.JobPosting j : jobs.findAll()) {
            if (com.jobfinder.text.JobCategories.isMissing(j.getCategory())) {
                String c = com.jobfinder.text.JobCategories.fromTitle(j.getTitle());
                if (!com.jobfinder.text.JobCategories.isMissing(c)) {
                    j.setCategory(c);
                    changed.add(j);
                }
            }
        }
        if (!changed.isEmpty()) {
            jobs.saveAll(changed);
            log.info("Gave {} stored jobs a category from their title", changed.size());
        }
    }

    /** False until the dataset is imported and indexed; /api/health answers 503 until then. */
    private static volatile boolean ready = false;

    public static boolean isReady() {
        return ready;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (importOnStart && jobs.count() == 0) {
            JobImportService.ImportReport r = importer.importBundledDataset();
            log.info("Imported {}: {} rows, {} new, {} updated, {} rejected", r.source(), r.rowsRead(), r.inserted(),
                    r.updated(), r.rejected());
        }
        importFreshCrawls();
        backfillCategories();
        searchFrequency.loadFromDatabase();
        JobIndexService.Snapshot s = indexService.rebuild();
        log.info("Search structures ready: {} jobs, {} indexed words, built in {} ms", s.jobs.size(),
                s.index.getUniqueWordCount(), s.buildMillis);
        ready = true;
    }
}
