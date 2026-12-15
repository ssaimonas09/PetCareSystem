package coursework.petcareapi.repositories;

import coursework.petcaresystem.model.CompanyOwner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface CompanyOwnerRepository extends JpaRepository<CompanyOwner, Integer> {
    Optional<CompanyOwner> findByCompany_Id(int companyId);

    @Query("select o.company.id, o.id from CompanyOwner o where o.company is not null")
    List<Object[]> findAllCompanyOwnerIds();
}
