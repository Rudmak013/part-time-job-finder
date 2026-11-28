package com.jobfinder.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.jobfinder.model.JobPosting;

public interface JobPostingRepository extends MongoRepository<JobPosting, String> {
    Optional<JobPosting> findByCanonicalKey(String canonicalKey);
    List<JobPosting> findBySourceUrl(String sourceUrl);
    long countBySourcePortal(String sourcePortal);
    List<JobPosting> findBySourcePortal(String sourcePortal);
}
