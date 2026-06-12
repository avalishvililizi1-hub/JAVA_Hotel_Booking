package hotel.web.handler;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import hotel.model.Guest;
import hotel.service.HotelService;
import hotel.web.JsonUtil;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * REST handler for /api/guests
 *
 * GET    /api/guests              → list all guests
 * GET    /api/guests/search?q=... → search guests
 * POST   /api/guests              → add guest
 * PUT    /api/guests/{id}         → update guest
 * DELETE /api/guests/{id}         → delete guest
 */
public class GuestHandler extends BaseHandler implements HttpHandler {

    private final HotelService hotelService;

    public GuestHandler(HotelService hotelService) {
        this.hotelService = hotelService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path   = exchange.getRequestURI().getPath();

        if ("OPTIONS".equals(method)) { handleOptions(exchange); return; }

        try {
            if ("GET".equals(method) && path.equals("/api/guests")) {
                listGuests(exchange);
            } else if ("GET".equals(method) && path.equals("/api/guests/search")) {
                searchGuests(exchange);
            } else if ("POST".equals(method) && path.equals("/api/guests")) {
                addGuest(exchange);
            } else if ("PUT".equals(method) && path.startsWith("/api/guests/")) {
                updateGuest(exchange, lastSegment(path));
            } else if ("DELETE".equals(method) && path.startsWith("/api/guests/")) {
                deleteGuest(exchange, lastSegment(path));
            } else {
                sendError(exchange, 404, "Not found");
            }
        } catch (Exception e) {
            sendError(exchange, 500, e.getMessage());
        }
    }

    private void listGuests(HttpExchange ex) throws IOException {
        String json = JsonUtil.listToJson(hotelService.getAllGuests(), JsonUtil::guestToJson);
        sendJson(ex, 200, json);
    }

    private void searchGuests(HttpExchange ex) throws IOException {
        String q = queryParam(ex, "q");
        if (q == null || q.isBlank()) { listGuests(ex); return; }
        List<Guest> results = hotelService.searchGuests(q);
        sendJson(ex, 200, JsonUtil.listToJson(results, JsonUtil::guestToJson));
    }

    private void addGuest(HttpExchange ex) throws IOException {
        Map<String, String> body = parseJson(readBody(ex));
        String name  = body.getOrDefault("name", "").trim();
        String email = body.getOrDefault("email", "").trim();
        String phone = body.getOrDefault("phone", "").trim();
        String nat   = body.getOrDefault("nationality", "").trim();

        if (name.isEmpty() || email.isEmpty()) {
            sendError(ex, 400, "name and email are required"); return;
        }

        Guest guest = new Guest(name, email, phone, nat);
        hotelService.addGuest(guest);
        sendJson(ex, 201, JsonUtil.guestToJson(guest));
    }

    private void updateGuest(HttpExchange ex, String guestId) throws IOException {
        Guest guest = hotelService.getGuestById(guestId);
        if (guest == null) { sendError(ex, 404, "Guest not found: " + guestId); return; }

        Map<String, String> body = parseJson(readBody(ex));
        if (body.containsKey("name"))        guest.setName(body.get("name"));
        if (body.containsKey("email"))       guest.setEmail(body.get("email"));
        if (body.containsKey("phone"))       guest.setPhone(body.get("phone"));
        if (body.containsKey("nationality")) guest.setNationality(body.get("nationality"));

        hotelService.updateGuest(guest);
        sendJson(ex, 200, JsonUtil.guestToJson(guest));
    }

    private void deleteGuest(HttpExchange ex, String guestId) throws IOException {
        if (hotelService.getGuestById(guestId) == null) {
            sendError(ex, 404, "Guest not found: " + guestId); return;
        }
        hotelService.deleteGuest(guestId);
        sendOk(ex, "Guest deleted.");
    }
}
