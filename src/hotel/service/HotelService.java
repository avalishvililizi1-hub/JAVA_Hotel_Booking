package hotel.service;

import hotel.db.DatabaseManager;
import hotel.exception.RoomNotAvailableException;
import hotel.interfaces.Reportable;
import hotel.model.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Manages rooms and guests. Acts as the primary hotel data service.
 * Demonstrates: collections (ArrayList, HashMap), Reportable interface, encapsulation.
 */
public class HotelService implements Reportable {

    private final List<Room> rooms = new ArrayList<>();
    private final Map<String, Guest> guests = new HashMap<>();
    private final DatabaseManager db;

    public HotelService(DatabaseManager db) {
        this.db = db;
        loadFromDatabase();
    }

    private void loadFromDatabase() {
        rooms.clear();
        rooms.addAll(db.getAllRooms());

        guests.clear();
        db.getAllGuests().forEach(g -> guests.put(g.getGuestId(), g));

        // Seed demo data if empty
        if (rooms.isEmpty()) {
            seedRooms();
        }
    }

    private void seedRooms() {
        List<Room> seeds = List.of(
            new StandardRoom("101", 1, 89.00, 2),
            new StandardRoom("102", 1, 89.00, 1),
            new StandardRoom("103", 1, 99.00, 2),
            new DeluxeRoom("201", 2, 149.00, false),
            new DeluxeRoom("202", 2, 149.00, true),
            new DeluxeRoom("203", 2, 149.00, true),
            new Suite("301", 3, 250.00, 2, false),
            new Suite("302", 3, 300.00, 3, true),
            new StandardRoom("104", 1, 89.00, 2),
            new DeluxeRoom("204", 2, 149.00, false)
        );
        for (Room room : seeds) {
            db.insertRoom(room);
            rooms.add(room);
        }
    }

    // ─────────────────── ROOM OPERATIONS ───────────────────

    public List<Room> getAllRooms() {
        return new ArrayList<>(rooms);
    }

    public List<Room> getAvailableRooms() {
        return rooms.stream().filter(Room::isAvailable).collect(Collectors.toList());
    }

    public Room getRoomByNumber(String number) {
        return rooms.stream()
                .filter(r -> r.getRoomNumber().equals(number))
                .findFirst()
                .orElse(null);
    }

    public void addRoom(Room room) {
        db.insertRoom(room);
        rooms.add(room);
    }

    public boolean updateRoom(Room room) {
        boolean updated = db.updateRoom(room);
        if (updated) {
            rooms.replaceAll(r -> r.getRoomNumber().equals(room.getRoomNumber()) ? room : r);
        }
        return updated;
    }

    public boolean deleteRoom(String roomNumber) {
        boolean deleted = db.deleteRoom(roomNumber);
        if (deleted) {
            rooms.removeIf(r -> r.getRoomNumber().equals(roomNumber));
        }
        return deleted;
    }

    public void reserveRoom(String roomNumber) throws RoomNotAvailableException {
        Room room = getRoomByNumber(roomNumber);
        if (room == null) throw new RoomNotAvailableException(roomNumber, "Room not found: " + roomNumber);
        room.reserve();
        db.updateRoomAvailability(roomNumber, false);
    }

    public void releaseRoom(String roomNumber) {
        Room room = getRoomByNumber(roomNumber);
        if (room != null) {
            room.release();
            db.updateRoomAvailability(roomNumber, true);
        }
    }

    // ─────────────────── GUEST OPERATIONS ───────────────────

    public List<Guest> getAllGuests() {
        return new ArrayList<>(guests.values());
    }

    public Guest getGuestById(String guestId) {
        return guests.get(guestId);
    }

    public void addGuest(Guest guest) {
        db.insertGuest(guest);
        guests.put(guest.getGuestId(), guest);
    }

    public boolean updateGuest(Guest guest) {
        boolean updated = db.updateGuest(guest);
        if (updated) guests.put(guest.getGuestId(), guest);
        return updated;
    }

    public boolean deleteGuest(String guestId) {
        boolean deleted = db.deleteGuest(guestId);
        if (deleted) guests.remove(guestId);
        return deleted;
    }

    public List<Guest> searchGuests(String query) {
        return db.searchGuests(query);
    }

    // ─────────────────── REPORT ───────────────────

    @Override
    public String generateReport() {
        long available = rooms.stream().filter(Room::isAvailable).count();
        long occupied = rooms.size() - available;
        double occupancyRate = rooms.isEmpty() ? 0 : (occupied * 100.0 / rooms.size());

        Map<String, Long> byType = rooms.stream()
                .collect(Collectors.groupingBy(Room::getType, Collectors.counting()));

        StringBuilder sb = new StringBuilder();
        sb.append("═══════════════════════════════════════════\n");
        sb.append("           HOTEL INVENTORY REPORT          \n");
        sb.append("═══════════════════════════════════════════\n");
        sb.append(String.format("  Total Rooms    : %d%n", rooms.size()));
        sb.append(String.format("  Available      : %d%n", available));
        sb.append(String.format("  Occupied       : %d%n", occupied));
        sb.append(String.format("  Occupancy Rate : %.1f%%%n", occupancyRate));
        sb.append("  ─────────────────────────────────────\n");
        sb.append("  Breakdown by Type:\n");
        byType.forEach((type, count) ->
            sb.append(String.format("    %-12s : %d rooms%n", type, count)));
        sb.append(String.format("  Total Guests   : %d%n", guests.size()));
        sb.append("═══════════════════════════════════════════\n");
        return sb.toString();
    }

    public void refresh() {
        loadFromDatabase();
    }
}
