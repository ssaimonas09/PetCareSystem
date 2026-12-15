package coursework.petcareapi.repositories;

import coursework.petcaresystem.model.WorkSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface WorkScheduleRepository extends JpaRepository<WorkSchedule, Integer> {
    List<WorkSchedule> findByEmployee_IdAndDayOfWeek(int employeeId, int dayOfWeek);
    List<WorkSchedule> findByEmployee_Id(int employeeId);
}
