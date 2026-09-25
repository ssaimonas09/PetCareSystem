package coursework.petcaresystem.model;

import coursework.petcaresystem.enums.UserRole;

public class Employee extends User {

    private String description;
    private boolean active;
    private Company company;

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
}