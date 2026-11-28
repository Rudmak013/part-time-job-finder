package com.jobfinder.service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.jobfinder.dto.UserDtos.CreateApplicationRequest;
import com.jobfinder.dto.UserDtos.FeedbackRequest;
import com.jobfinder.dto.UserDtos.UpdateApplicationRequest;
import com.jobfinder.exception.ConflictException;
import com.jobfinder.exception.InvalidTransitionException;
import com.jobfinder.exception.NotFoundException;
import com.jobfinder.exception.ValidationException;
import com.jobfinder.model.ApplicationStatus;
import com.jobfinder.model.ApplyFeedback;
import com.jobfinder.model.JobApplication;
import com.jobfinder.model.JobPosting;
import com.jobfinder.repository.ApplyFeedbackRepository;
import com.jobfinder.repository.JobApplicationRepository;
import com.jobfinder.repository.JobPostingRepository;

/**
 * Application tracker and apply feedback.
 * Status changes must follow ApplicationStatus.next(); anything else is rejected and the record
 * stays unchanged. Users can only see and change their own records (other users' ids give 404,
 * so they cannot even learn that a record exists).
 */
@Service
public class ApplicationService {

    private final JobApplicationRepository applications;
    private final ApplyFeedbackRepository feedback;
    private final JobPostingRepository jobs;

    public ApplicationService(JobApplicationRepository applications, ApplyFeedbackRepository feedback, JobPostingRepository jobs) {
        this.applications = applications;
        this.feedback = feedback;
        this.jobs = jobs;
    }

    public JobApplication create(String userId, CreateApplicationRequest req) {
        JobPosting job = jobs.findById(req.jobId()).orElseThrow(() -> new NotFoundException("No job with id " + req.jobId()));
        if (applications.findByUserIdAndJobId(userId, job.getId()).isPresent()) {
            throw new ConflictException("You already track an application for this job; update its status instead");
        }
        ApplicationStatus status = req.status() == null ? ApplicationStatus.INTERESTED : req.status();
        if (status != ApplicationStatus.INTERESTED && status != ApplicationStatus.APPLIED) {
            throw new ValidationException("A new application starts as INTERESTED or APPLIED",
                    java.util.Map.of("status", "INTERESTED or APPLIED"));
        }
        Instant now = Instant.now();
        JobApplication a = new JobApplication();
        a.setUserId(userId);
        a.setJobId(job.getId());
        a.setJobTitle(job.getTitle());
        a.setCompany(job.getCompany());
        a.setSourceApplyUrl(job.getSourceUrl());
        a.setStatus(status);
        a.setNotes(trim(req.notes()));
        a.setCreatedAt(now);
        a.setUpdatedAt(now);
        if (status == ApplicationStatus.APPLIED) {
            a.setAppliedAt(now);
        }
        a.getHistory().add(new JobApplication.StatusChange(null, status, now));
        try {
            return applications.save(a);
        } catch (DuplicateKeyException race) {
            throw new ConflictException("You already track an application for this job");
        }
    }

    public List<JobApplication> list(String userId) {
        return applications.findByUserIdOrderByUpdatedAtDesc(userId);
    }

    public JobApplication get(String userId, String id) {
        JobApplication a = applications.findById(id).orElseThrow(() -> new NotFoundException("Application not found"));
        if (!a.getUserId().equals(userId)) {
            throw new NotFoundException("Application not found");
        }
        return a;
    }

    public JobApplication update(String userId, String id, UpdateApplicationRequest req) {
        JobApplication a = get(userId, id);
        if (req.status() == null && req.notes() == null) {
            throw new ValidationException("Nothing to update: send a status and/or notes");
        }
        Instant now = Instant.now();
        if (req.status() != null && req.status() != a.getStatus()) {
            if (!a.getStatus().canMoveTo(req.status())) {
                throw new InvalidTransitionException("Cannot move an application from " + a.getStatus() + " to " + req.status()
                        + (a.getStatus().isFinal() ? " (" + a.getStatus() + " is final)" : "; allowed: " + a.getStatus().next()));
            }
            a.getHistory().add(new JobApplication.StatusChange(a.getStatus(), req.status(), now));
            a.setStatus(req.status());
            if (req.status() == ApplicationStatus.APPLIED && a.getAppliedAt() == null) {
                a.setAppliedAt(now);
            }
        }
        if (req.notes() != null) {
            a.setNotes(trim(req.notes()));
        }
        a.setUpdatedAt(now);
        return applications.save(a);
    }

    public void delete(String userId, String id) {
        applications.delete(get(userId, id));
    }

    /**
     * Saves the feedback form answer. "APPLIED" also creates the application record (or moves an
     * INTERESTED one to APPLIED), so the tracker stays in sync with what the user told us.
     */
    public ApplyFeedback recordFeedback(String userId, FeedbackRequest req) {
        JobPosting job = jobs.findById(req.jobId()).orElseThrow(() -> new NotFoundException("No job with id " + req.jobId()));
        if (req.applicationDate() != null && req.applicationDate().isAfter(java.time.LocalDate.now(ZoneOffset.UTC).plusDays(1))) {
            throw new ValidationException("The application date cannot be in the future",
                    java.util.Map.of("applicationDate", "today or earlier"));
        }
        ApplyFeedback f = new ApplyFeedback();
        f.setUserId(userId);
        f.setJobId(job.getId());
        f.setResponse(req.response());
        f.setApplicationDate(req.applicationDate());
        f.setNotes(trim(req.notes()));
        f.setCreatedAt(Instant.now());
        f = feedback.save(f);
        if (req.response() == ApplyFeedback.Response.APPLIED) {
            JobApplication existing = applications.findByUserIdAndJobId(userId, job.getId()).orElse(null);
            if (existing == null) {
                create(userId, new CreateApplicationRequest(job.getId(), ApplicationStatus.APPLIED, req.notes()));
            } else if (existing.getStatus() == ApplicationStatus.INTERESTED) {
                update(userId, existing.getId(), new UpdateApplicationRequest(ApplicationStatus.APPLIED, null));
            }
        }
        return f;
    }

    public List<ApplyFeedback> feedbackOf(String userId) {
        return feedback.findByUserIdOrderByCreatedAtDesc(userId);
    }

    private static String trim(String s) {
        return s == null ? null : s.trim();
    }
}
