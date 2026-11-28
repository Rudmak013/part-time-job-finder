package com.jobfinder.crawler.sites.mcdonalds;

// Origin: Nilang Jotaniya, Assignment 1 (JobRecord.java), unchanged.

/**
 * Stores information for one McDonald's job posting.
 */
public class JobRecord {

    // Job information collected by the crawler.
    private String title;
    private String location;
    private String employmentType;
    private String wage;
    private String requirements;
    private String description;
    private String url;

    /**
     * Creates a record for one job posting.
     */
    public JobRecord(
            String title,
            String location,
            String employmentType,
            String wage,
            String requirements,
            String description,
            String url) {

        this.title = title;
        this.location = location;
        this.employmentType = employmentType;
        this.wage = wage;
        this.requirements = requirements;
        this.description = description;
        this.url = url;
    }

    // Returns the job title.
    public String getTitle() {
        return title;
    }

    // Returns the job location.
    public String getLocation() {
        return location;
    }

    // Returns the employment type.
    public String getEmploymentType() {
        return employmentType;
    }

    // Returns the wage information.
    public String getWage() {
        return wage;
    }

    // Returns the job requirements.
    public String getRequirements() {
        return requirements;
    }

    // Returns the job description.
    public String getDescription() {
        return description;
    }

    // Returns the job posting URL.
    public String getUrl() {
        return url;
    }

    /**
     * Returns the job details as readable text.
     */
    @Override
    public String toString() {

        return "Title: " + title + "\n"
                + "Location: " + location + "\n"
                + "Employment Type: " + employmentType + "\n"
                + "Wage: " + wage + "\n"
                + "Requirements: " + requirements + "\n"
                + "Description: " + description + "\n"
                + "URL: " + url + "\n";
    }
}