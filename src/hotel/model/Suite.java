package hotel.model;

/**
 * Luxury suite with multiple rooms and a premium price multiplier.
 * Demonstrates: inheritance, custom pricing logic.
 */
public class Suite extends Room {

    private int numRooms;
    private boolean hasJacuzzi;
    private static final double PREMIUM_MULTIPLIER = 1.5;

    public Suite(String roomNumber, int floor, double pricePerNight, int numRooms, boolean hasJacuzzi) {
        super(roomNumber, floor, pricePerNight, "Suite");
        this.numRooms = numRooms;
        this.hasJacuzzi = hasJacuzzi;
    }

    @Override
    public String getDescription() {
        return String.format("Suite %s – %d rooms%s, $%.2f per night (x%.1f premium).",
                getRoomNumber(), numRooms,
                hasJacuzzi ? " with Jacuzzi" : "",
                getPricePerNight(), PREMIUM_MULTIPLIER);
    }

    @Override
    public double calculatePrice(int nights) {
        return getPricePerNight() * nights * PREMIUM_MULTIPLIER;
    }

    public int getNumRooms() { return numRooms; }
    public void setNumRooms(int numRooms) { this.numRooms = numRooms; }

    public boolean isHasJacuzzi() { return hasJacuzzi; }
    public void setHasJacuzzi(boolean hasJacuzzi) { this.hasJacuzzi = hasJacuzzi; }
}
