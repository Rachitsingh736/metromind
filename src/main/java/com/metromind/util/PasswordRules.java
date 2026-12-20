package com.metromind.util;

public final class PasswordRules {

    public static final int MIN_LENGTH = 8;

    private PasswordRules() {
    }

    public static void validate(char[] password) {
        if (password == null || password.length < MIN_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must be at least 8 characters.");
        }
        boolean letter = false;
        boolean digit = false;
        for (char ch : password) {
            if (Character.isLetter(ch)) {
                letter = true;
            } else if (Character.isDigit(ch)) {
                digit = true;
            }
        }
        if (!letter || !digit) {
            throw new IllegalArgumentException(
                    "Password must contain at least one letter and one number.");
        }
    }

    public static void validate(String password) {
        if (password == null) {
            throw new IllegalArgumentException(
                    "Password must be at least 8 characters.");
        }
        char[] chars = password.toCharArray();
        try {
            validate(chars);
        } finally {
            java.util.Arrays.fill(chars, '\0');
        }
    }

    public static boolean same(char[] first, char[] second) {
        if (first == null || second == null || first.length != second.length) {
            return false;
        }
        int diff = 0;
        for (int i = 0; i < first.length; i++) {
            diff |= first[i] ^ second[i];
        }
        return diff == 0;
    }
}
