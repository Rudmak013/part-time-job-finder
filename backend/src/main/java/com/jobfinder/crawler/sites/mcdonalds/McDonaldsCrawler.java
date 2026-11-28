package com.jobfinder.crawler.sites.mcdonalds;

// Origin: Nilang Jotaniya, Assignment 1 (McDonaldsCrawler.java). His Windsor search, result-page
// navigation, job-link collection, detail extraction, wage/employment-type detection and Windsor
// area filter are unchanged. Final-project changes: crawl() (JobCrawler) replaces main() and
// returns the jobs instead of writing a CSV, the browser is always closed at the end, and Firefox
// is started through WebDriverFactory.

import com.jobfinder.crawler.CrawledJob;
import com.jobfinder.crawler.JobCrawler;
import com.jobfinder.crawler.WebDriverFactory;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;


/**
 * McDonaldsCrawler
 *
 * This class uses Selenium WebDriver to collect job postings
 * from the McDonald's Canada restaurant careers website.
 *
 * The crawler searches for jobs in Windsor, navigates through
 * multiple result pages, extracts information from individual
 * job postings, and saves the collected data into a CSV file.
 *
 * The crawler also uses explicit waits so that Selenium waits
 * for dynamically loaded elements before interacting with them.
 */

public class McDonaldsCrawler implements JobCrawler {

    private String lastPageText = "";


    private WebDriver browser;
    private WebDriverWait pageWait;

    private final String searchLocation =
            "Windsor, ON, Canada";

    private final String restaurantJobsPage =
            "https://careers.mcdonalds.ca/restaurant-jobs";

    /*
     * Number of result pages to crawl.
     */
    private final int maximumPages = 3;


    /** Final project: the steps of his main(), returning the Windsor-area jobs. */
    @Override
    public List<CrawledJob> crawl() throws Exception {
        List<CrawledJob> collected = new ArrayList<>();
        try {
            startBrowser();
            openSearchPage();
            submitJobSearch();
            List<String> jobLinks = collectJobLinksFromPages();
            System.out.println("TOTAL UNIQUE JOB LINKS FOUND: " + jobLinks.size());
            int jobNumber = 1;
            for (String jobLink : jobLinks) {
                System.out.println("Processing job " + jobNumber + " of " + jobLinks.size() + ": " + jobLink);
                try {
                    JobRecord job = extractJobDetails(jobLink);
                    if (isRelevantLocation(job.getLocation())) {
                        String description = job.getDescription();
                        if (job.getWage() != null && !job.getWage().equals("Not specified")) {
                            description = description + " " + job.getWage();   // keeps the wage text searchable
                        }
                        collected.add(new CrawledJob("McDonald's", job.getTitle(), null, job.getEmploymentType(),
                                job.getLocation(), null, description, job.getUrl()));
                    } else {
                        System.out.println("Skipped location: " + job.getLocation());
                    }
                } catch (Exception error) {
                    // One bad job page does not stop the crawl
                    System.out.println("Could not extract this job. Reason: " + error.getMessage());
                }
                jobNumber++;
            }
            return collected;
        } finally {
            if (browser != null) {
                try {
                    lastPageText = browser.getPageSource();
                } catch (Exception ignored) {
                    // browser already closed
                }
                browser.quit();
            }
        }
    }

    @Override
    public String portal() {
        return "McDonald's";
    }

    @Override
    public String author() {
        return "Nilang Jotaniya";
    }

    @Override
    public String startUrl() {
        return restaurantJobsPage;
    }

    @Override
    public String lastPageText() {
        return lastPageText;
    }

    private void startBrowser() {

        browser =
                WebDriverFactory.firefox();

        pageWait =
                new WebDriverWait(
                        browser,
                        Duration.ofSeconds(10)
                );

        System.out.println(
                "Firefox browser started."
        );
    }


    // ----------------------------------------------------
    // OPEN RESTAURANT JOB PAGE
    // ----------------------------------------------------

    private void openSearchPage() {

        browser.get(
                restaurantJobsPage
        );

        System.out.println(
                "Restaurant jobs page opened."
        );

        System.out.println(
                "Page title: "
                + browser.getTitle()
        );
    }


 // ---------------------------------------------------------
 // SUBMIT JOB SEARCH
 // ---------------------------------------------------------

 /*
  * Uses Selenium to interact with the McDonald's job search
  * form. The crawler enters the location, clicks Search, and
  * waits until job results become available.
  *
  * The search uses the location rather than depending on a
  * specific job keyword so that different types of Windsor
  * postings can be collected.
  */

    private void submitJobSearch() {

        /*
         * Find the location input.
         */
        WebElement locationField =
                pageWait.until(
                        ExpectedConditions
                                .visibilityOfElementLocated(
                                        By.cssSelector(
                                                "input[placeholder*='Zip Code'], "
                                                + "input[placeholder*='Postal Code']"
                                        )
                                )
                );


        locationField.clear();

        locationField.sendKeys(
                searchLocation
        );


        System.out.println(
                "Location entered: "
                + searchLocation
        );


        /*
         * Wait for the location suggestion
         * to be processed.
         */
        try {

            Thread.sleep(1000);

        } catch (InterruptedException error) {

            Thread.currentThread().interrupt();
        }


        /*
         * Find the Search button.
         */
        List<WebElement> buttons =
                browser.findElements(
                        By.tagName("button")
                );


        WebElement searchButton =
                null;


        for (WebElement button : buttons) {

            String buttonText =
                    button.getText().trim();


            if (
                    buttonText.equalsIgnoreCase(
                            "Search"
                    )
                    ||
                    buttonText.contains(
                            "Search"
                    )
            ) {

                searchButton =
                        button;

                break;
            }
        }


        if (searchButton == null) {

            throw new IllegalStateException(
                    "Search button was not found."
            );
        }


        pageWait.until(
                ExpectedConditions
                        .elementToBeClickable(
                                searchButton
                        )
        );


        searchButton.click();


        System.out.println(
                "Search button clicked."
        );


        pageWait.until(
                ExpectedConditions
                        .presenceOfElementLocated(
                                By.cssSelector(
                                        "a[href*='/job/']"
                                )
                        )
        );


        System.out.println(
                "Search results loaded."
        );


        System.out.println(
                "Search result URL: "
                + browser.getCurrentUrl()
        );


        verifyWindsorResults();
    }


    // ----------------------------------------------------
    // VERIFY WINDSOR RESULTS
    // ----------------------------------------------------

    private void verifyWindsorResults() {

        String pageText =
                browser.findElement(
                        By.tagName("body")
                )
                .getText()
                .toUpperCase();


        if (
                pageText.contains(
                        "WINDSOR"
                )
        ) {

            System.out.println(
                    "Windsor search results verified."
            );

        } else {

            throw new IllegalStateException(
                    "Windsor results could not be verified."
            );
        }
    }


 // ---------------------------------------------------------
 // TASK 2: CRAWL MULTIPLE RESULT PAGES
 // ---------------------------------------------------------

 /*
  * Crawls multiple McDonald's restaurant-job result pages.
  *
  * A LinkedHashSet is used to store the job URLs so that:
  *
  * 1. Duplicate URLs are removed automatically.
  * 2. The original discovery order is preserved.
  *
  * The crawler navigates through three result pages and
  * combines the unique job links into one collection.
  */
    
    private List<String> collectJobLinksFromPages() {

        Set<String> allJobLinks =
                new LinkedHashSet<>();


        for (
                int currentPage = 1;
                currentPage <= maximumPages;
                currentPage++
        ) {

            System.out.println();
            System.out.println(
                    "========================================"
            );

            System.out.println(
                    "CRAWLING RESULT PAGE "
                    + currentPage
            );

            System.out.println(
                    "========================================"
            );


            /*
             * Verify that the page still contains
             * Windsor results before collecting links.
             */
            verifyWindsorResults();


            int linksBefore =
                    allJobLinks.size();


            collectLinksFromCurrentPage(
                    allJobLinks
            );


            int linksAfter =
                    allJobLinks.size();


            System.out.println();

            System.out.println(
                    "New unique links from page "
                    + currentPage
                    + ": "
                    + (linksAfter - linksBefore)
            );


            System.out.println(
                    "Total unique links so far: "
                    + allJobLinks.size()
            );


            /*
             * Move to the next page unless this
             * is the last requested page.
             */
            if (
                    currentPage < maximumPages
            ) {

                boolean moved =
                        moveToNextPage(
                                currentPage
                        );


                if (!moved) {

                    System.out.println();

                    System.out.println(
                            "Could not move to page "
                            + (currentPage + 1)
                    );

                    break;
                }
            }
        }


        return new ArrayList<>(
                allJobLinks
        );
    }


 // Collect job links from the currently displayed result page.
    
    private void collectLinksFromCurrentPage(
            Set<String> allJobLinks) {


        List<WebElement> links =
                browser.findElements(
                        By.cssSelector(
                                "a[href*='/job/']"
                        )
                );


        System.out.println(
                "Job link elements found: "
                + links.size()
        );


        for (WebElement link : links) {

            String jobUrl =
                    link.getAttribute(
                            "href"
                    );


            if (
                    jobUrl != null
                    &&
                    !jobUrl.trim().isEmpty()
            ) {

                allJobLinks.add(
                        jobUrl.trim()
                );
            }
        }
    }


 // Move to the next result page while preserving the current Windsor search criteria.

    private boolean moveToNextPage(
            int currentPage) {


        int nextPage =
                currentPage + 1;


        System.out.println();

        System.out.println(
                "Looking for page "
                + nextPage
        );


        /*
         * Find pagination links.
         */
        List<WebElement> paginationLinks =
                browser.findElements(
                        By.cssSelector(
                                "a[href*='/restaurant-jobs/page/'], "
                                + "a[href*='page_number']"
                        )
                );


        WebElement nextPageLink =
                null;


        /*
         * Look for the exact page number.
         */
        for (
                WebElement link :
                paginationLinks
        ) {

            String text =
                    link.getText().trim();


            if (
                    text.equals(
                            String.valueOf(
                                    nextPage
                            )
                    )
            ) {

                nextPageLink =
                        link;

                break;
            }
        }


        /*
         * If the page number isn't found,
         * try the site's next-page control.
         */
        if (nextPageLink == null) {

            for (
                    WebElement link :
                    paginationLinks
            ) {

                String text =
                        link.getText()
                                .trim()
                                .toLowerCase();


                String ariaLabel =
                        link.getAttribute(
                                "aria-label"
                        );


                if (
                        text.equals("next")
                        ||
                        text.contains("next")
                        ||
                        (
                                ariaLabel != null
                                &&
                                ariaLabel
                                        .toLowerCase()
                                        .contains(
                                                "next"
                                        )
                        )
                ) {

                    nextPageLink =
                            link;

                    break;
                }
            }
        }


        if (nextPageLink == null) {

            System.out.println(
                    "Next result page control was not found."
            );

            return false;
        }


        /*
         * Remember the first job link on the
         * current page.
         */
        String oldFirstJob =
                getFirstJobLink();


        System.out.println(
                "Next page control found."
        );


        /*
         * Click the pagination element instead
         * of manually constructing /page/2.
         */
        pageWait.until(
                ExpectedConditions
                        .elementToBeClickable(
                                nextPageLink
                        )
        );


        nextPageLink.click();


        System.out.println(
                "Clicked page "
                + nextPage
        );


        /*
         * Wait until the result page changes.
         */
        try {

            pageWait.until(
                    driver ->
                            !getFirstJobLink()
                                    .equals(
                                            oldFirstJob
                                    )
            );

        } catch (Exception error) {

            System.out.println(
                    "The job list did not change after clicking page "
                    + nextPage
            );

            return false;
        }


        /*
         * Give the website a moment to finish
         * updating the results.
         */
        try {

            Thread.sleep(1000);

        } catch (InterruptedException error) {

            Thread.currentThread().interrupt();
        }


        System.out.println(
                "Page "
                + nextPage
                + " loaded."
        );


        System.out.println(
                "Current URL: "
                + browser.getCurrentUrl()
        );


        /*
         * Most important check:
         * make sure the new page is still
         * showing Windsor results.
         */
        try {

            verifyWindsorResults();

        } catch (Exception error) {

            System.out.println();

            System.out.println(
                    "WARNING: Page "
                    + nextPage
                    + " does not appear to contain Windsor results."
            );

            System.out.println(
                    "The crawler will stop pagination."
            );

            return false;
        }


        return true;
    }


    // ----------------------------------------------------
    // GET FIRST JOB LINK
    // ----------------------------------------------------

    private String getFirstJobLink() {

        List<WebElement> links =
                browser.findElements(
                        By.cssSelector(
                                "a[href*='/job/']"
                        )
                );


        if (links.isEmpty()) {

            return "";
        }


        String firstLink =
                links.get(0)
                        .getAttribute(
                                "href"
                        );


        if (firstLink == null) {

            return "";
        }


        return firstLink;
    }


    // ----------------------------------------------------
    // EXTRACT JOB INFORMATION
    // ----------------------------------------------------

    private JobRecord extractJobDetails(
            String jobUrl) {


        browser.get(
                jobUrl
        );


        pageWait.until(
                ExpectedConditions
                        .presenceOfElementLocated(
                                By.tagName("h1")
                        )
        );


        String title =
                browser.findElement(
                        By.tagName("h1")
                )
                .getText()
                .trim();


        String pageText =
                browser.findElement(
                        By.tagName("body")
                )
                .getText()
                .trim();


        String location =
                extractBetween(
                        pageText,
                        "Location(s)",
                        "Apply Now"
                );


        String description =
                extractBetween(
                        pageText,
                        "The job",
                        "Your vibe and experience"
                );


        String requirements =
                extractBetween(
                        pageText,
                        "Your vibe and experience",
                        "About us"
                );


        String employmentType =
                determineEmploymentType(
                        title
                );


        String wage =
                extractWage(
                        pageText
                );


        return new JobRecord(
                title,
                cleanText(location),
                employmentType,
                wage,
                cleanText(requirements),
                cleanText(description),
                jobUrl
        );
    }


    // ----------------------------------------------------
    // EXTRACT WAGE
    // ----------------------------------------------------

    private String extractWage(
            String pageText) {


        String lowerText =
                pageText.toLowerCase();


        int wageIndex =
                lowerText.indexOf(
                        "starting hourly wage"
                );


        if (wageIndex == -1) {

            return "Not specified";
        }


        int endIndex =
                pageText.indexOf(
                        "\n",
                        wageIndex
                );


        if (endIndex == -1) {

            endIndex =
                    pageText.length();
        }


        return cleanText(
                pageText.substring(
                        wageIndex,
                        endIndex
                )
        );
    }


    // ----------------------------------------------------
    // EXTRACT TEXT BETWEEN MARKERS
    // ----------------------------------------------------

    private String extractBetween(
            String text,
            String startMarker,
            String endMarker) {


        int startIndex =
                text.indexOf(
                        startMarker
                );


        if (startIndex == -1) {

            return "Not found";
        }


        startIndex +=
                startMarker.length();


        int endIndex =
                text.indexOf(
                        endMarker,
                        startIndex
                );


        if (endIndex == -1) {

            return text.substring(
                    startIndex
            )
            .trim();
        }


        return text.substring(
                startIndex,
                endIndex
        )
        .trim();
    }


    // ----------------------------------------------------
    // DETERMINE EMPLOYMENT TYPE
    // ----------------------------------------------------

    private String determineEmploymentType(
            String title) {


        String lowerTitle =
                title.toLowerCase();


        if (
                lowerTitle.contains(
                        "part-time"
                )
        ) {

            return "Part-Time";
        }


        if (
                lowerTitle.contains(
                        "full-time"
                )
        ) {

            return "Full-Time";
        }


        return "Not specified";
    }


    // ----------------------------------------------------
    // CLEAN TEXT
    // ----------------------------------------------------

    private String cleanText(
            String text) {


        if (
                text == null
                ||
                text.trim().isEmpty()
        ) {

            return "Not found";
        }


        return text
                .replaceAll(
                        "\\s+",
                        " "
                )
                .trim();
    }


    // ----------------------------------------------------
    // CHECK WINDSOR-AREA LOCATION
    // ----------------------------------------------------

    private boolean isRelevantLocation(
            String location) {


        if (location == null) {

            return false;
        }


        String normalizedLocation =
                location.toLowerCase();


        return normalizedLocation.contains(
                    "windsor"
                )
                ||
                normalizedLocation.contains(
                    "essex"
                )
                ||
                normalizedLocation.contains(
                    "amherstburg"
                );
    }


    // ----------------------------------------------------
    // SAVE JOBS TO CSV
    // ----------------------------------------------------

    private void saveJobsToCsv(
            List<JobRecord> jobs) {


        String fileName =
                "mcdonalds_windsor_jobs.csv";


        File csvFile =
                new File(
                        fileName
                );


        try (
                BufferedWriter writer =
                        new BufferedWriter(
                                new FileWriter(
                                        csvFile
                                )
                        )
        ) {


            writer.write(
                    "Title,Location,Employment Type,Wage,"
                    + "Requirements,Description,URL"
            );


            writer.newLine();


            for (JobRecord job : jobs) {

                writer.write(
                        csvValue(
                                job.getTitle()
                        )
                        + ","
                        + csvValue(
                                job.getLocation()
                        )
                        + ","
                        + csvValue(
                                job.getEmploymentType()
                        )
                        + ","
                        + csvValue(
                                job.getWage()
                        )
                        + ","
                        + csvValue(
                                job.getRequirements()
                        )
                        + ","
                        + csvValue(
                                job.getDescription()
                        )
                        + ","
                        + csvValue(
                                job.getUrl()
                        )
                );


                writer.newLine();
            }


            System.out.println();

            System.out.println(
                    "----------------------------------------"
            );

            System.out.println(
                    "CSV FILE CREATED SUCCESSFULLY"
            );

            System.out.println(
                    "File: "
                    + csvFile.getName()
            );

            System.out.println(
                    "Full path: "
                    + csvFile.getAbsolutePath()
            );

            System.out.println(
                    "Jobs saved: "
                    + jobs.size()
            );

            System.out.println(
                    "----------------------------------------"
            );


        } catch (IOException error) {

            System.out.println(
                    "Could not save CSV file."
            );

            error.printStackTrace();
        }
    }


    // ----------------------------------------------------
    // PREPARE CSV VALUE
    // ----------------------------------------------------

    private String csvValue(
            String value) {


        if (value == null) {

            return "\"\"";
        }


        String cleanedValue =
                value.replace(
                        "\"",
                        "\"\""
                );


        return "\""
                + cleanedValue
                + "\"";
    }
}