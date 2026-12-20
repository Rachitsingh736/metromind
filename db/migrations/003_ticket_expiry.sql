-- Additive ticket validity. Does not DROP tables or rewrite ticket codes.
-- Does not change USED or CANCELLED historical status.
-- expires_at is filled from booked_at + 150 minutes for existing rows.

ALTER TABLE tickets
    MODIFY COLUMN ticket_status ENUM('BOOKED', 'USED', 'CANCELLED', 'EXPIRED')
        NOT NULL DEFAULT 'BOOKED';

ALTER TABLE tickets
    ADD COLUMN expires_at TIMESTAMP NULL DEFAULT NULL AFTER booked_at;

ALTER TABLE tickets
    ADD KEY idx_tickets_status_expires (ticket_status, expires_at);

UPDATE tickets
SET expires_at = TIMESTAMPADD(MINUTE, 150, booked_at)
WHERE expires_at IS NULL
  AND booked_at IS NOT NULL;
