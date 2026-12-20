-- Additive uniqueness for one ticket per journey and one MetroCard per passenger.
-- Live audit (2026-04-11): 0 duplicate journey_id values, 0 multi-card passengers.
-- Does not DROP, TRUNCATE, or rewrite existing ticket, card, or transaction rows.

ALTER TABLE tickets
    ADD UNIQUE KEY uq_tickets_journey_id (journey_id);

ALTER TABLE metro_cards
    ADD UNIQUE KEY uq_metro_cards_passenger_id (passenger_id);
