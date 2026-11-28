package com.jobfinder;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/** Part-Time Job Finder, COMP 8547 Group 1. Starts the REST API on port 8080. */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class JobFinderApplication {

    public static void main(String[] args) {
        SpringApplication.run(JobFinderApplication.class, args);
    }
}
