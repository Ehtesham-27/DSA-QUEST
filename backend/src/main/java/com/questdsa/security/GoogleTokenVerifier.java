package com.questdsa.security;

public interface GoogleTokenVerifier {
    GoogleUserInfo verifyToken(String idToken);
}
