# MetroMind

**A JavaFX metro journey planner and operations simulator.** Plan a trip across two sample Delhi Metro corridors, pay with a simulated MetroCard, then follow the ticket through cancellation or gate entry and exit.

Built as an MCA team project for Object-Oriented Programming using Java at Jaypee Institute of Information Technology, Noida. The data is local and illustrative. MetroMind has no affiliation with DMRC, live train feed, physical gate or payment gateway.

[Run locally](#run-locally) · [Try the demo](#try-the-demo) · [Design notes](docs/ARCHITECTURE.md) · [Tests](docs/TESTING.md) · [More screenshots](docs/TOUR.md)

![Passenger planner showing the journey from Noida Sector 18 to Okhla Vihar, with a change at Botanical Garden](docs/screenshots/01-planner.png)

## One trip through the system

The sample network has **20 distinct stations**, **2 lines** and **4 demo trains**. Botanical Garden belongs to both the Blue and Magenta corridors.

| Step | Expected result with the sample data |
| --- | --- |
| Search Noida Sector 18 → Okhla Vihar | 6 stations, 5 travel segments and 1 change at Botanical Garden |
| Compare route preferences | Fewest stops, minimum line changes and fastest estimate resolve to one physical itinerary for this pair |
| Calculate the fare | 5 × 1.5 simulated km = 7.5 km. ₹10 + ₹5 × 8 started km = **₹50** |
| Pay from ₹200 | The balance becomes ₹150. Retrying the same active booking returns its existing ticket |
| Cancel within 30 minutes | The card receives ₹40. The ₹10 charge leaves a **₹190** balance |
| Travel instead | Entry consumes the ticket and starts the journey. Exit completes it |

The estimated trip takes 17 minutes under the sample timings. Each transfer adds 120 seconds. Distances, fares and times are project rules.

![MetroCard history showing a ₹200 recharge, a ₹50 deduction and a ₹40 refund](docs/screenshots/02-transactions.png)

## What you can do

- **Passengers** can register, search stations, compare routes, explore the schematic map, save trips, manage a card and review tickets and transactions.
- **Administrators** can maintain stations, line stops, routes and trains, review bookings, simulate gates and record crowd observations, incidents and maintenance issues.
- **Simulation controls** move one selected train through ordered stops. Start, pause, resume, stop or advance manually. The shared database stores the last reached station.

![Train simulation with the selected train, route progress and event log](docs/screenshots/03-simulation.png)

## Run locally

Use a full **JDK 17 or 21**, **Maven 3.9+**, a local **MySQL 8** server and the MySQL command-line client. Maven handles JavaFX 17.0.17, Connector/J 9.4.0, jBCrypt 0.4 and JUnit Jupiter 5.13.4. The compiler targets Java 17.

Run the commands from the directory containing `pom.xml`. On macOS or Linux, start Bash with `bash` before following these steps. [Windows instructions](docs/WINDOWS.md) use PowerShell.

### 1. Build without a database

```bash
java -version
mvn -version
mvn -Pheadless clean verify
```

The headless profile runs JavaFX tests without a display. The 10 MySQL integration tests are opt-in. A normal desktop can also run `mvn clean verify`.

### 2. Create a fresh database

Use an empty local MySQL instance. The script targets `127.0.0.1:3306`, prompts for the database administrator's password and stops if the `metromind` database already exists. It applies the [base schema](metromind_database_schema.sql) followed by [migrations 001–005](db/migrations) in order. The finished schema has 21 tables.

```bash
bash scripts/setup-db.sh root
mysql -h 127.0.0.1 -u root -p
```

In the MySQL client, replace the placeholder with a unique local password. Keep that password out of the repository.

```sql
CREATE USER 'metromind_app'@'127.0.0.1' IDENTIFIED BY 'REPLACE_WITH_A_LOCAL_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE ON metromind.* TO 'metromind_app'@'127.0.0.1';
EXIT;
```

### 3. Configure JDBC and load the sample

In the same Bash terminal, enter the application database password when prompted.

```bash
export METROMIND_DB_URL='jdbc:mysql://127.0.0.1:3306/metromind'
export METROMIND_DB_USER='metromind_app'
read -r -s -p 'Database password: ' METROMIND_DB_PASSWORD
echo
export METROMIND_DB_PASSWORD
bash scripts/probe-db.sh
bash scripts/seed-delhi-metro.sh
```

Run the seed once on a fresh demo database. Repeating it replaces the sample stop sequences and can overwrite edits to those corridors. The Java application reads the shell environment directly. [The example file](.env.example) is a reference and is not loaded automatically.

### 4. Create the first administrator and launch

```bash
bash scripts/bootstrap-admin.sh
mvn javafx:run
```

Bootstrap runs in an interactive terminal and refuses a second administrator. Use **Passenger Registration** in the app to create a separate passenger account. Usernames accept 3–50 letters, digits or underscores. Passwords need at least 8 characters with a letter and a digit.

## Try the demo

1. Sign in as a passenger. In **My MetroCard**, choose **Issue Metro Card**. Open **Recharge**, choose ₹200 and press **Simulated Recharge** twice to review and confirm.
2. Open **Plan Journey**. Select Noida Sector 18 and Okhla Vihar from the suggestions, then **Search Routes**.
3. Choose **Plan This Journey** and **Yes, Pay & Book Ticket**. Go to **My Tickets**, select the ticket, review **Cancel Ticket**, then **Confirm Cancellation**. Check **Transaction History**.
4. To demonstrate the gate flow, plan and book a new journey. Sign in as administrator, open **Ticket Validation** and use that ticket for entry and exit.
5. For train movement, open **Metro Simulation**. Select **MM-BL-101** with **Blue Line sample corridor** and choose **Start Simulation**. Pause and use **Next Station** for a manual step.

## Rules and limitations

- A journey can have one ticket. A cancelled, used or expired ticket requires a new journey. Each passenger has at most one MetroCard.
- Entry is valid strictly before 150 minutes from booking. Eligible cancellations up to and including minute 30 credit 80% to the original active card. Later cancellations before expiry credit ₹0. Missing or ambiguous payment evidence requires review.
- Time calculations assume the demo's India time zone. Keep the database clock aligned with the application. The Maven launcher and provided command-line tools use Asia/Kolkata.
- The application connects directly to MySQL. Use synthetic records on a trusted local machine. Some dashboard queries run on the JavaFX thread and may briefly block interaction.
- Network coverage is partial. Platform management, automated restore, sensor feeds and coordinated multi-train dispatch are outside this demo.

## Verification

A clean build with the seeded MySQL integration suite enabled ran **116 tests with 0 failures, 0 errors and 0 skips**. With MySQL tests disabled, 106 run and 10 are skipped. See the [test guide](docs/TESTING.md) for the environment, reproduction steps and coverage limits.
