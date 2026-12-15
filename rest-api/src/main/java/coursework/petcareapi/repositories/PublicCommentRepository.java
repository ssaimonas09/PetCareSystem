package coursework.petcareapi.repositories;

import coursework.petcaresystem.model.PublicComment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PublicCommentRepository extends JpaRepository<PublicComment, Integer> {
    List<PublicComment> findByCompany_IdOrderByCreatedAtAscIdAsc(int companyId);
    List<PublicComment> findByProvider_IdOrderByCreatedAtAscIdAsc(int providerId);
}
