package com.example.demo.utils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory captcha store with simple TTL support.
 */
public final class CaptchaStore {
    private static final Map<String, CaptchaEntry> STORE = new ConcurrentHashMap<>();

    private CaptchaStore() {
    }

    public static void save(String uuid, String code, long expireMillis) {
        if (isBlank(uuid) || isBlank(code) || expireMillis <= 0) {
            return;
        }
        STORE.put(uuid, new CaptchaEntry(code, System.currentTimeMillis() + expireMillis));
    }

    public static String get(String uuid) {
        if (isBlank(uuid)) {
            return null;
        }
        CaptchaEntry entry = STORE.get(uuid);
        if (entry == null) {
            return null;
        }
        if (System.currentTimeMillis() > entry.expireAt) {
            STORE.remove(uuid);
            return null;
        }
        return entry.code;
    }

    public static void remove(String uuid) {
        if (isBlank(uuid)) {
            return;
        }
        STORE.remove(uuid);
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static final class CaptchaEntry {
        private final String code;
        private final long expireAt;

        private CaptchaEntry(String code, long expireAt) {
            this.code = code;
            this.expireAt = expireAt;
        }
    }
}
