public abstract class Person {
    private final String name;

    Person(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name cannot be empty.");
        }
        this.name = name.trim();
    }

    String getName() {
        return name;
    }


    abstract String getRole();

    abstract String getDescription();


    boolean authenticate(String secret) {
        return false;
    }

    String getSummary() {
        return name + " (" + getRole() + ") - " + getDescription();
    }
}

