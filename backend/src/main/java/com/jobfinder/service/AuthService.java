package com.jobfinder.service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.jobfinder.dto.UserDtos.AuthResponse;
import com.jobfinder.dto.UserDtos.LoginRequest;
import com.jobfinder.dto.UserDtos.RegisterRequest;
import com.jobfinder.dto.UserDtos.UserView;
import com.jobfinder.exception.ConflictException;
import com.jobfinder.exception.NotFoundException;
import com.jobfinder.exception.UnauthorizedException;
import com.jobfinder.exception.ValidationException;
import com.jobfinder.model.Preferences;
import com.jobfinder.model.Role;
import com.jobfinder.model.User;
import com.jobfinder.regex.RegexValidators;
import com.jobfinder.repository.UserRepository;
import com.jobfinder.security.JwtService;
import com.jobfinder.security.LoginAttemptLimiter;
import com.jobfinder.exception.TooManyAttemptsException;

/** Registration (regex-validated), login (BCrypt + JWT) and preferences. */
@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final Set<String> adminEmails;
    private final LoginAttemptLimiter limiter;
    private final EmailDomainChecker emailDomains;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt,
                       @Value("${app.admin-emails:}") String adminEmails, LoginAttemptLimiter limiter,
                       EmailDomainChecker emailDomains) {
        this.limiter = limiter;
        this.emailDomains = emailDomains;
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.adminEmails = Set.of(adminEmails.toLowerCase(Locale.ROOT).split("\\s*,\\s*"));
    }

    static final String NON_STANDARD_EMAIL =
            "use a standard email address ending in .com, .ca, .org, .net, .edu or a similar common domain";

    public AuthResponse register(RegisterRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (!RegexValidators.isValidName(req.name())) {
            errors.put("name", "2-60 letters; spaces, apostrophes, hyphens and periods allowed");
        }
        boolean adminEmail = req.email() != null && adminEmails.contains(req.email().trim().toLowerCase(Locale.ROOT));
        if (!RegexValidators.isEmailFormat(req.email())) {
            errors.put("email", "enter a valid email address, e.g. name@gmail.com");
        } else if (!adminEmail && !RegexValidators.hasStandardDomain(req.email())) {
            errors.put("email", NON_STANDARD_EMAIL);
        } else if (!adminEmail) {
            EmailDomainChecker.Check c = emailDomains.check(req.email().trim());
            if (c.result() == EmailDomainChecker.Result.TYPO) {
                errors.put("email", "did you mean " + c.suggestion() + "?");
            } else if (c.result() == EmailDomainChecker.Result.NO_MAIL_SERVER) {
                errors.put("email", "the domain of this address does not exist or cannot receive email");
            }
        }
        List<String> pw = RegexValidators.passwordProblems(req.password());
        if (!pw.isEmpty()) {
            errors.put("password", "password needs " + String.join(", ", pw));
        }
        if (req.confirmPassword() != null && !req.confirmPassword().equals(req.password())) {
            errors.put("confirmPassword", "the two passwords do not match");
        }
        if (req.phone() != null && !req.phone().isBlank() && !RegexValidators.isValidPhone(req.phone())) {
            errors.put("phone", "use a 10-digit North American number, e.g. 519-253-3000");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException("Please fix the highlighted fields", errors);
        }
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User u = new User();
        u.setName(req.name().trim());
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(req.password()));
        u.setPhone(req.phone() == null || req.phone().isBlank() ? null : req.phone().trim());
        u.setRole(adminEmails.contains(email) ? Role.ADMIN : Role.USER);
        u.setCreatedAt(Instant.now());
        try {
            u = users.save(u);
        } catch (DuplicateKeyException race) {
            throw new ConflictException("An account with this email already exists");
        }
        return new AuthResponse(jwt.issue(u), jwt.lifetimeSeconds(), UserView.of(u));
    }

    public AuthResponse login(LoginRequest req) {
        String email = req.email() == null ? "" : req.email().trim().toLowerCase(Locale.ROOT);
        long wait = limiter.secondsUntilAllowed(email);
        if (wait > 0) {
            throw new TooManyAttemptsException(wait);
        }
        // Only standard addresses can sign in (admin accounts from ADMIN_EMAILS are exempt).
        // Decided from the address alone, so it says nothing about whether an account exists.
        if (!adminEmails.contains(email) && !RegexValidators.isValidEmail(email)) {
            throw new ValidationException("Please use a standard email address", Map.of("email", NON_STANDARD_EMAIL));
        }
        User u = users.findByEmail(email).orElse(null);
        // Same message for unknown email and wrong password, so accounts cannot be discovered
        if (u == null || !encoder.matches(req.password(), u.getPasswordHash())) {
            limiter.recordFailure(email);
            throw new UnauthorizedException("Email or password is incorrect");
        }
        limiter.recordSuccess(email);
        // An email added to ADMIN_EMAILS after the account was made becomes admin at its next login
        if (u.getRole() != Role.ADMIN && adminEmails.contains(email)) {
            u.setRole(Role.ADMIN);
            u = users.save(u);
        }
        return new AuthResponse(jwt.issue(u), jwt.lifetimeSeconds(), UserView.of(u));
    }

    public User get(String userId) {
        return users.findById(userId).orElseThrow(() -> new NotFoundException("User account no longer exists"));
    }

    public User updatePreferences(String userId, Preferences prefs) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (prefs.getMinHourlyWage() != null && (prefs.getMinHourlyWage() < 0 || prefs.getMinHourlyWage() > 200)) {
            errors.put("minHourlyWage", "must be between 0 and 200");
        }
        if (prefs.getCity() != null && !prefs.getCity().isBlank()
                && !RegexValidators.NAME.matcher(prefs.getCity().trim()).matches()) {
            errors.put("city", "a city name: 2-60 letters, spaces, apostrophes, hyphens or periods");
        }
        if (prefs.getKeywords().size() > 20) {
            errors.put("keywords", "at most 20 keywords");
        }
        for (String kw : prefs.getKeywords()) {
            if (!RegexValidators.isValidSearchQuery(kw)) {
                errors.put("keywords", "keyword '" + kw + "' has characters that are not allowed");
            }
        }
        if (!errors.isEmpty()) {
            throw new ValidationException("Please fix the preferences", errors);
        }
        prefs.setKeywords(prefs.getKeywords().stream().map(String::trim).filter(s -> !s.isEmpty()).distinct().toList());
        User u = get(userId);
        u.setPreferences(prefs);
        return users.save(u);
    }
}
