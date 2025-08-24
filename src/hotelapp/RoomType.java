package hotelapp;

public enum RoomType {
    STANDARD, DELUXE, SUITE;

    @Override public String toString() {
        String s = name().toLowerCase();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
