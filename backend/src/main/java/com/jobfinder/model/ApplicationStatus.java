package com.jobfinder.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * States of a job application and the transitions allowed between them (a small finite-state machine).
 *
 *   INTERESTED -> APPLIED | WITHDRAWN
 *   APPLIED    -> INTERVIEW | REJECTED | OFFER | WITHDRAWN
 *   INTERVIEW  -> OFFER | REJECTED | WITHDRAWN
 *   OFFER      -> ACCEPTED | DECLINED
 *   REJECTED, WITHDRAWN, ACCEPTED, DECLINED are final.
 */
public enum ApplicationStatus {
    INTERESTED, APPLIED, INTERVIEW, OFFER, REJECTED, WITHDRAWN, ACCEPTED, DECLINED;

    public Set<ApplicationStatus> next() {
        return switch (this) {
            case INTERESTED -> EnumSet.of(APPLIED, WITHDRAWN);
            case APPLIED -> EnumSet.of(INTERVIEW, REJECTED, OFFER, WITHDRAWN);
            case INTERVIEW -> EnumSet.of(OFFER, REJECTED, WITHDRAWN);
            case OFFER -> EnumSet.of(ACCEPTED, DECLINED);
            default -> EnumSet.noneOf(ApplicationStatus.class);
        };
    }

    public boolean canMoveTo(ApplicationStatus target) {
        return next().contains(target);
    }

    public boolean isFinal() {
        return next().isEmpty();
    }
}
