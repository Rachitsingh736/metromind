package com.metromind.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class RefundRulesTest {

    private final LocalDateTime booked = LocalDateTime.of(2026, 11, 17, 10, 0, 0);
    private final LocalDateTime expires = booked.plusMinutes(150);
    private final BigDecimal fare = new BigDecimal("100.00");

    @Test
    void eightyPercentUsesHalfUpAndKeepsTheCharge() {
        assertEquals(new BigDecimal("80.00"), RefundRules.refundAmount(fare));
        assertEquals(new BigDecimal("20.00"), RefundRules.cancellationCharge(fare));
        assertEquals(new BigDecimal("32.00"), RefundRules.refundAmount(new BigDecimal("40.00")));
        assertEquals(new BigDecimal("8.00"), RefundRules.cancellationCharge(new BigDecimal("40.00")));
        assertEquals(new BigDecimal("8.01"), RefundRules.refundAmount(new BigDecimal("10.01")));
    }

    @Test
    void refundWindowIncludesTheExactThirtiethMinute() {
        assertEquals(RefundRules.Outcome.REFUND, decide(booked));
        assertEquals(RefundRules.Outcome.REFUND, decide(booked.plusMinutes(10)));
        assertEquals(RefundRules.Outcome.REFUND, decide(booked.plusMinutes(29).plusSeconds(59)));
        assertEquals(RefundRules.Outcome.REFUND, decide(booked.plusMinutes(30)));
        assertTrue(RefundRules.withinWindow(booked, booked.plusMinutes(30)));
        assertTrue(RefundRules.withinWindow(booked, booked.minusSeconds(1)));
        assertEquals("0 minutes", RefundRules.elapsedLabel(booked, booked.minusSeconds(1)));
        Clock exact = Clock.fixed(booked.toInstant(ZoneOffset.ofHoursMinutes(5, 30)).plusSeconds(30 * 60),
                ZoneId.of("Asia/Kolkata"));
        assertTrue(RefundRules.withinWindow(booked, exact));
        Clock late = Clock.fixed(booked.toInstant(ZoneOffset.ofHoursMinutes(5, 30)).plusSeconds(30 * 60 + 1),
                ZoneId.of("Asia/Kolkata"));
        assertFalse(RefundRules.withinWindow(booked, late));
    }

    @Test
    void afterThirtyMinutesCancelsWithoutARefund() {
        LocalDateTime later = booked.plusMinutes(30).plusSeconds(1);
        assertEquals(RefundRules.Outcome.NO_REFUND, decide(later));
        assertFalse(RefundRules.withinWindow(booked, later));
        assertEquals("30 minutes 1 second", RefundRules.elapsedLabel(booked, later));
    }

    @Test
    void usedExpiredCancelledAndRepeatRefundsAreRejected() {
        assertEquals(RefundRules.Outcome.REJECT,
                RefundRules.decide("USED", booked, expires, booked.plusMinutes(5), false));
        assertEquals(RefundRules.Outcome.REJECT,
                RefundRules.decide("EXPIRED", booked, expires, booked.plusMinutes(5), false));
        assertEquals(RefundRules.Outcome.REJECT,
                RefundRules.decide("CANCELLED", booked, expires, booked.plusMinutes(5), false));
        assertEquals(RefundRules.Outcome.REJECT,
                RefundRules.decide("BOOKED", booked, expires, expires, false));
        assertEquals(RefundRules.Outcome.REJECT,
                RefundRules.decide("BOOKED", booked, expires, booked.plusMinutes(5), true));
    }

    @Test
    void historicalRecoveryDoesNotGuessAndIsIdempotent() {
        assertEquals("MANUAL_REVIEW", RefundRules.historicalRecovery(false, false));
        assertEquals("MANUAL_REVIEW", RefundRules.historicalRecovery(false, false));
        assertEquals("ALREADY_RECORDED", RefundRules.historicalRecovery(false, true));
        assertEquals("APPLY_RULES", RefundRules.historicalRecovery(true, false));
    }

    private RefundRules.Outcome decide(LocalDateTime now) {
        return RefundRules.decide("BOOKED", booked, expires, now, false);
    }
}
