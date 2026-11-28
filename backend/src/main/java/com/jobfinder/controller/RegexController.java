package com.jobfinder.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jobfinder.exception.ValidationException;
import com.jobfinder.regex.PatternFinder;
import com.jobfinder.regex.RegexValidators;
import com.jobfinder.regex.TextExtractor;

/** Data validation and pattern finding with regular expressions (Assignment 4 work, used live). */
@RestController
@RequestMapping("/api/regex")
public class RegexController {

    private static final int MAX_TEXT = 20_000;

    public record ValidateRequest(String type, String value) {
    }

    public record TextRequest(String text) {
    }

    @PostMapping("/validate")
    public Map<String, Object> validate(@RequestBody ValidateRequest req) {
        if (req.type() == null || req.type().isBlank()) {
            throw new ValidationException("type is required", Map.of("type",
                    "one of email, password, name, phone, url, postal, date, search, prefix"));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("type", req.type());
        out.put("value", "password".equalsIgnoreCase(req.type()) ? "(hidden)" : req.value());
        try {
            out.put("valid", RegexValidators.validate(req.type(), req.value()));
        } catch (IllegalArgumentException e) {
            throw new ValidationException(e.getMessage(), Map.of("type", "unknown type"));
        }
        if ("password".equalsIgnoreCase(req.type())) {
            out.put("problems", RegexValidators.passwordProblems(req.value()));
        }
        if ("date".equalsIgnoreCase(req.type()) && req.value() != null) {
            out.put("realCalendarDate", TextExtractor.isRealCalendarDate(req.value().trim()));
        }
        return out;
    }

    @PostMapping("/extract")
    public Map<String, Object> extract(@RequestBody TextRequest req) {
        String text = req.text();
        if (text == null || text.isBlank()) {
            throw new ValidationException("text is required", Map.of("text", "required"));
        }
        if (text.length() > MAX_TEXT) {
            throw new ValidationException("text is too long", Map.of("text", "at most " + MAX_TEXT + " characters"));
        }
        Map<String, Object> out = new LinkedHashMap<>(PatternFinder.findAll(text));
        out.put("emails", TextExtractor.findEmails(text));
        out.put("phoneNumbers", TextExtractor.findPhoneNumbers(text));
        out.put("urls", TextExtractor.findUrls(text));
        out.put("dates", TextExtractor.findDates(text));
        out.put("prices", TextExtractor.findPrices(text));
        return out;
    }
}
