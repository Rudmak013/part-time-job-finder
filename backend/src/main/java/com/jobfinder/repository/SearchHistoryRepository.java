package com.jobfinder.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.jobfinder.model.SearchHistoryEntry;

public interface SearchHistoryRepository extends MongoRepository<SearchHistoryEntry, String> {
    Optional<SearchHistoryEntry> findByUserIdAndNormalizedQuery(String userId, String normalizedQuery);
    List<SearchHistoryEntry> findByUserIdOrderByLastSearchedAtDesc(String userId);
    void deleteByUserId(String userId);
}
