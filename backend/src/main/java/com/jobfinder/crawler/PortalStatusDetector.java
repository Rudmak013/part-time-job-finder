package com.jobfinder.crawler;

import java.util.List;
import java.util.Locale;

import com.jobfinder.model.HiringStatus;

/**
 * Hiring / not-hiring detection for one crawl.
 *
 *   - the crawl failed and the page or error looks like a bot check or 403  -> BLOCKED
 *   - the crawl failed for another reason (timeout, no browser, changed HTML) -> ERROR
 *   - jobs were found                                                        -> ACTIVE_LISTINGS
 *   - no jobs, and the page clearly says there are none                      -> NO_LISTINGS
 *   - no jobs, but the page does not say why                                  -> UNKNOWN
 * An empty crawl is not taken to mean "not hiring" unless the page itself says so.
 */
public final class PortalStatusDetector {

    private static final List<String> BLOCK_SIGNS = List.of("403", "forbidden", "access denied", "captcha",
            "are you a robot", "verify you are human", "unusual traffic", "bot detection", "request blocked",
            "attention required", "pardon our interruption");

    private static final List<String> NO_RESULT_SIGNS = List.of("no jobs", "no results", "no openings",
            "no positions", "0 jobs", "no matching jobs", "no current openings", "there are currently no",
            "we couldn't find any", "0 results");

    private PortalStatusDetector() {
    }

    public static HiringStatus classify(int jobsFound, Throwable error, String pageText) {
        String page = pageText == null ? "" : pageText.toLowerCase(Locale.ROOT);
        if (error != null) {
            String msg = (error.getMessage() == null ? "" : error.getMessage()).toLowerCase(Locale.ROOT);
            if (containsAny(msg, BLOCK_SIGNS) || containsAny(page, BLOCK_SIGNS)) {
                return HiringStatus.BLOCKED;
            }
            return jobsFound > 0 ? HiringStatus.ACTIVE_LISTINGS : HiringStatus.ERROR;
        }
        if (jobsFound > 0) {
            return HiringStatus.ACTIVE_LISTINGS;
        }
        if (containsAny(page, BLOCK_SIGNS) && page.length() < 5000) {
            return HiringStatus.BLOCKED;
        }
        if (containsAny(page, NO_RESULT_SIGNS)) {
            return HiringStatus.NO_LISTINGS;
        }
        return HiringStatus.UNKNOWN;
    }

    private static boolean containsAny(String text, List<String> signs) {
        for (String s : signs) {
            if (text.contains(s)) {
                return true;
            }
        }
        return false;
    }
}
