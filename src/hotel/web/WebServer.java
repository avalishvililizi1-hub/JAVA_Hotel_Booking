package hotel.web;

import com.sun.net.httpserver.HttpServer;
import hotel.service.HotelService;
import hotel.service.ReservationService;
import hotel.web.handler.*;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

/**
 * Built-in Java HTTP server that serves:
 *  - Static web files (HTML, CSS, JS) at /
 *  - REST JSON API at /api/*
 *
 * Demonstrates: network programming, multithreading (thread pool executor).
 */
public class WebServer {

    private static final Logger LOGGER = Logger.getLogger(WebServer.class.getName());
    public static final int PORT = 8080;

    private final HotelService hotelService;
    private final ReservationService reservationService;
    private HttpServer server;

    public WebServer(HotelService hotelService, ReservationService reservationService) {
        this.hotelService = hotelService;
        this.reservationService = reservationService;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // Static files
        server.createContext("/", new StaticFileHandler());

        // Rooms API
        RoomHandler roomHandler = new RoomHandler(hotelService);
        server.createContext("/api/rooms", roomHandler);

        // Guests API
        GuestHandler guestHandler = new GuestHandler(hotelService);
        server.createContext("/api/guests", guestHandler);

        // Reservations API
        ReservationHandler reservationHandler = new ReservationHandler(reservationService, hotelService);
        server.createContext("/api/reservations", reservationHandler);

        // Reports API
        ReportHandler reportHandler = new ReportHandler(hotelService, reservationService);
        server.createContext("/api/reports", reportHandler);

        // Thread pool so API calls don't block each other
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();

        LOGGER.info("Web server started — open http://localhost:" + PORT + " in your browser.");
        System.out.println("\n╔══════════════════════════════════════╗");
        System.out.println("║  Hotel Reservation System — Web UI   ║");
        System.out.println("║  http://localhost:" + PORT + "              ║");
        System.out.println("╚══════════════════════════════════════╝\n");
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            LOGGER.info("Web server stopped.");
        }
    }
}
