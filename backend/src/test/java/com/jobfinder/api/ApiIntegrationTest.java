package com.jobfinder.api;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Full application on an in-memory MongoDB with the group's bundled CSV loaded:
 * search, suggestions, auth, saved jobs, application transitions, feedback, access rules and errors.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"embedded", "test"})
class ApiIntegrationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper mapper;
    @Autowired
    com.jobfinder.service.CrawlService crawlService;

    private static int userCounter = 0;
    private String barista;

    @BeforeEach
    void findAJob() throws Exception {
        JsonNode r = json(mvc.perform(get("/api/jobs").param("q", "barista").param("size", "1"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        barista = r.at("/results/0/job/id").asText();
    }

    private JsonNode json(String s) throws Exception {
        return mapper.readTree(s);
    }

    private String register(String email) throws Exception {
        String body = "{\"name\":\"Test User\",\"email\":\"" + email + "\",\"password\":\"Passw0rd!x\"}";
        String res = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return "Bearer " + json(res).get("token").asText();
    }

    private static String adminTokenCache;

    /** The admin account (registered once per test run, since tests share one database). */
    private String adminToken() throws Exception {
        if (adminTokenCache == null) {
            adminTokenCache = register("admin@test.local");
        }
        return adminTokenCache;
    }

    private String newUser() throws Exception {
        return register("user" + (++userCounter) + "_" + System.nanoTime() + "@example.com");
    }

    @Test
    void datasetIsLoadedAndSearchRanks() throws Exception {
        mvc.perform(get("/api/health")).andExpect(jsonPath("$.jobsIndexed").value(greaterThan(100)));
        mvc.perform(get("/api/jobs").param("q", "barista"))
                .andExpect(jsonPath("$.total").value(greaterThan(0)))
                .andExpect(jsonPath("$.results[0].occurrences.barista").value(greaterThan(0)))
                // the "How this search worked" panel: every step reports what it did for this query
                .andExpect(jsonPath("$.pipeline.queryPassedRegex").value(true))
                .andExpect(jsonPath("$.pipeline.postings.barista").value(greaterThan(0)))
                .andExpect(jsonPath("$.pipeline.indexedWords").value(greaterThan(0)));
        mvc.perform(get("/api/jobs").param("q", "cashier").param("mode", "all").param("sort", "title"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.sort").value("title"));
    }

    @Test
    void postalCodeIsRecognisedNotSearched() throws Exception {
        mvc.perform(get("/api/jobs").param("q", "n9b 2t4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notAKeyword.type").value("postal code"))
                .andExpect(jsonPath("$.notAKeyword.value").value("N9B 2T4"))
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.didYouMean").doesNotExist());
        String[][] cases = {
            {"519-555-0199", "phone number"}, {"(519) 253 3000", "phone number"}, {"rudra@gmail.com", "email"},
            {"www.walmart.ca", "web address"}, {"https://careers.walmart.ca", "web address"},
            {"2026-12-15", "date"}, {"$17.50", "pay amount"}, {"12345", "number"}};
        for (String[] c : cases) {
            mvc.perform(get("/api/jobs").param("q", c[0])).andExpect(jsonPath("$.notAKeyword.type").value(c[1]));
        }
        for (String keyword : new String[] {"barista", "crew member", "\"team member\"", "7-eleven cashier"}) {
            mvc.perform(get("/api/jobs").param("q", keyword)).andExpect(jsonPath("$.notAKeyword").doesNotExist());
        }
    }

    @Test
    void junkSearchesGetNoSuggestionAndAreNotPopular() throws Exception {
        // "ig3" must not be "corrected" to a postal-code piece such as "1g3"
        mvc.perform(get("/api/jobs").param("q", "ig3")).andExpect(jsonPath("$.didYouMean").doesNotExist());
        mvc.perform(get("/api/jobs").param("q", "1g3"));
        mvc.perform(get("/api/jobs").param("q", "1g3"));
        mvc.perform(get("/api/search/top").param("limit", "50"))
                .andExpect(jsonPath("$[*].query", not(hasItem("1g3"))));
    }

    @Test
    void profileChangesNameEmailAndPassword() throws Exception {
        String email = "prof" + System.nanoTime() + "@example.com";
        String token = register(email);
        String newEmail = "new" + System.nanoTime() + "@example.com";
        // Email change needs the current password and a standard domain
        mvc.perform(put("/api/users/me").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Pat New\",\"email\":\"" + newEmail + "\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.currentPassword").exists());
        mvc.perform(put("/api/users/me").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Pat New\",\"email\":\"pat@site.india\",\"currentPassword\":\"Passw0rd!x\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.email").exists());
        mvc.perform(put("/api/users/me").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Pat New\",\"email\":\"" + newEmail + "\",\"currentPassword\":\"Passw0rd!x\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.user.name").value("Pat New"))
                .andExpect(jsonPath("$.user.email").value(newEmail)).andExpect(jsonPath("$.token").exists());
        // Password: wrong current one, weak new one, then a good change; old password stops working
        mvc.perform(put("/api/users/me/password").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Wrong1!xx\",\"newPassword\":\"weak\",\"confirmPassword\":\"weak\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.currentPassword").exists())
                .andExpect(jsonPath("$.fieldErrors.newPassword").exists());
        mvc.perform(put("/api/users/me/password").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Passw0rd!x\",\"newPassword\":\"NewPassw0rd!\",\"confirmPassword\":\"NewPassw0rd!\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + newEmail + "\",\"password\":\"Passw0rd!x\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + newEmail + "\",\"password\":\"NewPassw0rd!\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void misspelledSearchGetsDidYouMean() throws Exception {
        mvc.perform(get("/api/jobs").param("q", "cashere"))
                .andExpect(jsonPath("$.didYouMean").value("cashier"))
                .andExpect(jsonPath("$.corrections.cashere[0].word").value("cashier"));
    }

    @Test
    void phraseSearchUsesQuotes() throws Exception {
        mvc.perform(get("/api/jobs").param("q", "\"shift leader\""))
                .andExpect(jsonPath("$.phrase").value(true))
                .andExpect(jsonPath("$.total").value(greaterThan(0)));
    }

    @Test
    void badSortIs400WithCorrelationId() throws Exception {
        mvc.perform(get("/api/jobs").param("q", "crew").param("sort", "salary"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.correlationId").isNotEmpty())
                .andExpect(header().exists("X-Correlation-Id"));
    }

    @Test
    void completionSpellcheckAndTopSearches() throws Exception {
        mvc.perform(get("/api/search/suggestions").param("q", "sal"))
                .andExpect(jsonPath("$[0].word").value(startsWith("sal")));
        mvc.perform(get("/api/search/spellcheck").param("q", "managr"))
                .andExpect(jsonPath("$[0].correct").value(false))
                .andExpect(jsonPath("$[0].suggestions[0].word").value("manager"));
        mvc.perform(get("/api/jobs").param("q", "pharmacy"));
        mvc.perform(get("/api/jobs").param("q", "pharmacy"));   // popular needs at least 2 searches
        mvc.perform(get("/api/search/top").param("limit", "50"))
                .andExpect(jsonPath("$[*].query", hasItem("pharmacy")));
        mvc.perform(get("/api/search/find").param("q", "harm"))
                .andExpect(jsonPath("$[*].query", hasItem("pharmacy")));
    }

    @Test
    void frequencyPatternsAndExport() throws Exception {
        mvc.perform(get("/api/jobs/" + barista + "/frequency").param("word", "barista"))
                .andExpect(jsonPath("$.wholeWordCount").value(greaterThan(0)))
                .andExpect(jsonPath("$.boyerMooreComparisons").value(greaterThan(0)));
        mvc.perform(get("/api/jobs/" + barista + "/patterns")).andExpect(status().isOk());
        mvc.perform(get("/api/jobs/export").param("q", "barista"))
                .andExpect(status().isOk())
                .andExpect(content().string(startsWith("Rank,Score,Company")));
        mvc.perform(get("/api/stats/dataset").header("Authorization", adminToken())).andExpect(jsonPath("$.topWords", hasSize(20)));
        mvc.perform(get("/api/portals").header("Authorization", adminToken())).andExpect(jsonPath("$", hasSize(5)));
    }

    @Test
    void registrationValidatesAndLoginWorks() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"A\",\"email\":\"bad\",\"password\":\"weak\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
        String email = "login" + System.nanoTime() + "@example.com";
        register(email);
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test User\",\"email\":\"" + email + "\",\"password\":\"Passw0rd!x\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Passw0rd!x\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Wrong1!xx\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void repeatedWrongPasswordsAreRateLimited() throws Exception {
        String email = "limit" + System.nanoTime() + "@example.com";
        register(email);
        String wrong = "{\"email\":\"" + email + "\",\"password\":\"Wrong1!xx\"}";
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrong))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Passw0rd!x\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.errorCode").value("TOO_MANY_ATTEMPTS"));
    }

    @Test
    void protectedEndpointsNeedAValidToken() throws Exception {
        mvc.perform(get("/api/saved-jobs")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/saved-jobs").header("Authorization", "Bearer not.a.token"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/crawls").header("Authorization", newUser())).andExpect(status().isForbidden());
        // Admin panel data is not public and not open to customer accounts
        mvc.perform(get("/api/portals")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/stats/dataset").header("Authorization", newUser())).andExpect(status().isForbidden());
    }

    @Test
    void savedJobsAreIdempotentAndPerUser() throws Exception {
        String t = newUser();
        mvc.perform(post("/api/saved-jobs/" + barista).header("Authorization", t)).andExpect(status().isCreated());
        mvc.perform(post("/api/saved-jobs/" + barista).header("Authorization", t)).andExpect(status().isCreated());
        mvc.perform(get("/api/saved-jobs").header("Authorization", t)).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/saved-jobs").header("Authorization", newUser())).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/jobs/" + barista).header("Authorization", t)).andExpect(jsonPath("$.saved").value(true));
        mvc.perform(delete("/api/saved-jobs/" + barista).header("Authorization", t)).andExpect(status().isNoContent());
        mvc.perform(post("/api/saved-jobs/doesnotexist").header("Authorization", t)).andExpect(status().isNotFound());
    }

    @Test
    void applicationStatusTransitionsAreEnforced() throws Exception {
        String t = newUser();
        String res = mvc.perform(post("/api/applications").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":\"" + barista + "\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("INTERESTED"))
                .andReturn().getResponse().getContentAsString();
        String id = json(res).get("id").asText();
        mvc.perform(patch("/api/applications/" + id).header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"OFFER\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_STATUS_TRANSITION"));
        mvc.perform(patch("/api/applications/" + id).header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPLIED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPLIED"));
        mvc.perform(post("/api/applications").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":\"" + barista + "\"}"))
                .andExpect(status().isConflict());
        // another user cannot see it
        mvc.perform(get("/api/applications/" + id).header("Authorization", newUser())).andExpect(status().isNotFound());
    }

    @Test
    void appliedFeedbackCreatesTrackerEntry() throws Exception {
        String t = newUser();
        mvc.perform(get("/api/jobs/" + barista + "/apply")).andExpect(jsonPath("$.applyUrl").value(startsWith("https://")));
        mvc.perform(post("/api/feedback").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":\"" + barista + "\",\"response\":\"APPLIED\"}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/applications").header("Authorization", t))
                .andExpect(jsonPath("$[0].status").value("APPLIED"));
    }

    @Test
    void preferencesDriveRecommendations() throws Exception {
        String t = newUser();
        mvc.perform(put("/api/users/me/preferences").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"city\":\"Windsor\",\"keywords\":[\"barista\"]}"))
                .andExpect(jsonPath("$.preferences.city").value("Windsor"));
        mvc.perform(get("/api/users/me/recommendations").header("Authorization", t))
                .andExpect(jsonPath("$[0].job.city").value("Windsor"))
                .andExpect(jsonPath("$[0].reasons").isNotEmpty());
    }

    @Test
    void filterCountsFollowTheQueryAndOtherFilters() throws Exception {
        // City counts are computed with the company filter applied, so every listed city really has such jobs
        String body = mvc.perform(get("/api/jobs").param("q", "cashier").param("company", "Walmart"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var d = json(body);
        int sum = 0;
        for (var e : d.get("facets").get("city").properties()) {
            sum += e.getValue().asInt();
        }
        org.junit.jupiter.api.Assertions.assertEquals(d.get("total").asInt(), sum);
        // "Full-time, Part-time" is counted under Part-time, never as its own option
        mvc.perform(get("/api/meta/filters")).andExpect(jsonPath("$.jobTypes['Full-time, Part-time']").doesNotExist());
    }

    @Test
    void emptyResultSaysWhichFilterToRemove() throws Exception {
        mvc.perform(get("/api/jobs").param("q", "barista").param("city", "Windsor").param("company", "Walmart"))
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.relaxations[?(@.filter == 'company')].total").value(everyItem(greaterThan(0))));
    }

    @Test
    void misspelledSearchesStayOutOfMostSearched() throws Exception {
        mvc.perform(get("/api/jobs").param("q", "zqxwv")).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/api/search/top").param("limit", "100"))
                .andExpect(jsonPath("$[*].query", not(hasItem("zqxwv"))));
    }

    @Test
    void preferenceCityMustBeAName() throws Exception {
        mvc.perform(put("/api/users/me/preferences").header("Authorization", newUser()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"city\":\"<b>x</b>\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.city").exists());
    }

    @Test
    void homeFeedShowsLatestJobsThenOnlyNewOnesAfterAnApplication() throws Exception {
        mvc.perform(get("/api/jobs/recent").param("limit", "5"))
                .andExpect(jsonPath("$.basis").value("latest"))
                .andExpect(jsonPath("$.jobs.length()").value(5));
        String t = newUser();
        mvc.perform(post("/api/applications").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":\"" + barista + "\"}"))
                .andExpect(status().isCreated());
        // Every job in the test data was imported before this application: nothing is new, latest jobs shown unmarked
        mvc.perform(get("/api/jobs/recent").header("Authorization", t))
                .andExpect(jsonPath("$.basis").value("since-last-application"))
                .andExpect(jsonPath("$.newCount").value(0))
                .andExpect(jsonPath("$.jobs[*].newSinceLastApplication", everyItem(is(false))));
    }

    @Test
    void signUpChecksConfirmPasswordAndEmail() throws Exception {
        String base = "{\"name\":\"Pat Test\",\"password\":\"Passw0rd!x\",";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(base + "\"confirmPassword\":\"Passw0rd!y\",\"email\":\"pat1@example.com\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.confirmPassword").exists());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(base + "\"email\":\"pat..x@example.com\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.email").exists());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(base + "\"email\":\"pat@gmial.com\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.email").value(containsString("pat@gmail.com")));
        // Made-up or unusual domain endings are refused at sign-up and at login
        for (String junk : new String[] {"pat@mail.india", "pat@site.cam"}) {
            mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                            .content(base + "\"email\":\"" + junk + "\"}"))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.email").exists());
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"" + junk + "\",\"password\":\"Passw0rd!x\"}"))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.email").exists());
        }
    }

    @Test
    void recommendationsStayInsideTheChosenCity() throws Exception {
        String t = newUser();
        mvc.perform(put("/api/users/me/preferences").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"city\":\"Windsor\",\"keywords\":[\"cashier\"],\"jobTypes\":[\"Part-time\"],"
                                + "\"categories\":[\"Cashier & Front End\"],\"minHourlyWage\":20}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/users/me/recommendations?k=50").header("Authorization", t))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].job.city", everyItem(is("Windsor"))));
    }

    @Test
    void adminCanImportCsvAndDuplicatesAreSkipped() throws Exception {
        String admin = adminToken();
        String csv = "Company,Job Title,Category,Job Type,Location,Posted,Description,Job URL\n"
                + "Starbucks,Test Barista Imported,Food,Part-time,\"Windsor, ON\",Not specified,Test,https://apply.starbucks.com/job/test-1\n";
        MockMultipartFile file = new MockMultipartFile("file", "jobs.csv", "text/csv", csv.getBytes());
        mvc.perform(multipart("/api/admin/import").file(file).header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.inserted").value(1));
        mvc.perform(multipart("/api/admin/import").file(file).header("Authorization", admin))
                .andExpect(jsonPath("$.inserted").value(0));
        mvc.perform(get("/api/admin/crawls").header("Authorization", admin)).andExpect(status().isOk());
        mvc.perform(post("/api/admin/crawls/nowhere").header("Authorization", admin)).andExpect(status().isNotFound());
    }

    @Test
    void regexEndpoints() throws Exception {
        mvc.perform(post("/api/regex/validate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"email\",\"value\":\"a@b.ca\"}"))
                .andExpect(jsonPath("$.valid").value(true));
        mvc.perform(post("/api/regex/validate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"unknown\",\"value\":\"x\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/regex/extract").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Call 519-555-0199, pay $17.50/hr\"}"))
                .andExpect(jsonPath("$.phoneNumbers[0]").value("519-555-0199"));
    }

    /** Crawl orchestration with a fake crawler (no network): valid jobs stored, bad ones rejected, run recorded. */
    @Test
    void crawlRunStoresValidJobsAndRecordsStatus() throws Exception {
        com.jobfinder.crawler.JobCrawler fake = new com.jobfinder.crawler.JobCrawler() {
            public String portal() { return "Crawl Test Portal"; }
            public String author() { return "Test"; }
            public String startUrl() { return "https://example.com"; }
            public java.util.List<com.jobfinder.crawler.CrawledJob> crawl() {
                return java.util.List.of(
                        new com.jobfinder.crawler.CrawledJob("Crawl Test Portal", "Fake Crawled Barista", "Food", "Part-time",
                                "Windsor, ON", "Posted today", "Make drinks", "https://apply.starbucks.com/job/fake-1"),
                        new com.jobfinder.crawler.CrawledJob("Crawl Test Portal", "", "Food", null, "Windsor", null, null, "not a url"));
            }
            public String lastPageText() { return ""; }
        };
        com.jobfinder.model.CrawlRun run = new com.jobfinder.model.CrawlRun();
        run.setPortal("Crawl Test Portal");
        run.setStartedAt(java.time.Instant.now());
        com.jobfinder.model.CrawlRun done = crawlService.execute(fake, run);
        org.junit.jupiter.api.Assertions.assertEquals(com.jobfinder.model.CrawlRunStatus.PARTIAL, done.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals(com.jobfinder.model.HiringStatus.ACTIVE_LISTINGS, done.getHiringStatus());
        org.junit.jupiter.api.Assertions.assertEquals(1, done.getJobsSaved());
        org.junit.jupiter.api.Assertions.assertEquals(1, done.getJobsRejected());
        mvc.perform(get("/api/jobs").param("q", "\"fake crawled barista\"")).andExpect(jsonPath("$.total").value(1));
    }

    /** A fresh crawl file with replace=true removes that site's jobs that are no longer posted, and only that site's. */
    @Test
    void replaceImportRemovesClosedJobsOfThatSiteOnly() throws Exception {
        String admin = adminToken();
        String header = "Company,Job Title,Category,Job Type,Location,Posted,Description,Job URL\n";
        String first = header
                + "Replace Test Co,Closing Cashier,Retail,Part-time,\"Windsor, ON\",Not specified,x,https://example.com/job/r1\n"
                + "Replace Test Co,Staying Cashier,Retail,Part-time,\"Windsor, ON\",Not specified,x,https://example.com/job/r2\n";
        mvc.perform(multipart("/api/admin/import").file(new MockMultipartFile("file", "a.csv", "text/csv", first.getBytes()))
                .header("Authorization", admin)).andExpect(jsonPath("$.inserted").value(2));
        int before = json(mvc.perform(get("/api/health")).andReturn().getResponse().getContentAsString()).get("jobsIndexed").asInt();
        String second = header
                + "Replace Test Co,Staying Cashier,Retail,Part-time,\"Windsor, ON\",Not specified,x,https://example.com/job/r2\n";
        mvc.perform(multipart("/api/admin/import").file(new MockMultipartFile("file", "b.csv", "text/csv", second.getBytes()))
                        .param("replace", "true").header("Authorization", admin))
                .andExpect(jsonPath("$.updated").value(1))
                .andExpect(jsonPath("$.removed").value(1));
        mvc.perform(get("/api/health")).andExpect(jsonPath("$.jobsIndexed").value(before - 1));
        mvc.perform(get("/api/jobs").param("q", "\"closing cashier\"")).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/api/jobs").param("q", "\"staying cashier\"")).andExpect(jsonPath("$.total").value(1));
    }
}
