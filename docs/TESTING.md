# Verification

[Project home](../README.md) · [Design notes](ARCHITECTURE.md)

## Reproduce the build

The verified environment was Linux x86-64, OpenJDK 21 with Java 17 release targeting, Maven 3.9.11, JavaFX 17.0.17 and MySQL Community Server 8.4.13. The JavaFX tests used headless Monocle with software rendering. The application uses the normal JavaFX runtime when launched with Maven.

| Command | Passed | Skipped | Failures / errors |
| --- | ---: | ---: | ---: |
| `mvn -Pheadless clean verify` with MySQL tests disabled | 106 | 10 | 0 / 0 |
| `METROMIND_MYSQL_TESTS=true mvn -Pheadless clean verify` with seeded MySQL | 116 | 0 | 0 / 0 |

For the second command, use only a disposable local MySQL instance and follow the [setup steps](../README.md#run-locally) through the sample seed. Use the same terminal with all three database environment variables. On a graphical desktop, omitting `-Pheadless` uses the normal display. The packaged JAR needs its dependencies. Start the desktop with `mvn javafx:run`.

## What the numbers mean

- The suite includes 38 test classes covering business rules, graph and timetable logic, JavaFX resources, dashboard loading, helper methods and database behaviour. Some checks inspect SQL or FXML text.
- The 10 opt-in [integration tests](../src/test/java/com/metromind/dao/TicketRefundDaoTest.java) create temporary passenger accounts and cards. They exercise concurrent cancellation, rollback, access checks, repeated operations, late cancellation, refunds, missing debits, booking retries and gate transitions.
- The tests remove their own rows. Expiry processing can still update overdue tickets across the selected catalog. Never enable these tests against a database that holds records you need. A connection failure during an opted-in test should fail the run.

## Desktop acceptance example

A separate headless JavaFX exercise used the packaged FXML and controllers with a disposable MySQL instance. It created a passenger through the registration screen, signed in, issued a card, reviewed and confirmed a ₹200 recharge, searched and saved the sample trip, booked, cancelled and read the ledger. The observed balance was ₹190.

The administrator signed in, loaded the overview, started a Blue Line simulation, paused it, advanced one station manually and stopped it. See [the captured screens](TOUR.md). These checks were separate from the JUnit count. The one-off UI driver is not part of the application.

## Remaining manual checks

- Run on the intended macOS or Windows machine and check scaling, keyboard focus and small windows.
- Verify station insertion at the beginning, middle and end of a corridor with a fresh backup of disposable data. Reopen map views to check the result.
- Exercise admin incident and maintenance forms, slow database connections and the behaviour of multiple desktop sessions. There is no production load-test claim.
