package com.questdsa.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

@Component
public class AuthCookieManager {

    private final String cookieName;
    private final boolean httpOnly;
    private final boolean secure;
    private final String sameSite;
    private final String cookiePath;
    private final long maxAgeSeconds;

    public AuthCookieManager(
            @Value("${app.security.cookie.name:questdsa_refresh_token}") String cookieName,
            @Value("${app.security.cookie.http-only:true}") boolean httpOnly,
            @Value("${app.security.cookie.secure:false}") boolean secure,
            @Value("${app.security.cookie.same-site:Lax}") String sameSite,
            @Value("${app.security.cookie.path:/api/auth}") String cookiePath,
            @Value("${app.security.cookie.max-age-seconds:604800}") long maxAgeSeconds) {
        this.cookieName = cookieName;
        this.httpOnly = httpOnly;
        this.sameSite = sameSite != null ? sameSite : "Lax";
        // Modern browsers require Secure=true whenever SameSite=None is used
        this.secure = "None".equalsIgnoreCase(this.sameSite) || secure;
        this.cookiePath = cookiePath;
        this.maxAgeSeconds = maxAgeSeconds;
    }

    /**
     * Attaches an HttpOnly, Secure, SameSite refresh token cookie to the response.
     */
    public void attachRefreshTokenCookie(HttpServletResponse response, String rawRefreshToken) {
        ResponseCookie cookie = ResponseCookie.from(cookieName, rawRefreshToken)
                .httpOnly(httpOnly)
                .secure(secure)
                .sameSite(sameSite)
                .path(cookiePath)
                .maxAge(Duration.ofSeconds(maxAgeSeconds))
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    /**
     * Clears the refresh token cookie by setting Max-Age to 0.
     */
    public void clearRefreshTokenCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(cookieName, "")
                .httpOnly(httpOnly)
                .secure(secure)
                .sameSite(sameSite)
                .path(cookiePath)
                .maxAge(0)
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    /**
     * Extracts the raw refresh token value from request cookies.
     */
    public Optional<String> extractRefreshTokenFromCookies(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return Optional.empty();
        }
        return Arrays.stream(request.getCookies())
                .filter(cookie -> cookieName.equals(cookie.getName()))
                .map(Cookie::getValue)
                .filter(val -> val != null && !val.trim().isEmpty())
                .findFirst();
    }

    public String getCookieName() {
        return cookieName;
    }

    public boolean isSecure() {
        return secure;
    }

    public String getSameSite() {
        return sameSite;
    }
}
