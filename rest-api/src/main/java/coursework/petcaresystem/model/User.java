package coursework.petcaresystem.model;

import jakarta.persistence.*;


import coursework.petcaresystem.enums.UserRole;
import org.springframework.data.domain.Persistable;

@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
public abstract class User implements Persistable<Integer> {

    @Id
    private int id;
    @Column(unique = true)
    private String username;
    private String passwordHash;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    @Enumerated(EnumType.STRING)
    private UserRole role;
    private boolean blocked;

    // With manually assigned IDs, Spring Data needs to know whether to insert or update.
    @Transient
    private boolean newUser = true;

    protected User() {
    }

    public User(int id, String username, String passwordHash,
                String firstName, String lastName,
                String email, String phone,
                UserRole role, boolean blocked) {

        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.role = role;
        this.blocked = blocked;
    }

    @Override
    public Integer getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return newUser;
    }

    @PostLoad
    @PostPersist
    private void markExisting() {
        newUser = false;
    }

    public boolean sameUser(User other) {
        return other != null && id == other.getId();
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public UserRole getRole() {
        return role;
    }

    public boolean isBlocked() {
        return blocked;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
    }

    @Override
    public String toString() {
        return firstName + " " + lastName;
    }
}
