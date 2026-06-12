package hotel.web;

import hotel.model.*;

import java.util.List;

/**
 * Hand-written JSON serializer — no external library required.
 * Demonstrates: utility class, string manipulation, encapsulation.
 */
public final class JsonUtil {

    private JsonUtil() {}

    // ─────────────────── ROOM ───────────────────

    public static String roomToJson(Room r) {
        return "{" +
            q("roomNumber")   + ":" + q(r.getRoomNumber())                    + "," +
            q("type")         + ":" + q(r.getType())                          + "," +
            q("floor")        + ":" + r.getFloor()                            + "," +
            q("pricePerNight")+ ":" + r.getPricePerNight()                    + "," +
            q("available")    + ":" + r.isAvailable()                         + "," +
            q("description")  + ":" + q(escape(r.getDescription()))           +
        "}";
    }

    // ─────────────────── GUEST ───────────────────

    public static String guestToJson(Guest g) {
        return "{" +
            q("guestId")     + ":" + q(g.getGuestId())              + "," +
            q("name")        + ":" + q(escape(g.getName()))          + "," +
            q("email")       + ":" + q(escape(g.getEmail()))         + "," +
            q("phone")       + ":" + q(escape(g.getPhone()))         + "," +
            q("nationality") + ":" + q(escape(g.getNationality()))   +
        "}";
    }

    // ─────────────────── RESERVATION ───────────────────

    public static String reservationToJson(Reservation r) {
        return "{" +
            q("reservationId") + ":" + q(r.getReservationId())               + "," +
            q("guestId")       + ":" + q(r.getGuest().getGuestId())          + "," +
            q("guestName")     + ":" + q(escape(r.getGuest().getName()))     + "," +
            q("roomNumber")    + ":" + q(r.getRoom().getRoomNumber())         + "," +
            q("roomType")      + ":" + q(r.getRoom().getType())               + "," +
            q("checkIn")       + ":" + q(r.getCheckIn().toString())           + "," +
            q("checkOut")      + ":" + q(r.getCheckOut().toString())          + "," +
            q("nights")        + ":" + r.getNights()                          + "," +
            q("totalPrice")    + ":" + r.getTotalPrice()                      + "," +
            q("status")        + ":" + q(r.getStatus().name())                +
        "}";
    }

    // ─────────────────── LIST HELPERS ───────────────────

    public static <T> String listToJson(List<T> items, java.util.function.Function<T, String> mapper) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            sb.append(mapper.apply(items.get(i)));
            if (i < items.size() - 1) sb.append(",");
        }
        sb.append("]");
        return sb.toString();
    }

    public static String ok(String message) {
        return "{" + q("message") + ":" + q(escape(message)) + "}";
    }

    public static String error(String message) {
        return "{" + q("error") + ":" + q(escape(message)) + "}";
    }

    // ─────────────────── UTILITY ───────────────────

    /** Wraps value in JSON double-quotes */
    private static String q(String value) {
        return "\"" + value + "\"";
    }

    /** Escapes special JSON characters */
    private static String escape(String value) {
        if (value == null) return "";
        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t");
    }
}
