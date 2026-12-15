package coursework.petcareapi.repositories;

import coursework.petcaresystem.model.Pet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PetRepository extends JpaRepository<Pet, Integer> {
    List<Pet> findByOwner_Id(int ownerId);
    boolean existsByOwner_Id(int ownerId);
}
