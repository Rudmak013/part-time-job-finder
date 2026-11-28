package com.jobfinder.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.jobfinder.dto.UserDtos.SavedJobView;
import com.jobfinder.security.CurrentUser;
import com.jobfinder.service.SavedJobService;

/** Saved jobs (bookmarks). Each user sees only their own list. */
@RestController
@RequestMapping("/api/saved-jobs")
public class SavedJobController {

    private final SavedJobService saved;

    public SavedJobController(SavedJobService saved) {
        this.saved = saved;
    }

    @GetMapping
    public List<SavedJobView> list() {
        return saved.list(CurrentUser.required().id());
    }

    @PostMapping("/{jobId}")
    @ResponseStatus(HttpStatus.CREATED)
    public SavedJobView save(@PathVariable String jobId) {
        return saved.save(CurrentUser.required().id(), jobId);
    }

    @DeleteMapping("/{jobId}")
    public ResponseEntity<Void> unsave(@PathVariable String jobId) {
        saved.unsave(CurrentUser.required().id(), jobId);
        return ResponseEntity.noContent().build();
    }
}
