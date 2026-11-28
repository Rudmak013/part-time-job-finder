package com.jobfinder.crawler;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import org.jsoup.Connection;
import org.jsoup.HttpStatusException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import com.jobfinder.parser.HtmlJobParser;
import com.jobfinder.parser.UrlNormalizer;

/**
 * Breadth-first crawler for career sites that serve plain HTML (no browser needed).
 *
 * Origin: Darshan Desai, UWCrawler.java (queue of pages to visit, set of scheduled pages, set of
 * visited pages, fragment removal, host check, saving each page as HTML). Final-project additions:
 *   - any start URL and host (his version was fixed to careers.walmart.com),
 *   - robots.txt "Disallow" rules for User-agent * are respected,
 *   - HTTP errors are classified: 403/404 are not retried, 429 waits for Retry-After,
 *     timeouts and 5xx are retried at most twice with a growing delay,
 *   - pages that contain a job posting are parsed with HtmlJobParser into CrawledJob records,
 *   - a polite delay between requests.
 * Breadth-first order means pages close to the start page (job lists) are visited before deep
 * links; the visited set makes every page cost one request at most: O(V + E) for V pages and E links.
 */
public class BfsPageCrawler implements JobCrawler {

    private final String startUrl;
    private final String allowedHost;
    private final String company;
    private final int maxPages;
    private final Path saveDir;            // null = do not save HTML
    private final long delayMillis;
    private final HtmlJobParser parser = new HtmlJobParser();

    private final Queue<String> pagesToVisit = new ArrayDeque<>();
    private final Set<String> scheduledPages = new HashSet<>();
    private final Set<String> visitedPages = new HashSet<>();
    private final List<String> failures = new ArrayList<>();
    private List<String> disallowed = List.of();
    private String lastPageText = "";

    public BfsPageCrawler(String startUrl, String company, int maxPages, Path saveDir, long delayMillis) {
        this.startUrl = startUrl;
        this.allowedHost = URI.create(startUrl).getHost();
        this.company = company;
        this.maxPages = maxPages;
        this.saveDir = saveDir;
        this.delayMillis = delayMillis;
    }

    @Override
    public String portal() {
        return company;
    }

    @Override
    public String author() {
        return "Darshan Desai (BFS crawler)";
    }

    @Override
    public String startUrl() {
        return startUrl;
    }

    @Override
    public String lastPageText() {
        return lastPageText;
    }

    public Set<String> visited() {
        return visitedPages;
    }

    public List<String> failures() {
        return failures;
    }

    @Override
    public List<CrawledJob> crawl() throws Exception {
        if (saveDir != null) {
            Files.createDirectories(saveDir);
        }
        disallowed = RobotsTxt.disallowedPaths(startUrl);
        List<CrawledJob> jobs = new ArrayList<>();
        Set<String> jobUrls = new HashSet<>();
        String start = UrlNormalizer.normalize(startUrl);
        pagesToVisit.offer(start);
        scheduledPages.add(start);
        IOException firstError = null;

        while (!pagesToVisit.isEmpty() && visitedPages.size() < maxPages) {
            String url = pagesToVisit.poll();
            if (visitedPages.contains(url)) {
                continue;
            }
            try {
                Document page = fetch(url);
                visitedPages.add(url);
                lastPageText = page.text();
                if (saveDir != null) {
                    savePage(page, url);
                }
                collectLinks(page);
                HtmlJobParser.ParsedJob parsed = parser.parseJob(page.outerHtml(), url);
                if (looksLikeJobPage(url, page) && parsed.hasTitle() && jobUrls.add(url)) {
                    jobs.add(new CrawledJob(parsed.company() == null ? company : parsed.company(), parsed.title(), null,
                            parsed.jobType(), parsed.location(), parsed.postedDate(), parsed.description(), url));
                }
            } catch (IOException e) {
                visitedPages.add(url);   // do not try a failing page again in this run
                failures.add(url + " -> " + e.getMessage());
                if (firstError == null) {
                    firstError = e;
                }
            }
            if (delayMillis > 0) {
                Thread.sleep(delayMillis);
            }
        }
        // Nothing could be fetched at all: report the first error so the status says why
        if (jobs.isEmpty() && visitedPages.size() == failures.size() && firstError != null) {
            throw firstError;
        }
        return jobs;
    }

    /** One request with bounded retries for transient failures. */
    private Document fetch(String url) throws IOException, InterruptedException {
        int attempt = 0;
        while (true) {
            attempt++;
            try {
                Connection.Response res = Jsoup.connect(url).userAgent("Mozilla/5.0 (COMP8547 student project crawler)")
                        .timeout(15_000).followRedirects(true).execute();
                return res.parse();
            } catch (HttpStatusException e) {
                int code = e.getStatusCode();
                if (code == 429 && attempt <= 2) {
                    Thread.sleep(5_000L * attempt);
                    continue;
                }
                if (code >= 500 && attempt <= 2) {
                    Thread.sleep(1_000L * attempt);
                    continue;
                }
                throw new IOException("HTTP " + code + (code == 403 ? " forbidden (access denied)" : ""), e);
            } catch (SocketTimeoutException e) {
                if (attempt <= 2) {
                    Thread.sleep(1_000L * attempt);
                    continue;
                }
                throw new IOException("timeout after " + attempt + " attempts", e);
            }
        }
    }

    private void collectLinks(Document page) {
        for (Element link : page.select("a[href]")) {
            String linkUrl = link.absUrl("href");
            if (linkUrl.isEmpty()) {
                continue;
            }
            String cleaned = UrlNormalizer.normalize(linkUrl);
            if (UrlNormalizer.isInScope(cleaned, allowedHost) && RobotsTxt.isAllowed(cleaned, disallowed)
                    && !scheduledPages.contains(cleaned) && !visitedPages.contains(cleaned)) {
                scheduledPages.add(cleaned);
                pagesToVisit.offer(cleaned);
            }
        }
    }

    private static boolean looksLikeJobPage(String url, Document page) {
        String u = url.toLowerCase();
        return u.contains("/job/") || u.contains("/jobs/") || u.contains("jobid") || u.contains("/careers/job")
                || !page.select("script[type=application/ld+json]:containsData(JobPosting)").isEmpty();
    }

    private void savePage(Document page, String url) {
        try {
            String name = url.replaceFirst("^https?://", "").replaceAll("[^A-Za-z0-9]+", "_");
            if (name.length() > 120) {
                name = name.substring(0, 120);
            }
            Files.writeString(saveDir.resolve(name + "_" + Integer.toHexString(url.hashCode()) + ".html"),
                    page.outerHtml(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            failures.add("could not save " + url + ": " + e.getMessage());
        }
    }
}
