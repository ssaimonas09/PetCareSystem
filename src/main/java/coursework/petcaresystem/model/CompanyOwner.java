package coursework.petcaresystem.model;

import coursework.petcaresystem.enums.UserRole;

public class CompanyOwner extends User {

    private Company company;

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