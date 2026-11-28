package com.jobfinder.crawler;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import com.jobfinder.model.HiringStatus;

class CrawlerSupportTest {

    @Test
    void portalStatusClassification() {
        assertEquals(HiringStatus.ACTIVE_LISTINGS, PortalStatusDetector.classify(5, null, ""));
        assertEquals(HiringStatus.NO_LISTINGS, PortalStatusDetector.classify(0, null, "There are currently no openings"));
        assertEquals(HiringStatus.BLOCKED, PortalStatusDetector.classify(0, new RuntimeException("HTTP 403 Forbidden"), ""));
        assertEquals(HiringStatus.ERROR, PortalStatusDetector.classify(0, new RuntimeException("timeout"), ""));
        assertEquals(HiringStatus.UNKNOWN, PortalStatusDetector.classify(0, null, "welcome"));
    }

    @Test
    void robotsTxtDisallowRules() {
        String robots = "User-agent: *\nDisallow: /search\nDisallow: /private/\n\nUser-agent: other\nDisallow: /";
        var rules = RobotsTxt.parse(robots);
        assertFalse(RobotsTxt.isAllowed("https://x.ca/search?q=x", rules));
        assertFalse(RobotsTxt.isAllowed("https://x.ca/private/a", rules));
        assertTrue(RobotsTxt.isAllowed("https://x.ca/jobs/1", rules));
    }

    @Test
    void registryKnowsAllFivePortals() {
        CrawlerRegistry r = new CrawlerRegistry();
        assertEquals(5, r.all().size());
        assertNotNull(r.create("starbucks"));
        assertNotNull(r.create("Tim Hortons"));
        assertNull(r.create("unknown"));
    }
}
