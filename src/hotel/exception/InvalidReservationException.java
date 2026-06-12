package hotel.exception;

public class InvalidReservationException extends Exception {

    private final String reservationId;

    public InvalidReservationException(String message) {
        super(message);
        this.reservationId = null;
    }

    public InvalidReservationException(String reservationId, String message) {
        super(message);
        this.reservationId = reservationId;
    }

    public String getReservationId() {
        return reservationId;
    }
}
