package hotel.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Represents a hotel reservation linking a Guest to a Room.
 * Demonstrates: encapsulation, composition, use of Java time API.
 */
public class Reservation {

    private String reservationId;
    private Guest guest;
    private Room room;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private ReservationStatus status;
    private double totalPrice;

    public Reservation(Guest guest, Room room, LocalDate checkIn, LocalDate checkOut) {
        this.reservationId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.guest = guest;
        this.room = room;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.status = ReservationStatus.PENDING;
        this.totalPrice = calculateTotal();
    }

    // Constructor for loading from storage
    public Reservation(String reservationId, Guest guest, Room room,
                       LocalDate checkIn, LocalDate checkOut,
                       ReservationStatus status, double totalPrice) {
        this.reservationId = reservationId;
        this.guest = guest;
        this.room = room;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.status = status;
        this.totalPrice = totalPrice;
    }

    public int getNights() {
        return (int) ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    public double calculateTotal() {
        return room.calculatePrice(getNights());
    }

    public void recalculateTotal() {
        this.totalPrice = calculateTotal();
    }

    // Getters and setters
    public String getReservationId() { return reservationId; }
    public void setReservationId(String reservationId) { this.reservationId = reservationId; }

    public Guest getGuest() { return guest; }
    public void setGuest(Guest guest) { this.guest = guest; }

    public Room getRoom() { return room; }
    public void setRoom(Room room) { this.room = room; }

    public LocalDate getCheckIn() { return checkIn; }
    public void setCheckIn(LocalDate checkIn) { this.checkIn = checkIn; }

    public LocalDate getCheckOut() { return checkOut; }
    public void setCheckOut(LocalDate checkOut) { this.checkOut = checkOut; }

    public ReservationStatus getStatus() { return status; }
    public void setStatus(ReservationStatus status) { this.status = status; }

    public double getTotalPrice() { return totalPrice; }
    public void setTotalPrice(double totalPrice) { this.totalPrice = totalPrice; }

    @Override
    public String toString() {
        return String.format("Reservation[%s] Guest: %s | Room: %s | %s → %s | %d nights | $%.2f | %s",
                reservationId, guest.getName(), room.getRoomNumber(),
                checkIn, checkOut, getNights(), totalPrice, status);
    }
}
