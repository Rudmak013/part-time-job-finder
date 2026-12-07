package com.jobfinder.text;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Gives a job a category from its title when the career site did not give one.
 * The re-crawled Canadian Tire and Tim Hortons rows came without a category, so the Category
 * filter showed only "Not specified" for them. The rules use the same category names as the
 * rest of the dataset and are checked in order (first match wins), so "Restaurant Manager"
 * is Management before the food words are checked. O(r) regex checks per title, r = number of rules.
 */
public final class JobCategories {

    public static final String NOT_SPECIFIED = "Not specified";

    private record Rule(String category, Pattern pattern) {
    }

    private static Rule rule(String category, String regex) {
        return new Rule(category, Pattern.compile("\\b(" + regex + ")\\b", Pattern.CASE_INSENSITIVE));
    }

    private static final List<Rule> RULES = List.of(
            rule("Management & Supervisory", "manager|supervisor|shift leader|team leader|team lead|department lead"),
            rule("Automotive", "automotive|parts advisor|tire technician|lube|mechanic"),
            rule("Maintenance & Technical", "technician|maintenance|repair"),
            rule("Driver & Logistics", "driver|delivery|logistics"),
            rule("Warehouse & Stocking", "order fulfillment|fulfillment|warehouse|stock|stocker|receiver|merchandiser"),
            rule("Cashier & Front End", "cashier|front end"),
            rule("Sales Associate", "sales associate|sales"),
            rule("Food Service & Crew", "team member|team members|crew|baker|barista|cook|kitchen|food"));

    private JobCategories() {
    }

    /** The category for a job title, or "Not specified" when no rule matches. */
    public static String fromTitle(String title) {
        if (title == null || title.isBlank()) {
            return NOT_SPECIFIED;
        }
        String t = title.toLowerCase(Locale.ROOT);
        for (Rule r : RULES) {
            if (r.pattern().matcher(t).find()) {
                return r.category();
            }
        }
        return NOT_SPECIFIED;
    }

    public static boolean isMissing(String category) {
        return category == null || category.isBlank() || category.trim().equalsIgnoreCase(NOT_SPECIFIED);
    }
}
