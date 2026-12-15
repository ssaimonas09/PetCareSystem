package coursework.petcareapi.repositories;

import coursework.petcaresystem.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Integer> {
    Optional<User> findByUsername(String username);
    @Modifying
    @Query(value = "UPDATE EntityIdCounter SET last_id = LAST_INSERT_ID(last_id + 1) WHERE entity_name = 'User'", nativeQuery = true)
    int advanceId();

    @Query(value = "SELECT LAST_INSERT_ID()", nativeQuery = true)
    int allocatedId();
}
