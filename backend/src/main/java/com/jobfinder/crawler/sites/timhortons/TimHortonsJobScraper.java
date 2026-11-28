package com.jobfinder.crawler.sites.timhortons;

// Origin: Meetkumar Gajjar, Assignment 1 (TimHortonsJobScraper.java). His search terms, locators,
// explicit waits and stale-element retries are unchanged. Final-project changes: implements
// JobCrawler, starts Chrome through WebDriverFactory, remembers the error and the last page text
// for hiring-status detection, and returns the jobs instead of writing a CSV.

import com.jobfinder.crawler.CrawledJob;
import com.jobfinder.crawler.JobCrawler;
import com.jobfinder.crawler.WebDriverFactory;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

// Open the Tim Hortons careers site and pull job listings using Selenium
public class TimHortonsJobScraper implements JobCrawler {

    private Exception lastError;
    private String lastPageText = "";


    private static final String TIM_HORTONS_CAREERS_URL = "https://jobs.higherme.com/timhortons-en";
    private static final String SEARCH_KEYWORD = "Team Member";
    private static final List<String> SEARCH_TERMS = List.of(
            "Team Member",
            "Manager",
            "Supervisor",
            "Crew Member"
    );
    private static final By JOB_TITLE_INPUT = By.id("title");

    // Locator for each job card on the page
    private static final By JOB_CARD_CONTAINER = By.xpath(
            "//div[contains(@class, 'sc-fbJrbh') " +
            "or (./div/h1 and .//button[contains(text(),'Apply Now')])]" );

    // Small helper XPaths used inside a job card
    private static final String JOB_TYPE_BADGES_XPATH =
            ".//div[contains(@class, 'sc-aQfnz')]//span" +
            " | .//span[contains(text(), 'time') or contains(text(), 'Time')]";
    private static final String LOCATION_XPATH =
            ".//div[contains(@class, 'e5KiSkcjp_YiIIkHDmU3')]" +
            " | .//div[contains(@class, 'k40J8ZOtLy7bom4DjpIe')]/div[1]";

    private static final Duration EXPLICIT_WAIT_TIMEOUT = Duration.ofSeconds(10);

    // Main scraping flow for Task 2: run multiple searches on the same site and combine results.
    public List<Job> scrapeJobs() {
        List<Job> scrapedJobs = new ArrayList<>();
        Set<String> seenJobs = new HashSet<>();
        int totalResultsBeforeDuplicates = 0;
        WebDriver driver = createDriver();

        try {
            openCareersPage(driver);

            for (String searchTerm : SEARCH_TERMS) {
                System.out.println("========================================");
                System.out.println("Searching for: " + searchTerm);
                System.out.println("========================================");

                List<Job> jobsForSearch = performSearch(driver, searchTerm);
                System.out.println("Jobs found: " + jobsForSearch.size());
                totalResultsBeforeDuplicates += jobsForSearch.size();

                for (Job job : jobsForSearch) {
                    // The site may reuse the same HigherMe URL for different cards.
                    // Use a composite key so we don't accidentally drop valid job records.
                    String jobKey = buildJobKey(job);
                    if (!seenJobs.contains(jobKey)) {
                        seenJobs.add(jobKey);
                        scrapedJobs.add(job);
                    }
                }

                System.out.println();
            }

            System.out.println("========================================");
            System.out.println("Task Summary");
            System.out.println("========================================");
            System.out.println("Search terms processed: " + SEARCH_TERMS.size());
            System.out.println("Total results before removing duplicates: " + totalResultsBeforeDuplicates);
            System.out.println("Total unique jobs: " + scrapedJobs.size());
            System.out.println();
        } catch (Exception e) {
            lastError = e;
            System.err.println("[Scraper ERROR] " + e.getMessage());
            e.printStackTrace();
        } finally {
            try {
                lastPageText = driver.getPageSource();
            } catch (Exception ignored) {
                // browser already gone
            }
            System.out.println("Closing browser...");
            driver.quit();
        }

        return scrapedJobs;
    }

    // Create a stronger deduplication key than URL alone because this site may reuse a single
    // HigherMe URL across different job cards.
    private String buildJobKey(Job job) {
        String title = job.getJobTitle() == null ? "" : job.getJobTitle().trim();
        String type = job.getJobType() == null ? "" : job.getJobType().trim();
        String location = job.getLocation() == null ? "" : job.getLocation().trim();
        String url = job.getJobUrl() == null ? "" : job.getJobUrl().trim();
        return (title + "|" + type + "|" + location + "|" + url).toLowerCase();
    }

    // Set up ChromeDriver with some common options.
    // No implicit wait is used; Task 3 demonstrates explicit waits instead.
    private WebDriver createDriver() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--window-size=1920,1080");
        options.addArguments(
                "user-agent=Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) " +
                "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36");

        return WebDriverFactory.chrome(options);
    }

    // Use explicit waits here so we wait for the actual search box instead of sleeping for a fixed time.
    private void openCareersPage(WebDriver driver) {
        System.out.println("Opening Tim Hortons Careers website: " + TIM_HORTONS_CAREERS_URL);
        driver.get(TIM_HORTONS_CAREERS_URL);

        WebDriverWait wait = new WebDriverWait(driver, EXPLICIT_WAIT_TIMEOUT);
        wait.until(ExpectedConditions.visibilityOfElementLocated(JOB_TITLE_INPUT));

        System.out.println("Website loaded successfully.");
        System.out.println("  Page title : " + driver.getTitle());
        System.out.println("  Current URL: " + driver.getCurrentUrl());
    }

    // Run one search term. We clear the field each time and wait until either jobs appear or the page says there are no results.
    private List<Job> performSearch(WebDriver driver, String searchTerm) {
        WebDriverWait wait = new WebDriverWait(driver, EXPLICIT_WAIT_TIMEOUT);

        driver.get(TIM_HORTONS_CAREERS_URL);
        wait.until(ExpectedConditions.visibilityOfElementLocated(JOB_TITLE_INPUT));

        WebElement titleInput = driver.findElement(JOB_TITLE_INPUT);
        titleInput.clear();
        titleInput.sendKeys(searchTerm);
        titleInput.sendKeys(Keys.ENTER);

        System.out.println("Waiting for search results to load...");
        wait.until(driver1 -> hasJobResultsOrNoResults(driver1));

        List<Job> jobs = extractJobsFromPage(driver);
        return jobs;
    }

    // This helper is used by the explicit wait to decide if the page is ready.
    // We allow either job cards to appear or a no-results state so zero-result searches do not fail.
    private boolean hasJobResultsOrNoResults(WebDriver driver) {
        List<WebElement> cards = driver.findElements(JOB_CARD_CONTAINER);
        if (!cards.isEmpty()) {
            return true;
        }

        String pageSource = driver.getPageSource();
        String lowerSource = pageSource.toLowerCase();
        return lowerSource.contains("no jobs")
                || lowerSource.contains("no results")
                || lowerSource.contains("no openings")
                || lowerSource.contains("no positions");
    }

    // Keep the old single-search helper for compatibility, but Task 2 uses the multi-search loop above.
    private void performSearch(WebDriver driver) {
        performSearch(driver, SEARCH_KEYWORD);
    }

    // HigherMe dynamically updates the DOM while the page renders. Previously stored WebElement objects can become stale,
    // so we re-locate each card before extracting it and retry for a few attempts when a stale element occurs.
    private List<Job> extractJobsFromPage(WebDriver driver) {
        String pageUrl = driver.getCurrentUrl();
        List<WebElement> initialCards = driver.findElements(JOB_CARD_CONTAINER);
        int initialCount = initialCards.size();
        System.out.println("Found " + initialCount + " job card(s) on the page.");

        List<Job> jobs = new ArrayList<>();

        for (int i = 0; i < initialCount; i++) {
            for (int attempt = 1; attempt <= 3; attempt++) {
                try {
                    List<WebElement> freshCards = driver.findElements(JOB_CARD_CONTAINER);
                    if (freshCards.size() <= i) {
                        break;
                    }

                    WebElement card = freshCards.get(i);
                    Job job = extractSingleJob(card, pageUrl);
                    jobs.add(job);
                    System.out.println("Job found: " + job.getJobTitle());
                    System.out.println("  Location : " + job.getLocation());
                    System.out.println("  Type     : " + job.getJobType());
                    System.out.println("  Job URL  : " + job.getJobUrl());
                    break;
                } catch (StaleElementReferenceException e) {
                    if (attempt < 3) {
                        try {
                            Thread.sleep(300);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                        }
                        continue;
                    }
                    System.err.println("[Scraper WARN] Could not extract card #" + (i + 1) + " after 3 stale attempts.");
                    break;
                } catch (Exception e) {
                    System.err.println("[Scraper WARN] Could not extract card #" + (i + 1) + ": " + e.getMessage());
                    break;
                }
            }
        }

        return jobs;
    }

    // Extract simple fields from one job card
    private Job extractSingleJob(WebElement card, String pageUrl) {
        String jobTitle = card.findElement(By.tagName("h1")).getText().trim();
        String jobType  = extractJobType(card);
        String location = extractLocation(card);
        String jobUrl = extractJobUrl(card, pageUrl);
        return new Job(jobTitle, jobType, location, jobUrl);
    }

    // Try to use the actual listing URL if one exists, otherwise keep the page URL as a fallback.
    private String extractJobUrl(WebElement card, String pageUrl) {
        try {
            List<WebElement> links = card.findElements(By.tagName("a"));
            for (WebElement link : links) {
                String href = link.getAttribute("href");
                if (href != null && !href.trim().isEmpty()) {
                    return href.trim();
                }
            }

            List<WebElement> buttons = card.findElements(By.tagName("button"));
            for (WebElement button : buttons) {
                String href = button.getAttribute("onclick");
                if (href != null && !href.trim().isEmpty()) {
                    return href.trim();
                }
            }
        } catch (Exception e) {
            // Leave the page URL as the safe fallback below.
        }
        return pageUrl;
    }

    // Collect any type/badge text inside a card
    private String extractJobType(WebElement card) {
        List<WebElement> badges = card.findElements(By.xpath(JOB_TYPE_BADGES_XPATH));
        StringBuilder sb = new StringBuilder();
        for (WebElement badge : badges) {
            String text = badge.getText().trim();
            if (!text.isEmpty()) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(text);
            }
        }
        return sb.length() > 0 ? sb.toString() : "Not specified";
    }

    // Try to read the location element; fall back to a default if missing
    private String extractLocation(WebElement card) {
        try {
            return card.findElement(By.xpath(LOCATION_XPATH)).getText().trim();
        } catch (Exception e) {
            return "Not specified";
        }
    }

    // ---------------- JobCrawler (final project) ----------------

    @Override
    public String portal() {
        return "Tim Hortons";
    }

    @Override
    public String author() {
        return "Meetkumar Gajjar";
    }

    @Override
    public String startUrl() {
        return TIM_HORTONS_CAREERS_URL;
    }

    @Override
    public List<CrawledJob> crawl() throws Exception {
        lastError = null;
        List<Job> jobs = scrapeJobs();
        if (jobs.isEmpty() && lastError != null) {
            throw lastError;
        }
        List<CrawledJob> out = new ArrayList<>();
        for (Job j : jobs) {
            out.add(new CrawledJob("Tim Hortons", j.getJobTitle(), null, j.getJobType(), j.getLocation(), null, null, j.getJobUrl()));
        }
        return out;
    }

    @Override
    public String lastPageText() {
        return lastPageText;
    }
}
