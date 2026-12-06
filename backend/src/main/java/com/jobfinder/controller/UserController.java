package com.jobfinder.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.jobfinder.dto.UserDtos.AuthResponse;
import com.jobfinder.dto.UserDtos.ChangePasswordRequest;
import com.jobfinder.dto.UserDtos.UpdateProfileRequest;
import com.jobfinder.dto.UserDtos.UserView;
import com.jobfinder.model.Preferences;
import com.jobfinder.model.User;
import com.jobfinder.security.CurrentUser;
import com.jobfinder.service.AuthService;
import com.jobfinder.service.RecommendationService;
import com.jobfinder.service.RecommendationService.Recommendation;

/** The logged-in user's profile, job preferences and recommendations. */
@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final AuthService auth;
    private final RecommendationService recommendations;

    public UserController(AuthService auth, RecommendationService recommendations) {
        this.auth = auth;
        this.recommendations = recommendations;
    }

    @GetMapping
    public UserView me() {
        return UserView.of(auth.get(CurrentUser.required().id()));
    }

    /** Change name, email or phone; the response carries a new token. */
    @PutMapping
    public AuthResponse updateProfile(@RequestBody UpdateProfileRequest req) {
        return auth.updateProfile(CurrentUser.required().id(), req);
    }

    @PutMapping("/password")
    public AuthResponse changePassword(@RequestBody ChangePasswordRequest req) {
        return auth.changePassword(CurrentUser.required().id(), req);
    }

    @PutMapping("/preferences")
    public UserView updatePreferences(@RequestBody Preferences prefs) {
        return UserView.of(auth.updatePreferences(CurrentUser.required().id(), prefs));
    }

    @GetMapping("/recommendations")
    public List<Recommendation> recommendations(@RequestParam(defaultValue = "10") int k) {
        User u = auth.get(CurrentUser.required().id());
        return recommendations.recommend(u.getId(), u.getPreferences(), Math.max(1, Math.min(k, 50)));
    }
}
