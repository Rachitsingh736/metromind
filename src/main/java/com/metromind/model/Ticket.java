
package com.metromind.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.metromind.service.TicketValidityService;

public class Ticket {

    private final int ticketId;
    private final String ticketCode;
    private final int passengerId;
    private final int journeyId;
    private final BigDecimal fare;
    private final String ticketStatus;
    private final LocalDateTime bookedAt;

    // New fields
    private final String routeName;
    private final String sourceStation;
    private final String destinationStation;
    private final LocalDateTime expiresAt;

    public Ticket(
            int ticketId,
            String ticketCode,
            int passengerId,
            int journeyId,
            BigDecimal fare,
            String ticketStatus,
            LocalDateTime bookedAt,
            String routeName,
            String sourceStation,
            String destinationStation) {
        this(ticketId, ticketCode, passengerId, journeyId, fare, ticketStatus, bookedAt,
                routeName, sourceStation, destinationStation,
                TicketValidityService.expiresAt(bookedAt));
    }

    public Ticket(
            int ticketId,
            String ticketCode,
            int passengerId,
            int journeyId,
            BigDecimal fare,
            String ticketStatus,
            LocalDateTime bookedAt,
            String routeName,
            String sourceStation,
            String destinationStation,
            LocalDateTime expiresAt) {

        this.ticketId = ticketId;
        this.ticketCode = ticketCode;
        this.passengerId = passengerId;
        this.journeyId = journeyId;
        this.fare = fare;
        this.ticketStatus = ticketStatus;
        this.bookedAt = bookedAt;
        this.routeName = routeName;
        this.sourceStation = sourceStation;
        this.destinationStation = destinationStation;
        this.expiresAt = expiresAt;
    }

    public int getTicketId() {
        return ticketId;
    }

    public String getTicketCode() {
        return ticketCode;
    }

    public int getPassengerId() {
        return passengerId;
    }

    public int getJourneyId() {
        return journeyId;
    }

    public BigDecimal getFare() {
        return fare;
    }

    public String getTicketStatus() {
        return ticketStatus;
    }

    public LocalDateTime getBookedAt() {
        return bookedAt;
    }

    // New getters
    public String getRouteName() {
        return routeName;
    }

    public String getSourceStation() {
        return sourceStation;
    }

    public String getDestinationStation() {
        return destinationStation;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    @Override
    public String toString() {
        return "========== TICKET DETAILS ==========\n"
                + "Ticket ID        : " + ticketId + "\n"
                + "Ticket Code      : " + ticketCode + "\n"
                + "Passenger ID     : " + passengerId + "\n"
                + "Journey ID       : " + journeyId + "\n"
                + "Route            : " + routeName + "\n"
                + "Source Station   : " + sourceStation + "\n"
                + "Destination      : " + destinationStation + "\n"
                + "Fare             : Rs. " + fare + "\n"
                + "Status           : " + ticketStatus + "\n"
                + "Booked At        : " + bookedAt + "\n"
                + "====================================";
    }
}
