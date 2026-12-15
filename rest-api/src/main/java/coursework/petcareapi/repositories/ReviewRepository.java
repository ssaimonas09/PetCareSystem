package coursework.petcareapi.repositories;

import coursework.petcaresystem.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Integer> {
    boolean existsByReservation_IdAndSender_Id(int reservationId, int senderId);
    List<Review> findByReservation_Id(int reservationId);
    List<Review> findByTargetUser_Id(int userId);
    List<Review> findByTargetCompany_Id(int companyId);

    @Query("select r.targetCompany.id, r.rating from Review r where r.targetCompany is not null and (r.reviewActive is null or r.reviewActive = true)")
    List<Object[]> findActiveCompanyRatings();

    @Query("select r.targetUser.id, r.rating from Review r where r.targetUser is not null and (r.reviewActive is null or r.reviewActive = true)")
    List<Object[]> findActiveUserRatings();

    @Query("select r.reservation.service.id, r.rating from Review r " +
            "left join r.targetUser u " +
            "where r.reservation is not null and r.reservation.service is not null " +
            "and (r.reviewActive is null or r.reviewActive = true) " +
            "and (r.targetCompany is not null or (u is not null and u.role <> coursework.petcaresystem.enums.UserRole.CLIENT))")
    List<Object[]> findActiveServiceRatings();
}
