package hotel.thread;

import hotel.service.ReservationService;

import java.util.logging.Logger;

/**
 * Daemon thread that periodically saves all reservations to the CSV file.
 * Demonstrates: multithreading, daemon threads, thread lifecycle.
 */
public class AutoSaveThread extends Thread {

    private static final Logger LOGGER = Logger.getLogger(AutoSaveThread.class.getName());
    private static final long INTERVAL_MS = 60_000; // every 60 seconds

    private final ReservationService reservationService;
    private volatile boolean running = true;

    public AutoSaveThread(ReservationService reservationService) {
        super("AutoSaveThread");
        this.reservationService = reservationService;
        setDaemon(true); // does not prevent JVM from exiting
    }

    @Override
    public void run() {
        LOGGER.info("AutoSaveThread started (interval: " + INTERVAL_MS / 1000 + "s).");
        while (running) {
            try {
                Thread.sleep(INTERVAL_MS);
                reservationService.saveToFile();
                LOGGER.info("AutoSave: reservations saved to file.");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                LOGGER.warning("AutoSaveThread interrupted.");
                break;
            } catch (Exception e) {
                LOGGER.warning("AutoSave error: " + e.getMessage());
            }
        }
        LOGGER.info("AutoSaveThread stopped.");
    }

    public void stopSaving() {
        running = false;
        interrupt();
    }
}
