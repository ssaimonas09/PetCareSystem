package coursework.petcaresystem.model;

import jakarta.persistence.*;

import coursework.petcaresystem.enums.UserRole;

@Entity
public class Administrator extends User {

    protected Administrator() {
    }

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