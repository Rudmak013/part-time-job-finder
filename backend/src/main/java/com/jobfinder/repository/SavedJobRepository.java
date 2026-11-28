package com.jobfinder.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.jobfinder.model.SavedJob;

public interface SavedJobRepository extends MongoRepository<SavedJob, String> {
    List<SavedJob> findByUserIdOrderBySavedAtDesc(String userId);
    Optional<SavedJob> findByUserIdAndJobId(String userId, String jobId);
    boolean existsByUserIdAndJobId(String userId, String jobId);
}
