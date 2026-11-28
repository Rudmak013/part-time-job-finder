package com.jobfinder.crawler;

import java.util.List;

/**
 * Common contract for the five site crawlers. Each member's Assignment 1 crawler implements it,
 * so the crawl service can run any of them the same way and store their jobs in one collection.
 */
public interface JobCrawler {

    /** Portal name used in the database, e.g. "Starbucks". */
    String portal();

    /** Group member who wrote the crawler. */
    String author();

    /** First page the crawler opens. */
    String startUrl();

    /**
     * Runs the crawl and returns the jobs found. Throws when the crawl could not run at all
     * (browser missing, site unreachable, page blocked) so the failure can be classified.
     */
    List<CrawledJob> crawl() throws Exception;

    /** Text of the last page seen (used to detect "no results" or bot-check pages); may be empty. */
    default String lastPageText() {
        return "";
    }
}
