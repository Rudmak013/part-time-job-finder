package com.jobfinder.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.jobfinder.model.CrawlRun;

public interface CrawlRunRepository extends MongoRepository<CrawlRun, String> {
    List<CrawlRun> findTop50ByOrderByStartedAtDesc();
    Optional<CrawlRun> findFirstByPortalOrderByStartedAtDesc(String portal);
}
