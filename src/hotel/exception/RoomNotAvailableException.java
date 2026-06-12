package hotel.exception;

public class RoomNotAvailableException extends Exception {

    private final String roomNumber;

    public RoomNotAvailableException(String roomNumber) {
        super("Room " + roomNumber + " is not available for reservation.");
        this.roomNumber = roomNumber;
    }

    public RoomNotAvailableException(String roomNumber, String message) {
        super(message);
        this.roomNumber = roomNumber;
    }

    public String getRoomNumber() {
        return roomNumber;
    }
}
