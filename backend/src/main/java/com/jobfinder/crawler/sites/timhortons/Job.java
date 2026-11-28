package com.jobfinder.crawler.sites.timhortons;

// Origin: Meetkumar Gajjar, Assignment 1 (Job.java), unchanged.

// Simple data holder for one job listing
public class Job {

    private String jobTitle;
    private String jobType;
    private String location;
    private String jobUrl;

    // Create a job with all fields
    public Job(String jobTitle, String jobType, String location, String jobUrl) {
        this.jobTitle = jobTitle;
        this.jobType  = jobType;
        this.location = location;
        this.jobUrl   = jobUrl;
    }

    // Simple accessors
    public String getJobTitle() { return jobTitle; }
    public String getJobType()  { return jobType;  }
    public String getLocation() { return location; }
    public String getJobUrl()   { return jobUrl;   }

    // Simple mutators
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
    public void setJobType(String jobType)   { this.jobType  = jobType;  }
    public void setLocation(String location) { this.location = location; }
    public void setJobUrl(String jobUrl)     { this.jobUrl   = jobUrl;   }

    // Short readable summary for logs/debug
    @Override
    public String toString() {
        return String.format(
            "Job{title='%s', type='%s', location='%s', url='%s'}",
            jobTitle, jobType, location, jobUrl);
    }
}
