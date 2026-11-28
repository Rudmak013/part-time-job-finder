package com.jobfinder.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * One job posting from any of the five career sites. This is the shared record every crawler,
 * the CSV importer and the search features agree on (it replaces the five different Job /
 * JobRecord / JobPage / PageRecord / docs classes from the assignments).
 */
@Document("jobs")
public class JobPosting {

    @Id
    private String id;

    // Canonical URL + title + location; unique so a repeated crawl or import updates instead of duplicating.
    // (The URL alone is not unique: 27 Tim Hortons rows share one HigherMe URL.)
    @Indexed(unique = true)
    private String canonicalKey;

    @Indexed
    private String sourcePortal;      // Walmart, McDonald's, Tim Hortons, Starbucks, Canadian Tire
    private String company;           // brand, e.g. "SportChek (Canadian Tire)"
    private String title;
    private String category;
    private String jobType;           // Part-time, Full-time, "Full-time, Part-time", Not specified
    private String jobTypeSource;     // "site" or "regex" (found in the title/description)
    private String location;          // as written by the crawler
    private String city;              // normalized, e.g. Windsor
    private String province;          // ON
    private String postedDate;        // as written by the site, e.g. "Posted 3 months ago"
    private String description;
    private Double hourlyWage;        // lowest hourly wage found by regex, null if none
    private String sourceUrl;
    private String hiringStatus;      // ACTIVE when seen in the latest crawl or import
    private String origin;            // "csv" or "crawl"
    private Instant lastSeenAt;
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCanonicalKey() { return canonicalKey; }
    public void setCanonicalKey(String canonicalKey) { this.canonicalKey = canonicalKey; }
    public String getSourcePortal() { return sourcePortal; }
    public void setSourcePortal(String sourcePortal) { this.sourcePortal = sourcePortal; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getJobType() { return jobType; }
    public void setJobType(String jobType) { this.jobType = jobType; }
    public String getJobTypeSource() { return jobTypeSource; }
    public void setJobTypeSource(String jobTypeSource) { this.jobTypeSource = jobTypeSource; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getProvince() { return province; }
    public void setProvince(String province) { this.province = province; }
    public String getPostedDate() { return postedDate; }
    public void setPostedDate(String postedDate) { this.postedDate = postedDate; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Double getHourlyWage() { return hourlyWage; }
    public void setHourlyWage(Double hourlyWage) { this.hourlyWage = hourlyWage; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public String getHiringStatus() { return hiringStatus; }
    public void setHiringStatus(String hiringStatus) { this.hiringStatus = hiringStatus; }
    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }
    public Instant getLastSeenAt() { return lastSeenAt; }
    public void setLastSeenAt(Instant lastSeenAt) { this.lastSeenAt = lastSeenAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
