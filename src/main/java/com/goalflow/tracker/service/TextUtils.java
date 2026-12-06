package com.goalflow.tracker.service;

final class TextUtils {

    private TextUtils() {
    }

    static String trimToNull(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return text.trim();
    }
}
