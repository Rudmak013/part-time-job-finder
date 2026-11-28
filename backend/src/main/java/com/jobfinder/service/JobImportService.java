package com.jobfinder.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.jobfinder.exception.DataImportException;
import com.jobfinder.model.JobPosting;
import com.jobfinder.parser.CsvJobReader;
import com.jobfinder.parser.JobFactory;
import com.jobfinder.parser.JobValidator;
import com.jobfinder.repository.JobPostingRepository;

/**
 * Loads job CSVs (the group's combined dataset or a crawler's output) into MongoDB.
 * Every row is validated; bad rows are skipped and reported, duplicates update the existing
 * record (idempotent upsert on the canonical key), so importing the same file twice changes nothing.
 */
@Service
public class JobImportService {

    private static final Logger log = LoggerFactory.getLogger(JobImportService.class);
    public static final String BUNDLED_DATASET = "data/combined_normalized_jobs_1.csv";

    public record ImportReport(String source, int rowsRead, int inserted, int updated, int rejected, int removed,
                               List<String> problems, int totalJobs) {
    }

    /** Result of saving one job. */
    public enum SaveOutcome { INSERTED, UPDATED, REJECTED }

    private final JobPostingRepository jobs;
    private final JobIndexService indexService;

    public JobImportService(JobPostingRepository jobs, JobIndexService indexService) {
        this.jobs = jobs;
        this.indexService = indexService;
    }

    public ImportReport importBundledDataset() {
        try (InputStream in = new ClassPathResource(BUNDLED_DATASET).getInputStream()) {
            return importCsv(new InputStreamReader(in, StandardCharsets.UTF_8), BUNDLED_DATASET, null);
        } catch (IOException e) {
            throw new DataImportException("Could not read the bundled dataset: " + e.getMessage());
        }
    }

    public ImportReport importFile(Path path, String defaultCompany) {
        return importFile(path, defaultCompany, false);
    }

    public ImportReport importFile(Path path, String defaultCompany, boolean replace) {
        if (!Files.isRegularFile(path)) {
            throw new DataImportException("File not found: " + path);
        }
        try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return importCsv(r, path.getFileName().toString(), defaultCompany, replace);
        } catch (IOException e) {
            throw new DataImportException("Could not read " + path.getFileName() + ": " + e.getMessage());
        }
    }

    public ImportReport importCsv(Reader reader, String source, String defaultCompany) {
        return importCsv(reader, source, defaultCompany, false);
    }

    /**
     * With {@code replace} true the file is treated as a fresh crawl: for every career site that appears
     * in it, stored jobs from that site that are not in the file are removed (the posting has closed).
     * Sites that do not appear in the file are left alone.
     */
    public ImportReport importCsv(Reader reader, String source, String defaultCompany, boolean replace) {
        Instant started = Instant.now();
        java.util.Set<String> portals = new java.util.TreeSet<>();
        CsvJobReader.Result parsed;
        try {
            parsed = new CsvJobReader().read(reader);
        } catch (IOException e) {
            throw new DataImportException(source + ": " + e.getMessage());
        }
        if (defaultCompany == null && !parsed.header().stream().anyMatch(h -> h.trim().equalsIgnoreCase("company"))) {
            throw new DataImportException(source + " has no Company column; give the company name for this file");
        }
        List<String> problems = new ArrayList<>(parsed.problems());
        int inserted = 0, updated = 0, rejected = problems.size();
        for (CsvJobReader.Row row : parsed.rows()) {
            Map<String, String> v = row.values();
            String company = v.getOrDefault(CsvJobReader.COMPANY, defaultCompany);
            JobPosting job = JobFactory.build(company, v.get(CsvJobReader.TITLE), v.get(CsvJobReader.CATEGORY),
                    v.get(CsvJobReader.JOB_TYPE), v.get(CsvJobReader.LOCATION), v.get(CsvJobReader.POSTED),
                    v.get(CsvJobReader.DESCRIPTION), v.get(CsvJobReader.URL), "csv");
            List<String> rowProblems = JobValidator.problems(job);
            if (!rowProblems.isEmpty()) {
                rejected++;
                problems.add("Line " + row.lineNumber() + ": " + String.join("; ", rowProblems));
                continue;
            }
            portals.add(job.getSourcePortal());
            switch (save(job)) {
                case INSERTED -> inserted++;
                case UPDATED -> updated++;
                default -> rejected++;
            }
        }
        int removed = 0;
        if (replace) {
            for (String portal : portals) {
                removed += removeNotSeenSince(portal, started);
            }
        }
        indexService.rebuild();
        long total = jobs.count();
        log.info("Imported {}: {} rows, {} new, {} updated, {} rejected, {} closed jobs removed", source, parsed.rows().size(),
                inserted, updated, rejected, removed);
        return new ImportReport(source, parsed.rows().size(), inserted, updated, rejected, removed, problems, (int) total);
    }

    /**
     * Removes the site's stored jobs that a fresh crawl or import did not see again (their lastSeenAt is
     * older than the start of that crawl), i.e. postings the employer has closed. Returns how many.
     */
    public int removeNotSeenSince(String portal, Instant since) {
        // MongoDB keeps milliseconds only, so compare at that precision
        Instant cutoff = since.truncatedTo(java.time.temporal.ChronoUnit.MILLIS);
        List<JobPosting> stale = jobs.findBySourcePortal(portal).stream()
                .filter(j -> j.getLastSeenAt() == null || j.getLastSeenAt().isBefore(cutoff))
                .toList();
        jobs.deleteAll(stale);
        if (!stale.isEmpty()) {
            log.info("Removed {} {} jobs that are no longer posted", stale.size(), portal);
        }
        return stale.size();
    }

    /** Inserts a new job or refreshes the stored copy with the same canonical key. */
    public SaveOutcome save(JobPosting job) {
        Optional<JobPosting> existing = jobs.findByCanonicalKey(job.getCanonicalKey());
        if (existing.isPresent()) {
            JobPosting old = existing.get();
            job.setId(old.getId());
            job.setCreatedAt(old.getCreatedAt());
            // Never replace real text with a placeholder from a poorer source
            if ("Not specified".equals(job.getDescription()) && !"Not specified".equals(old.getDescription())) {
                job.setDescription(old.getDescription());
            }
            job.setLastSeenAt(Instant.now());
            jobs.save(job);
            return SaveOutcome.UPDATED;
        }
        try {
            jobs.save(job);
            return SaveOutcome.INSERTED;
        } catch (DuplicateKeyException race) {
            return SaveOutcome.UPDATED;
        }
    }
}
