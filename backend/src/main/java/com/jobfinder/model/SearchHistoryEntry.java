package com.jobfinder.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Search frequency record: how many times one user (or "anonymous") searched a query.
 * One document per user and normalized query.
 */
@Document("searchHistory")
@CompoundIndex(name = "user_query_unique", def = "{'userId': 1, 'normalizedQuery': 1}", unique = true)
public class SearchHistoryEntry {

    public static final String ANONYMOUS = "anonymous";

    @Id
    private String id;
    private String userId;
    private String normalizedQuery;
    private String displayQuery;
    private int count;
    private int lastResultCount;
    private Instant firstSearchedAt;
    private Instant lastSearchedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getNormalizedQuery() { return normalizedQuery; }
    public void setNormalizedQuery(String normalizedQuery) { this.normalizedQuery = normalizedQuery; }
    public String getDisplayQuery() { return displayQuery; }
    public void setDisplayQuery(String displayQuery) { this.displayQuery = displayQuery; }
    public int getCount() { return count; }
    public void setCount(int count) { this.count = count; }
    public int getLastResultCount() { return lastResultCount; }
    public void setLastResultCount(int lastResultCount) { this.lastResultCount = lastResultCount; }
    public Instant getFirstSearchedAt() { return firstSearchedAt; }
    public void setFirstSearchedAt(Instant firstSearchedAt) { this.firstSearchedAt = firstSearchedAt; }
    public Instant getLastSearchedAt() { return lastSearchedAt; }
    public void setLastSearchedAt(Instant lastSearchedAt) { this.lastSearchedAt = lastSearchedAt; }
}
