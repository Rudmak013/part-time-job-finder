package com.jobfinder.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.jobfinder.dto.SearchDtos.CompletionItem;
import com.jobfinder.dto.SearchDtos.SpellResult;
import com.jobfinder.dto.SearchDtos.TopSearch;
import com.jobfinder.exception.ValidationException;
import com.jobfinder.model.SearchHistoryEntry;
import com.jobfinder.regex.RegexValidators;
import com.jobfinder.security.CurrentUser;
import com.jobfinder.service.SearchFrequencyService;
import com.jobfinder.service.SuggestionService;

/** Word completion, spell checking and search frequency (top searches, KMP lookup, personal history). */
@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final SuggestionService suggestions;
    private final SearchFrequencyService searchFrequency;

    public SearchController(SuggestionService suggestions, SearchFrequencyService searchFrequency) {
        this.suggestions = suggestions;
        this.searchFrequency = searchFrequency;
    }

    @GetMapping("/suggestions")
    public List<CompletionItem> suggestions(@RequestParam("q") String typed, @RequestParam(defaultValue = "8") int k) {
        return suggestions.complete(typed, k);
    }

    @GetMapping("/spellcheck")
    public List<SpellResult> spellcheck(@RequestParam("q") String text) {
        return suggestions.spellCheck(text);
    }

    @GetMapping("/top")
    public List<TopSearch> top(@RequestParam(defaultValue = "10") int limit) {
        return searchFrequency.top(Math.max(1, Math.min(limit, 100))).stream()
                .map(c -> new TopSearch(c.query(), c.frequency())).toList();
    }

    /** Past searches containing the text, found with KMP. */
    @GetMapping("/find")
    public List<TopSearch> find(@RequestParam("q") String text) {
        if (!RegexValidators.isValidSearchQuery(text)) {
            throw new ValidationException("Enter 1-100 letters, digits or simple punctuation", java.util.Map.of("q", "invalid"));
        }
        return searchFrequency.findContaining(text).stream().map(c -> new TopSearch(c.query(), c.frequency())).toList();
    }

    @GetMapping("/history")
    public List<SearchHistoryEntry> history() {
        return searchFrequency.historyOf(CurrentUser.required().id());
    }

    @DeleteMapping("/history")
    public ResponseEntity<Void> clearHistory() {
        searchFrequency.clearHistory(CurrentUser.required().id());
        return ResponseEntity.noContent().build();
    }
}
