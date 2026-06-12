package hotel.thread;

import hotel.model.Reservation;
import hotel.model.ReservationStatus;
import hotel.service.ReservationService;

import java.time.LocalDate;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Background thread that scans reservations and logs upcoming check-in reminders.
 * Demonstrates: multithreading, thread communication via shared service.
 */
public class NotificationThread extends Thread {

    private static final Logger LOGGER = Logger.getLogger(NotificationThread.class.getName());
    private static final long CHECK_INTERVAL_MS = 30_000; // every 30 seconds
    private static final int REMINDER_DAYS_AHEAD = 1;

    private final ReservationService reservationService;
    private volatile boolean running = true;

    public NotificationThread(ReservationService reservationService) {
        super("NotificationThread");
        this.reservationService = reservationService;
        setDaemon(true);
    }

    @Override
    public void run() {
        LOGGER.info("NotificationThread started.");
        while (running) {
            try {
                checkUpcomingCheckIns();
                Thread.sleep(CHECK_INTERVAL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                LOGGER.warning("NotificationThread interrupted.");
                break;
            }
        }
        LOGGER.info("NotificationThread stopped.");
    }

    private void checkUpcomingCheckIns() {
        LocalDate tomorrow = LocalDate.now().plusDays(REMINDER_DAYS_AHEAD);
        List<Reservation> upcoming = reservationService.getAllReservations().stream()
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED)
                .filter(r -> r.getCheckIn().equals(tomorrow))
                .collect(Collectors.toList());

        if (!upcoming.isEmpty()) {
            LOGGER.info("══════ UPCOMING CHECK-INS TOMORROW ══════");
            upcoming.forEach(r -> LOGGER.info(String.format(
                    "  → Guest: %-20s | Room: %s | Arrival: %s",
                    r.getGuest().getName(), r.getRoom().getRoomNumber(), r.getCheckIn()
            )));
            LOGGER.info("═════════════════════════════════════════");
        }
    }

    public void stopNotifying() {
        running = false;
        interrupt();
    }
}
