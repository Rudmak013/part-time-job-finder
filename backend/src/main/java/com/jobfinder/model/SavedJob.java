package com.jobfinder.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/** A job a user saved. The compound unique index stops the same job being saved twice. */
@Document("savedJobs")
@CompoundIndex(name = "user_job_unique", def = "{'userId': 1, 'jobId': 1}", unique = true)
public class SavedJob {

    @Id
    private String id;
    private String userId;
    private String jobId;
    private Instant savedAt;

    public SavedJob() {
    }

    public SavedJob(String userId, String jobId, Instant savedAt) {
        this.userId = userId;
        this.jobId = jobId;
        this.savedAt = savedAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getJobId() { return jobId; }
    public void setJobId(String jobId) { this.jobId = jobId; }
    public Instant getSavedAt() { return savedAt; }
    public void setSavedAt(Instant savedAt) { this.savedAt = savedAt; }
}
