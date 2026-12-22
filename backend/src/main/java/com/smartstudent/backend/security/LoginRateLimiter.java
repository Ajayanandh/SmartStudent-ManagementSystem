package com.smartstudent.backend.security;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LoginRateLimiter {

    private static final int MAX_ATTEMPTS = 5;
    private static final long WINDOW_SECONDS = 300; // 5 minutes

    private static final class AttemptState {
        int count;
        Instant windowStart;

        AttemptState(int count, Instant windowStart) {
            this.count = count;
            this.windowStart = windowStart;
        }
    }

    private final Map<String, AttemptState> attempts = new ConcurrentHashMap<>();

    public boolean isBlocked(String key) {
        AttemptState state = attempts.get(key);
        if (state == null) {
            return false;
        }
        if (Instant.now().isAfter(state.windowStart.plusSeconds(WINDOW_SECONDS))) {
            attempts.remove(key);
            return false;
        }
        return state.count >= MAX_ATTEMPTS;
    }

    public void recordFailure(String key) {
        Instant now = Instant.now();
        attempts.compute(key, (_k, existing) -> {
            if (existing == null || now.isAfter(existing.windowStart.plusSeconds(WINDOW_SECONDS))) {
                return new AttemptState(1, now);
            }
            existing.count += 1;
            return existing;
        });
    }

    public void reset(String key) {
        attempts.remove(key);
    }
}
