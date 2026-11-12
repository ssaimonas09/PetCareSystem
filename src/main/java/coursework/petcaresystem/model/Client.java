package coursework.petcaresystem.model;

import jakarta.persistence.*;

import coursework.petcaresystem.enums.UserRole;

import java.util.ArrayList;
import java.util.List;

@Entity
public class Client extends User {

    @Transient
    private List<Pet> pets = new ArrayList<>();
    @Transient
    private List<Reservation> reservations = new ArrayList<>();

    protected Client() {
    }

    public Client(int id, String username, String passwordHash,
                  String firstName, String lastName,
                  String email, String phone, boolean blocked) {

        super(id, username, passwordHash, firstName, lastName,
                email, phone, UserRole.CLIENT, blocked);

        this.pets = new ArrayList<>();
        this.reservations = new ArrayList<>();
    }

    public void registerPet(Pet pet) {
        if (pet != null && !pets.contains(pet)) {
            pets.add(pet);
            pet.setOwner(this);
        }
    }

    public List<Pet> getPets() {
        return pets;
    }

    public List<Reservation> getReservations() {
        return reservations;
    }

}
