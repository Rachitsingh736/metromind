package com.metromind.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

class PasswordRulesTest {

    @Test
    void acceptsALetterAndDigitPassword() {
        assertDoesNotThrow(() -> PasswordRules.validate("Campus12"));
    }

    @Test
    void rejectsShortOrLetterOnlyPasswords() {
        assertThrows(IllegalArgumentException.class,
                () -> PasswordRules.validate("Ab12"));
        assertThrows(IllegalArgumentException.class,
                () -> PasswordRules.validate("passwordonly"));
        assertThrows(IllegalArgumentException.class,
                () -> PasswordRules.validate("12345678"));
    }

    @Test
    void bcryptHashIsNotThePlaintext() {
        String password = "Campus12";
        String hash = BCrypt.hashpw(password, BCrypt.gensalt(4));
        assertFalse(password.equals(hash));
        org.junit.jupiter.api.Assertions.assertTrue(BCrypt.checkpw(password, hash));
        org.junit.jupiter.api.Assertions.assertFalse(BCrypt.checkpw("wrong-pass", hash));
    }

    @Test
    void comparesConfirmationWithoutEarlyExitOnLengthMatch() {
        assertFalse(PasswordRules.same("Campus12".toCharArray(), "Campus13".toCharArray()));
        org.junit.jupiter.api.Assertions.assertTrue(
                PasswordRules.same("Campus12".toCharArray(), "Campus12".toCharArray()));
    }
}
