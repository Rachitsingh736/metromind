-- Read-only reconciliation. Safe to run more than once.
-- Does not add refund rows and does not change balances.
-- Historical cancellations without a refund row have no known cancellation time,
-- so they stay in MANUAL_REVIEW.

SELECT
    t.ticket_id,
    t.ticket_code,
    t.passenger_id,
    t.fare,
    t.booked_at,
    t.ticket_status,
    'MANUAL_REVIEW' AS recovery,
    'Cancellation time was not stored. Do not guess a refund.' AS reason
FROM tickets t
WHERE t.ticket_status = 'CANCELLED'
  AND NOT EXISTS (
        SELECT 1 FROM ticket_refunds r WHERE r.ticket_id = t.ticket_id
  );
