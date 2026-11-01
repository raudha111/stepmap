package com.finalyear.stepmap.utils;

public final class ValidationUtils {
    private ValidationUtils() { }
    public static boolean validAge(String age) {
        try { return Integer.parseInt(age) > 0; } catch (Exception ignored) { return false; }
    }
    public static boolean validHeight(String height) {
        try { return Float.parseFloat(height) > 0f; } catch (Exception ignored) { return false; }
    }
}
