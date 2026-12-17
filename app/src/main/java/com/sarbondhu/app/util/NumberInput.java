package com.sarbondhu.app.util;

/** Parses numbers typed in forms; Bangla digits (০-৯) are accepted. */
public final class NumberInput {

    private NumberInput() {
    }

    /** Bangla digits become ASCII; spaces are removed. Null becomes "". */
    /** A Bangladeshi mobile number as 01XXXXXXXXX: Bangla digits, spaces, dashes and +88 removed. */
    public static String toLocalPhone(String text) {
        String digits = toAsciiDigits(text).replace("-", "");
        if (digits.startsWith("+")) {
            digits = digits.substring(1);
        }
        if (digits.startsWith("8801")) {
            digits = digits.substring(2);
        }
        return digits;
    }

    public static String toAsciiDigits(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder ascii = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (Character.isWhitespace(c)) {
                continue;
            }
            ascii.append(c >= '০' && c <= '৯' ? (char) ('0' + (c - '০')) : c);
        }
        return ascii.toString();
    }

    /** Returns null when the text is not a finite number. */
    public static Double parse(String text) {
        if (text == null) {
            return null;
        }
        StringBuilder ascii = new StringBuilder();
        for (char c : text.trim().toCharArray()) {
            ascii.append(c >= '০' && c <= '৯' ? (char) ('0' + (c - '০')) : c);
        }
        String value = ascii.toString();
        if (!value.matches("-?\\d+(\\.\\d+)?")) {
            return null;
        }
        double parsed = Double.parseDouble(value);
        return Double.isInfinite(parsed) ? null : parsed;
    }
}
