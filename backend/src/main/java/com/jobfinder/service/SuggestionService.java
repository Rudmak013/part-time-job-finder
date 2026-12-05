package com.jobfinder.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.jobfinder.algorithms.completion.WordSuggestion;
import com.jobfinder.algorithms.spell.SuggestionMergeSort;
import com.jobfinder.dto.SearchDtos.CompletionItem;
import com.jobfinder.dto.SearchDtos.SpellResult;
import com.jobfinder.dto.SearchDtos.Suggestion;
import com.jobfinder.exception.ValidationException;
import com.jobfinder.regex.RegexValidators;
import com.jobfinder.text.TextNormalizer;

/** Word completion (Meet) and spell checking (Nilang) for the search box. */
@Service
public class SuggestionService {

    public static final int MAX_K = 20;

    private final JobIndexService indexService;

    public SuggestionService(JobIndexService indexService) {
        this.indexService = indexService;
    }

    /** Completes the last word of what the user has typed. */
    public List<CompletionItem> complete(String typed, int k) {
        if (typed == null || typed.isBlank()) {
            return List.of();
        }
        List<String> words = TextNormalizer.tokenizeAll(typed);
        if (words.isEmpty()) {
            return List.of();
        }
        String prefix = words.get(words.size() - 1);
        if (!RegexValidators.isValidPrefix(prefix)) {
            throw new ValidationException("Prefix must be 1-40 letters or digits", Map.of("prefix", "letters or digits only"));
        }
        int limit = k <= 0 ? 8 : Math.min(k, MAX_K);
        List<CompletionItem> items = new ArrayList<>();
        for (WordSuggestion s : indexService.current().completer.complete(prefix, limit + 10)) {
            // Postal-code pieces and store numbers ("1g3", "n9a") are not offered as completions
            if (!RegexValidators.isMixedLettersDigits(s.getWord()) && items.size() < limit) {
                items.add(new CompletionItem(s.getWord(), s.getFrequency()));
            }
        }
        return items;
    }

    public List<SpellResult> spellCheck(String text) {
        if (text == null || text.isBlank()) {
            throw new ValidationException("Enter a word to check", Map.of("q", "required"));
        }
        if (!RegexValidators.isValidSearchQuery(text)) {
            throw new ValidationException("Only letters, digits and simple punctuation are allowed", Map.of("q", "invalid characters"));
        }
        List<SpellResult> results = new ArrayList<>();
        var spell = indexService.current().spellChecker;
        for (String word : TextNormalizer.tokenizeAll(text)) {
            if (word.chars().allMatch(Character::isDigit)) {
                continue;
            }
            List<Suggestion> s = new ArrayList<>();
            boolean correct = spell.isCorrect(word);
            if (!correct) {
                for (SuggestionMergeSort.Suggestion sg : spell.suggest(word, 10)) {
                    if (RegexValidators.isLetterWord(sg.getWord())) {
                        s.add(new Suggestion(sg.getWord(), sg.getDistance()));
                    }
                }
            }
            results.add(new SpellResult(word, correct, s));
        }
        return results;
    }
}
