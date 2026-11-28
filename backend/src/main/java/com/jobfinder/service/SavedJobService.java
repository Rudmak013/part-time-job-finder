package com.jobfinder.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.jobfinder.dto.JobSummary;
import com.jobfinder.dto.UserDtos.SavedJobView;
import com.jobfinder.exception.NotFoundException;
import com.jobfinder.model.JobPosting;
import com.jobfinder.model.SavedJob;
import com.jobfinder.repository.JobPostingRepository;
import com.jobfinder.repository.SavedJobRepository;

/** Save / unsave jobs. Saving twice is harmless (idempotent); the unique index guarantees one record. */
@Service
public class SavedJobService {

    private final SavedJobRepository saved;
    private final JobPostingRepository jobs;

    public SavedJobService(SavedJobRepository saved, JobPostingRepository jobs) {
        this.saved = saved;
        this.jobs = jobs;
    }

    public SavedJobView save(String userId, String jobId) {
        JobPosting job = jobs.findById(jobId).orElseThrow(() -> new NotFoundException("No job with id " + jobId));
        SavedJob s = saved.findByUserIdAndJobId(userId, jobId).orElse(null);
        if (s == null) {
            try {
                s = saved.save(new SavedJob(userId, jobId, Instant.now()));
            } catch (DuplicateKeyException race) {
                s = saved.findByUserIdAndJobId(userId, jobId).orElseThrow();
            }
        }
        return new SavedJobView(jobId, s.getSavedAt(), JobSummary.of(job));
    }

    public void unsave(String userId, String jobId) {
        SavedJob s = saved.findByUserIdAndJobId(userId, jobId)
                .orElseThrow(() -> new NotFoundException("This job is not in your saved list"));
        saved.delete(s);
    }

    public List<SavedJobView> list(String userId) {
        List<SavedJobView> out = new ArrayList<>();
        for (SavedJob s : saved.findByUserIdOrderBySavedAtDesc(userId)) {
            // A saved job whose posting was removed is still listed, without details
            JobSummary summary = jobs.findById(s.getJobId()).map(JobSummary::of).orElse(null);
            out.add(new SavedJobView(s.getJobId(), s.getSavedAt(), summary));
        }
        return out;
    }

    public boolean isSaved(String userId, String jobId) {
        return saved.existsByUserIdAndJobId(userId, jobId);
    }
}
