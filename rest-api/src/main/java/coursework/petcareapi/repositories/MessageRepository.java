package coursework.petcareapi.repositories;

import coursework.petcaresystem.model.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface MessageRepository extends JpaRepository<Message, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("from Message m where type(m) = Message and m.id = :id and m.reservation.id = :reservationId")
    Optional<Message> findForUpdate(int id, int reservationId);
    List<Message> findByReservation_IdOrderByDateCreatedAsc(int reservationId);
}
