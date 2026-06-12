package hotel.model;

/**
 * Deluxe room with optional sea view.
 * Demonstrates: inheritance, additional fields, overriding calculatePrice.
 */
public class DeluxeRoom extends Room {

    private boolean hasSeaView;
    private static final double SEA_VIEW_SURCHARGE = 30.0;

    public DeluxeRoom(String roomNumber, int floor, double pricePerNight, boolean hasSeaView) {
        super(roomNumber, floor, pricePerNight, "Deluxe");
        this.hasSeaView = hasSeaView;
    }

    @Override
    public String getDescription() {
        String view = hasSeaView ? "Sea View" : "City View";
        return String.format("Deluxe Room %s – %s, $%.2f per night%s.",
                getRoomNumber(), view, getPricePerNight(),
                hasSeaView ? " (+" + SEA_VIEW_SURCHARGE + " sea-view surcharge)" : "");
    }

    @Override
    public double calculatePrice(int nights) {
        double base = getPricePerNight() * nights;
        return hasSeaView ? base + (SEA_VIEW_SURCHARGE * nights) : base;
    }

    public boolean isHasSeaView() { return hasSeaView; }
    public void setHasSeaView(boolean hasSeaView) { this.hasSeaView = hasSeaView; }
}
