package hotel.web.handler;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import hotel.model.*;
import hotel.service.HotelService;
import hotel.web.JsonUtil;

import java.io.IOException;
import java.util.Map;

/**
 * REST handler for /api/rooms
 *
 * GET    /api/rooms           → list all rooms
 * POST   /api/rooms           → add a room
 * PUT    /api/rooms/{number}  → update price/floor
 * DELETE /api/rooms/{number}  → delete room
 */
public class RoomHandler extends BaseHandler implements HttpHandler {

    private final HotelService hotelService;

    public RoomHandler(HotelService hotelService) {
        this.hotelService = hotelService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path   = exchange.getRequestURI().getPath();

        if ("OPTIONS".equals(method)) { handleOptions(exchange); return; }

        try {
            if ("GET".equals(method) && path.equals("/api/rooms")) {
                listRooms(exchange);
            } else if ("POST".equals(method) && path.equals("/api/rooms")) {
                addRoom(exchange);
            } else if ("PUT".equals(method) && path.startsWith("/api/rooms/")) {
                updateRoom(exchange, lastSegment(path));
            } else if ("DELETE".equals(method) && path.startsWith("/api/rooms/")) {
                deleteRoom(exchange, lastSegment(path));
            } else {
                sendError(exchange, 404, "Not found");
            }
        } catch (Exception e) {
            sendError(exchange, 500, e.getMessage());
        }
    }

    private void listRooms(HttpExchange ex) throws IOException {
        String json = JsonUtil.listToJson(hotelService.getAllRooms(), JsonUtil::roomToJson);
        sendJson(ex, 200, json);
    }

    private void addRoom(HttpExchange ex) throws IOException {
        Map<String, String> body = parseJson(readBody(ex));
        String num   = body.getOrDefault("roomNumber", "").trim();
        String type  = body.getOrDefault("type", "Standard");
        int floor    = parseInt(body.get("floor"), 1);
        double price = parseDouble(body.get("pricePerNight"), 0);
        boolean flag = "true".equalsIgnoreCase(body.get("extraFlag"));
        int extra    = parseInt(body.get("extraValue"), 2);

        if (num.isEmpty()) { sendError(ex, 400, "roomNumber is required"); return; }
        if (hotelService.getRoomByNumber(num) != null) {
            sendError(ex, 409, "Room " + num + " already exists"); return;
        }

        Room room = switch (type) {
            case "Deluxe" -> new DeluxeRoom(num, floor, price, flag);
            case "Suite"  -> new Suite(num, floor, price, extra, flag);
            default       -> new StandardRoom(num, floor, price, extra);
        };
        hotelService.addRoom(room);
        sendJson(ex, 201, JsonUtil.roomToJson(room));
    }

    private void updateRoom(HttpExchange ex, String roomNumber) throws IOException {
        Room room = hotelService.getRoomByNumber(roomNumber);
        if (room == null) { sendError(ex, 404, "Room not found: " + roomNumber); return; }

        Map<String, String> body = parseJson(readBody(ex));
        if (body.containsKey("floor"))        room.setFloor(parseInt(body.get("floor"), room.getFloor()));
        if (body.containsKey("pricePerNight")) room.setPricePerNight(parseDouble(body.get("pricePerNight"), room.getPricePerNight()));

        hotelService.updateRoom(room);
        sendJson(ex, 200, JsonUtil.roomToJson(room));
    }

    private void deleteRoom(HttpExchange ex, String roomNumber) throws IOException {
        if (hotelService.getRoomByNumber(roomNumber) == null) {
            sendError(ex, 404, "Room not found: " + roomNumber); return;
        }
        hotelService.deleteRoom(roomNumber);
        sendOk(ex, "Room " + roomNumber + " deleted.");
    }

    private int parseInt(String v, int def) {
        try { return v != null ? Integer.parseInt(v.trim()) : def; } catch (NumberFormatException e) { return def; }
    }

    private double parseDouble(String v, double def) {
        try { return v != null ? Double.parseDouble(v.trim()) : def; } catch (NumberFormatException e) { return def; }
    }
}
