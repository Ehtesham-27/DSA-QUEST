package com.questdsa.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum ProgressStatus {
    NOT_STARTED("Not Started", "NOT_STARTED"),
    IN_PROGRESS("In Progress", "IN_PROGRESS"),
    DONE("Done", "DONE");

    private final String dbValue;
    private final String apiValue;

    ProgressStatus(String dbValue, String apiValue) {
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

    public static ProgressStatus fromDbValue(String dbValue) {
        if (dbValue == null || dbValue.trim().isEmpty()) {
            return NOT_STARTED;
        }
        for (ProgressStatus s : values()) {
            if (s.dbValue.equalsIgnoreCase(dbValue) || s.apiValue.equalsIgnoreCase(dbValue) || s.name().equalsIgnoreCase(dbValue)) {
                return s;
            }
        }
        return NOT_STARTED;
    }

    @JsonCreator
    public static ProgressStatus fromApiValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return NOT_STARTED;
        }
        String normalized = value.trim().toUpperCase().replace(" ", "_");
        for (ProgressStatus s : values()) {
            if (s.name().equals(normalized) || s.apiValue.equals(normalized) || s.dbValue.equalsIgnoreCase(value.trim())) {
                return s;
            }
        }
        throw new IllegalArgumentException("Unknown status: '" + value + "'. Allowed values: NOT_STARTED, IN_PROGRESS, DONE");
    }
}
