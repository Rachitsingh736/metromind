package com.metromind.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CardTransaction(
        int transactionId,
        String type,
        BigDecimal amount,
        LocalDateTime time,
        Integer ticketId) {
}
