package com.jobfinder.parser;

import java.util.ArrayList;
import java.util.List;

import com.jobfinder.model.JobPosting;
import com.jobfinder.regex.RegexValidators;
import com.jobfinder.text.TextNormalizer;

/**
 * Checks a job record before it is saved: required fields present, URL is a valid http(s) URL
 * (regex), lengths within limits. Invalid records are rejected with reasons instead of crashing
 * the import or crawl.
 */
public final class JobValidator {

    public static final int MAX_TITLE = 200;
    public static final int MAX_DESCRIPTION = 20_000;

    private JobValidator() {
    }

    public static List<String> problems(JobPosting job) {
        List<String> problems = new ArrayList<>();
        if (TextNormalizer.isMissing(job.getTitle())) {
            problems.add("missing job title");
        } else if (job.getTitle().length() > MAX_TITLE) {
            problems.add("job title longer than " + MAX_TITLE + " characters");
        }
        if (TextNormalizer.isMissing(job.getCompany())) {
            problems.add("missing company");
        }
        if (!RegexValidators.isValidUrl(job.getSourceUrl())) {
            problems.add("job URL is not a valid http(s) URL: " + job.getSourceUrl());
        }
        if (job.getDescription() != null && job.getDescription().length() > MAX_DESCRIPTION) {
            problems.add("description longer than " + MAX_DESCRIPTION + " characters");
        }
        return problems;
    }
}
