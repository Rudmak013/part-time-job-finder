package com.jobfinder.crawler.sites.walmart;

// Origin: Darshan Desai, Assignment 1 (Job.java), unchanged.

// Record used to store one complete Walmart job record.
// Java automatically provides the constructor and basic accessors.
public record Job(
        String jobId,
        String jobTitle,
        String store,
        String location,
        String category,
        String jobUrl) {

    // Getter methods are kept so FirstSelenium.java
    // can access the scraped values using the existing method names.

    public String getJobId() {
        return jobId;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getStore() {
        return store;
    }

    public String getLocation() {
        return location;
    }

    public String getCategory() {
        return category;
    }

    public String getJobUrl() {
        return jobUrl;
    }
}