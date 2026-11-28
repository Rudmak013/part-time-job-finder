package com.jobfinder.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.jobfinder.crawler.CrawledJob;
import com.jobfinder.crawler.CrawlerRegistry;
import com.jobfinder.crawler.JobCrawler;
import com.jobfinder.crawler.PortalStatusDetector;
import com.jobfinder.exception.ConflictException;
import com.jobfinder.exception.NotFoundException;
import com.jobfinder.model.CrawlRun;
import com.jobfinder.model.CrawlRunStatus;
import com.jobfinder.model.HiringStatus;
import com.jobfinder.model.JobPosting;
import com.jobfinder.parser.JobFactory;
import com.jobfinder.parser.JobValidator;
import com.jobfinder.repository.CrawlRunRepository;
import com.jobfinder.repository.JobPostingRepository;

/**
 * Crawler orchestration: runs a member's crawler in the background, validates and stores the jobs
 * it returns, records the run (counts, errors, hiring status) and rebuilds the search structures.
 * One page or record failing never stops the run; the run is marked PARTIAL instead.
 */
@Service
public class CrawlService {

    private static final Logger log = LoggerFactory.getLogger(CrawlService.class);

    private final CrawlerRegistry registry;
    private final CrawlRunRepository runs;
    private final JobPostingRepository jobs;
    private final JobImportService importer;
    private final JobIndexService indexService;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "crawler");
        t.setDaemon(true);
        return t;
    });

    public CrawlService(CrawlerRegistry registry, CrawlRunRepository runs, JobPostingRepository jobs,
                        JobImportService importer, JobIndexService indexService) {
        this.registry = registry;
        this.runs = runs;
        this.jobs = jobs;
        this.importer = importer;
        this.indexService = indexService;
    }

    /** Starts a crawl in the background and returns the RUNNING record straight away. */
    public CrawlRun start(String portal) {
        JobCrawler crawler = registry.create(portal);
        if (crawler == null) {
            throw new NotFoundException("No crawler for portal '" + portal + "'. Available: "
                    + registry.all().stream().map(JobCrawler::portal).toList());
        }
        return startWith(crawler);
    }

    public synchronized CrawlRun startWith(JobCrawler crawler) {
        runs.findFirstByPortalOrderByStartedAtDesc(crawler.portal()).ifPresent(r -> {
            if (r.getStatus() == CrawlRunStatus.RUNNING) {
                throw new ConflictException("A crawl of " + crawler.portal() + " is already running (run " + r.getId() + ")");
            }
        });
        CrawlRun run = new CrawlRun();
        run.setPortal(crawler.portal());
        run.setAuthor(crawler.author());
        run.setCrawlerClass(crawler.getClass().getSimpleName());
        run.setStartedAt(Instant.now());
        run.setStatus(CrawlRunStatus.RUNNING);
        run.setHiringStatus(HiringStatus.UNKNOWN);
        CrawlRun saved = runs.save(run);
        executor.submit(() -> execute(crawler, saved));
        return saved;
    }

    /** Runs synchronously (used by the background task and by tests). */
    public CrawlRun execute(JobCrawler crawler, CrawlRun run) {
        List<CrawledJob> found = new ArrayList<>();
        Throwable error = null;
        try {
            found = crawler.crawl();
        } catch (Throwable t) {
            error = t;
            run.getErrors().add(describe(t));
            log.warn("Crawl of {} failed: {}", crawler.portal(), describe(t));
        }
        int saved = 0, updated = 0, rejected = 0;
        for (CrawledJob c : found) {
            try {
                JobPosting job = JobFactory.build(c.company() == null ? crawler.portal() : c.company(), c.title(),
                        c.category(), c.jobType(), c.location(), c.posted(), c.description(), c.url(), "crawl");
                List<String> problems = JobValidator.problems(job);
                if (!problems.isEmpty()) {
                    rejected++;
                    if (run.getErrors().size() < 50) {
                        run.getErrors().add("Rejected '" + c.title() + "': " + String.join("; ", problems));
                    }
                    continue;
                }
                switch (importer.save(job)) {
                    case INSERTED -> saved++;
                    case UPDATED -> updated++;
                    default -> rejected++;
                }
            } catch (RuntimeException e) {
                rejected++;
                run.getErrors().add("Could not store '" + c.title() + "': " + e.getClass().getSimpleName());
            }
        }
        // A clean crawl that found jobs is a full picture of the site: jobs it did not see again have closed.
        // After an error the picture may be incomplete, so nothing is removed.
        int removed = 0;
        if (error == null && !found.isEmpty()) {
            removed = importer.removeNotSeenSince(crawler.portal(), run.getStartedAt());
        }
        run.setJobsRemoved(removed);
        run.setJobsExtracted(found.size());
        run.setJobsSaved(saved);
        run.setJobsUpdated(updated);
        run.setJobsRejected(rejected);
        run.setHiringStatus(PortalStatusDetector.classify(found.size(), error, crawler.lastPageText()));
        run.setStatus(error != null ? (found.isEmpty() ? CrawlRunStatus.FAILED : CrawlRunStatus.PARTIAL)
                : rejected > 0 ? CrawlRunStatus.PARTIAL : CrawlRunStatus.SUCCESS);
        run.setFinishedAt(Instant.now());
        CrawlRun result = runs.save(run);
        if (saved + updated + removed > 0) {
            indexService.rebuild();
        }
        log.info("Crawl of {} finished: {} found, {} new, {} updated, {} rejected, {} closed removed, status {}, hiring {}",
                crawler.portal(), found.size(), saved, updated, rejected, removed, result.getStatus(), result.getHiringStatus());
        return result;
    }

    private static String describe(Throwable t) {
        String msg = t.getMessage() == null ? "" : t.getMessage().split("\\R")[0];
        if (msg.length() > 300) {
            msg = msg.substring(0, 300) + "...";
        }
        return t.getClass().getSimpleName() + (msg.isEmpty() ? "" : ": " + msg);
    }

    public CrawlRun get(String id) {
        return runs.findById(id).orElseThrow(() -> new NotFoundException("No crawl run with id " + id));
    }

    public List<CrawlRun> recent() {
        return runs.findTop50ByOrderByStartedAtDesc();
    }

    /** Hiring status per portal: the latest crawl if there is one, otherwise UNKNOWN with the stored job count. */
    public List<Map<String, Object>> portalStatus() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (JobCrawler c : registry.all()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("portal", c.portal());
            row.put("author", c.author());
            row.put("startUrl", c.startUrl());
            row.put("jobsStored", jobs.countBySourcePortal(c.portal()));
            runs.findFirstByPortalOrderByStartedAtDesc(c.portal()).ifPresentOrElse(r -> {
                row.put("hiringStatus", r.getHiringStatus());
                row.put("lastCrawl", r.getStartedAt());
                row.put("lastCrawlStatus", r.getStatus());
                row.put("lastCrawlJobs", r.getJobsExtracted());
                row.put("note", r.getErrors().isEmpty() ? "" : r.getErrors().get(0));
            }, () -> {
                row.put("hiringStatus", HiringStatus.UNKNOWN);
                row.put("note", "Not crawled live from this server yet; jobs come from the group's crawled CSV");
            });
            out.add(row);
        }
        return out;
    }
}
