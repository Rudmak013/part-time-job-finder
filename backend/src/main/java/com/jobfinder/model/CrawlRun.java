package com.jobfinder.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** One run of one crawler: what happened, how many jobs were found and the hiring status it implies. */
@Document("crawlRuns")
public class CrawlRun {

    @Id
    private String id;
    private String portal;
    private String crawlerClass;
    private String author;
    private Instant startedAt;
    private Instant finishedAt;
    private CrawlRunStatus status;
    private HiringStatus hiringStatus;
    private int jobsExtracted;
    private int jobsSaved;
    private int jobsUpdated;
    private int jobsRejected;
    private int jobsRemoved;
    private List<String> errors = new ArrayList<>();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPortal() { return portal; }
    public void setPortal(String portal) { this.portal = portal; }
    public String getCrawlerClass() { return crawlerClass; }
    public void setCrawlerClass(String crawlerClass) { this.crawlerClass = crawlerClass; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public void setFinishedAt(Instant finishedAt) { this.finishedAt = finishedAt; }
    public CrawlRunStatus getStatus() { return status; }
    public void setStatus(CrawlRunStatus status) { this.status = status; }
    public HiringStatus getHiringStatus() { return hiringStatus; }
    public void setHiringStatus(HiringStatus hiringStatus) { this.hiringStatus = hiringStatus; }
    public int getJobsExtracted() { return jobsExtracted; }
    public void setJobsExtracted(int jobsExtracted) { this.jobsExtracted = jobsExtracted; }
    public int getJobsSaved() { return jobsSaved; }
    public void setJobsSaved(int jobsSaved) { this.jobsSaved = jobsSaved; }
    public int getJobsUpdated() { return jobsUpdated; }
    public void setJobsUpdated(int jobsUpdated) { this.jobsUpdated = jobsUpdated; }
    public int getJobsRemoved() { return jobsRemoved; }
    public void setJobsRemoved(int jobsRemoved) { this.jobsRemoved = jobsRemoved; }
    public int getJobsRejected() { return jobsRejected; }
    public void setJobsRejected(int jobsRejected) { this.jobsRejected = jobsRejected; }
    public List<String> getErrors() { return errors; }
    public void setErrors(List<String> errors) { this.errors = errors == null ? new ArrayList<>() : errors; }
}
