package com.jobfinder.model;

import java.time.Instant;
import java.time.LocalDate;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Answer to the feedback form shown after the user opens an employer's apply page. */
@Document("feedback")
public class ApplyFeedback {

    public enum Response { APPLIED, NOT_YET, UNABLE_TO_APPLY }

    @Id
    private String id;
    private String userId;
    private String jobId;
    private Response response;
    private LocalDate applicationDate;
    private String notes;
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getJobId() { return jobId; }
    public void setJobId(String jobId) { this.jobId = jobId; }
    public Response getResponse() { return response; }
    public void setResponse(Response response) { this.response = response; }
    public LocalDate getApplicationDate() { return applicationDate; }
    public void setApplicationDate(LocalDate applicationDate) { this.applicationDate = applicationDate; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
