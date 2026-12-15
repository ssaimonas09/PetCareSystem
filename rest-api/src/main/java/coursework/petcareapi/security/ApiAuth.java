package coursework.petcareapi.security;

import coursework.petcaresystem.enums.UserRole;
import coursework.petcaresystem.model.CompanyOwner;
import coursework.petcaresystem.model.Employee;
import coursework.petcaresystem.model.User;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ApiAuth {
    private final HttpServletRequest request;

    public ApiAuth(HttpServletRequest request) { this.request = request; }

    public User user() {
        User user = (User) request.getAttribute("apiUser");
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login required.");
        return user;
    }

    public boolean admin() { return user().getRole() == UserRole.ADMIN; }

    public void adminOnly() {
        if (!admin()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator access required.");
    }

    public void selfOrAdmin(int userId) {
        if (!admin() && user().getId() != userId)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This record belongs to another user.");
    }

    public int managedCompanyId() {
        User current = user();
        if (current instanceof CompanyOwner owner && owner.getCompany() != null)
            return owner.getCompany().getId();
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Company owner access required.");
    }

    public boolean belongsToCompany(int companyId) {
        if (admin()) return true;
        User current = user();
        if (current instanceof CompanyOwner owner)
            return owner.getCompany() != null && owner.getCompany().getId() == companyId;
        if (current instanceof Employee employee)
            return employee.getCompany() != null && employee.getCompany().getId() == companyId;
        return false;
    }

    public void ownerOrAdmin(int companyId) {
        if (admin()) return;
        if (managedCompanyId() != companyId)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This company belongs to another owner.");
    }
}
