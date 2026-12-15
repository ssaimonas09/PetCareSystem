package coursework.petcareapi.repositories;

import coursework.petcaresystem.model.Incident;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface IncidentRepository extends JpaRepository<Incident, Integer> {
    List<Incident> findByReservation_Id(int reservationId);
}
