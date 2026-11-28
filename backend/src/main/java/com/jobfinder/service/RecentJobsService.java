package com.jobfinder.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import com.jobfinder.dto.JobSummary;
import com.jobfinder.model.JobApplication;
import com.jobfinder.model.JobPosting;
import com.jobfinder.repository.JobApplicationRepository;

/**
 * Home page feed: jobs added or updated (seen again by a crawl or import) after the user's last application.
 * A visitor who is not logged in, or has no applications yet, gets the most recently added or updated jobs;
 * so does a user with nothing new since their last application (newCount = 0, no job marked new).
 *
 * "When" of a job = the later of createdAt and lastSeenAt. Ordering: newest first, then the site's own
 * "Posted N days ago" age (PostedAge), so equal import times still show the freshest postings first.
 * One pass to filter plus a sort of the kept jobs: O(n + m log m).
 */
@Service
public class RecentJobsService {

    public record RecentJob(JobSummary job, Instant changedAt, boolean newSinceLastApplication) {
    }

    public record RecentFeed(Instant since, String basis, int newCount, List<RecentJob> jobs) {
    }

    private final JobIndexService index;
    private final JobApplicationRepository applications;

    public RecentJobsService(JobIndexService index, JobApplicationRepository applications) {
        this.index = index;
        this.applications = applications;
    }

    public RecentFeed feed(String userId, int limit) {
        int k = limit <= 0 ? 12 : Math.min(limit, 50);
        Instant since = null;
        if (userId != null) {
            for (JobApplication a : applications.findByUserIdOrderByUpdatedAtDesc(userId)) {
                Instant t = a.getAppliedAt() != null ? a.getAppliedAt() : a.getCreatedAt();
                if (t != null && (since == null || t.isAfter(since))) {
                    since = t;
                }
            }
        }
        List<JobPosting> all = new ArrayList<>(index.current().jobs);
        all.sort(Comparator.comparing(RecentJobsService::changedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparingInt(j -> PostedAge.days(j.getPostedDate())));
        List<RecentJob> out = new ArrayList<>();
        int newCount = 0;
        for (JobPosting j : all) {
            Instant c = changedAt(j);
            boolean fresh = since != null && c != null && c.isAfter(since);
            if (fresh) {
                newCount++;
            }
            if (since != null && !fresh) {
                continue;   // only what changed after the last application
            }
            if (out.size() < k) {
                out.add(new RecentJob(JobSummary.of(j), c, fresh));
            }
        }
        if (since != null && out.isEmpty()) {
            // Nothing changed after the last application: still show the latest jobs, clearly not marked new
            for (int i = 0; i < Math.min(k, all.size()); i++) {
                out.add(new RecentJob(JobSummary.of(all.get(i)), changedAt(all.get(i)), false));
            }
        }
        return new RecentFeed(since, since == null ? "latest" : "since-last-application", newCount, out);
    }

    static Instant changedAt(JobPosting j) {
        Instant a = j.getCreatedAt();
        Instant b = j.getLastSeenAt();
        if (a == null) {
            return b;
        }
        return b != null && b.isAfter(a) ? b : a;
    }
}
