package coursework.petcareapi.repositories;

import coursework.petcaresystem.model.CarePhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CarePhotoRepository extends JpaRepository<CarePhoto, Integer> {
    List<CarePhoto> findByCareLog_Id(int careLogId);
}
