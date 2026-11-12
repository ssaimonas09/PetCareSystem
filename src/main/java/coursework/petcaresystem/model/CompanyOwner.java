package coursework.petcaresystem.model;

import jakarta.persistence.*;

import coursework.petcaresystem.enums.UserRole;

@Entity
public class CompanyOwner extends User {

    @OneToOne
    private Company company;

    protected CompanyOwner() {
    }

    public CompanyOwner(int id, String username, String passwordHash,
                        String firstName, String lastName,
                        String email, String phone,
                        boolean blocked) {

        super(id, username, passwordHash,
                firstName, lastName,
                email, phone,
                UserRole.COMPANY_OWNER, blocked);
    }

    public void assignCompany(Company company) {
        this.company = company;

        if (company != null) {
            company.setOwner(this);
        }
    }

    public Company getCompany() {
        return company;
    }

    public void setCompany(Company company) {
        this.company = company;
    }
}