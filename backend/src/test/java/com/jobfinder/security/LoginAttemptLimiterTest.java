package com.jobfinder.security;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class LoginAttemptLimiterTest {

    /** A clock the test can move forward. */
    static final class MovableClock extends Clock {
        Instant now = Instant.parse("2026-11-28T12:00:00Z");
        public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(java.time.ZoneId z) { return this; }
        public Instant instant() { return now; }
    }

    @Test
    void blocksAfterFiveFailuresAndReleasesAfterWindow() {
        MovableClock clock = new MovableClock();
        LoginAttemptLimiter limiter = new LoginAttemptLimiter(clock);
        for (int i = 0; i < 4; i++) {
            limiter.recordFailure("a@b.ca");
        }
        assertEquals(0, limiter.secondsUntilAllowed("a@b.ca"));
        limiter.recordFailure("a@b.ca");
        assertTrue(limiter.secondsUntilAllowed("a@b.ca") > 0);
        assertEquals(0, limiter.secondsUntilAllowed("other@b.ca"), "other accounts are not affected");
        clock.now = clock.now.plus(Duration.ofMinutes(16));
        assertEquals(0, limiter.secondsUntilAllowed("a@b.ca"));
    }

    @Test
    void successClearsFailures() {
        LoginAttemptLimiter limiter = new LoginAttemptLimiter(new MovableClock());
        for (int i = 0; i < 4; i++) {
            limiter.recordFailure("a@b.ca");
        }
        limiter.recordSuccess("a@b.ca");
        limiter.recordFailure("a@b.ca");
        assertEquals(0, limiter.secondsUntilAllowed("a@b.ca"));
    }
}
