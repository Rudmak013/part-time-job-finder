package com.jobfinder.crawler.sites.walmart;

// Origin: Darshan Desai, Assignment 1 (FirstSelenium.java). His Walmart Canada search (empty
// keyword, Windsor, 50 km radius), explicit waits, page-jump pagination and Job-ID duplicate
// check are unchanged. Final-project changes: the steps run in crawl() (JobCrawler) instead of
// main(), the jobs are returned instead of written to a CSV, the browser is always closed in
// finally, and Chrome is started through WebDriverFactory.

import com.jobfinder.crawler.CrawledJob;
import com.jobfinder.crawler.JobCrawler;
import com.jobfinder.crawler.WebDriverFactory;

// Java classes used for timing, lists, sets, and writing the CSV file
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

// Selenium classes used to control the browser and locate web elements
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

public class FirstSelenium implements JobCrawler {

    private String lastPageText = "";


    @Override
    public List<CrawledJob> crawl() throws Exception {

        // Start a new Chrome browser controlled by Selenium
        WebDriver driver = WebDriverFactory.chrome();

        // List used to store all scraped job records
        List<Job> scrapedJobs = new ArrayList<>();

        // Set used to avoid storing the same Job ID more than once
        Set<String> seenJobIds = new HashSet<>();

        try {

            // Open Walmart Canada Careers
            driver.get("https://careers.walmart.ca/search-jobs");

            // Explicit wait used to wait for elements to become available
            WebDriverWait wait = new WebDriverWait(
                    driver,
                    Duration.ofSeconds(15)
            );

            // -----------------------------------------
            // 1. Keyword
            // -----------------------------------------

            // Wait until the keyword input is visible before interacting with it
            WebElement keywordBox = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(
                            By.name("k")
                    )
            );

            // Leave keyword empty so that all available jobs can be searched
            keywordBox.clear();

            System.out.println("Keyword left empty.");

            // -----------------------------------------
            // 2. Location
            // -----------------------------------------

            // Wait until the location input is visible
            WebElement locationBox = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(
                            By.name("l")
                    )
            );

            locationBox.click();
            locationBox.clear();
            locationBox.sendKeys("Windsor");

            // Walmart loads location suggestions dynamically
            Thread.sleep(3000);

            // Select the first autocomplete suggestion
            locationBox.sendKeys(Keys.ARROW_DOWN);
            Thread.sleep(1000);
            locationBox.sendKeys(Keys.ENTER);

            System.out.println("Location selected: Windsor, Ontario");

            // -----------------------------------------
            // 3. Radius
            // -----------------------------------------

            // Wait until the radius dropdown can be clicked
            WebElement radiusBox = wait.until(
                    ExpectedConditions.elementToBeClickable(
                            By.name("r")
                    )
            );

            // Select the 50 km search radius
            Select radiusSelect = new Select(radiusBox);
            radiusSelect.selectByVisibleText("50 km");

            // -----------------------------------------
            // 4. Search
            // -----------------------------------------

            // Wait until the Search button becomes clickable
            WebElement searchButton = wait.until(
                    ExpectedConditions.elementToBeClickable(
                            By.cssSelector("button.search-form__btn")
                    )
            );

            // Scroll the Search button slightly below the fixed header
            // This prevents the header from blocking the click
            ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                    "arguments[0].scrollIntoView({block: 'center'});",
                    searchButton
            );

            Thread.sleep(1000);

            searchButton.click();

            System.out.println("Search button clicked.");

            // -----------------------------------------
            // 5. Wait for job results
            // -----------------------------------------

            // Wait until at least one valid job card appears
            wait.until(
                    ExpectedConditions.presenceOfElementLocated(
                            By.cssSelector("a[data-job-id]:has(h2)")
                    )
            );

            System.out.println("Search results loaded.");
            System.out.println("Current URL: " + driver.getCurrentUrl());

            // -----------------------------------------
            // Task 2: Scrape all result pages
            // -----------------------------------------

            // Locate the main results section
            WebElement resultsSection = wait.until(
                    ExpectedConditions.presenceOfElementLocated(
                            By.id("search-results")
                    )
            );

            // Read the total number of result pages directly from the page
            int totalPages = Integer.parseInt(
                    resultsSection.getAttribute("data-total-pages")
            );

            System.out.println(
                    "\nTotal pages found: " + totalPages
            );

            // Visit each result page one by one
            for (int pageNumber = 1; pageNumber <= totalPages; pageNumber++) {

                // Move to the required page
                if (pageNumber > 1) {

                    // Wait until the page number input is clickable
                    WebElement pageInput = wait.until(
                            ExpectedConditions.elementToBeClickable(
                                    By.id("pagination-current-bottom")
                            )
                    );

                    // Enter the required page number
                    pageInput.clear();
                    pageInput.sendKeys(String.valueOf(pageNumber));

                    // Wait until the Go button is clickable
                    WebElement goButton = wait.until(
                            ExpectedConditions.elementToBeClickable(
                                    By.cssSelector("button.pagination-page-jump")
                            )
                    );

                    // Keep a reference to the old results section
                    // so Selenium can detect when the old page is replaced
                    WebElement oldResults = driver.findElement(
                            By.id("search-results")
                    );

                    goButton.click();

                    // Wait until the old results section is removed
                    // This prevents Selenium from working with stale elements
                    wait.until(
                            ExpectedConditions.stalenessOf(oldResults)
                    );

                    // Store the page number we are waiting for
                    final int targetPage = pageNumber;

                    // Wait until Walmart reports the correct current page
                    wait.until(browser -> {

                        WebElement section = browser.findElement(
                                By.id("search-results")
                        );

                        String currentPage =
                                section.getAttribute("data-current-page");

                        return String.valueOf(targetPage).equals(currentPage);

                    });
                }

                System.out.println(
                        "\n========================================="
                );

                System.out.println(
                        "Scraping page " + pageNumber
                );

                System.out.println(
                        "========================================="
                );

                // Get fresh job elements for this page
                // The wait is important because Walmart loads the results dynamically
                wait.until(
                        ExpectedConditions.presenceOfElementLocated(
                                By.cssSelector("a[data-job-id]:has(h2)")
                        )
                );

                List<WebElement> jobs = driver.findElements(
                        By.cssSelector("a[data-job-id]:has(h2)")
                );

                System.out.println(
                        "Jobs found on page " + pageNumber + ": "
                        + jobs.size()
                );

                // -----------------------------------------
                // Extract jobs from current page
                // -----------------------------------------

                for (int i = 0; i < jobs.size(); i++) {

                    WebElement job = jobs.get(i);

                    // Get the unique Walmart Job ID
                    String jobId = job.getAttribute("data-job-id");

                    // Skip if this exact job posting was already collected
                    // Different Job IDs are kept even when the job title is the same
                    if (seenJobIds.contains(jobId)) {

                        System.out.println(
                                "Duplicate Job ID skipped: " + jobId
                        );

                        continue;
                    }

                    // Find the job title inside the job card
                    List<WebElement> titles =
                            job.findElements(By.tagName("h2"));

                    if (titles.size() == 0) {
                        continue;
                    }

                    String jobTitle = titles.get(0).getText();

                    // Get the direct URL of the job posting
                    String jobUrl = job.getAttribute("href");

                    // Find store and city/location information
                    List<WebElement> locations =
                            job.findElements(
                                    By.cssSelector("span.job-location")
                            );

                    String store = "";
                    String location = "";

                    // First location value represents the store
                    if (locations.size() > 0) {
                        store = locations.get(0).getText();
                    }

                    // Second location value represents the city/location
                    if (locations.size() > 1) {
                        location = locations.get(1).getText();
                    }

                    // Find the job category
                    List<WebElement> categories =
                            job.findElements(
                                    By.cssSelector(
                                            "span.job-info.job-category"
                                    )
                            );

                    String category = "";

                    if (categories.size() > 0) {
                        category = categories.get(0).getText();
                    }

                    // Create a Job object containing all scraped information
                    Job scrapedJob = new Job(
                            jobId,
                            jobTitle,
                            store,
                            location,
                            category,
                            jobUrl
                    );

                    // Add the job to the main list
                    scrapedJobs.add(scrapedJob);

                    // Mark the Job ID as already collected
                    seenJobIds.add(jobId);

                    System.out.println(
                            "\n================ JOB "
                            + (i + 1)
                            + " ON PAGE "
                            + pageNumber
                            + " ================"
                    );

                    System.out.println("Job ID: " + jobId);
                    System.out.println("Job Title: " + jobTitle);
                    System.out.println("Store: " + store);
                    System.out.println("Location: " + location);
                    System.out.println("Category: " + category);
                    System.out.println("Job URL: " + jobUrl);
                }
            }

            System.out.println(
                    "\nTotal jobs stored in list: "
                    + scrapedJobs.size()
            );

            // -----------------------------------------
            // Save scraped jobs to CSV
            // -----------------------------------------

            List<CrawledJob> out = new ArrayList<>();
            for (Job job : scrapedJobs) {
                // Store name and city together, e.g. "DOUGALL AVE, Windsor, Ontario"
                String location = job.getStore().isBlank() ? job.getLocation() : job.getStore() + ", " + job.getLocation();
                out.add(new CrawledJob("Walmart", job.getJobTitle(), job.getCategory(), null, location, null, null, job.getJobUrl()));
            }
            return out;


        } finally {

            // Close the browser when scraping is finished
            try {
                lastPageText = driver.getPageSource();
            } catch (Exception ignored) {
                // browser already closed
            }
            driver.quit();
        }
    }

    @Override
    public String portal() {
        return "Walmart";
    }

    @Override
    public String author() {
        return "Darshan Desai";
    }

    @Override
    public String startUrl() {
        return "https://careers.walmart.ca/search-jobs";
    }

    @Override
    public String lastPageText() {
        return lastPageText;
    }
}
