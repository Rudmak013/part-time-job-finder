package com.jobfinder.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.jobfinder.dto.UserDtos.FeedbackRequest;
import com.jobfinder.model.ApplyFeedback;
import com.jobfinder.security.CurrentUser;
import com.jobfinder.service.ApplicationService;

import jakarta.validation.Valid;

/** "Did you apply?" feedback sent when the user returns from a company's careers site. APPLIED also updates the tracker. */
@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    private final ApplicationService applications;

    public FeedbackController(ApplicationService applications) {
        this.applications = applications;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApplyFeedback submit(@Valid @RequestBody FeedbackRequest req) {
        return applications.recordFeedback(CurrentUser.required().id(), req);
    }

    @GetMapping
    public List<ApplyFeedback> mine() {
        return applications.feedbackOf(CurrentUser.required().id());
    }
}
