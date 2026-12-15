package lt.petcare.android.model;

/** Represents the authenticated mobile user stored in SessionManager (without password). */
public class User {
    private int id;
    private String username;
    private String password;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String role;
    private Integer companyId;
    private boolean blocked;

    public User() {
    }

    public User(int id, String username, String firstName, String lastName,
                String email, String phone, String role, Integer companyId, boolean blocked) {
        this.id = id;
        this.username = username;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.role = role;
        this.companyId = companyId;
        this.blocked = blocked;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public Integer getCompanyId() { return companyId; }
    public void setCompanyId(Integer companyId) { this.companyId = companyId; }

    public boolean isBlocked() { return blocked; }
    public void setBlocked(boolean blocked) { this.blocked = blocked; }

    public String getFullName() {
        String fn = firstName == null ? "" : firstName.trim();
        String ln = lastName == null ? "" : lastName.trim();
        String full = (fn + " " + ln).trim();
        return full.isEmpty() ? (username == null ? "" : username) : full;
    }

    public String getInitials() {
        StringBuilder sb = new StringBuilder();
        if (firstName != null && !firstName.trim().isEmpty()) sb.append(Character.toUpperCase(firstName.trim().charAt(0)));
        if (lastName != null && !lastName.trim().isEmpty()) sb.append(Character.toUpperCase(lastName.trim().charAt(0)));
        if (sb.length() == 0 && username != null && !username.trim().isEmpty()) sb.append(Character.toUpperCase(username.trim().charAt(0)));
        return sb.length() == 0 ? "P" : sb.toString();
    }
}
