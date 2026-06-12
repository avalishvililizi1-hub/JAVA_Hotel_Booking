import hotel.db.DatabaseManager;
import hotel.file.FileHandler;
import hotel.network.ReservationServer;
import hotel.service.HotelService;
import hotel.service.ReservationService;
import hotel.thread.AutoSaveThread;
import hotel.thread.NotificationThread;
import hotel.web.WebServer;

import java.util.logging.Logger;

/**
 * Application entry point.
 * Wires together all components: database, services, background threads,
 * TCP network server, and the HTTP web server (replaces Swing UI).
 */
public class Main {

    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        // ── 1. Database (Singleton) ──────────────────────────────────────
        DatabaseManager db = DatabaseManager.getInstance();

        // ── 2. File handler ─────────────────────────────────────────────
        FileHandler fileHandler = new FileHandler();

        // ── 3. Services ─────────────────────────────────────────────────
        HotelService hotelService = new HotelService(db);
        ReservationService reservationService = new ReservationService(db, hotelService, fileHandler);
        reservationService.loadFromFile();

        // ── 4. Background threads ────────────────────────────────────────
        AutoSaveThread autoSave = new AutoSaveThread(reservationService);
        autoSave.start();

        NotificationThread notifications = new NotificationThread(reservationService);
        notifications.start();

        // ── 5. TCP Reservation Server (port 9090) ────────────────────────
        ReservationServer tcpServer = new ReservationServer(reservationService);
        Thread tcpThread = new Thread(tcpServer, "ReservationServer");
        tcpThread.setDaemon(true);
        tcpThread.start();
        LOGGER.info("TCP ReservationServer started on port " + ReservationServer.PORT);

        // ── 6. HTTP Web Server (port 8080) ───────────────────────────────
        WebServer webServer = new WebServer(hotelService, reservationService);
        try {
            webServer.start();
        } catch (Exception e) {
            LOGGER.severe("Failed to start web server: " + e.getMessage());
            System.exit(1);
        }

        // Keep the main thread alive
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            reservationService.saveToFile();
            webServer.stop();
            LOGGER.info("Application shut down cleanly.");
        }));
    }
}
