package com.questdsa.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum RevisionStatus {
    TO_REVISE("To Revise", "To Revise"),
    SCHEDULED("Scheduled", "Scheduled"),
    COMPLETED("Completed", "Completed");

    private final String dbValue;
    private final String apiValue;

    RevisionStatus(String dbValue, String apiValue) {
        this.dbValue = dbValue;
        this.apiValue = apiValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    @JsonValue
    public String getApiValue() {
        return apiValue;
    }

    public static RevisionStatus fromDbValue(String dbValue) {
        if (dbValue == null || dbValue.trim().isEmpty()) {
            return TO_REVISE;
        }
        for (RevisionStatus s : values()) {
            if (s.dbValue.equalsIgnoreCase(dbValue) || s.apiValue.equalsIgnoreCase(dbValue) || s.name().equalsIgnoreCase(dbValue)) {
                return s;
            }
        }
        return TO_REVISE;
    }

    @JsonCreator
    public static RevisionStatus fromApiValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return TO_REVISE;
        }
        String normalized = value.trim().toUpperCase().replace(" ", "_").replace("-", "_");
        for (RevisionStatus s : values()) {
            if (s.name().equals(normalized) || s.apiValue.equalsIgnoreCase(value.trim()) || s.dbValue.equalsIgnoreCase(value.trim())) {
                return s;
            }
        }
        return TO_REVISE;
    }
}
