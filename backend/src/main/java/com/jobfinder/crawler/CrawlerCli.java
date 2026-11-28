package com.jobfinder.crawler;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Runs one crawler from Eclipse or the command line without starting the server, and writes the
 * jobs to a CSV in the group's combined format (which the admin import accepts).
 *
 *   java ... com.jobfinder.crawler.CrawlerCli starbucks [output.csv]
 *   java ... com.jobfinder.crawler.CrawlerCli all
 *   portals: walmart, timhortons, mcdonalds, starbucks, canadiantire
 *
 * By default files go to crawl-output/<portal>.csv; the server imports that folder on its next start
 * as fresh crawls (closed postings of that site are removed). A site whose crawl fails gets no file,
 * so its stored jobs are kept as they are.
 */
public final class CrawlerCli {

    private CrawlerCli() {
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("Usage: CrawlerCli <walmart|timhortons|mcdonalds|starbucks|canadiantire|all> [output.csv]");
            return;
        }
        if (args[0].equalsIgnoreCase("all")) {
            for (JobCrawler c : new CrawlerRegistry().all()) {
                System.out.println("=== " + c.portal() + " (" + c.author() + ")");
                run(c, defaultOutput(c));
            }
            return;
        }
        JobCrawler crawler = new CrawlerRegistry().create(args[0]);
        if (crawler == null) {
            System.err.println("Unknown portal: " + args[0]);
            return;
        }
        run(crawler, args.length > 1 ? Path.of(args[1]) : defaultOutput(crawler));
    }

    private static Path defaultOutput(JobCrawler c) {
        return Path.of("crawl-output", CrawlerRegistry.key(c.portal()) + ".csv");
    }

    private static void run(JobCrawler crawler, Path out) {
        List<CrawledJob> jobs;
        try {
            jobs = crawler.crawl();
        } catch (Exception e) {
            System.err.println("Crawl failed: " + e.getMessage());
            System.err.println("Hiring status: " + PortalStatusDetector.classify(0, e, crawler.lastPageText()));
            return;
        }
        if (jobs.isEmpty()) {
            System.err.println("No jobs found; no file written, stored jobs are kept.");
            System.err.println("Hiring status: " + PortalStatusDetector.classify(0, null, crawler.lastPageText()));
            return;
        }
        try {
            if (out.toAbsolutePath().getParent() != null) {
                Files.createDirectories(out.toAbsolutePath().getParent());
            }
        } catch (IOException e) {
            System.err.println("Could not create folder for " + out + ": " + e.getMessage());
            return;
        }
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(out, StandardCharsets.UTF_8))) {
            w.println("Company,Job Title,Category,Job Type,Location,Posted,Description,Job URL");
            for (CrawledJob j : jobs) {
                w.println(String.join(",", q(j.company()), q(j.title()), q(j.category()), q(j.jobType()), q(j.location()),
                        q(j.posted()), q(j.description()), q(j.url())));
            }
        } catch (IOException e) {
            System.err.println("Could not write " + out + ": " + e.getMessage());
            return;
        }
        System.out.println(jobs.size() + " jobs written to " + out.toAbsolutePath());
        System.out.println("Hiring status: " + PortalStatusDetector.classify(jobs.size(), null, crawler.lastPageText()));
    }

    private static String q(String v) {
        String s = v == null || v.isBlank() ? "Not specified" : v.replaceAll("\\s+", " ").trim();
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
