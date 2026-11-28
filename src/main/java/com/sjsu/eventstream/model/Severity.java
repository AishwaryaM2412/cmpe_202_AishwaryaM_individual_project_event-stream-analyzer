package com.sjsu.eventstream.model;

/**
 * Severity levels for device events, ordered from lowest to highest so that
 * {@link #ordinal()} doubles as a comparable "rank" for tie-breaking rules
 * (CRITICAL > ERROR > WARN > INFO).
 */
public enum Severity {
    INFO, WARN, ERROR, CRITICAL;

    /** Parses a severity value, returning null (not throwing) for anything invalid. */
    public static Severity fromString(String value) {
        if (value == null) return null;
        try {
            return Severity.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
