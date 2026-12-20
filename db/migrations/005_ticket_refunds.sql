-- One refund record per ticket. Does not change existing tickets, balances, or transactions.

CREATE TABLE IF NOT EXISTS ticket_refunds (
    refund_id INT NOT NULL AUTO_INCREMENT,
    ticket_id INT NOT NULL,
    passenger_id INT NOT NULL,
    card_id INT NOT NULL,
    original_fare DECIMAL(10,2) NOT NULL,
    cancellation_charge DECIMAL(10,2) NOT NULL,
    refund_amount DECIMAL(10,2) NOT NULL,
    cancelled_at TIMESTAMP NOT NULL,
    refunded_at TIMESTAMP NULL DEFAULT NULL,
    transaction_id INT NULL DEFAULT NULL,
    refund_status ENUM('COMPLETED', 'NO_REFUND') NOT NULL,
    PRIMARY KEY (refund_id),
    UNIQUE KEY uq_ticket_refunds_ticket (ticket_id),
    KEY idx_ticket_refunds_passenger (passenger_id),
    CONSTRAINT fk_ticket_refunds_ticket
        FOREIGN KEY (ticket_id) REFERENCES tickets (ticket_id),
    CONSTRAINT fk_ticket_refunds_passenger
        FOREIGN KEY (passenger_id) REFERENCES passengers (passenger_id),
    CONSTRAINT fk_ticket_refunds_card
        FOREIGN KEY (card_id) REFERENCES metro_cards (card_id),
    CONSTRAINT fk_ticket_refunds_transaction
        FOREIGN KEY (transaction_id) REFERENCES transactions (transaction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
