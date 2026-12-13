public class Admin extends Person {
    private final String id;
    private final String pin;

    Admin(String id, String name, String pin) {
        super(name);
        this.id = id;
        this.pin = pin;
    }

    String getId() {
        return id;
    }

    String getPin() {
        return pin;
    }

    @Override
    String getRole() {
        return "Administrator";
    }

    @Override
    boolean authenticate(String typedPin) {
        return pin.equals(typedPin);
    }

    @Override
    String getDescription() {
        return "Election administrator";
    }
}
