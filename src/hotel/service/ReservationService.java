package hotel.service;

import hotel.db.DatabaseManager;
import hotel.exception.InvalidReservationException;
import hotel.exception.RoomNotAvailableException;
import hotel.file.FileHandler;
import hotel.interfaces.Reportable;
import hotel.model.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Manages all reservation operations, coordinating between the DB, file storage, and hotel service.
 * Demonstrates: service layer, exception handling, polymorphism through Reportable.
 */
public class ReservationService implements Reportable {

    private final List<Reservation> reservations = new ArrayList<>();
    private final DatabaseManager db;
    private final HotelService hotelService;
    private final FileHandler fileHandler;

    public ReservationService(DatabaseManager db, HotelService hotelService, FileHandler fileHandler) {
        this.db = db;
        this.hotelService = hotelService;
        this.fileHandler = fileHandler;
        loadFromDatabase();
    }

    private void loadFromDatabase() {
        reservations.clear();
        List<Guest> guests = hotelService.getAllGuests();
        List<Room> rooms = hotelService.getAllRooms();
        reservations.addAll(db.getAllReservations(guests, rooms));
    }

    // ─────────────────── CREATE ───────────────────

    public Reservation createReservation(Guest guest, String roomNumber, LocalDate checkIn, LocalDate checkOut)
            throws RoomNotAvailableException, InvalidReservationException {

        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            throw new InvalidReservationException("Check-out date must be after check-in date.");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new InvalidReservationException("Check-in date cannot be in the past.");
        }

        Room room = hotelService.getRoomByNumber(roomNumber);
        if (room == null) {
            throw new RoomNotAvailableException(roomNumber, "Room not found: " + roomNumber);
        }

        hotelService.reserveRoom(roomNumber);

        // Ensure guest exists in DB
        if (hotelService.getGuestById(guest.getGuestId()) == null) {
            hotelService.addGuest(guest);
        }

        Reservation reservation = new Reservation(guest, room, checkIn, checkOut);
        reservation.setStatus(ReservationStatus.CONFIRMED);

        db.insertReservation(reservation);
        reservations.add(reservation);
        return reservation;
    }

    // ─────────────────── READ ───────────────────

    public List<Reservation> getAllReservations() {
        return new ArrayList<>(reservations);
    }

    public Reservation getReservationById(String id) {
        return reservations.stream()
                .filter(r -> r.getReservationId().equals(id))
                .findFirst()
                .orElse(null);
    }

    public List<Reservation> getReservationsByGuest(String guestId) {
        return reservations.stream()
                .filter(r -> r.getGuest().getGuestId().equals(guestId))
                .collect(Collectors.toList());
    }

    public List<Reservation> searchReservations(String query) {
        List<Room> rooms = hotelService.getAllRooms();
        List<Guest> guests = hotelService.getAllGuests();
        return db.searchReservations(query, guests, rooms);
    }

    // ─────────────────── UPDATE ───────────────────

    public boolean updateStatus(String reservationId, ReservationStatus newStatus)
            throws InvalidReservationException {

        Reservation r = getReservationById(reservationId);
        if (r == null) {
            throw new InvalidReservationException(reservationId, "Reservation not found: " + reservationId);
        }

        ReservationStatus old = r.getStatus();
        r.setStatus(newStatus);

        // Release room when cancelling or completing
        if ((newStatus == ReservationStatus.CANCELLED || newStatus == ReservationStatus.COMPLETED)
                && old == ReservationStatus.CONFIRMED) {
            hotelService.releaseRoom(r.getRoom().getRoomNumber());
        }
        // Re-reserve if going back to confirmed
        if (newStatus == ReservationStatus.CONFIRMED && old != ReservationStatus.CONFIRMED) {
            try {
                hotelService.reserveRoom(r.getRoom().getRoomNumber());
            } catch (RoomNotAvailableException e) {
                r.setStatus(old);
                throw new InvalidReservationException(reservationId, "Cannot confirm: room is occupied.");
            }
        }

        return db.updateReservationStatus(reservationId, newStatus);
    }

    // ─────────────────── DELETE ───────────────────

    public boolean cancelReservation(String reservationId) throws InvalidReservationException {
        Reservation r = getReservationById(reservationId);
        if (r == null) {
            throw new InvalidReservationException(reservationId, "Reservation not found: " + reservationId);
        }
        if (r.getStatus() == ReservationStatus.CONFIRMED) {
            hotelService.releaseRoom(r.getRoom().getRoomNumber());
        }
        r.setStatus(ReservationStatus.CANCELLED);
        db.updateReservationStatus(reservationId, ReservationStatus.CANCELLED);
        reservations.removeIf(res -> res.getReservationId().equals(reservationId));
        return db.deleteReservation(reservationId);
    }

    // ─────────────────── FILE SAVE / LOAD ───────────────────

    public synchronized void saveToFile() {
        fileHandler.saveReservations(reservations);
    }

    public void loadFromFile() {
        List<Room> rooms = hotelService.getAllRooms();
        List<Reservation> fromFile = fileHandler.loadReservations(rooms);
        for (Reservation r : fromFile) {
            boolean alreadyExists = reservations.stream()
                    .anyMatch(x -> x.getReservationId().equals(r.getReservationId()));
            if (!alreadyExists) {
                reservations.add(r);
            }
        }
    }

    // ─────────────────── REPORT ───────────────────

    @Override
    public String generateReport() {
        long confirmed = reservations.stream().filter(r -> r.getStatus() == ReservationStatus.CONFIRMED).count();
        long pending   = reservations.stream().filter(r -> r.getStatus() == ReservationStatus.PENDING).count();
        long cancelled = reservations.stream().filter(r -> r.getStatus() == ReservationStatus.CANCELLED).count();
        long completed = reservations.stream().filter(r -> r.getStatus() == ReservationStatus.COMPLETED).count();
        double totalRevenue = reservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.COMPLETED)
                .mapToDouble(Reservation::getTotalPrice)
                .sum();

        StringBuilder sb = new StringBuilder();
        sb.append("═══════════════════════════════════════════\n");
        sb.append("         RESERVATION SUMMARY REPORT        \n");
        sb.append("═══════════════════════════════════════════\n");
        sb.append(String.format("  Total Reservations : %d%n", reservations.size()));
        sb.append(String.format("  Confirmed          : %d%n", confirmed));
        sb.append(String.format("  Pending            : %d%n", pending));
        sb.append(String.format("  Cancelled          : %d%n", cancelled));
        sb.append(String.format("  Completed          : %d%n", completed));
        sb.append("  ─────────────────────────────────────\n");
        sb.append(String.format("  Total Revenue      : $%.2f%n", totalRevenue));
        sb.append("═══════════════════════════════════════════\n");
        return sb.toString();
    }

    public void refresh() {
        loadFromDatabase();
    }
}
