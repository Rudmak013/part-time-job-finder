package com.jobfinder.crawler;

/** One job as a crawler found it, before cleaning and validation (JobFactory does those). */
public record CrawledJob(String company, String title, String category, String jobType, String location,
                         String posted, String description, String url) {
}
