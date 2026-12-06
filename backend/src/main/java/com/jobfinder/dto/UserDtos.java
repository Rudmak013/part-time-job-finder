package com.jobfinder.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.jobfinder.model.ApplicationStatus;
import com.jobfinder.model.ApplyFeedback;
import com.jobfinder.model.Preferences;
import com.jobfinder.model.User;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request and response shapes for accounts, saved jobs, applications and feedback. */
public final class UserDtos {

    private UserDtos() {
    }

    // Field rules are checked with regular expressions in AuthService; @NotBlank gives a quick first check
    public record RegisterRequest(@NotBlank(message = "name is required") String name,
                                  @NotBlank(message = "email is required") String email,
                                  @NotBlank(message = "password is required") String password,
                                  String confirmPassword,
                                  String phone) {
    }

    public record LoginRequest(@NotBlank(message = "email is required") String email,
                               @NotBlank(message = "password is required") String password) {
    }

    public record UserView(String id, String name, String email, String phone, String role, Preferences preferences,
                           Instant createdAt) {
        public static UserView of(User u) {
            return new UserView(u.getId(), u.getName(), u.getEmail(), u.getPhone(), u.getRole().name(), u.getPreferences(),
                    u.getCreatedAt());
        }
    }

    public record AuthResponse(String token, long expiresInSeconds, UserView user) {
    }

    /** Profile page: currentPassword is needed only when the email changes. */
    public record UpdateProfileRequest(String name, String email, String phone, String currentPassword) {
    }

    public record ChangePasswordRequest(String currentPassword, String newPassword, String confirmPassword) {
    }

    public record SavedJobView(String jobId, Instant savedAt, JobSummary job) {
    }

    public record CreateApplicationRequest(@NotBlank(message = "jobId is required") String jobId,
                                           ApplicationStatus status,
                                           @Size(max = 2000, message = "notes can be at most 2000 characters") String notes) {
    }

    public record UpdateApplicationRequest(ApplicationStatus status,
                                           @Size(max = 2000, message = "notes can be at most 2000 characters") String notes) {
    }

    public record FeedbackRequest(@NotBlank(message = "jobId is required") String jobId,
                                  @NotNull(message = "response is required (APPLIED, NOT_YET or UNABLE_TO_APPLY)") ApplyFeedback.Response response,
                                  LocalDate applicationDate,
                                  @Size(max = 2000, message = "notes can be at most 2000 characters") String notes) {
    }

    public record ApplyInfo(String jobId, String title, String company, String location, String applyUrl, String notice,
                            List<String> feedbackOptions) {
    }
}
