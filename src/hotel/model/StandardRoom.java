package hotel.model;

/**
 * Standard single/double occupancy room.
 * Demonstrates: inheritance, method overriding (polymorphism).
 */
public class StandardRoom extends Room {

    private int maxOccupancy;

    public StandardRoom(String roomNumber, int floor, double pricePerNight, int maxOccupancy) {
        super(roomNumber, floor, pricePerNight, "Standard");
        this.maxOccupancy = maxOccupancy;
    }

    @Override
    public String getDescription() {
        return String.format("Standard Room %s – up to %d guest(s), $%.2f per night.",
                getRoomNumber(), maxOccupancy, getPricePerNight());
    }

    @Override
    public double calculatePrice(int nights) {
        // Standard rooms: no discount
        return getPricePerNight() * nights;
    }

    public int getMaxOccupancy() { return maxOccupancy; }
    public void setMaxOccupancy(int maxOccupancy) { this.maxOccupancy = maxOccupancy; }
}
