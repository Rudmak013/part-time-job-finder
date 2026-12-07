package com.jobfinder.parser;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

import com.jobfinder.model.JobPosting;
import com.jobfinder.regex.PatternFinder;
import com.jobfinder.text.JobCategories;
import com.jobfinder.text.LocationNormalizer;
import com.jobfinder.text.TextNormalizer;

/**
 * Builds a clean JobPosting from raw fields (a CSV row or a crawler record):
 * trims text, normalizes the location, fills a missing category (from the title) and job type and the hourly wage using
 * regex pattern finding, and computes the canonical key used for de-duplication.
 */
public final class JobFactory {

    public static final String NOT_SPECIFIED = "Not specified";

    private JobFactory() {
    }

    public static JobPosting build(String company, String title, String category, String jobType, String location,
                                   String posted, String description, String url, String origin) {
        JobPosting job = new JobPosting();
        job.setCompany(clean(company));
        job.setSourcePortal(portalOf(job.getCompany()));
        job.setTitle(clean(title));
        // Category: the site's value when given, otherwise worked out from the title
        job.setCategory(JobCategories.isMissing(category) ? JobCategories.fromTitle(job.getTitle()) : clean(category));
        job.setLocation(orNotSpecified(location));
        LocationNormalizer.Location loc = LocationNormalizer.normalize(location);
        job.setCity(loc.city());
        job.setProvince(loc.province());
        job.setPostedDate(orNotSpecified(posted));
        job.setDescription(orNotSpecified(description));
        job.setSourceUrl(clean(url));

        // Job type: the site's value when given, otherwise look for it in the title/description
        if (!TextNormalizer.isMissing(jobType)) {
            job.setJobType(normalizeJobTypeList(jobType));
            job.setJobTypeSource("site");
        } else {
            List<String> found = PatternFinder.findJobTypes(job.getTitle() + " " + nullToEmpty(description));
            if (found.contains("Part-time") || found.contains("Full-time")) {
                job.setJobType(String.join(", ", found.stream().filter(t -> t.equals("Part-time") || t.equals("Full-time")).toList()));
                job.setJobTypeSource("regex");
            } else {
                job.setJobType(NOT_SPECIFIED);
            }
        }
        job.setHourlyWage(PatternFinder.lowestHourlyWage(job.getTitle() + " " + nullToEmpty(description)));
        job.setCanonicalKey(canonicalKey(job.getSourceUrl(), job.getTitle(), job.getLocation()));
        job.setOrigin(origin);
        job.setHiringStatus("ACTIVE");
        Instant now = Instant.now();
        job.setLastSeenAt(now);
        job.setCreatedAt(now);
        return job;
    }

    public static String canonicalKey(String url, String title, String location) {
        return UrlNormalizer.normalize(url) + "|" + nullToEmpty(title).trim().toLowerCase(Locale.ROOT)
                + "|" + nullToEmpty(location).trim().toLowerCase(Locale.ROOT);
    }

    /** "SportChek (Canadian Tire)" -> "Canadian Tire"; other companies are their own portal. */
    public static String portalOf(String company) {
        if (company == null) {
            return NOT_SPECIFIED;
        }
        int open = company.indexOf('(');
        int close = company.indexOf(')');
        if (open >= 0 && close > open) {
            return company.substring(open + 1, close).trim();
        }
        return company.trim();
    }

    static String normalizeJobTypeList(String raw) {
        StringBuilder sb = new StringBuilder();
        for (String part : raw.split("[,/]")) {
            if (part.isBlank()) {
                continue;
            }
            String t = PatternFinder.normalizeJobType(part.trim());
            if (sb.indexOf(t) < 0) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(t);
            }
        }
        return sb.length() == 0 ? NOT_SPECIFIED : sb.toString();
    }

    private static String clean(String s) {
        return s == null ? "" : s.replaceAll("\\s+", " ").trim();
    }

    private static String orNotSpecified(String s) {
        return TextNormalizer.isMissing(s) ? NOT_SPECIFIED : clean(s);
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
