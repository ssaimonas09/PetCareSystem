package coursework.petcareapi.controllers;

import coursework.petcaresystem.enums.PetSize;
import coursework.petcaresystem.enums.PetSpecies;
import coursework.petcaresystem.model.Pet;

record PetInput(String name, PetSpecies species, String breed, PetSize size, String description, Integer ownerId) {
    void validate() {
        if (name == null || name.isBlank() || name.length() > 255) throw new IllegalArgumentException("Pet name is required (up to 255 characters).");
        if (species == null || size == null) throw new IllegalArgumentException("Species and size are required.");
        if (breed != null && breed.length() > 255) throw new IllegalArgumentException("Breed is too long.");
        if (description != null && description.length() > 255) throw new IllegalArgumentException("Description is too long.");
    }
}

record PetResponse(int id, String name, PetSpecies species, String breed, PetSize size,
                   String description, int ownerId, String photoUrl) {
    static PetResponse from(Pet pet) {
        return new PetResponse(pet.getId(), pet.getName(), pet.getSpecies(), pet.getBreed(),
                pet.getSize(), pet.getDescription(), pet.getOwner().getId(), pet.getPhotoUrl());
    }
}
