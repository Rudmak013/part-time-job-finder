package com.jobfinder.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.jobfinder.dto.UserDtos.CreateApplicationRequest;
import com.jobfinder.dto.UserDtos.UpdateApplicationRequest;
import com.jobfinder.model.ApplicationStatus;
import com.jobfinder.model.JobApplication;
import com.jobfinder.security.CurrentUser;
import com.jobfinder.service.ApplicationService;

import jakarta.validation.Valid;

/** Application tracker. Another user's application answers 404, so ids cannot be probed. */
@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applications;

    public ApplicationController(ApplicationService applications) {
        this.applications = applications;
    }

    @GetMapping
    public List<JobApplication> list() {
        return applications.list(CurrentUser.required().id());
    }

    /** The allowed next states of each status, so the UI only offers valid moves. */
    @GetMapping("/transitions")
    public Map<ApplicationStatus, List<ApplicationStatus>> transitions() {
        Map<ApplicationStatus, List<ApplicationStatus>> map = new java.util.EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus s : ApplicationStatus.values()) {
            map.put(s, List.copyOf(s.next()));
        }
        return map;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobApplication create(@Valid @RequestBody CreateApplicationRequest req) {
        return applications.create(CurrentUser.required().id(), req);
    }

    @GetMapping("/{id}")
    public JobApplication get(@PathVariable String id) {
        return applications.get(CurrentUser.required().id(), id);
    }

    @PatchMapping("/{id}")
    public JobApplication update(@PathVariable String id, @Valid @RequestBody UpdateApplicationRequest req) {
        return applications.update(CurrentUser.required().id(), id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        applications.delete(CurrentUser.required().id(), id);
        return ResponseEntity.noContent().build();
    }
}
