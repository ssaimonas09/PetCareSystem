package coursework.petcareapi.repositories;

import coursework.petcaresystem.model.Reservation;
import coursework.petcaresystem.enums.ReservationStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Integer> {
    @Override
    @EntityGraph(attributePaths = {"client", "pet", "service", "service.company", "employee"})
    List<Reservation> findAll();

    @EntityGraph(attributePaths = {"client", "pet", "service", "service.company", "employee"})
    List<Reservation> findByClient_Id(int clientId);

    @EntityGraph(attributePaths = {"client", "pet", "service", "service.company", "employee"})
    List<Reservation> findByEmployee_Id(int employeeId);

    @EntityGraph(attributePaths = {"client", "pet", "service", "service.company", "employee"})
    List<Reservation> findByService_Company_Id(int companyId);

    boolean existsByService_Id(int serviceId);
    boolean existsByPet_Id(int petId);
    boolean existsByEmployee_Id(int employeeId);
    long countByService_Id(int serviceId);
    @Query("select r.service.id, count(r) from Reservation r group by r.service.id")
    List<Object[]> countGroupedByService();
    List<Reservation> findByEmployee_IdAndDateBetweenAndStatusIn(int employeeId, String firstDay, String lastDay, List<ReservationStatus> statuses);
}
