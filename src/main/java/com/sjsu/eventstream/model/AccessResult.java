package com.sjsu.eventstream.model;

public enum AccessResult {
    GRANTED, DENIED;

    public static AccessResult fromString(String value) {
        if (value == null) return null;
        try {
            return AccessResult.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
