package coursework.petcareapi.controllers;

import coursework.petcaresystem.model.User;
import coursework.petcaresystem.security.PasswordUtil;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

record UserInput(String username, String password, String firstName, String lastName,
                 String email, String phone, Boolean blocked, String description, Boolean active,
                 Integer companyId) {

    void validate(boolean creating) {
        required(username, "username");
        required(firstName, "firstName");
        required(lastName, "lastName");
        required(email, "email");
        if (!email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "email must be a valid email address.");
        }
        checkLength(phone, "phone");
        checkLength(description, "description");

        if ((creating || password != null) && (password == null || password.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is required on creation and cannot be blank.");
        }
        if (password != null && password.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at most 255 characters.");
        }
    }

    void update(User user, boolean allowBlocked) {
        user.setUsername(username.trim());
        user.setFirstName(firstName.trim());
        user.setLastName(lastName.trim());
        user.setEmail(email.trim());
        user.setPhone(phone);
        if (allowBlocked && blocked != null) {
            user.setBlocked(blocked);
        }
        if (password != null) {
            user.setPasswordHash(PasswordUtil.hash(password));
        }
    }

    private void required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is required.");
        }
        checkLength(value, field);
    }

    private void checkLength(String value, String field) {
        if (value != null && value.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be at most 255 characters.");
        }
    }
}
