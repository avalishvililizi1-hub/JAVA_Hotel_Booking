package hotel.web.handler;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import hotel.exception.InvalidReservationException;
import hotel.exception.RoomNotAvailableException;
import hotel.model.*;
import hotel.service.HotelService;
import hotel.service.ReservationService;
import hotel.web.JsonUtil;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Map;

/**
 * REST handler for /api/reservations
 *
 * GET    /api/reservations                → list all
 * GET    /api/reservations/search?q=...   → search
 * POST   /api/reservations                → create
 * PUT    /api/reservations/{id}/status    → update status
 * DELETE /api/reservations/{id}           → cancel
 */
public class ReservationHandler extends BaseHandler implements HttpHandler {

    private final ReservationService reservationService;
    private final HotelService hotelService;

    public ReservationHandler(ReservationService reservationService, HotelService hotelService) {
        this.reservationService = reservationService;
        this.hotelService = hotelService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path   = exchange.getRequestURI().getPath();

        if ("OPTIONS".equals(method)) { handleOptions(exchange); return; }

        try {
            if ("GET".equals(method) && path.equals("/api/reservations")) {
                listReservations(exchange);
            } else if ("GET".equals(method) && path.equals("/api/reservations/search")) {
                searchReservations(exchange);
            } else if ("POST".equals(method) && path.equals("/api/reservations")) {
                createReservation(exchange);
            } else if ("PUT".equals(method) && path.endsWith("/status")) {
                // /api/reservations/{id}/status
                String[] parts = path.split("/");
                String id = parts.length >= 4 ? parts[3] : "";
                updateStatus(exchange, id);
            } else if ("DELETE".equals(method) && path.startsWith("/api/reservations/")) {
                cancelReservation(exchange, lastSegment(path));
            } else {
                sendError(exchange, 404, "Not found");
            }
        } catch (Exception e) {
            sendError(exchange, 500, e.getMessage());
        }
    }

    private void listReservations(HttpExchange ex) throws IOException {
        String json = JsonUtil.listToJson(reservationService.getAllReservations(), JsonUtil::reservationToJson);
        sendJson(ex, 200, json);
    }

    private void searchReservations(HttpExchange ex) throws IOException {
        String q = queryParam(ex, "q");
        if (q == null || q.isBlank()) { listReservations(ex); return; }
        sendJson(ex, 200, JsonUtil.listToJson(reservationService.searchReservations(q), JsonUtil::reservationToJson));
    }

    private void createReservation(HttpExchange ex) throws IOException {
        Map<String, String> body = parseJson(readBody(ex));
        String guestId   = body.getOrDefault("guestId", "").trim();
        String roomNumber = body.getOrDefault("roomNumber", "").trim();
        String checkInStr  = body.getOrDefault("checkIn", "").trim();
        String checkOutStr = body.getOrDefault("checkOut", "").trim();

        if (guestId.isEmpty() || roomNumber.isEmpty() || checkInStr.isEmpty() || checkOutStr.isEmpty()) {
            sendError(ex, 400, "guestId, roomNumber, checkIn, checkOut are all required"); return;
        }

        Guest guest = hotelService.getGuestById(guestId);
        if (guest == null) { sendError(ex, 404, "Guest not found: " + guestId); return; }

        LocalDate checkIn, checkOut;
        try {
            checkIn  = LocalDate.parse(checkInStr);
            checkOut = LocalDate.parse(checkOutStr);
        } catch (Exception e) {
            sendError(ex, 400, "Invalid date format. Use YYYY-MM-DD."); return;
        }

        try {
            Reservation res = reservationService.createReservation(guest, roomNumber, checkIn, checkOut);
            sendJson(ex, 201, JsonUtil.reservationToJson(res));
        } catch (RoomNotAvailableException | InvalidReservationException e) {
            sendError(ex, 409, e.getMessage());
        }
    }

    private void updateStatus(HttpExchange ex, String reservationId) throws IOException {
        Map<String, String> body = parseJson(readBody(ex));
        String statusStr = body.getOrDefault("status", "").trim().toUpperCase();

        ReservationStatus status;
        try {
            status = ReservationStatus.valueOf(statusStr);
        } catch (IllegalArgumentException e) {
            sendError(ex, 400, "Invalid status: " + statusStr); return;
        }

        try {
            reservationService.updateStatus(reservationId, status);
            Reservation r = reservationService.getReservationById(reservationId);
            if (r != null) sendJson(ex, 200, JsonUtil.reservationToJson(r));
            else sendOk(ex, "Status updated.");
        } catch (InvalidReservationException e) {
            sendError(ex, 409, e.getMessage());
        }
    }

    private void cancelReservation(HttpExchange ex, String reservationId) throws IOException {
        try {
            reservationService.cancelReservation(reservationId);
            sendOk(ex, "Reservation " + reservationId + " cancelled.");
        } catch (InvalidReservationException e) {
            sendError(ex, 404, e.getMessage());
        }
    }
}
