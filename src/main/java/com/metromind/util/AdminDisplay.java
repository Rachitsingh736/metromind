package com.metromind.util;

public final class AdminDisplay {

    private AdminDisplay() {
    }

    public static String sessionCaption(String username) {
        if (username == null || username.isBlank()) {
            return "Administrator";
        }
        return username.trim() + " · Administrator";
    }

    public static String rupees(java.math.BigDecimal amount) {
        if (amount == null) {
            return "₹0.00";
        }
        return "₹" + amount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    /**
     * Stored amounts stay positive. The sign is only a display of the ledger direction.
     */
    public static String ledgerAmount(String type, java.math.BigDecimal amount) {
        String value = rupees(amount);
        if ("REFUND".equals(type) || "RECHARGE".equals(type)) {
            return "+" + value;
        }
        if ("FARE_DEDUCTION".equals(type)) {
            return "-" + value;
        }
        return value;
    }
}
