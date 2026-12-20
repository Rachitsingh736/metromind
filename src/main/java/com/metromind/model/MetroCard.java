package com.metromind.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class MetroCard {

    private int cardId;
    private String cardNumber;
    private int passengerId;
    private BigDecimal balance;
    private String cardStatus;
    private LocalDateTime issuedAt;

    public MetroCard(int cardId, String cardNumber,
                     int passengerId, BigDecimal balance,
                     String cardStatus, LocalDateTime issuedAt) {
        this.cardId = cardId;
        this.cardNumber = cardNumber;
        this.passengerId = passengerId;
        this.balance = balance;
        this.cardStatus = cardStatus;
        this.issuedAt = issuedAt;
    }

    public int getCardId() { return cardId; }
    public String getCardNumber() { return cardNumber; }
    public int getPassengerId() { return passengerId; }
    public BigDecimal getBalance() { return balance; }
    public String getCardStatus() { return cardStatus; }
    public LocalDateTime getIssuedAt() { return issuedAt; }
}
