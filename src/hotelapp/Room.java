package hotelapp;

import java.util.Objects;

public class Room {
    private final String number;
    private final RoomType type;
    private final int capacity;
    private final double pricePerNight;

    public Room(String number, RoomType type, int capacity, double pricePerNight) {
        this.number = number;
        this.type = type;
        this.capacity = capacity;
        this.pricePerNight = pricePerNight;
    }

    public String getNumber() { return number; }
    public RoomType getType() { return type; }
    public int getCapacity() { return capacity; }
    public double getPricePerNight() { return pricePerNight; }

    @Override public boolean equals(Object o){ return (o instanceof Room r) && Objects.equals(number, r.number); }
    @Override public int hashCode(){ return Objects.hash(number); }
}
