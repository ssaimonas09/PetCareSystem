package coursework.petcareapi.controllers;

import com.fasterxml.jackson.annotation.JsonInclude;
import coursework.petcaresystem.enums.UserRole;
import coursework.petcaresystem.model.Employee;
import coursework.petcaresystem.model.CompanyOwner;
import coursework.petcaresystem.model.User;

// Only these fields are sent as JSON. No password, hash or nested entities.
@JsonInclude(JsonInclude.Include.NON_NULL)
record UserResponse(int id, String username, String firstName, String lastName, String email,
                    String phone, UserRole role, boolean blocked, String description,
                    Boolean active, Integer companyId) {

    static UserResponse from(User user) {
        String description = null;
        Boolean active = null;
        Integer companyId = null;

        if (user instanceof Employee employee) {
            description = employee.getDescription();
            active = employee.isActive();
            if (employee.getCompany() != null) {
                companyId = employee.getCompany().getId();
            }
        }
        if (user instanceof CompanyOwner owner && owner.getCompany() != null) {
            companyId = owner.getCompany().getId();
        }

        return new UserResponse(user.getId(), user.getUsername(), user.getFirstName(), user.getLastName(),
                user.getEmail(), user.getPhone(), user.getRole(), user.isBlocked(), description, active, companyId);
    }
}
