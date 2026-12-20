package com.metromind.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Academic MetroCard recharge limits. Not a payment gateway.
 */
public final class RechargeRules {

    public static final BigDecimal MIN = new BigDecimal("1.00");
    public static final BigDecimal MAX = new BigDecimal("10000.00");

    private RechargeRules() {
    }

    public static BigDecimal requireValidAmount(BigDecimal amount) {
        if (amount == null) {
            throw new IllegalArgumentException("Enter a recharge amount.");
        }
        if (amount.scale() > 2) {
            throw new IllegalArgumentException(
                    "Enter a valid amount with up to two decimal places.");
        }
        BigDecimal scaled = amount.setScale(2, RoundingMode.HALF_UP);
        if (scaled.compareTo(MIN) < 0) {
            throw new IllegalArgumentException("Recharge amount must be at least ₹1.00.");
        }
        if (scaled.compareTo(MAX) > 0) {
            throw new IllegalArgumentException("Recharge amount cannot exceed ₹10,000.00.");
        }
        return scaled;
    }

    public static BigDecimal parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Enter a recharge amount.");
        }
        try {
            return requireValidAmount(new BigDecimal(raw.trim()));
        } catch (ArithmeticException | NumberFormatException error) {
            throw new IllegalArgumentException(
                    "Enter a valid amount with up to two decimal places.");
        }
    }

    public static BigDecimal expectedBalance(BigDecimal current, BigDecimal amount) {
        BigDecimal safeCurrent = current == null ? BigDecimal.ZERO : current;
        return safeCurrent.add(requireValidAmount(amount)).setScale(2, RoundingMode.HALF_UP);
    }
}
