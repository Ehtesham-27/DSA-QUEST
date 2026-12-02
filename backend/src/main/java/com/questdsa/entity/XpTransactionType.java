package com.questdsa.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum XpTransactionType {
    QUESTION("question"),
    DAILY_BONUS("daily-bonus"),
    STREAK_BONUS("streak-bonus"),
    MILESTONE("milestone"),
    ACHIEVEMENT("achievement"),
    BATTLE("battle");

    private final String value;

    XpTransactionType(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static XpTransactionType fromValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String normalized = value.trim().toLowerCase();
        for (XpTransactionType type : values()) {
            if (type.value.equalsIgnoreCase(normalized) || type.name().equalsIgnoreCase(normalized)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown XP transaction type: " + value);
    }
}
