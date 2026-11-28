package com.jobfinder.crawler;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;

/**
 * Starts the browser for the Selenium crawlers. Selenium Manager finds or downloads the
 * matching driver, so no driver path is hard-coded. Set CRAWLER_HEADLESS=true to run without a window.
 */
public final class WebDriverFactory {

    private WebDriverFactory() {
    }

    public static boolean headless() {
        return Boolean.parseBoolean(System.getenv().getOrDefault("CRAWLER_HEADLESS", "false"));
    }

    public static WebDriver chrome(ChromeOptions options) {
        ChromeOptions o = options == null ? new ChromeOptions() : options;
        if (headless()) {
            o.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage");
        }
        // Optional: CHROME_BINARY points at a Chrome/Chromium that is not in the default place
        String binary = System.getenv("CHROME_BINARY");
        if (binary != null && !binary.isBlank()) {
            o.setBinary(binary);
        }
        return new ChromeDriver(o);
    }

    public static WebDriver chrome() {
        return chrome(new ChromeOptions());
    }

    public static WebDriver firefox() {
        FirefoxOptions o = new FirefoxOptions();
        if (headless()) {
            o.addArguments("-headless");
        }
        return new FirefoxDriver(o);
    }
}
