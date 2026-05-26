package com.nexora.ai.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Brute-force and account lockout protection.
 * Tracks failed login attempts per IP and per email.
 * Locks out after MAX_ATTEMPTS failures within WINDOW_SECONDS.
 */
@Service
@Slf4j
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS = 5;
    private static final long WINDOW_SECONDS = 15 * 60; // 15 minutes
    private static final long LOCKOUT_SECONDS = 30 * 60; // 30 minutes

    // Key: IP or email → attempt record
    private final Map<String, AttemptRecord> attempts = new ConcurrentHashMap<>();

    public void loginSucceeded(String key) {
        attempts.remove(key);
        log.debug("Login succeeded, clearing attempt record for: {}", key);
    }

    public void loginFailed(String key) {
        AttemptRecord record = attempts.computeIfAbsent(key, k -> new AttemptRecord());
        long now = Instant.now().getEpochSecond();

        // Reset window if outside the tracking window
        if (now - record.windowStart > WINDOW_SECONDS) {
            record.count = 0;
            record.windowStart = now;
        }

        record.count++;
        record.lastFailTime = now;

        if (record.count >= MAX_ATTEMPTS) {
            record.lockedUntil = now + LOCKOUT_SECONDS;
            log.warn("Account/IP locked out after {} failed attempts: {}", record.count, key);
        } else {
            log.warn("Failed login attempt {}/{} for: {}", record.count, MAX_ATTEMPTS, key);
        }
    }

    public boolean isBlocked(String key) {
        AttemptRecord record = attempts.get(key);
        if (record == null) return false;

        long now = Instant.now().getEpochSecond();

        // Clear expired lockout
        if (record.lockedUntil > 0 && now >= record.lockedUntil) {
            attempts.remove(key);
            return false;
        }

        return record.lockedUntil > 0 && now < record.lockedUntil;
    }

    /**
     * Returns seconds remaining in lockout, or 0 if not locked.
     */
    public long getLockoutSecondsRemaining(String key) {
        AttemptRecord record = attempts.get(key);
        if (record == null || record.lockedUntil == 0) return 0;
        long remaining = record.lockedUntil - Instant.now().getEpochSecond();
        return Math.max(0, remaining);
    }

    public int getAttemptCount(String key) {
        AttemptRecord record = attempts.get(key);
        return record == null ? 0 : record.count;
    }

    private static class AttemptRecord {
        int count = 0;
        long windowStart = Instant.now().getEpochSecond();
        long lastFailTime = 0;
        long lockedUntil = 0;
    }
}
