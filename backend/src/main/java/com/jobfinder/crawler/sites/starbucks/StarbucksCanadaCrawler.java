package com.jobfinder.crawler.sites.starbucks;

// Origin: Rudra Patel, Assignment 1 (StarbucksCanadaCrawler.java). The start URL, card selector,
// cookie handling, custom explicit waits, "Next jobs" pagination, Canada filter, HashSet duplicate
// check and role counts (TreeMap) are unchanged. Final-project changes: implements JobCrawler,
// collects the jobs in a list instead of a PrintWriter, and starts Chrome through WebDriverFactory.

import java.util.ArrayList;
import com.jobfinder.crawler.CrawledJob;
import com.jobfinder.crawler.JobCrawler;
import com.jobfinder.crawler.WebDriverFactory;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class StarbucksCanadaCrawler implements JobCrawler {

    private static final String CARD = "div[data-test-id='job-listing']";
    private static final int MAX_PAGES = 25;        // safety limit so the loop can never run forever
    private static final int PAUSE_BETWEEN_PAGES = 1000;   // politeness delay, not a loading wait

    // No keyword in this address, so the search returns every job near Windsor
    private static final String START_URL =
        "https://apply.starbucks.com/careers?domain=starbucks.com&location=Windsor%2C+Ontario%2C+CA";

    private int savedTotal = 0;     // Canadian jobs written to the CSV
    private int skippedTotal = 0;   // jobs outside Canada

    // Counts how many jobs belong to each role
    private final Map<String, Integer> roleCounts = new TreeMap<>();

    private String lastPageText = "";

    // Task 3: handle the cookie pop-up by clicking "Agree" if it appears.
    // A TimeoutException here is not an error: it just means no banner was shown.
    private static void acceptCookies(WebDriver driver) {
        try {
            WebDriverWait shortWait = new WebDriverWait(driver, Duration.ofSeconds(8));
            WebElement agree = shortWait.until(
                ExpectedConditions.elementToBeClickable(By.id("truste-consent-button")));
            agree.click();
            System.out.println("Cookie banner accepted.");
        } catch (TimeoutException e) {
            System.out.println("No cookie banner appeared, continuing.");
        }
    }

    // Task 3: wait until the job list is actually usable.
    // Cards can exist in the page before their text has been filled in, so this
    // waits until the first card has all four of its lines instead of pausing
    // for a fixed number of seconds.
    private static void waitForCardsReady(WebDriver driver, WebDriverWait wait) {
        wait.until(new ExpectedCondition<Boolean>() {
            public Boolean apply(WebDriver d) {
                try {
                    List<WebElement> cards = d.findElements(By.cssSelector(CARD));
                    if (cards.isEmpty()) {
                        return false;
                    }
                    String text = cards.get(0).getText();
                    return text.split("\n").length >= 4;
                } catch (StaleElementReferenceException e) {
                    // The list was being redrawn as we looked at it, so try again
                    return false;
                }
            }
        });
    }

    // Returns the link of the first job card ("" if none yet).
    // Used to detect when the list has changed to the next page.
    private static String firstCardLink(WebDriver driver) {
        try {
            List<WebElement> cards = driver.findElements(By.cssSelector(CARD));
            if (cards.isEmpty()) {
                return "";
            }
            return cards.get(0).findElement(By.tagName("a")).getAttribute("href");
        } catch (StaleElementReferenceException e) {
            return "";
        }
    }

    // Read every job card on the current page, keeping only the Canadian ones
    private void readCurrentPage(WebDriver driver, List<CrawledJob> out,
                                 Set<String> seenUrls, int page) {
        List<WebElement> cards = driver.findElements(By.cssSelector(CARD));
        int keptHere = 0;

        for (WebElement card : cards) {
            try {
                // The card text has one field per line
                String[] lines = card.getText().split("\n");
                if (lines.length < 4) {
                    System.out.println("  Skipping a card with missing fields.");
                    continue;
                }
                String url = card.findElement(By.tagName("a")).getAttribute("href");

                // A HashSet remembers every link already saved, so no job is saved twice
                if (!seenUrls.add(url)) {
                    continue;
                }

                String title = lines[0].trim();
                String address = lines[1].trim();
                String role = lines[2].trim();      // the job function, e.g. Barista
                String posted = lines[3].trim();

                // The country is the last part of the address
                String country = address.substring(address.lastIndexOf(",") + 1).trim();

                // Keep Canadian jobs only
                if (!country.equalsIgnoreCase("Canada")) {
                    skippedTotal++;
                    continue;
                }

                // Final project: role becomes the category; Starbucks cards do not show the job type
                out.add(new CrawledJob("Starbucks", title, role, null, address, posted, null, url));

                savedTotal++;
                keptHere++;
                roleCounts.merge(role, 1, Integer::sum);
            } catch (Exception e) {
                System.out.println("  Could not read one card: " + e.getMessage());
            }
        }
        System.out.println("Page " + page + ": " + cards.size()
            + " cards, " + keptHere + " kept (Canada)");
    }

    @Override
    public List<CrawledJob> crawl() throws Exception {
        savedTotal = 0;
        skippedTotal = 0;
        roleCounts.clear();
        List<CrawledJob> out = new ArrayList<>();
        WebDriver driver = WebDriverFactory.chrome();
        try {
            driver.manage().window().maximize();
            driver.get(START_URL);
            acceptCookies(driver);
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(20));
            // Task 3: wait for the first page of results instead of a fixed pause
            waitForCardsReady(driver, wait);
            Set<String> seenUrls = new HashSet<>();
            int page = 1;
            while (page <= MAX_PAGES) {
                readCurrentPage(driver, out, seenUrls, page);
                // Look for the "Next jobs" button
                WebElement next;
                try {
                    next = driver.findElement(By.cssSelector("button[aria-label='Next jobs']"));
                } catch (NoSuchElementException e) {
                    System.out.println("No Next button found, stopping.");
                    break;
                }
                // On the last page the button is disabled
                if ("true".equals(next.getAttribute("aria-disabled"))) {
                    System.out.println("Last page reached.");
                    break;
                }
                // Remember the first job now, so we can tell when the list changes
                final String oldFirst = firstCardLink(driver);
                ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].scrollIntoView({block:'center'});", next);
                next.click();
                // Task 3: custom wait until the first job on the page is a different one
                try {
                    wait.until(new ExpectedCondition<Boolean>() {
                        public Boolean apply(WebDriver d) {
                            String now = firstCardLink(d);
                            return !now.isEmpty() && !now.equals(oldFirst);
                        }
                    });
                    // and then until that new page's text has finished loading
                    waitForCardsReady(driver, wait);
                } catch (TimeoutException e) {
                    System.out.println("The page did not change after clicking Next, stopping.");
                    break;
                }
                // A deliberate delay so the site is not hit too quickly.
                // This is politeness, not a wait for the page to load.
                Thread.sleep(PAUSE_BETWEEN_PAGES);
                page++;
            }
            System.out.println();
            System.out.println("Canadian jobs saved: " + savedTotal);
            System.out.println("Jobs outside Canada skipped: " + skippedTotal);
            System.out.println("Roles found in Canada:");
            for (Map.Entry<String, Integer> e : roleCounts.entrySet()) {
                System.out.println("  " + e.getKey() + ": " + e.getValue());
            }
            return out;
        } finally {
            try {
                lastPageText = driver.getPageSource();
            } catch (Exception ignored) {
                // browser already closed
            }
            driver.quit();
        }
    }

    /** Jobs per role from the last crawl (Rudra's A1 role count). */
    public Map<String, Integer> getRoleCounts() {
        return roleCounts;
    }

    @Override
    public String portal() {
        return "Starbucks";
    }

    @Override
    public String author() {
        return "Rudra Patel";
    }

    @Override
    public String startUrl() {
        return START_URL;
    }

    @Override
    public String lastPageText() {
        return lastPageText;
    }
}