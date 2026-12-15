package coursework.petcareapi.repositories;

import coursework.petcaresystem.model.Company;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, Integer> {
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query(value = "UPDATE Address SET streetAddressLine1 = :street, city = :city WHERE company_id = :id", nativeQuery = true)
    void updateAddressDetails(int id, String street, String city);
}
