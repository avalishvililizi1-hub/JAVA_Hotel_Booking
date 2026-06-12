package hotel.file;

import hotel.model.*;

import java.io.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Handles reading and writing of reservations to/from a CSV file.
 * Demonstrates: file I/O with BufferedReader/BufferedWriter, exception handling.
 *
 * CSV format per line:
 *   reservationId,guestId,guestName,guestEmail,guestPhone,guestNationality,
 *   roomNumber,roomType,roomFloor,roomPrice,checkIn,checkOut,status,totalPrice
 */
public class FileHandler {

    private static final Logger LOGGER = Logger.getLogger(FileHandler.class.getName());
    private static final String CSV_PATH = "reservations.csv";
    private static final String HEADER =
            "reservationId,guestId,guestName,guestEmail,guestPhone,guestNationality," +
            "roomNumber,roomType,roomFloor,roomPrice,checkIn,checkOut,status,totalPrice";

    public synchronized void saveReservations(List<Reservation> reservations) {
        File file = new File(CSV_PATH);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, false))) {
            writer.write(HEADER);
            writer.newLine();
            for (Reservation r : reservations) {
                writer.write(toCsvLine(r));
                writer.newLine();
            }
            LOGGER.info("Saved " + reservations.size() + " reservations to " + CSV_PATH);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to save reservations to CSV.", e);
        }
    }

    public List<Reservation> loadReservations(List<Room> knownRooms) {
        List<Reservation> reservations = new ArrayList<>();
        File file = new File(CSV_PATH);
        if (!file.exists()) return reservations;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line = reader.readLine(); // skip header
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                try {
                    Reservation r = fromCsvLine(line, knownRooms);
                    if (r != null) reservations.add(r);
                } catch (Exception e) {
                    LOGGER.log(Level.WARNING, "Skipping malformed CSV line: " + line, e);
                }
            }
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to load reservations from CSV.", e);
        }
        return reservations;
    }

    private String toCsvLine(Reservation r) {
        return String.join(",",
                r.getReservationId(),
                r.getGuest().getGuestId(),
                escape(r.getGuest().getName()),
                escape(r.getGuest().getEmail()),
                r.getGuest().getPhone(),
                escape(r.getGuest().getNationality()),
                r.getRoom().getRoomNumber(),
                r.getRoom().getType(),
                String.valueOf(r.getRoom().getFloor()),
                String.valueOf(r.getRoom().getPricePerNight()),
                r.getCheckIn().toString(),
                r.getCheckOut().toString(),
                r.getStatus().name(),
                String.format("%.2f", r.getTotalPrice())
        );
    }

    private Reservation fromCsvLine(String line, List<Room> knownRooms) {
        String[] p = line.split(",", -1);
        if (p.length < 14) return null;

        String reservationId = p[0];
        String guestId = p[1];
        String guestName = unescape(p[2]);
        String guestEmail = unescape(p[3]);
        String guestPhone = p[4];
        String guestNationality = unescape(p[5]);
        String roomNumber = p[6];
        String roomType = p[7];
        int floor = Integer.parseInt(p[8]);
        double price = Double.parseDouble(p[9]);
        LocalDate checkIn = LocalDate.parse(p[10]);
        LocalDate checkOut = LocalDate.parse(p[11]);
        ReservationStatus status = ReservationStatus.valueOf(p[12]);
        double totalPrice = Double.parseDouble(p[13]);

        Guest guest = new Guest(guestId, guestName, guestEmail, guestPhone, guestNationality);

        // Prefer existing room from known list to preserve availability state
        Room room = knownRooms.stream()
                .filter(r -> r.getRoomNumber().equals(roomNumber))
                .findFirst()
                .orElseGet(() -> new StandardRoom(roomNumber, floor, price, 2));

        return new Reservation(reservationId, guest, room, checkIn, checkOut, status, totalPrice);
    }

    private String escape(String value) {
        if (value == null) return "";
        return value.replace(",", ";");
    }

    private String unescape(String value) {
        if (value == null) return "";
        return value.replace(";", ",");
    }

    public String getCsvPath() {
        return CSV_PATH;
    }
}
