package coursework.petcaresystem.model;

import jakarta.persistence.*;

import coursework.petcaresystem.enums.UserRole;

import java.util.ArrayList;
import java.util.List;

@Entity
public class Employee extends User implements CommentProfile {

    private String description;
    private boolean active;
    @ManyToOne
    private Company company;
    @Transient
    private List<Reservation> reservations = new ArrayList<>();

    @Override public int profileId() { return getId(); }

    protected Employee() {
    }

    public Employee(int id, String username, String passwordHash,
                    String firstName, String lastName,
                    String email, String phone,
                    String description, boolean active,
                    boolean blocked) {

        super(id, username, passwordHash,
                firstName, lastName,
                email, phone,
                UserRole.EMPLOYEE, blocked);

        this.description = description;
        this.active = active;
        this.reservations = new ArrayList<>();
    }

    public String getDescription() {
        return description;
    }

    public boolean isActive() {
        return active;
    }

    public Company getCompany() {
        return company;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public void setCompany(Company company) {
        this.company = company;
    }

    public List<Reservation> getReservations() {
        return reservations;
    }
}