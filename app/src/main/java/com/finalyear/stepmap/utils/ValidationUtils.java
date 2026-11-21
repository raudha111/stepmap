package com.finalyear.stepmap.utils;

/** Validates numeric profile fields entered as text. */
public final class ValidationUtils {

    // =====================================
    // CONSTRUCTORS
    // =====================================

    // Prevents instances of this utility class.
    private ValidationUtils() {
    }

    // =====================================
    // VALIDATION
    // =====================================

    // Returns whether the supplied age parses to a positive integer.
    public static boolean validAge(String age) {
        try {
            return Integer.parseInt(age) > 0;
        } catch (Exception ignored) {
            return false;
        }
    }

    // Returns whether the supplied height parses to a positive float.
    public static boolean validHeight(String height) {
        try {
            return Float.parseFloat(height) > 0f;
        } catch (Exception ignored) {
            return false;
        }
    }
}
