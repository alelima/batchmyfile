package org.nitrox.batchmyfile.util;

public final class StringUtil {

    private StringUtil() {
    }

    /** Completes the text with zeros on the left. */
    public static String insertZeros(String text, int size) {
        return "0".repeat(Math.max(0, size - text.length())) + text;
    }

    /** Completes the text with spaces on the right. */
    public static String padRight(String text, int size) {
        return text + " ".repeat(Math.max(0, size - text.length()));
    }

    /** Stricter than the JDK parsers, which also accept a sign and non-ASCII digits. */
    public static void requireDigits(String text) {
        if (!text.matches("[0-9]+")) {
            throw new NumberFormatException("Only digits are allowed: '" + text + "'");
        }
    }
}
