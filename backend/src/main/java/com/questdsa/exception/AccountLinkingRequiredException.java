package com.questdsa.exception;

public class AccountLinkingRequiredException extends RuntimeException {
    private final String email;

    public AccountLinkingRequiredException(String email, String message) {
        super(message);
        this.email = email;
    }

    public String getEmail() {
        return email;
    }
}
