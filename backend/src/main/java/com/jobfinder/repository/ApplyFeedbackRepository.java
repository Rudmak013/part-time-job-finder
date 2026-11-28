package com.jobfinder.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.jobfinder.model.ApplyFeedback;

public interface ApplyFeedbackRepository extends MongoRepository<ApplyFeedback, String> {
    List<ApplyFeedback> findByUserIdOrderByCreatedAtDesc(String userId);
}
