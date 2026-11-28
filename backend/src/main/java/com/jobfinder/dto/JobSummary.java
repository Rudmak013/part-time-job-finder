package com.jobfinder.dto;

import com.jobfinder.model.JobPosting;

/** Job fields shown in lists. snippet = the start of the description (null when the site published none). */
public record JobSummary(String id, String title, String company, String sourcePortal, String category, String jobType,
                         String location, String city, String postedDate, Double hourlyWage, String sourceUrl,
                         boolean hasDescription, String snippet) {

    private static final int SNIPPET_CHARS = 180;

    public static JobSummary of(JobPosting j) {
        boolean has = j.getDescription() != null && !j.getDescription().isBlank()
                && !j.getDescription().equalsIgnoreCase("Not specified");
        return new JobSummary(j.getId(), j.getTitle(), j.getCompany(), j.getSourcePortal(), j.getCategory(), j.getJobType(),
                j.getLocation(), j.getCity(), j.getPostedDate(), j.getHourlyWage(), j.getSourceUrl(), has,
                has ? snippet(j.getDescription()) : null);
    }

    static String snippet(String text) {
        String flat = text.replaceAll("\\s+", " ").trim();
        if (flat.length() <= SNIPPET_CHARS) {
            return flat;
        }
        int cut = flat.lastIndexOf(' ', SNIPPET_CHARS);
        return flat.substring(0, cut > 80 ? cut : SNIPPET_CHARS) + "…";
    }
}
