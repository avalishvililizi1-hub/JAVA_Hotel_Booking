package hotel.db;

import hotel.model.*;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Manages all SQLite database operations.
 * Demonstrates: database integration, CRUD operations, exception handling.
 */
public class DatabaseManager {

    private static final Logger LOGGER = Logger.getLogger(DatabaseManager.class.getName());
    private static final String DB_URL = "jdbc:sqlite:hotel.db";
    private static DatabaseManager instance;

    private DatabaseManager() {
        initializeDatabase();
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    private void initializeDatabase() {
        String createGuests = """
                CREATE TABLE IF NOT EXISTS guests (
                    guest_id   TEXT PRIMARY KEY,
                    name       TEXT NOT NULL,
                    email      TEXT NOT NULL,
                    phone      TEXT NOT NULL,
                    nationality TEXT NOT NULL
                )""";

        String createRooms = """
                CREATE TABLE IF NOT EXISTS rooms (
                    room_number  TEXT PRIMARY KEY,
                    floor        INTEGER NOT NULL,
                    price        REAL NOT NULL,
                    type         TEXT NOT NULL,
                    available    INTEGER NOT NULL DEFAULT 1,
                    extra_field  TEXT
                )""";

        String createReservations = """
                CREATE TABLE IF NOT EXISTS reservations (
                    reservation_id TEXT PRIMARY KEY,
                    guest_id       TEXT NOT NULL,
                    room_number    TEXT NOT NULL,
                    check_in       TEXT NOT NULL,
                    check_out      TEXT NOT NULL,
                    status         TEXT NOT NULL,
                    total_price    REAL NOT NULL,
                    FOREIGN KEY (guest_id)    REFERENCES guests(guest_id),
                    FOREIGN KEY (room_number) REFERENCES rooms(room_number)
                )""";

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(createGuests);
            stmt.execute(createRooms);
            stmt.execute(createReservations);
            LOGGER.info("Database initialized successfully.");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Failed to initialize database.", e);
        }
    }

    // ─────────────────────────── GUEST CRUD ───────────────────────────

    public boolean insertGuest(Guest guest) {
        String sql = "INSERT OR IGNORE INTO guests VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, guest.getGuestId());
            ps.setString(2, guest.getName());
            ps.setString(3, guest.getEmail());
            ps.setString(4, guest.getPhone());
            ps.setString(5, guest.getNationality());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "insertGuest failed.", e);
            return false;
        }
    }

    public List<Guest> getAllGuests() {
        List<Guest> guests = new ArrayList<>();
        String sql = "SELECT * FROM guests";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                guests.add(new Guest(
                        rs.getString("guest_id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getString("nationality")
                ));
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "getAllGuests failed.", e);
        }
        return guests;
    }

    public Guest getGuestById(String guestId) {
        String sql = "SELECT * FROM guests WHERE guest_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, guestId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new Guest(
                        rs.getString("guest_id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getString("nationality")
                );
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "getGuestById failed.", e);
        }
        return null;
    }

    public boolean updateGuest(Guest guest) {
        String sql = "UPDATE guests SET name=?, email=?, phone=?, nationality=? WHERE guest_id=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, guest.getName());
            ps.setString(2, guest.getEmail());
            ps.setString(3, guest.getPhone());
            ps.setString(4, guest.getNationality());
            ps.setString(5, guest.getGuestId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "updateGuest failed.", e);
            return false;
        }
    }

    public boolean deleteGuest(String guestId) {
        String sql = "DELETE FROM guests WHERE guest_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, guestId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "deleteGuest failed.", e);
            return false;
        }
    }

    public List<Guest> searchGuests(String query) {
        List<Guest> result = new ArrayList<>();
        String sql = "SELECT * FROM guests WHERE name LIKE ? OR email LIKE ? OR guest_id LIKE ?";
        String pattern = "%" + query + "%";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(new Guest(
                        rs.getString("guest_id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getString("nationality")
                ));
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "searchGuests failed.", e);
        }
        return result;
    }

    // ─────────────────────────── ROOM CRUD ───────────────────────────

    public boolean insertRoom(Room room) {
        String sql = "INSERT OR IGNORE INTO rooms VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, room.getRoomNumber());
            ps.setInt(2, room.getFloor());
            ps.setDouble(3, room.getPricePerNight());
            ps.setString(4, room.getType());
            ps.setInt(5, room.isAvailable() ? 1 : 0);
            ps.setString(6, getExtraField(room));
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "insertRoom failed.", e);
            return false;
        }
    }

    private String getExtraField(Room room) {
        if (room instanceof DeluxeRoom dr) return dr.isHasSeaView() ? "sea_view" : "city_view";
        if (room instanceof Suite s) return s.getNumRooms() + "," + s.isHasJacuzzi();
        if (room instanceof StandardRoom sr) return String.valueOf(sr.getMaxOccupancy());
        return "";
    }

    public List<Room> getAllRooms() {
        List<Room> rooms = new ArrayList<>();
        String sql = "SELECT * FROM rooms";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                rooms.add(buildRoom(rs));
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "getAllRooms failed.", e);
        }
        return rooms;
    }

    private Room buildRoom(ResultSet rs) throws SQLException {
        String number = rs.getString("room_number");
        int floor = rs.getInt("floor");
        double price = rs.getDouble("price");
        String type = rs.getString("type");
        boolean available = rs.getInt("available") == 1;
        String extra = rs.getString("extra_field");

        Room room = switch (type) {
            case "Deluxe" -> new DeluxeRoom(number, floor, price, "sea_view".equals(extra));
            case "Suite" -> {
                String[] parts = extra != null ? extra.split(",") : new String[]{"2", "false"};
                int numRooms = Integer.parseInt(parts[0]);
                boolean jacuzzi = Boolean.parseBoolean(parts.length > 1 ? parts[1] : "false");
                yield new Suite(number, floor, price, numRooms, jacuzzi);
            }
            default -> {
                int occ = 2;
                try { occ = extra != null ? Integer.parseInt(extra) : 2; } catch (NumberFormatException ignored) {}
                yield new StandardRoom(number, floor, price, occ);
            }
        };
        room.setAvailable(available);
        return room;
    }

    public boolean updateRoomAvailability(String roomNumber, boolean available) {
        String sql = "UPDATE rooms SET available=? WHERE room_number=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, available ? 1 : 0);
            ps.setString(2, roomNumber);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "updateRoomAvailability failed.", e);
            return false;
        }
    }

    public boolean updateRoom(Room room) {
        String sql = "UPDATE rooms SET floor=?, price=?, type=?, available=?, extra_field=? WHERE room_number=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, room.getFloor());
            ps.setDouble(2, room.getPricePerNight());
            ps.setString(3, room.getType());
            ps.setInt(4, room.isAvailable() ? 1 : 0);
            ps.setString(5, getExtraField(room));
            ps.setString(6, room.getRoomNumber());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "updateRoom failed.", e);
            return false;
        }
    }

    public boolean deleteRoom(String roomNumber) {
        String sql = "DELETE FROM rooms WHERE room_number = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, roomNumber);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "deleteRoom failed.", e);
            return false;
        }
    }

    // ─────────────────────── RESERVATION CRUD ───────────────────────

    public boolean insertReservation(Reservation r) {
        String sql = "INSERT OR IGNORE INTO reservations VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, r.getReservationId());
            ps.setString(2, r.getGuest().getGuestId());
            ps.setString(3, r.getRoom().getRoomNumber());
            ps.setString(4, r.getCheckIn().toString());
            ps.setString(5, r.getCheckOut().toString());
            ps.setString(6, r.getStatus().name());
            ps.setDouble(7, r.getTotalPrice());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "insertReservation failed.", e);
            return false;
        }
    }

    public List<Reservation> getAllReservations(List<Guest> guests, List<Room> rooms) {
        List<Reservation> reservations = new ArrayList<>();
        String sql = "SELECT * FROM reservations";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String guestId = rs.getString("guest_id");
                String roomNumber = rs.getString("room_number");
                Guest g = guests.stream().filter(x -> x.getGuestId().equals(guestId)).findFirst().orElse(null);
                Room r = rooms.stream().filter(x -> x.getRoomNumber().equals(roomNumber)).findFirst().orElse(null);
                if (g != null && r != null) {
                    reservations.add(new Reservation(
                            rs.getString("reservation_id"), g, r,
                            LocalDate.parse(rs.getString("check_in")),
                            LocalDate.parse(rs.getString("check_out")),
                            ReservationStatus.valueOf(rs.getString("status")),
                            rs.getDouble("total_price")
                    ));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "getAllReservations failed.", e);
        }
        return reservations;
    }

    public boolean updateReservationStatus(String reservationId, ReservationStatus status) {
        String sql = "UPDATE reservations SET status=? WHERE reservation_id=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, reservationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "updateReservationStatus failed.", e);
            return false;
        }
    }

    public boolean deleteReservation(String reservationId) {
        String sql = "DELETE FROM reservations WHERE reservation_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, reservationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "deleteReservation failed.", e);
            return false;
        }
    }

    public List<Reservation> searchReservations(String query, List<Guest> guests, List<Room> rooms) {
        List<Reservation> result = new ArrayList<>();
        String sql = "SELECT * FROM reservations WHERE reservation_id LIKE ? OR guest_id LIKE ? OR room_number LIKE ? OR status LIKE ?";
        String pattern = "%" + query + "%";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 1; i <= 4; i++) ps.setString(i, pattern);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String guestId = rs.getString("guest_id");
                String roomNumber = rs.getString("room_number");
                Guest g = guests.stream().filter(x -> x.getGuestId().equals(guestId)).findFirst().orElse(null);
                Room r = rooms.stream().filter(x -> x.getRoomNumber().equals(roomNumber)).findFirst().orElse(null);
                if (g != null && r != null) {
                    result.add(new Reservation(
                            rs.getString("reservation_id"), g, r,
                            LocalDate.parse(rs.getString("check_in")),
                            LocalDate.parse(rs.getString("check_out")),
                            ReservationStatus.valueOf(rs.getString("status")),
                            rs.getDouble("total_price")
                    ));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "searchReservations failed.", e);
        }
        return result;
    }
}
