package com.jobfinder.crawler;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

import org.springframework.stereotype.Component;

import com.jobfinder.crawler.sites.canadiantire.CanadianTireScraper;
import com.jobfinder.crawler.sites.mcdonalds.McDonaldsCrawler;
import com.jobfinder.crawler.sites.starbucks.StarbucksCanadaCrawler;
import com.jobfinder.crawler.sites.timhortons.TimHortonsJobScraper;
import com.jobfinder.crawler.sites.walmart.FirstSelenium;

/** The five group crawlers, one per member, looked up by portal name. A new instance is made per run. */
@Component
public class CrawlerRegistry {

    private final Map<String, Supplier<JobCrawler>> crawlers = new LinkedHashMap<>();

    public CrawlerRegistry() {
        register(FirstSelenium::new);            // Darshan  - Walmart Canada
        register(TimHortonsJobScraper::new);     // Meet     - Tim Hortons
        register(McDonaldsCrawler::new);         // Nilang   - McDonald's Canada
        register(StarbucksCanadaCrawler::new);   // Rudra    - Starbucks
        register(CanadianTireScraper::new);      // Mahima   - Canadian Tire
    }

    private void register(Supplier<JobCrawler> supplier) {
        crawlers.put(key(supplier.get().portal()), supplier);
    }

    static String key(String portal) {
        return portal.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
    }

    public JobCrawler create(String portal) {
        Supplier<JobCrawler> s = crawlers.get(key(portal));
        return s == null ? null : s.get();
    }

    public List<JobCrawler> all() {
        return crawlers.values().stream().map(Supplier::get).toList();
    }
}
