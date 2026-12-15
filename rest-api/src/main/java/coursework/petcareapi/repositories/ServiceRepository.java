package coursework.petcareapi.repositories;

import coursework.petcaresystem.model.Service;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ServiceRepository extends JpaRepository<Service, Integer> {
    List<Service> findByCompany_Id(int companyId);

    @Query("select distinct s from Service s left join fetch s.company left join fetch s.employees")
    List<Service> findAllWithCompanyAndEmployees();
}
