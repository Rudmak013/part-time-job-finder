package com.jobfinder.parser;

import static org.junit.jupiter.api.Assertions.*;

import java.io.StringReader;

import org.junit.jupiter.api.Test;

import com.jobfinder.model.JobPosting;

class ParserTest {

    @Test
    void csvReaderHandlesQuotesCommasNewlinesAndCrlf() throws Exception {
        String csv = "Company,Job Title,Category,Job Type,Location,Posted,Description,Job URL\r\n"
                + "Starbucks,\"barista - Store# 1, Mall\",Food,Part-time,\"Windsor, Ontario\",Not specified,"
                + "\"Line one\nline \"\"two\"\"\",https://apply.starbucks.com/job/1\r\n";
        CsvJobReader.Result r = new CsvJobReader().read(new StringReader(csv));
        assertEquals(1, r.rows().size());
        var row = r.rows().get(0).values();
        assertEquals("barista - Store# 1, Mall", row.get("title"));
        assertTrue(row.get("description").contains("line \"two\""));
        assertTrue(r.problems().isEmpty());
    }

    @Test
    void csvReaderRejectsFileWithoutRequiredColumns() throws Exception {
        java.io.IOException e = assertThrows(java.io.IOException.class,
                () -> new CsvJobReader().read(new StringReader("a,b\n1,2\n")));
        assertTrue(e.getMessage().contains("job title"));
    }

    @Test
    void jobFactoryBuildsCanonicalKeyAndInfersType() {
        JobPosting j = JobFactory.build("Walmart", "Cashier", "Retail", "Not specified", "Windsor, ON", "Not specified",
                "Part-time role, $17.20 per hour", "https://careers.walmart.ca/job/1?utm_source=x", "csv");
        assertEquals("Part-time", j.getJobType());
        assertEquals(17.20, j.getHourlyWage(), 0.001);
        assertEquals("Windsor", j.getCity());
        assertTrue(JobValidator.problems(j).isEmpty());
        JobPosting same = JobFactory.build("Walmart", "Cashier", "Retail", "Not specified", "Windsor, ON", "Not specified",
                "", "https://careers.walmart.ca/job/1", "csv");
        assertEquals(j.getCanonicalKey(), same.getCanonicalKey(), "tracking parameters do not create duplicates");
        assertEquals("Canadian Tire", JobFactory.portalOf("Mark's (Canadian Tire)"));
    }

    @Test
    void validatorRejectsMissingTitleAndBadUrl() {
        JobPosting j = JobFactory.build("Walmart", "", "Retail", null, "Windsor", null, null, "ftp://x", "csv");
        assertFalse(JobValidator.problems(j).isEmpty());
    }

    @Test
    void htmlParserPrefersJsonLd() {
        String html = "<html><head><script type=\"application/ld+json\">{\"@type\":\"JobPosting\",\"title\":\"Crew Member\","
                + "\"employmentType\":\"PART_TIME\",\"hiringOrganization\":{\"name\":\"McDonald's\"},"
                + "\"jobLocation\":{\"address\":{\"addressLocality\":\"Windsor\",\"addressRegion\":\"ON\"}},"
                + "\"description\":\"<p>Serve guests</p>\"}</script></head><body><h1>Other</h1></body></html>";
        HtmlJobParser.ParsedJob p = new HtmlJobParser().parseJob(html, "https://example.com/job/1");
        assertEquals("Crew Member", p.title());
        assertTrue(p.location().contains("Windsor"));
        assertTrue(p.description().contains("Serve guests"));
    }

    @Test
    void htmlParserFallsBackToHeading() {
        HtmlJobParser.ParsedJob p = new HtmlJobParser().parseJob("<html><body><h1>Shift Supervisor</h1></body></html>",
                "https://example.com/job/2");
        assertEquals("Shift Supervisor", p.title());
    }
}
