package com.questdsa.controller;

import com.questdsa.dto.ApiResponse;
import com.questdsa.entity.User;
import com.questdsa.entity.UserSettings;
import com.questdsa.exception.ResourceNotFoundException;
import com.questdsa.repository.UserRepository;
import com.questdsa.repository.UserSettingsRepository;
import com.questdsa.security.CustomUserDetails;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserRepository userRepository;
    private final UserSettingsRepository userSettingsRepository;

    public UserController(UserRepository userRepository, UserSettingsRepository userSettingsRepository) {
        this.userRepository = userRepository;
        this.userSettingsRepository = userSettingsRepository;
    }

    @GetMapping("/profile")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Map<String, Object>>> getProfile(@AuthenticationPrincipal UserDetails userDetails) {
        User user = resolveUser(userDetails);
        UserSettings settings = getOrCreateSettings(user);

        Map<String, Object> profile = Map.of(
                "id", user.getId(),
                "fullName", user.getFullName(),
                "username", user.getUsername(),
                "email", user.getEmail(),
                "avatar", user.getAvatar(),
                "dailyGoal", settings.getDailyGoal(),
                "timezone", settings.getTimezone(),
                "createdAt", user.getCreatedAt().toString()
        );

        return ResponseEntity.ok(ApiResponse.success("User profile fetched successfully", profile));
    }

    @PutMapping("/profile")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateProfile(
            @RequestBody Map<String, Object> updates,
            @AuthenticationPrincipal UserDetails userDetails) {
        User user = resolveUser(userDetails);
        UserSettings settings = getOrCreateSettings(user);

        if (updates.containsKey("fullName") && updates.get("fullName") != null) {
            String name = updates.get("fullName").toString().trim();
            if (!name.isBlank()) user.setFullName(name);
        }
        if (updates.containsKey("avatar") && updates.get("avatar") != null) {
            String avatar = updates.get("avatar").toString().trim();
            if (!avatar.isBlank()) user.setAvatar(avatar);
        }
        if (updates.containsKey("dailyGoal") && updates.get("dailyGoal") != null) {
            int goal = ((Number) updates.get("dailyGoal")).intValue();
            if (Set.of(4, 6, 8).contains(goal)) {
                settings.setDailyGoal(goal);
            }
        }
        if (updates.containsKey("timezone") && updates.get("timezone") != null) {
            String tz = updates.get("timezone").toString().trim();
            if (!tz.isBlank()) settings.setTimezone(tz);
        }

        userRepository.save(user);
        userSettingsRepository.save(settings);

        Map<String, Object> profile = Map.of(
                "id", user.getId(),
                "fullName", user.getFullName(),
                "username", user.getUsername(),
                "email", user.getEmail(),
                "avatar", user.getAvatar(),
                "dailyGoal", settings.getDailyGoal(),
                "timezone", settings.getTimezone(),
                "createdAt", user.getCreatedAt().toString()
        );

        return ResponseEntity.ok(ApiResponse.success("User profile updated successfully", profile));
    }

    @GetMapping("/settings")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSettings(@AuthenticationPrincipal UserDetails userDetails) {
        User user = resolveUser(userDetails);
        UserSettings settings = getOrCreateSettings(user);

        Map<String, Object> response = new java.util.HashMap<>();
        response.put("userId", user.getId());
        response.put("theme", settings.getTheme() != null ? settings.getTheme().name() : "light");
        response.put("soundEffects", settings.isSoundEffects());
        response.put("reducedMotion", settings.isReducedMotion());
        response.put("notifications", settings.isNotifications());
        response.put("dailyGoal", settings.getDailyGoal());
        response.put("timezone", settings.getTimezone());
        response.put("challengeStartDate", settings.getChallengeStartDate() != null ? settings.getChallengeStartDate().toString() : null);
        response.put("onboardingComplete", user.isOnboardingComplete());

        return ResponseEntity.ok(ApiResponse.success("User settings fetched successfully", response));
    }

    @PutMapping("/settings")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateSettings(
            @RequestBody Map<String, Object> updates,
            @AuthenticationPrincipal UserDetails userDetails) {
        User user = resolveUser(userDetails);
        UserSettings settings = getOrCreateSettings(user);

        if (updates.containsKey("theme") && updates.get("theme") != null) {
            try {
                settings.setTheme(UserSettings.Theme.valueOf(updates.get("theme").toString().trim().toLowerCase()));
            } catch (Exception ignored) {}
        }
        if (updates.containsKey("soundEffects") && updates.get("soundEffects") != null) {
            settings.setSoundEffects(Boolean.parseBoolean(updates.get("soundEffects").toString()));
        }
        if (updates.containsKey("reducedMotion") && updates.get("reducedMotion") != null) {
            settings.setReducedMotion(Boolean.parseBoolean(updates.get("reducedMotion").toString()));
        }
        if (updates.containsKey("notifications") && updates.get("notifications") != null) {
            settings.setNotifications(Boolean.parseBoolean(updates.get("notifications").toString()));
        }
        if (updates.containsKey("dailyGoal") && updates.get("dailyGoal") != null) {
            int goal = ((Number) updates.get("dailyGoal")).intValue();
            if (Set.of(4, 6, 8).contains(goal)) {
                settings.setDailyGoal(goal);
            }
        }
        if (updates.containsKey("timezone") && updates.get("timezone") != null) {
            String tz = updates.get("timezone").toString().trim();
            if (!tz.isBlank()) settings.setTimezone(tz);
        }
        if (updates.containsKey("challengeStartDate") && updates.get("challengeStartDate") != null) {
            try {
                settings.setChallengeStartDate(LocalDate.parse(updates.get("challengeStartDate").toString()));
            } catch (Exception ignored) {}
        }
        if (updates.containsKey("onboardingComplete") && updates.get("onboardingComplete") != null) {
            user.setOnboardingComplete(Boolean.parseBoolean(updates.get("onboardingComplete").toString()));
            userRepository.save(user);
        }

        userSettingsRepository.save(settings);

        Map<String, Object> response = new java.util.HashMap<>();
        response.put("userId", user.getId());
        response.put("theme", settings.getTheme() != null ? settings.getTheme().name() : "light");
        response.put("soundEffects", settings.isSoundEffects());
        response.put("reducedMotion", settings.isReducedMotion());
        response.put("notifications", settings.isNotifications());
        response.put("dailyGoal", settings.getDailyGoal());
        response.put("timezone", settings.getTimezone());
        response.put("challengeStartDate", settings.getChallengeStartDate() != null ? settings.getChallengeStartDate().toString() : null);
        response.put("onboardingComplete", user.isOnboardingComplete());

        return ResponseEntity.ok(ApiResponse.success("User settings updated successfully", response));
    }

    private User resolveUser(UserDetails userDetails) {
        if (userDetails instanceof CustomUserDetails cud) {
            return userRepository.findById(cud.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + cud.getId()));
        }
        return userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with username: " + userDetails.getUsername()));
    }

    private UserSettings getOrCreateSettings(User user) {
        return userSettingsRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    UserSettings s = new UserSettings(user);
                    s.setDailyGoal(6);
                    return userSettingsRepository.save(s);
                });
    }
}
