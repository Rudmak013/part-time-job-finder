package com.jobfinder.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.jobfinder.model.JobApplication;

public interface JobApplicationRepository extends MongoRepository<JobApplication, String> {
    List<JobApplication> findByUserIdOrderByUpdatedAtDesc(String userId);
    Optional<JobApplication> findByUserIdAndJobId(String userId, String jobId);
}
