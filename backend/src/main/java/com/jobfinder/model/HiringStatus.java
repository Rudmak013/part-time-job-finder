package com.jobfinder.model;

/** Result of checking a career portal for vacancies. */
public enum HiringStatus {
    ACTIVE_LISTINGS,   // the portal was checked and relevant jobs were found
    NO_LISTINGS,       // the portal was checked successfully and showed no relevant jobs
    BLOCKED,           // the site refused automated access (403, captcha, bot check); not bypassed
    ERROR,             // network error, timeout or changed page structure
    UNKNOWN            // not checked live (only data from the imported CSV)
}
