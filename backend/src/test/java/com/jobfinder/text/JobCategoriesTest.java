package com.jobfinder.text;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.jobfinder.model.JobPosting;
import com.jobfinder.parser.JobFactory;

class JobCategoriesTest {

    @Test
    void titlesFromTheRecrawlGetARealCategory() {
        assertEquals("Sales Associate", JobCategories.fromTitle("Sales Associate (Hard Goods - General) - Brockville"));
        assertEquals("Cashier & Front End", JobCategories.fromTitle("Cashier - Owen Sound"));
        assertEquals("Automotive", JobCategories.fromTitle("Senior Automotive Parts Advisor - Scarborough"));
        assertEquals("Maintenance & Technical", JobCategories.fromTitle("Service Shop Technician (Advanced - Ski) - Barrie"));
        assertEquals("Warehouse & Stocking", JobCategories.fromTitle("Order Fulfillment Associate - Cambridge"));
        assertEquals("Driver & Logistics", JobCategories.fromTitle("Driver - Timmins"));
        assertEquals("Management & Supervisory", JobCategories.fromTitle("Shift Leader - Fort Frances"));
        assertEquals("Management & Supervisory", JobCategories.fromTitle("Restaurant Manager"));
        assertEquals("Food Service & Crew", JobCategories.fromTitle("Night Shift Team Member"));
        assertEquals("Food Service & Crew", JobCategories.fromTitle("Baker"));
        assertEquals("Not specified", JobCategories.fromTitle("Something Else"));
    }

    @Test
    void siteCategoryIsKeptAndMissingOneIsFilled() {
        JobPosting given = JobFactory.build("Starbucks", "barista - Store# 1", "Barista", "", "Windsor, ON", "", "", "https://x/1", "csv");
        assertEquals("Barista", given.getCategory());
        JobPosting missing = JobFactory.build("Canadian Tire", "Cashier - Barrie", "Not specified", "Part Time", "Barrie, ON", "", "", "https://x/2", "csv");
        assertEquals("Cashier & Front End", missing.getCategory());
    }
}
