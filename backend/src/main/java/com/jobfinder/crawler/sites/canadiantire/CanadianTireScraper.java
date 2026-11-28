package com.jobfinder.crawler.sites.canadiantire;

// Origin: Mahima Ahmed Priotee, Assignment 1 (CanadianTireScraper.java). Her locators, Ontario
// part-time filtering, pagination, cookie handling, detail-page parsing and URL cleaning are
// unchanged. Final-project changes: implements JobCrawler (crawl() replaces main's CSV writing),
// uses WebDriverFactory, and reads the brand (SportChek, Mark's, PartSource...) from the title.

import java.util.ArrayList;
import com.jobfinder.crawler.CrawledJob;
import com.jobfinder.crawler.JobCrawler;
import com.jobfinder.crawler.WebDriverFactory;
import java.io.BufferedWriter;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class CanadianTireScraper implements JobCrawler {

    private String lastPageText = "";

    private static final String HOME_URL = "https://canadiantirecareers.com/";
    private static final String WEBSITE_HOST = "canadiantirecareers.com";
    private static final String PROVINCE = "Ontario";
    private static final String PART_TIME = "Part Time";

    private static final By SEARCH_JOBS_LINK = By.cssSelector("a[href='/search-jobs']");
    private static final By JOB_LINKS = By.cssSelector("a[href*='/job/']");
    private static final By NEXT_PAGE_BUTTON = By.xpath("//nav//button[@aria-label='Go to next page']");

    /** Final project: same steps as her main(), but returns the jobs instead of writing a CSV. */
    @Override
    public List<CrawledJob> crawl() throws Exception {
        WebDriver driver = null;
        List<CrawledJob> out = new ArrayList<>();
        try {
            System.out.println("Starting Canadian Tire Careers scraper...");
            driver = WebDriverFactory.chrome();
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(15));
            openWebsite(driver, wait);
            System.out.println("Searching all part-time jobs in Ontario...");
            searchJobs(driver, wait);
            Map<String, JobRecord> jobSummaries = collectJobLinks(driver, wait);
            System.out.println("Number of Ontario part-time job links found: " + jobSummaries.size());
            int jobNumber = 1;
            for (JobRecord summary : jobSummaries.values()) {
                System.out.println("Scraping job " + jobNumber + " of " + jobSummaries.size() + "...");
                JobRecord job = scrapeJobPage(driver, wait, summary);
                out.add(new CrawledJob(brandOf(job.title, job.description), job.title, null, job.jobType, job.location,
                        null, "N/A".equals(job.description) ? null : job.description, job.jobUrl));
                jobNumber++;
            }
            return out;
        } finally {
            // Always release Chrome, including when a page or selector fails.
            if (driver != null) {
                try {
                    lastPageText = driver.getPageSource();
                } catch (Exception ignored) {
                    // browser already closed
                }
                driver.quit();
            }
        }
    }

    /** The careers site lists several Canadian Tire Corporation brands; the dataset keeps the brand. */
    static String brandOf(String title, String description) {
        String text = ((title == null ? "" : title) + " " + (description == null ? "" : description)).toLowerCase();
        if (text.contains("sport chek") || text.contains("sportchek")) return "SportChek (Canadian Tire)";
        if (text.contains("mark's") || text.contains("marks ") || text.contains("mark\u2019s")) return "Mark's (Canadian Tire)";
        if (text.contains("partsource")) return "PartSource (Canadian Tire)";
        if (text.contains("pro hockey life")) return "Pro Hockey Life (Canadian Tire)";
        if (text.contains("party city")) return "Party City (Canadian Tire)";
        return "Canadian Tire";
    }

    @Override
    public String portal() {
        return "Canadian Tire";
    }

    @Override
    public String author() {
        return "Mahima Ahmed Priotee";
    }

    @Override
    public String startUrl() {
        return HOME_URL;
    }

    @Override
    public String lastPageText() {
        return lastPageText;
    }

    /** Resolves output beside the Maven project, independent of the launch working directory. */
    private static Path resolveCsvPath() throws IOException, URISyntaxException {
        Path classLocation = Path.of(
                CanadianTireScraper.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path projectDirectory = findProjectDirectory(classLocation);
        if (projectDirectory == null) {
            projectDirectory = findProjectDirectory(Path.of(System.getProperty("user.dir")));
        }
        if (projectDirectory == null) {
            throw new IOException("Could not locate the project directory containing pom.xml.");
        }

        return projectDirectory.resolve("output").resolve("canadian_tire_jobs.csv").toAbsolutePath().normalize();
    }

    private static Path findProjectDirectory(Path startingPath) {
        Path directory = Files.isDirectory(startingPath) ? startingPath : startingPath.getParent();
        while (directory != null) {
            if (Files.isRegularFile(directory.resolve("pom.xml"))) {
                return directory;
            }
            directory = directory.getParent();
        }
        return null;
    }

    /** Opens the home page and waits until its Search Jobs link is ready. */
    private static void openWebsite(WebDriver driver, WebDriverWait wait) {
        System.out.println("Opening website...");
        driver.get(HOME_URL);
        dismissCookieNotice(driver);
        wait.until(ExpectedConditions.elementToBeClickable(SEARCH_JOBS_LINK));
    }

    /** Opens Search Jobs without a keyword so the listing includes every job type and title. */
    private static void searchJobs(WebDriver driver, WebDriverWait wait) {
        System.out.println("Opening Search Jobs page...");
        WebElement searchJobsLink = wait.until(ExpectedConditions.visibilityOfElementLocated(SEARCH_JOBS_LINK));
        searchJobsLink.sendKeys(Keys.ENTER);
        wait.until(ExpectedConditions.presenceOfElementLocated(JOB_LINKS));
        System.out.println("All job listings loaded.");
    }

    /** Collects all unique Ontario part-time cards across every available result page. */
    private static Map<String, JobRecord> collectJobLinks(WebDriver driver, WebDriverWait wait) {
        Map<String, JobRecord> uniqueJobs = new LinkedHashMap<>();

        while (true) {
            wait.until(ExpectedConditions.presenceOfAllElementsLocatedBy(JOB_LINKS));
            addCurrentPageJobs(driver, uniqueJobs);

            if (!openNextResultsPage(driver, wait)) {
                break;
            }
        }

        return uniqueJobs;
    }

    /** Reads the title, location, employment type, and link from each matching result card. */
    private static void addCurrentPageJobs(WebDriver driver, Map<String, JobRecord> uniqueJobs) {
        int cardCount = driver.findElements(JOB_LINKS).size();
        for (int cardIndex = 0; cardIndex < cardCount; cardIndex++) {
            for (int attempt = 1; attempt <= 3; attempt++) {
                try {
                    JobRecord summary = readJobCard(driver, cardIndex);
                    if (summary != null) {
                        uniqueJobs.putIfAbsent(summary.jobUrl, summary);
                    }
                    break;
                } catch (StaleElementReferenceException rerendering) {
                    if (attempt == 3) {
                        System.err.println("Skipping a result card after repeated page updates.");
                    }
                } catch (Exception exception) {
                    System.err.println("Skipping a result card with incomplete information: "
                            + exception.getMessage());
                    break;
                }
            }
        }
    }

    /** Reacquires a result card by position so a React rerender does not leave it stale. */
    private static JobRecord readJobCard(WebDriver driver, int cardIndex) {
        List<WebElement> currentCards = driver.findElements(JOB_LINKS);
        if (cardIndex >= currentCards.size()) {
            return null;
        }

        WebElement card = currentCards.get(cardIndex);
        String title = card.findElement(By.cssSelector("h5")).getText().trim();
        List<String> cardParagraphs = card.findElements(By.cssSelector("p")).stream()
                .map(element -> element.getText().trim())
                .filter(text -> !text.isEmpty())
                .toList();
        int provinceIndex = cardParagraphs.indexOf(PROVINCE);
        if (provinceIndex < 1) {
            return null;
        }

        String city = cardParagraphs.get(provinceIndex - 1);
        String jobType = provinceIndex > 1 ? cardParagraphs.get(provinceIndex - 2) : "N/A";
        if (!jobType.replace("-", " ").equalsIgnoreCase(PART_TIME)) {
            return null;
        }

        String cleanJobUrl = removeQueryAndValidateJobUrl(card.getAttribute("href"));
        if (cleanJobUrl == null) {
            return null;
        }

        return new JobRecord(title, city + ", " + PROVINCE, jobType, "N/A", cleanJobUrl);
    }

    /** Opens the next result page until the site's next-page control is disabled. */
    private static boolean openNextResultsPage(WebDriver driver, WebDriverWait wait) {
        List<WebElement> buttons = driver.findElements(NEXT_PAGE_BUTTON);
        for (WebElement button : buttons) {
            if (button.isDisplayed()) {
                if (!button.isEnabled()) {
                    return false;
                }

                WebElement previousFirstLink = driver.findElement(JOB_LINKS);
                button.click();
                wait.until(ExpectedConditions.stalenessOf(previousFirstLink));
                wait.until(ExpectedConditions.visibilityOfElementLocated(JOB_LINKS));
                return true;
            }
        }
        return false;
    }

    /** Visits one clean job URL and extracts detail-page fields without stopping the whole run on failure. */
    private static JobRecord scrapeJobPage(WebDriver driver, WebDriverWait wait, JobRecord summary) {
        try {
            driver.get(summary.jobUrl);
            WebElement titleHeading = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("h6")));
            dismissCookieNotice(driver);

            String title = titleHeading.getText().trim();
            String description = extractJobDescription(driver);
            return new JobRecord(title, summary.location, summary.jobType, description, summary.jobUrl);
        } catch (Exception exception) {
            System.err.println("Could not scrape " + summary.jobUrl + ": " + exception.getMessage());
            return new JobRecord(summary.title, summary.location, summary.jobType, "N/A", summary.jobUrl);
        }
    }

    /** Dismisses the cookie notice only if the observed notice is actually displayed. */
    private static void dismissCookieNotice(WebDriver driver) {
        By acceptButton = By.xpath("//button[normalize-space()='I Understand']");
        for (WebElement button : driver.findElements(acceptButton)) {
            if (button.isDisplayed() && button.isEnabled()) {
                button.click();
                System.out.println("Dismissed the displayed cookie notice.");
                return;
            }
        }
    }

    /** Reads the text beneath the page's observed Job Description heading. */
    private static String extractJobDescription(WebDriver driver) {
        By pageBody = By.tagName("body");
        WebDriverWait descriptionWait = new WebDriverWait(driver, Duration.ofSeconds(5));
        try {
            descriptionWait.until(ExpectedConditions.textToBePresentInElementLocated(pageBody, "Job Description"));
        } catch (TimeoutException missingDescription) {
            return "N/A";
        }

        String pageText = driver.findElement(pageBody).getText();
        int descriptionStart = pageText.indexOf("Job Description") + "Job Description".length();
        int descriptionEnd = pageText.indexOf("Key Responsibilities", descriptionStart);
        if (descriptionEnd < 0) {
            descriptionEnd = pageText.indexOf("Required Skills and Knowledge", descriptionStart);
        }
        if (descriptionEnd < 0) {
            descriptionEnd = pageText.length();
        }

        String description = pageText.substring(descriptionStart, descriptionEnd).trim();
        return description.isEmpty() ? "N/A" : description;
    }

    /** Removes search parameters from a job link and rejects links outside the verified site job paths. */
    private static String removeQueryAndValidateJobUrl(String rawUrl) {
        try {
            URI jobUri = URI.create(rawUrl);
            if (!WEBSITE_HOST.equalsIgnoreCase(jobUri.getHost())
                    || jobUri.getPath() == null
                    || !jobUri.getPath().startsWith("/job/")) {
                return null;
            }

            // The current robots.txt disallows job URLs with query strings; the clean route was verified live.
            return new URI("https", WEBSITE_HOST, jobUri.getPath(), null, null).toString();
        } catch (Exception exception) {
            System.err.println("Skipping an invalid job URL: " + rawUrl);
            return null;
        }
    }

    /** Creates a fresh CSV and writes its header before scraping begins. */
    private static BufferedWriter openCsvWriter(Path csvPath) throws IOException {
        Files.createDirectories(csvPath.getParent());
        BufferedWriter writer = Files.newBufferedWriter(
                csvPath,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE);
        writer.write("Job Title,Location,Job Type,Description,Job URL");
        writer.newLine();
        writer.flush();
        return writer;
    }

    /** Writes one job row, quoting and escaping every CSV value. */
    private static void writeCsvRecord(BufferedWriter writer, JobRecord job) throws IOException {
        writer.write(csvEscape(job.title) + ","
                + csvEscape(job.location) + ","
                + csvEscape(job.jobType) + ","
                + csvEscape(job.description) + ","
                + csvEscape(job.jobUrl));
        writer.newLine();
    }

    /** Quotes a CSV cell and doubles embedded quotation marks. */
    private static String csvEscape(String value) {
        String safeValue = value == null || value.isBlank() ? "N/A" : value;
        return "\"" + safeValue.replace("\"", "\"\"") + "\"";
    }

    /** Holds the fields found on a result card and, later, its job-detail page. */
    private static class JobRecord {
        private final String title;
        private final String location;
        private final String jobType;
        private final String description;
        private final String jobUrl;

        private JobRecord(String title, String location, String jobType, String description, String jobUrl) {
            this.title = title;
            this.location = location;
            this.jobType = jobType;
            this.description = description;
            this.jobUrl = jobUrl;
        }
    }
}