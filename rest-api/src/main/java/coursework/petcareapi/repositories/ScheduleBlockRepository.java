package coursework.petcareapi.repositories;

import coursework.petcaresystem.model.ScheduleBlock;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ScheduleBlockRepository extends JpaRepository<ScheduleBlock, Integer> {
    List<ScheduleBlock> findByEmployee_Id(int employeeId);
}
