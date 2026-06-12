package hotel.web.handler;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import hotel.service.HotelService;
import hotel.service.ReservationService;
import hotel.web.JsonUtil;

import java.io.IOException;

/**
 * REST handler for /api/reports
 *
 * GET /api/reports/hotel        → hotel inventory report
 * GET /api/reports/reservations → reservation summary report
 */
public class ReportHandler extends BaseHandler implements HttpHandler {

    private final HotelService hotelService;
    private final ReservationService reservationService;

    public ReportHandler(HotelService hotelService, ReservationService reservationService) {
        this.hotelService = hotelService;
        this.reservationService = reservationService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if ("OPTIONS".equals(exchange.getRequestMethod())) { handleOptions(exchange); return; }

        String path = exchange.getRequestURI().getPath();
        try {
            if (path.equals("/api/reports/hotel")) {
                String text = hotelService.generateReport();
                sendJson(exchange, 200, "{" + "\"report\"" + ":" + "\"" + escapeReport(text) + "\"}");
            } else if (path.equals("/api/reports/reservations")) {
                String text = reservationService.generateReport();
                sendJson(exchange, 200, "{" + "\"report\"" + ":" + "\"" + escapeReport(text) + "\"}");
            } else {
                sendError(exchange, 404, "Unknown report");
            }
        } catch (Exception e) {
            sendError(exchange, 500, e.getMessage());
        }
    }

    private String escapeReport(String text) {
        return text
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "");
    }
}
