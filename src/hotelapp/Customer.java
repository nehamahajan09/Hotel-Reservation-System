package hotelapp;

public class Customer {
    private final String name;
    private final String email;
    private final String phone;

    public Customer(String name, String email, String phone) {
        this.name = name.trim();
        this.email = email.trim();
        this.phone = phone.trim();
    }

    public String getName(){ return name; }
    public String getEmail(){ return email; }
    public String getPhone(){ return phone; }
}
