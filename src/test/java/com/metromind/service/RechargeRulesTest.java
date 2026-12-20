package com.metromind.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class RechargeRulesTest {

    @Test
    void acceptsWholeRupeeAmounts() {
        assertEquals(new BigDecimal("100.00"), RechargeRules.parse("100"));
    }

    @Test
    void rejectsZeroNegativeAndOverLimit() {
        assertThrows(IllegalArgumentException.class, () -> RechargeRules.parse("0"));
        assertThrows(IllegalArgumentException.class, () -> RechargeRules.parse("-10"));
        assertThrows(IllegalArgumentException.class, () -> RechargeRules.parse("10000.01"));
        assertThrows(IllegalArgumentException.class, () -> RechargeRules.parse("1.001"));
    }

    @Test
    void expectedBalanceUsesBigDecimal() {
        assertEquals(new BigDecimal("1100.00"),
                RechargeRules.expectedBalance(new BigDecimal("1000.00"), new BigDecimal("100")));
    }
}
