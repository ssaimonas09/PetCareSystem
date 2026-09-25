package coursework.petcaresystem.model;

import coursework.petcaresystem.enums.UserRole;

public class Administrator extends User {

    public Administrator(int id, String username, String passwordHash,
                         String firstName, String lastName,
                         String email, String phone,
                         boolean blocked) {

        super(id, username, passwordHash,
                firstName, lastName,
                email, phone,
                UserRole.ADMIN, blocked);
    }
}