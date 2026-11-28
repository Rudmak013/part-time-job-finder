package com.jobfinder.model;

import java.util.ArrayList;
import java.util.List;

/** A user's job preferences, used by the recommendation system. */
public class Preferences {

    private String city;                              // e.g. Windsor
    private List<String> jobTypes = new ArrayList<>(); // e.g. Part-time
    private List<String> categories = new ArrayList<>();
    private List<String> companies = new ArrayList<>();
    private List<String> keywords = new ArrayList<>(); // skills / roles, e.g. cashier, barista
    private Double minHourlyWage;                      // only usable for postings that state a wage

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public List<String> getJobTypes() { return jobTypes; }
    public void setJobTypes(List<String> jobTypes) { this.jobTypes = jobTypes == null ? new ArrayList<>() : jobTypes; }
    public List<String> getCategories() { return categories; }
    public void setCategories(List<String> categories) { this.categories = categories == null ? new ArrayList<>() : categories; }
    public List<String> getCompanies() { return companies; }
    public void setCompanies(List<String> companies) { this.companies = companies == null ? new ArrayList<>() : companies; }
    public List<String> getKeywords() { return keywords; }
    public void setKeywords(List<String> keywords) { this.keywords = keywords == null ? new ArrayList<>() : keywords; }
    public Double getMinHourlyWage() { return minHourlyWage; }
    public void setMinHourlyWage(Double minHourlyWage) { this.minHourlyWage = minHourlyWage; }

    public boolean isEmpty() {
        return (city == null || city.isBlank()) && jobTypes.isEmpty() && categories.isEmpty()
                && companies.isEmpty() && keywords.isEmpty() && minHourlyWage == null;
    }
}
