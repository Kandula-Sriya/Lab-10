package com.internlink.service;

import com.internlink.model.Role;
import com.internlink.model.UserAccount;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.regex.Pattern;

/** Small reusable input checks used by every service. */
public final class Validator {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9._-]{3,50}$");

    private Validator() {
    }

    public static String required(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " is required.");
        }
        String v = value.trim();
        if (v.length() > maxLength) {
            throw new ValidationException(field + " must be at most " + maxLength + " characters.");
        }
        return v;
    }

    public static String optional(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String v = value.trim();
        if (v.length() > maxLength) {
            throw new ValidationException(field + " must be at most " + maxLength + " characters.");
        }
        return v;
    }

    public static String minLength(String value, String field, int min, int max) {
        String v = required(value, field, max);
        if (v.length() < min) {
            throw new ValidationException(field + " must be at least " + min + " characters.");
        }
        return v;
    }

    public static String email(String value) {
        String v = required(value, "Email", 120);
        if (!EMAIL.matcher(v).matches()) {
            throw new ValidationException("Enter a valid email address, for example name@example.com.");
        }
        return v.toLowerCase();
    }

    public static String username(String value) {
        String v = required(value, "Username", 50);
        if (!USERNAME.matcher(v).matches()) {
            throw new ValidationException("Username must be 3-50 characters: letters, digits, dot, dash or underscore.");
        }
        return v.toLowerCase();
    }

    public static String password(String value) {
        if (value == null || value.length() < 8) {
            throw new ValidationException("Password must be at least 8 characters.");
        }
        if (value.length() > 72) {
            throw new ValidationException("Password must be at most 72 characters.");
        }
        return value;
    }

    public static BigDecimal gpa(BigDecimal gpa) {
        if (gpa == null) {
            return null;
        }
        if (gpa.compareTo(BigDecimal.ZERO) < 0 || gpa.compareTo(new BigDecimal("4.00")) > 0) {
            throw new ValidationException("GPA must be between 0.00 and 4.00.");
        }
        return gpa.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    public static void requireRole(UserAccount actor, Role... allowed) {
        if (actor == null) {
            throw new ValidationException("Please sign in again.");
        }
        if (Arrays.stream(allowed).noneMatch(r -> r == actor.getRole())) {
            throw new ValidationException("Your role (" + actor.getRole().label() + ") cannot perform this action.");
        }
    }
}
