package coursework.petcaresystem.model;

import jakarta.persistence.*;

import coursework.petcaresystem.enums.PetSize;
import coursework.petcaresystem.enums.PetSpecies;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Pet {

    @Id
    private int id;
    private String name;
    @Enumerated(EnumType.STRING)
    private PetSpecies species;
    private String breed;
    @Enumerated(EnumType.STRING)
    private PetSize size;
    private String description;
    @Column(length = 1000)
    private String photoUrl;
    @ManyToOne
    private Client owner;
    @Transient
    private List<Reservation> reservations = new ArrayList<>();

    protected Pet() {
    }

    public Pet(int id, String name, PetSpecies species,
               String breed, PetSize size, String description) {
        this.id = id;
        this.name = name;
        this.species = species;
        this.breed = breed;
        this.size = size;
        this.description = description;
        this.reservations = new ArrayList<>();
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public PetSpecies getSpecies() {
        return species;
    }

    public String getBreed() {
        return breed;
    }

    public PetSize getSize() {
        return size;
    }

    public String getDescription() {
        return description;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public Client getOwner() {
        return owner;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setSpecies(PetSpecies species) {
        this.species = species;
    }

    public void setBreed(String breed) {
        this.breed = breed;
    }

    public void setSize(PetSize size) {
        this.size = size;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public void setOwner(Client owner) {
        this.owner = owner;
    }
    public List<Reservation> getReservations() {
        return reservations;
    }

    @Override
    public String toString() {
        return name;
    }
}
