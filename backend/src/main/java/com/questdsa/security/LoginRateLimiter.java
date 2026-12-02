package com.questdsa.security;

import com.questdsa.exception.RateLimitExceededException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LoginRateLimiter {

    private static final Logger log = LoggerFactory.getLogger(LoginRateLimiter.class);

    private final int maxAttempts;
    private final long windowMillis;
    private final long lockoutMillis;

    private final ConcurrentHashMap<String, AttemptTracker> attemptsMap = new ConcurrentHashMap<>();

    public LoginRateLimiter(
            @Value("${app.security.rate-limit.max-attempts:5}") int maxAttempts,
            @Value("${app.security.rate-limit.window-seconds:900}") long windowSeconds,
            @Value("${app.security.rate-limit.lockout-seconds:900}") long lockoutSeconds) {
        this.maxAttempts = maxAttempts;
        this.windowMillis = windowSeconds * 1000L;
        this.lockoutMillis = lockoutSeconds * 1000L;
    }

    public void checkAllowed(String key) {
        if (key == null) return;
        long now = System.currentTimeMillis();

        AttemptTracker tracker = attemptsMap.get(key);
        if (tracker != null) {
            if (tracker.lockedUntil > now) {
                long remainingSeconds = (tracker.lockedUntil - now) / 1000L;
                long minutes = Math.max(1, (remainingSeconds + 59) / 60);
                log.warn("Rate limit check rejected for key [{}]: locked out for {} more minutes", key, minutes);
                throw new RateLimitExceededException(
                    "Too many failed login attempts. Account temporarily locked for " + minutes + " minute" + (minutes > 1 ? "s." : ".")
                );
            }
        }
    }

    public void recordFailure(String key) {
        if (key == null) return;
        long now = System.currentTimeMillis();

        attemptsMap.compute(key, (k, tracker) -> {
            if (tracker == null || (now - tracker.firstAttemptTime > windowMillis)) {
                return new AttemptTracker(1, now, 0L);
            } else {
                int newCount = tracker.count + 1;
                long lockedUntil = 0L;
                if (newCount >= maxAttempts) {
                    lockedUntil = now + lockoutMillis;
                    log.warn("Rate limit lockout triggered for key [{}]: {} failed attempts", key, newCount);
                }
                return new AttemptTracker(newCount, tracker.firstAttemptTime, lockedUntil);
            }
        });

        // Periodic cleanup
        if (attemptsMap.size() > 5000) {
            cleanupExpired(now);
        }
    }

    public void recordSuccess(String key) {
        if (key != null) {
            attemptsMap.remove(key);
        }
    }

    public void reset() {
        attemptsMap.clear();
    }

    public String resolveClientKey(HttpServletRequest request, String identifier) {
        String clientIp = null;
        if (request != null) {
            String xff = request.getHeader("X-Forwarded-For");
            if (xff != null && !xff.isBlank()) {
                clientIp = xff.split(",")[0].trim();
            } else {
                clientIp = request.getRemoteAddr();
            }
        }
        String idPart = (identifier != null && !identifier.isBlank()) ? identifier.trim().toLowerCase() : "anon";
        return (clientIp != null ? clientIp : "127.0.0.1") + ":" + idPart;
    }

    private void cleanupExpired(long now) {
        attemptsMap.entrySet().removeIf(entry -> {
            AttemptTracker t = entry.getValue();
            return (t.lockedUntil == 0L && now - t.firstAttemptTime > windowMillis)
                || (t.lockedUntil > 0L && now > t.lockedUntil);
        });
    }

    private static class AttemptTracker {
        final int count;
        final long firstAttemptTime;
        final long lockedUntil;

        AttemptTracker(int count, long firstAttemptTime, long lockedUntil) {
            this.count = count;
            this.firstAttemptTime = firstAttemptTime;
            this.lockedUntil = lockedUntil;
        }
    }
}
