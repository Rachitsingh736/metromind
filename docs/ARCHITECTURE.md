# How a journey moves through MetroMind

[Project home](../README.md) · [Visual tour](TOUR.md) · [Verification](TESTING.md)

## Planning the journey

The dashboard reads stations through `JourneyDAO`. The graph comes from active lines and ordered stops in `MetroNetworkDAO.loadGraph()`. A shared station ID connects two lines. A closed stop blocks an edge. The graph does not add a shortcut around the closure.

[DijkstraRoutePlanner](../src/main/java/com/metromind/network/DijkstraRoutePlanner.java) tracks both the station and the current line. Arriving on Blue and arriving on Magenta leave different choices for the next transfer. The planner stores the best cost for each pair in a map and uses a priority queue to expand the cheapest candidate.

| Mode | Cost per step | Trade-off |
| --- | --- | --- |
| Fewest stops | 1 | Counts travel segments |
| Minimum line changes | 1 plus 10,000 per transfer | Strongly favours fewer changes on this small graph |
| Fastest estimated | Travel + dwell + 120 seconds for a transfer | Ignores real-time delays and the wait for the first train |

[JourneyPlanningService](../src/main/java/com/metromind/service/JourneyPlanningService.java) tries the chosen mode first, then the other modes. Identical sequences of station IDs and segment line codes collapse into one option. The sample graph has one interchange, so the three objectives often agree.

## Saving and charging

The planner writes a compatibility route named `ITN-…` when a trip is saved. This preserves the ordered stops for ticketing. The simulation picker filters these itineraries out. Line definitions and saved route snapshots have different purposes.

1. The signed-in user's account ID is resolved to a passenger ID. These are separate database keys.
2. [TicketDAO](../src/main/java/com/metromind/dao/TicketDAO.java) checks for an existing ticket, locks the passenger's journey, recalculates the fare from stop distances and checks the quote.
3. The transaction checks the passenger's active card, inserts the ticket, debits the balance and records a `FARE_DEDUCTION`. A failure rolls back the operation.
4. A retry for an existing active ticket returns its original code. A unique constraint keeps the journey from acquiring a second ticket.

## Cancellation or travel

- **Cancellation.** The preview and the confirmation both check status and payment evidence. The transaction checks the ticket owner, a single matching debit and the active card. If the refund changes between preview and confirmation, a fresh review is required. The ticket, refund record, optional card credit, ledger row and log are committed together. The cancellation record is unique per ticket.
- **Travel.** Gate entry changes the ticket to `USED` and the journey to `IN_PROGRESS`. Exit records the completion time and marks the journey `COMPLETED`. The 150-minute limit governs entry. A journey that has started can finish after that limit.
- **Status distinction.** Cancellation updates the ticket. A saved journey can still be labelled `PLANNED`, but any associated ticket keeps it out of the unbooked list. The next trip needs a new plan.

## Database layout

| Source | Change |
| --- | --- |
| [Base schema](../metromind_database_schema.sql) | 14 tables for accounts, passengers, stations, routes, stops, trains, journeys, tickets, cards, transactions, operations and logs |
| [001](../db/migrations/001_metro_lines_and_runs.sql) | Adds lines, ordered line stops, service patterns, train runs and stop events |
| [002](../db/migrations/002_ticket_and_card_uniqueness.sql) | Enforces one ticket per journey and one MetroCard per passenger |
| [003](../db/migrations/003_ticket_expiry.sql) | Adds `expires_at`, the `EXPIRED` state and an index |
| [004](../db/migrations/004_network_version.sql) | Adds a network version counter |
| [005](../db/migrations/005_ticket_refunds.sql) | Adds one cancellation outcome per ticket |

The [reconciliation query](../db/scripts/refund_reconciliation.sql) lists older cancelled tickets without a refund record for manual review. It never credits a card.

## Operations

The JavaFX simulation uses a timeline and a worker for movement. [MetroSimulationService](../src/main/java/com/metromind/service/MetroSimulationService.java) reads the current location, checks the selected route and persists the next station. A movement guard limits overlapping requests within the service. Intervals of 1, 3 or 5 seconds are playback settings. The presence of run-history tables does not establish continuous fleet tracking.

## Engineering follow-ups

Separate the two large dashboard controllers into smaller screens, move remaining blocking JDBC queries off the JavaFX thread, and give saved itineraries their own stable database identity. The current route name uses a 32-bit Java hash. Before a larger deployment, verify the underlying stops on reuse and enforce uniqueness at the database level.
