package hotel.model;

import java.util.UUID;

/**
 * Represents a hotel guest.
 * Demonstrates: encapsulation, object identity via UUID.
 */
public class Guest {

    private String guestId;
    private String name;
    private String email;
    private String phone;
    private String nationality;

    public Guest(String name, String email, String phone, String nationality) {
        this.guestId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.nationality = nationality;

    }

    // Constructor used when loading from DB or file (id already exists)
    public Guest(String guestId, String name, String email, String phone, String nationality) {
        this.guestId = guestId;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.nationality = nationality;
    }

    public String getGuestId() { return guestId; }
    public void setGuestId(String guestId) { this.guestId = guestId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getNationality() { return nationality; }
    public void setNationality(String nationality) { this.nationality = nationality; }

    @Override
    public String toString() {
        return String.format("Guest[%s] %s | %s | %s | %s",
                guestId, name, email, phone, nationality);
    }
}
