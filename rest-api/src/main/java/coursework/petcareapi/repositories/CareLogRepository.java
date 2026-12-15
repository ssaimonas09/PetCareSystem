package coursework.petcareapi.repositories;

import coursework.petcaresystem.model.CareLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CareLogRepository extends JpaRepository<CareLog, Integer> {
    Optional<CareLog> findByReservation_Id(int reservationId);
}
