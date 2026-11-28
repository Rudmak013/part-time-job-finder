package com.jobfinder.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/** A user's application record for one job (the application tracker). One per user and job. */
@Document("applications")
@CompoundIndex(name = "user_job_application_unique", def = "{'userId': 1, 'jobId': 1}", unique = true)
public class JobApplication {

    /** One status change, kept so the tracker can show the timeline. */
    public record StatusChange(ApplicationStatus from, ApplicationStatus to, Instant at) {
    }

    @Id
    private String id;
    private String userId;
    private String jobId;
    private String jobTitle;
    private String company;
    private ApplicationStatus status;
    private String notes;
    private String sourceApplyUrl;
    private Instant appliedAt;
    private Instant createdAt;
    private Instant updatedAt;
    private List<StatusChange> history = new ArrayList<>();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getJobId() { return jobId; }
    public void setJobId(String jobId) { this.jobId = jobId; }
    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public ApplicationStatus getStatus() { return status; }
    public void setStatus(ApplicationStatus status) { this.status = status; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getSourceApplyUrl() { return sourceApplyUrl; }
    public void setSourceApplyUrl(String sourceApplyUrl) { this.sourceApplyUrl = sourceApplyUrl; }
    public Instant getAppliedAt() { return appliedAt; }
    public void setAppliedAt(Instant appliedAt) { this.appliedAt = appliedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public List<StatusChange> getHistory() { return history; }
    public void setHistory(List<StatusChange> history) { this.history = history == null ? new ArrayList<>() : history; }
}
