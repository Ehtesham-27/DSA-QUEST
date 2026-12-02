package com.questdsa.dto;

import java.util.Set;

public class UserResponse {

    private Long id;
    private String username;
    private String email;
    private String fullName;
    private String avatar;
    private boolean onboardingComplete;
    private Set<String> roles;
    private UserSettingsDto settings;
    private java.time.Instant createdAt;

    public UserResponse() {}

    public UserResponse(Long id, String username, String email, String fullName, String avatar,
                        boolean onboardingComplete, Set<String> roles, UserSettingsDto settings) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.fullName = fullName;
        this.avatar = avatar;
        this.onboardingComplete = onboardingComplete;
        this.roles = roles;
        this.settings = settings;
    }

    public UserResponse(Long id, String username, String email, String fullName, String avatar,
                        boolean onboardingComplete, Set<String> roles, UserSettingsDto settings,
                        java.time.Instant createdAt) {
        this(id, username, email, fullName, avatar, onboardingComplete, roles, settings);
        this.createdAt = createdAt;
    }

    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }

    public boolean isOnboardingComplete() { return onboardingComplete; }
    public void setOnboardingComplete(boolean onboardingComplete) { this.onboardingComplete = onboardingComplete; }

    public Set<String> getRoles() { return roles; }
    public void setRoles(Set<String> roles) { this.roles = roles; }

    public UserSettingsDto getSettings() { return settings; }
    public void setSettings(UserSettingsDto settings) { this.settings = settings; }
}
