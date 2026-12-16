package com.purrecious.api;

import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.Map;

final class ApiValues {
    private ApiValues() {}

    static String text(Map<String, Object> body, String key) {
        Object value = body.get(key);
        return value == null ? "" : value.toString().trim();
    }

    static String rawText(Map<String, Object> body, String key) {
        Object value = body.get(key);
        return value == null ? "" : value.toString();
    }

    static long positiveId(Map<String, Object> body, String key) {
        try {
            long value = Long.parseLong(text(body, key));
            if (value > 0) return value;
        } catch (NumberFormatException ignored) {
            // Report all malformed identifiers consistently as a client error.
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, key + " must be a positive integer.");
    }

    static long positiveId(String value, String field) {
        try {
            long id = Long.parseLong(value);
            if (id > 0) return id;
        } catch (NumberFormatException ignored) {
            // Report all malformed identifiers consistently as a client error.
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, field + " must be a positive integer.");
    }

    static int integer(Map<String, Object> body, String key, int min, int max) {
        try {
            int value = Integer.parseInt(text(body, key));
            if (value >= min && value <= max) return value;
        } catch (NumberFormatException ignored) {
            // Report all malformed numbers consistently as a client error.
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, key + " must be between " + min + " and " + max + ".");
    }

    static BigDecimal decimal(Map<String, Object> body, String key, BigDecimal min, BigDecimal max) {
        try {
            BigDecimal value = new BigDecimal(text(body, key));
            if (value.compareTo(min) >= 0 && value.compareTo(max) <= 0) return value;
        } catch (NumberFormatException ignored) {
            // Report all malformed numbers consistently as a client error.
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, key + " is outside the allowed range.");
    }
}
