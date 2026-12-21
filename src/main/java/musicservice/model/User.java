package musicservice.model;

public class User {
    private final int id;
    private final String name;
    private boolean emailNotificationsEnabled = true;

    public User(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int getId() { return id; }
    public String getName() { return name; }

    public boolean isEmailNotificationsEnabled() {
        return emailNotificationsEnabled;
    }

    public void setEmailNotificationsEnabled(boolean enabled) {
        emailNotificationsEnabled = enabled;
    }

    @Override
    public String toString() { return name; }
}
