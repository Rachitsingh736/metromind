package com.metromind;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import com.metromind.dao.JourneyDAO;
import com.metromind.dao.JourneyDAO.Station;
import com.metromind.dao.PassengerDAO;
import com.metromind.dao.PassengerDAO.PassengerProfile;
import com.metromind.dao.TicketDAO;
import com.metromind.model.Journey;
import com.metromind.model.Ticket;
import com.metromind.model.User;
import com.metromind.service.AuthService;
import com.metromind.service.FareService;
import com.metromind.util.DBConnection;
import com.metromind.util.DateFormats;

public class Main {

    private static final Scanner scanner = new Scanner(System.in);
    private static final AuthService authService = new AuthService();
    private static final JourneyDAO journeyDAO = new JourneyDAO();
    private static final PassengerDAO passengerDAO = new PassengerDAO();

    public static void main(String[] args) {

        System.out.println("======================================");
        System.out.println("          WELCOME TO METROMIND");
        System.out.println("        Smart Metro Management");
        System.out.println("======================================");

        boolean running = true;

        while (running) {
            System.out.println("\n========== MAIN MENU ==========");
            System.out.println("1. Passenger Registration");
            System.out.println("2. Login");
            System.out.println("3. Exit");
            System.out.print("Enter your choice: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    registerPassenger();
                    break;

                case "2":
                    loginUser();
                    break;

                case "3":
                    running = false;
                    System.out.println("Thank you for using MetroMind!");
                    break;

                default:
                    System.out.println("Invalid choice. Select 1, 2, or 3.");
            }
        }

        scanner.close();
    }

    // ================= PASSENGER REGISTRATION =================
    private static void registerPassenger() {

        System.out.println("\n====== PASSENGER REGISTRATION ======");

        System.out.print("Full name: ");
        String fullName = scanner.nextLine().trim();

        System.out.print("Create username: ");
        String username = scanner.nextLine().trim();

        System.out.print("Create password: ");
        String password = scanner.nextLine();

        System.out.print("Email (optional): ");
        String email = scanner.nextLine().trim();

        System.out.print("Phone (optional): ");
        String phone = scanner.nextLine().trim();

        System.out.println("\nSelect Passenger Type:");
        System.out.println("1. REGULAR");
        System.out.println("2. STUDENT");
        System.out.println("3. SENIOR");
        System.out.print("Enter your choice: ");

        String typeChoice = scanner.nextLine().trim();
        String passengerType;

        switch (typeChoice) {
            case "1":
                passengerType = "REGULAR";
                break;
            case "2":
                passengerType = "STUDENT";
                break;
            case "3":
                passengerType = "SENIOR";
                break;
            default:
                System.out.println("Invalid passenger type.");
                return;
        }

        try {
            boolean registered = authService.registerPassenger(
                    username,
                    password,
                    fullName,
                    email,
                    phone,
                    passengerType
            );

            if (registered) {
                System.out.println("\nRegistration successful!");
                System.out.println("Welcome to MetroMind, " + fullName + "!");
                System.out.println("You can now log in.");
            } else {
                System.out.println("Registration failed.");
            }

        } catch (IllegalArgumentException e) {
            System.out.println("Invalid input: " + e.getMessage());

        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState())) {
                System.out.println(
                        "Username or email already exists. Try different details."
                );
            } else {
                System.out.println("Database error: " + e.getMessage());
            }
        }
    }

    // ================= LOGIN =================
    private static void loginUser() {

        System.out.println("\n========== LOGIN ==========");

        System.out.print("Username: ");
        String username = scanner.nextLine().trim();

        System.out.print("Password: ");
        String password = scanner.nextLine();

        try {
            User user = authService.login(username, password);

            if (user == null) {
                System.out.println("Invalid username or password.");
                return;
            }

            System.out.println(
                    "\nLogin successful! Welcome, "
                    + user.getUsername() + "!"
            );

            if ("ADMIN".equalsIgnoreCase(user.getRole())) {
                showAdminMenu(user);
            } else {
                showPassengerMenu(user);
            }

        } catch (IllegalArgumentException e) {
            System.out.println("Invalid input: " + e.getMessage());

        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    // ================= PASSENGER DASHBOARD =================
    private static void showPassengerMenu(User user) {

        boolean loggedIn = true;

        while (loggedIn) {
            System.out.println("\n====== PASSENGER DASHBOARD ======");
            System.out.println("Welcome, " + user.getUsername());
            System.out.println("1. View Account Information");
            System.out.println("2. Update Profile");
            System.out.println("3. Plan Journey");
            System.out.println("4. Book Ticket");
            System.out.println("5. View My Tickets");
            System.out.println("6. Cancel Ticket");
            System.out.println("7. Logout");
            System.out.print("Enter your choice: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    viewPassengerProfile(user);
                    break;

                case "2":
                    updatePassengerProfile(user);
                    break;

                case "3":
                    planJourney();
                    break;

                case "4":
                    bookTicket(user);
                    break;

                case "5":
                    viewMyTickets(user);
                    break;

                case "6":
                    cancelTicket(user);
                    break;

                case "7":
                    loggedIn = false;
                    System.out.println("Logged out successfully.");
                    break;

                default:
                    System.out.println("Invalid choice. Please try again.");
            }
        }
    }

    // ================= VIEW PASSENGER PROFILE =================
    private static void viewPassengerProfile(User user) {

        try {
            PassengerProfile profile
                    = passengerDAO.getProfile(user.getUserId());

            if (profile == null) {
                System.out.println("Passenger profile not found.");
                return;
            }

            System.out.println("\n====== ACCOUNT INFORMATION ======");
            System.out.println("Passenger ID: " + profile.getPassengerId());
            System.out.println("User ID: " + profile.getUserId());
            System.out.println("Username: " + user.getUsername());
            System.out.println("Full Name: " + profile.getFullName());
            System.out.println("Email: " + displayValue(profile.getEmail()));
            System.out.println("Phone: " + displayValue(profile.getPhone()));
            System.out.println(
                    "Passenger Type: " + profile.getPassengerType()
            );
            System.out.println("=================================");

        } catch (SQLException e) {
            System.out.println(
                    "Unable to fetch profile: " + e.getMessage()
            );
        }
    }

    // ================= UPDATE PASSENGER PROFILE =================
    private static void updatePassengerProfile(User user) {

        try {
            PassengerProfile profile
                    = passengerDAO.getProfile(user.getUserId());

            if (profile == null) {
                System.out.println("Passenger profile not found.");
                return;
            }

            System.out.println("\n====== UPDATE PROFILE ======");
            System.out.println("Press Enter to keep the existing value.");

            System.out.print("Full name [" + profile.getFullName() + "]: ");
            String fullName = scanner.nextLine().trim();

            System.out.print(
                    "Email [" + displayValue(profile.getEmail()) + "]: "
            );
            String email = scanner.nextLine().trim();

            System.out.print(
                    "Phone [" + displayValue(profile.getPhone()) + "]: "
            );
            String phone = scanner.nextLine().trim();

            if (fullName.isBlank()) {
                fullName = profile.getFullName();
            }

            if (email.isBlank()) {
                email = profile.getEmail();
            }

            if (phone.isBlank()) {
                phone = profile.getPhone();
            }

            if (fullName == null || fullName.isBlank()
                    || fullName.length() > 100) {
                System.out.println(
                        "Full name must contain 1-100 characters."
                );
                return;
            }

            if (email != null && !email.isBlank()
                    && !email.matches(
                            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
                System.out.println("Invalid email address.");
                return;
            }

            if (phone != null && !phone.isBlank()
                    && !phone.matches("[0-9]{10,15}")) {
                System.out.println("Phone must contain 10-15 digits.");
                return;
            }

            boolean updated = passengerDAO.updateProfile(
                    user.getUserId(),
                    fullName,
                    email,
                    phone
            );

            if (updated) {
                System.out.println("Profile updated successfully!");
            } else {
                System.out.println("Profile was not updated.");
            }

        } catch (SQLException e) {
            System.out.println(
                    "Unable to update profile: " + e.getMessage()
            );
        }
    }

    // ================= DISPLAY HELPER =================
    private static String displayValue(String value) {
        return value == null || value.isBlank()
                ? "Not provided"
                : value;
    }

    // ================= PLAN JOURNEY =================
    private static void planJourney() {

        System.out.println("\n====== PLAN YOUR JOURNEY ======");

        try {
            String sql = """
                    SELECT station_id, station_name
                    FROM stations
                    WHERE status = 'OPERATIONAL'
                    ORDER BY station_id
                    """;

            System.out.println("\nAvailable Stations:");

            try (var con = DBConnection.getConnection(); var ps = con.prepareStatement(sql); var rs = ps.executeQuery()) {

                while (rs.next()) {
                    System.out.println(
                            rs.getInt("station_id") + ". "
                            + rs.getString("station_name")
                    );
                }
            }

            System.out.print("\nEnter source station ID: ");
            int sourceId = Integer.parseInt(scanner.nextLine().trim());

            System.out.print("Enter destination station ID: ");
            int destinationId = Integer.parseInt(
                    scanner.nextLine().trim()
            );

            List<Journey> journeys
                    = journeyDAO.findJourneys(sourceId, destinationId);

            if (journeys.isEmpty()) {
                System.out.println(
                        "No direct route found between these stations."
                );
                return;
            }

            System.out.println("\n====== AVAILABLE JOURNEYS ======");

            for (int i = 0; i < journeys.size(); i++) {
                System.out.println("\nOption " + (i + 1));
                System.out.println(journeys.get(i));
            }

        } catch (NumberFormatException e) {
            System.out.println(
                    "Invalid input. Enter numeric station IDs."
            );

        } catch (IllegalArgumentException e) {
            System.out.println("Invalid journey: " + e.getMessage());

        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    // ================= ADMIN DASHBOARD =================
    
private static void bookTicket(User user) {

    try {
        // Get the actual passenger ID linked to the logged-in user
        PassengerDAO passengerDAO = new PassengerDAO();

        PassengerDAO.PassengerProfile profile =
                passengerDAO.getProfile(user.getUserId());

        if (profile == null) {
            System.out.println(
                    "Passenger profile not found. Please update your profile first.");
            return;
        }

        int passengerId = profile.getPassengerId();

        // Display operational stations
        List<Station> stations = journeyDAO.getAllStations();

        if (stations.isEmpty()) {
            System.out.println("No operational stations available.");
            return;
        }

        System.out.println("\n========== AVAILABLE STATIONS ==========");

        for (int i = 0; i < stations.size(); i++) {
            Station station = stations.get(i);

            System.out.println(
                    (i + 1) + ". " + station.getStationName());
        }

        System.out.println("========================================");

        System.out.print("Select source station number: ");
        int sourceChoice =
                Integer.parseInt(scanner.nextLine().trim());

        if (sourceChoice < 1 || sourceChoice > stations.size()) {
            System.out.println("Invalid source station selection.");
            return;
        }

        System.out.print("Select destination station number: ");
        int destinationChoice =
                Integer.parseInt(scanner.nextLine().trim());

        if (destinationChoice < 1
                || destinationChoice > stations.size()) {
            System.out.println("Invalid destination station selection.");
            return;
        }

        if (sourceChoice == destinationChoice) {
            System.out.println(
                    "Source and destination cannot be the same.");
            return;
        }

        Station source = stations.get(sourceChoice - 1);
        Station destination = stations.get(destinationChoice - 1);

        int sourceStationId = source.getStationId();
        int destinationStationId = destination.getStationId();

        // Find available routes
        List<Journey> availableJourneys =
                journeyDAO.findJourneys(
                        sourceStationId,
                        destinationStationId);

        if (availableJourneys.isEmpty()) {
            System.out.println(
                    "No active route found between these stations.");
            return;
        }

        System.out.println("\n========== AVAILABLE ROUTES ==========");

        for (int i = 0; i < availableJourneys.size(); i++) {
            Journey journey = availableJourneys.get(i);

            System.out.printf(
                    "%d. %s | Distance: %.1f km | Stops: %d%n",
                    i + 1,
                    journey.getRouteName(),
                    journey.getDistance(),
                    journey.getNumberOfStops()
            );
        }

        System.out.println("======================================");

        System.out.print("Select route number: ");
        int routeChoice =
                Integer.parseInt(scanner.nextLine().trim());

        if (routeChoice < 1
                || routeChoice > availableJourneys.size()) {
            System.out.println("Invalid route selection.");
            return;
        }

        Journey selectedJourney =
                availableJourneys.get(routeChoice - 1);

        int routeId = selectedJourney.getRouteId();
        double distance = selectedJourney.getDistance();

        BigDecimal fare = new FareService().calculateFare(distance);

        // Display fare details before booking
        System.out.println("\n========== FARE DETAILS ==========");
        System.out.println(
                "Route: " + selectedJourney.getRouteName());
        System.out.println(
                "Source: " + source.getStationName());
        System.out.println(
                "Destination: " + destination.getStationName());

        System.out.printf("Distance: %.1f km%n", distance);

        System.out.println(
                "Number of Stops: "
                + selectedJourney.getNumberOfStops());

        System.out.println("Fare: Rs. " + fare);
        System.out.println("==================================");

        System.out.print("Confirm booking and pay from your MetroCard? (Y/N): ");
        String confirmation = scanner.nextLine().trim();

        if (!confirmation.equalsIgnoreCase("Y")) {
            System.out.println("Booking cancelled by passenger.");
            return;
        }

        // Create planned journey after confirmation
        int journeyId = journeyDAO.createJourney(
                passengerId,
                routeId,
                sourceStationId,
                destinationStationId
        );

        // Book ticket
        TicketDAO ticketDAO = new TicketDAO();

        Ticket ticket = ticketDAO.bookTicket(
                passengerId,
                journeyId,
                fare
        );

        // Display booking confirmation
        System.out.println("\n========== BOOKING SUCCESSFUL ==========");
        System.out.println(
                "Ticket Code: " + ticket.getTicketCode());
        System.out.println(
                "Route: " + selectedJourney.getRouteName());
        System.out.println(
                "Source: " + source.getStationName());
        System.out.println(
                "Destination: " + destination.getStationName());

        System.out.printf("Distance: %.1f km%n", distance);

        System.out.println("Fare: Rs. " + fare);
        System.out.println("Status: BOOKED");
        System.out.println("========================================");

    } catch (NumberFormatException e) {
        System.out.println(
                "Invalid input. Please enter a valid menu number.");

    } catch (SQLException e) {
        System.out.println(
                "Database error: " + e.getMessage());

    } catch (IllegalArgumentException e) {
        System.out.println(
                "Booking error: " + e.getMessage());

    } catch (Exception e) {
        System.out.println(
                "Unexpected booking error: " + e.getMessage());
    }
}
    private static void viewMyTickets(User user) {
        try {
            PassengerDAO passengerDAO = new PassengerDAO();

            PassengerDAO.PassengerProfile profile
                    = passengerDAO.getProfile(user.getUserId());

            if (profile == null) {
                System.out.println("Passenger profile not found.");
                return;
            }

            int passengerId = profile.getPassengerId();

            TicketDAO ticketDAO = new TicketDAO();
            List<Ticket> tickets
                    = ticketDAO.getTicketsByPassenger(passengerId);

            if (tickets == null || tickets.isEmpty()) {
                System.out.println("No tickets found.");
                return;
            }

            System.out.println("\n========== MY TICKETS ==========");

            for (Ticket ticket : tickets) {
                System.out.println("Ticket Code: " + ticket.getTicketCode());
                System.out.println("Route: " + ticket.getRouteName());
                System.out.println("Source: " + ticket.getSourceStation());
                System.out.println("Destination: " + ticket.getDestinationStation());
                System.out.println("Fare: Rs. " + ticket.getFare());
                System.out.println("Status: " + ticket.getTicketStatus());
                System.out.println("--------------------------------");
            }

        } catch (Exception e) {
            System.out.println("Error fetching tickets: " + e.getMessage());
            e.printStackTrace();
        }
    }


private static void cancelTicket(User user) {
    try {
        PassengerDAO passengerDAO = new PassengerDAO();

        PassengerDAO.PassengerProfile profile =
                passengerDAO.getProfile(user.getUserId());

        if (profile == null) {
            System.out.println("Passenger profile not found.");
            return;
        }

        int passengerId = profile.getPassengerId();

        TicketDAO ticketDAO = new TicketDAO();
        List<Ticket> tickets =
                ticketDAO.getTicketsByPassenger(passengerId);

        List<Ticket> bookedTickets = new ArrayList<>();

        System.out.println("\n========== CANCEL TICKET ==========");

        for (Ticket ticket : tickets) {
            if ("BOOKED".equalsIgnoreCase(ticket.getTicketStatus())) {
                bookedTickets.add(ticket);
            }
        }

        if (bookedTickets.isEmpty()) {
            System.out.println("No active booked tickets found.");
            return;
        }

        for (int i = 0; i < bookedTickets.size(); i++) {
            Ticket ticket = bookedTickets.get(i);

            System.out.println("\n" + (i + 1) + ". "
                    + ticket.getTicketCode());
            System.out.println("   Route: " + ticket.getRouteName());
            System.out.println("   Source: " + ticket.getSourceStation());
            System.out.println("   Destination: "
                    + ticket.getDestinationStation());
            System.out.println("   Fare: Rs. " + ticket.getFare());
        }

        System.out.println("\n0. Back to Dashboard");
        System.out.print("\nSelect ticket number to cancel: ");

        String input = scanner.nextLine().trim();
        int choice;

        try {
            choice = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            System.out.println("Invalid input. Please enter a number.");
            return;
        }

        if (choice == 0) {
            System.out.println("Cancellation aborted.");
            return;
        }

        if (choice < 1 || choice > bookedTickets.size()) {
            System.out.println("Invalid ticket selection.");
            return;
        }

        Ticket selectedTicket = bookedTickets.get(choice - 1);

        System.out.println("\nSelected Ticket: "
                + selectedTicket.getTicketCode());

        java.time.LocalDateTime now = java.time.LocalDateTime.now(DateFormats.ZONE);
        TicketDAO.RefundQuote quote = ticketDAO.previewCancel(
                passengerId, selectedTicket.getTicketCode(), now);
        System.out.println("\nCancel Metro Ticket");
        System.out.println(quote.message());
        if (!quote.cancellable() || quote.refund() == null) {
            return;
        }
        System.out.println("Fare: Rs. " + quote.fare());
        System.out.println("Refund to MetroCard: Rs. " + quote.refund().toPlainString());
        System.out.println("Refund method: MetroCard (academic simulation)");
        System.out.print("Confirm cancellation? (Y/N): ");
        String confirmation = scanner.nextLine().trim();

        if (!confirmation.equalsIgnoreCase("Y")) {
            System.out.println("Ticket cancellation aborted.");
            return;
        }

        TicketDAO.RefundOutcome outcome = ticketDAO.cancelWithRefund(
                passengerId,
                selectedTicket.getTicketCode(),
                java.time.LocalDateTime.now(DateFormats.ZONE),
                quote.refund(),
                user.getUserId()
        );
        System.out.println(outcome.message());

    } catch (SQLException e) {
        System.out.println("Error cancelling ticket: "
                + e.getMessage());
    }
}


private static void showAdminMenu(User user) {

    boolean loggedIn = true;

    while (loggedIn) {
        System.out.println("\n========== ADMIN DASHBOARD ==========");
        System.out.println("Welcome, " + user.getUsername());
        System.out.println("1. View All Stations");
        System.out.println("2. Add New Station");
        System.out.println("3. Update Station Status");
        System.out.println("4. View All Routes");
        System.out.println("5. View All Bookings");
        System.out.println("6. Booking Statistics");
        System.out.println("7. Logout");
        System.out.print("Enter your choice: ");

        String choice = scanner.nextLine().trim();

        switch (choice) {
            case "1":
                viewAllStations();
                break;

            case "2":
                addNewStation();
                break;

            case "3":
               updateStationStatus();
                break;

            case "4":
                viewAllRoutes();
                break;

            case "5":
               viewAllBookings();
                break;

            case "6":
                viewBookingStatistics();
                break;

            case "7":
                loggedIn = false;
                System.out.println("Admin logged out successfully.");
                break;

            default:
                System.out.println("Invalid choice. Please try again.");
        }
    }
}
private static void viewAllStations() {

    System.out.println("\n========== ALL METRO STATIONS ==========");

    try {
        List<JourneyDAO.Station> stations =
                journeyDAO.getAllStationsForAdmin();

        if (stations.isEmpty()) {
            System.out.println("No stations found.");
            return;
        }

        System.out.printf(
                "%-12s %-25s %-25s %-15s%n",
                "Station ID", "Station Name", "Location", "Status"
        );

        System.out.println(
                "--------------------------------------------------------------------------"
        );

        for (JourneyDAO.Station station : stations) {
            System.out.printf(
                    "%-12d %-25s %-25s %-15s%n",
                    station.getStationId(),
                    station.getStationName(),
                    station.getLocation(),
                    station.getStatus()
            );
        }

        System.out.println("\nTotal stations: " + stations.size());

    } catch (SQLException e) {
        System.out.println(
                "Error retrieving stations: " + e.getMessage()
        );
    }
}
private static void addNewStation() {

    System.out.println("\n========== ADD NEW STATION ==========");

    try {
        System.out.print("Enter station code: ");
        String stationCode = scanner.nextLine().trim();

        System.out.print("Enter station name: ");
        String stationName = scanner.nextLine().trim();

        System.out.print("Enter station location: ");
        String location = scanner.nextLine().trim();

        boolean added = journeyDAO.addStation(
                stationCode,
                stationName,
                location
        );

        if (added) {
            System.out.println("Station added successfully!");
        } else {
            System.out.println("Station could not be added.");
        }

    } catch (IllegalArgumentException e) {
        System.out.println("Invalid input: " + e.getMessage());

    } catch (java.sql.SQLIntegrityConstraintViolationException e) {
        System.out.println(
                "Station code already exists. Please use a unique code."
        );

    } catch (SQLException e) {
        System.out.println("Database error: " + e.getMessage());
    }
}

private static void updateStationStatus() {

    System.out.println("\n========== UPDATE STATION STATUS ==========");

    try {
        List<JourneyDAO.Station> stations =
                journeyDAO.getAllStationsForAdmin();

        if (stations.isEmpty()) {
            System.out.println("No stations available.");
            return;
        }

        System.out.printf(
                "%-12s %-25s %-20s%n",
                "Station ID", "Station Name", "Current Status");

        System.out.println(
                "------------------------------------------------------------");

        for (JourneyDAO.Station station : stations) {
            System.out.printf(
                    "%-12d %-25s %-20s%n",
                    station.getStationId(),
                    station.getStationName(),
                    station.getStatus());
        }

        System.out.print("\nEnter station ID to update: ");
        String input = scanner.nextLine().trim();

        int stationId;

        try {
            stationId = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            System.out.println("Invalid station ID.");
            return;
        }

        JourneyDAO.Station selectedStation = null;

        for (JourneyDAO.Station station : stations) {
            if (station.getStationId() == stationId) {
                selectedStation = station;
                break;
            }
        }

        if (selectedStation == null) {
            System.out.println("Station not found.");
            return;
        }

        System.out.println("\nSelect new status:");
        System.out.println("1. OPERATIONAL");
        System.out.println("2. CLOSED");
        System.out.println("3. MAINTENANCE");
        System.out.print("Enter your choice: ");

        String choice = scanner.nextLine().trim();

        String newStatus;

        switch (choice) {
            case "1":
                newStatus = "OPERATIONAL";
                break;
            case "2":
                newStatus = "CLOSED";
                break;
            case "3":
                newStatus = "MAINTENANCE";
                break;
            default:
                System.out.println("Invalid status choice.");
                return;
        }

        System.out.println(
                "\nStation: " + selectedStation.getStationName());
        System.out.println(
                "Current status: " + selectedStation.getStatus());
        System.out.println("New status: " + newStatus);

        System.out.print("Confirm update? (Y/N): ");
        String confirm = scanner.nextLine().trim();

        if (!confirm.equalsIgnoreCase("Y")) {
            System.out.println("Update cancelled.");
            return;
        }

        boolean updated =
                journeyDAO.updateStationStatus(stationId, newStatus);

        if (updated) {
            System.out.println("Station status updated successfully!");
        } else {
            System.out.println("Station status was not updated.");
        }

    } catch (SQLException e) {
        System.out.println(
                "Database error: " + e.getMessage());
    } catch (IllegalArgumentException e) {
        System.out.println(
                "Invalid input: " + e.getMessage());
    }
}

private static void viewAllRoutes() {

    System.out.println("\n========== ALL METRO ROUTES ==========");

    try {
        List<String[]> routes = journeyDAO.getAllRoutesForAdmin();

        if (routes.isEmpty()) {
            System.out.println("No routes found.");
            return;
        }

        System.out.printf(
                "%-10s %-25s %-20s %-12s %-15s%n",
                "Route ID", "Route Name", "Route Type",
                "Status", "Total Stations"
        );

        System.out.println(
                "--------------------------------------------------------------------------------"
        );

        for (String[] route : routes) {
            System.out.printf(
                    "%-10s %-25s %-20s %-12s %-15s%n",
                    route[0], route[1], route[2], route[3], route[4]
            );
        }

        System.out.println("\nTotal routes: " + routes.size());

    } catch (SQLException e) {
        System.out.println(
                "Error retrieving routes: " + e.getMessage()
        );
    }
}

private static void viewAllBookings() {

    System.out.println("\n========== ALL TICKET BOOKINGS ==========");

    try {
        TicketDAO ticketDAO = new TicketDAO();
        List<Ticket> tickets = ticketDAO.getAllBookingsForAdmin();

        if (tickets.isEmpty()) {
            System.out.println("No bookings found.");
            return;
        }

        System.out.printf(
                "%-5s %-18s %-20s %-22s %-18s %-18s %-10s %-12s%n",
                "ID", "Ticket Code", "Passenger", "Route",
                "Source", "Destination", "Fare", "Status"
        );

        System.out.println(
                "--------------------------------------------------------------------------------------------------------------------------------"
        );

        for (Ticket ticket : tickets) {
            System.out.printf(
                    "%-5d %-18s %-20s %-22s %-18s %-18s %-10s %-12s%n",
                    ticket.getTicketId(),
                    ticket.getTicketCode(),
                    getDisplayValue(ticket.getPassengerId() + ""),
                    getDisplayValue(ticket.getRouteName()),
                    getDisplayValue(ticket.getSourceStation()),
                    getDisplayValue(ticket.getDestinationStation()),
                    ticket.getFare().toPlainString(),
                    ticket.getTicketStatus()
            );
        }

        System.out.println("\nTotal bookings: " + tickets.size());

    } catch (SQLException e) {
        System.out.println("Error retrieving bookings: " + e.getMessage());
    }
}

private static String getDisplayValue(String value) {
    return value == null || value.isBlank() ? "N/A" : value;
}

private static void viewBookingStatistics() {

    System.out.println("\n========== BOOKING STATISTICS ==========");

    try {
        TicketDAO ticketDAO = new TicketDAO();
        String[] stats = ticketDAO.getBookingStatistics();

        System.out.println("Total Tickets       : " + stats[0]);
        System.out.println("Booked Tickets      : " + stats[1]);
        System.out.println("Used Tickets        : " + stats[2]);
        System.out.println("Cancelled Tickets   : " + stats[3]);
        System.out.println("Expired Tickets     : " + (stats.length > 5 ? stats[5] : "0"));
        System.out.println("Face value (BOOKED + USED): Rs. " + stats[4]);
        java.math.BigDecimal[] ledger = ticketDAO.refundLedger();
        System.out.println("Fare deductions     : Rs. " + ledger[0].toPlainString());
        System.out.println("Successful refunds  : Rs. " + ledger[1].toPlainString());
        System.out.println("Cancellation charges: Rs. " + ledger[2].toPlainString());
        System.out.println("Net fare revenue    : Rs. " + ledger[3].toPlainString());

    } catch (SQLException e) {
        System.out.println(
                "Error retrieving booking statistics: " + e.getMessage()
        );
    }
}

}
