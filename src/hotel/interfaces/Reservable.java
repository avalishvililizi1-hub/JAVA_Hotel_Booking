package hotel.interfaces;

/**
 * Defines the contract for any entity that can be reserved.
 */
public interface Reservable {
    void reserve() throws Exception;
    void release();
    boolean isAvailable();
    double calculatePrice(int nights);
    String getDescription();
}
