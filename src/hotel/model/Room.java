package hotel.model;

import hotel.exception.RoomNotAvailableException;
import hotel.interfaces.Reservable;

/**
 * Abstract base class for all room types.
 * Demonstrates: abstract class, encapsulation, polymorphism.
 */
public abstract class Room implements Reservable {

    private String roomNumber;
    private int floor;
    private double pricePerNight;
    private boolean available;
    private String type;

    public Room(String roomNumber, int floor, double pricePerNight, String type) {
        this.roomNumber = roomNumber;
        this.floor = floor;
        this.pricePerNight = pricePerNight;
        this.available = true;
        this.type = type;
    }

    @Override
    public void reserve() throws RoomNotAvailableException {
        if (!available) {
            throw new RoomNotAvailableException(roomNumber);
        }
        this.available = false;
    }

    @Override
    public void release() {
        this.available = true;
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    @Override
    public double calculatePrice(int nights) {
        return pricePerNight * nights;
    }

    // Subclasses must provide a meaningful description
    @Override
    public abstract String getDescription();

    // Getters and setters
    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public int getFloor() { return floor; }
    public void setFloor(int floor) { this.floor = floor; }

    public double getPricePerNight() { return pricePerNight; }
    public void setPricePerNight(double pricePerNight) { this.pricePerNight = pricePerNight; }

    public boolean isAvailableFlag() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    @Override
    public String toString() {
        return String.format("[%s] Room %s | Floor %d | $%.2f/night | %s",
                type, roomNumber, floor, pricePerNight,
                available ? "Available" : "Occupied");
    }
}
