package coursework.petcareapi.controllers;

import coursework.petcareapi.repositories.*;
import coursework.petcareapi.security.ApiAuth;
import coursework.petcareapi.util.GeoDistance;
import coursework.petcaresystem.model.Company;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {
    private final CompanyRepository companies;
    private final CompanyOwnerRepository owners;
    private final IdAllocator ids;
    private final ApiAuth auth;

    public CompanyController(CompanyRepository companies, CompanyOwnerRepository owners, IdAllocator ids, ApiAuth auth) {
        this.companies = companies; this.owners = owners; this.ids = ids; this.auth = auth;
    }

    record CompanyInput(String name, String city, String address, String description,
                        Boolean active, Double latitude, Double longitude) {
        void validate() {
            if (name == null || name.isBlank() || name.length() > 255 || city == null || city.isBlank() || city.length() > 255)
                throw new IllegalArgumentException("Company name and city are required (up to 255 characters).");
            if (address != null && address.length() > 255 || description != null && description.length() > 255)
                throw new IllegalArgumentException("Address or description is too long.");
            if ((latitude == null) != (longitude == null)
                    || latitude != null && (!Double.isFinite(latitude) || latitude < -90 || latitude > 90)
                    || longitude != null && (!Double.isFinite(longitude) || longitude < -180 || longitude > 180))
                throw new IllegalArgumentException("Invalid coordinates.");
        }
    }
    record CompanyResponse(int id, String name, String city, String address, String description,
                           boolean active, Double latitude, Double longitude, Integer ownerId) {
        static CompanyResponse from(Company company, Integer ownerId) {
            return new CompanyResponse(company.getId(), company.getName(), company.getCity(), company.getAddress(),
                    company.getDescription(), company.isActive(), company.getLatitude(), company.getLongitude(), ownerId);
        }

        static CompanyResponse from(Company company, CompanyOwnerRepository owners) {
            Integer ownerId = owners.findByCompany_Id(company.getId()).map(o -> o.getId()).orElse(null);
            return from(company, ownerId);
        }
    }

    @GetMapping
    public List<CompanyResponse> list(@RequestParam(defaultValue = "") String city,
                                      @RequestParam(required = false) Double latitude,
                                      @RequestParam(required = false) Double longitude,
                                      @RequestParam(required = false) Double radiusKm) {
        if ((latitude == null) != (longitude == null)
                || latitude != null && (!Double.isFinite(latitude) || latitude < -90 || latitude > 90)
                || longitude != null && (!Double.isFinite(longitude) || longitude < -180 || longitude > 180)
                || radiusKm != null && (!Double.isFinite(radiusKm) || radiusKm < 0 || latitude == null))
            throw new IllegalArgumentException("Invalid location filter.");
        String q = city.trim().toLowerCase(java.util.Locale.ROOT);
        Map<Integer, Integer> ownerByCompanyId = new HashMap<>();
        for (Object[] row : owners.findAllCompanyOwnerIds()) {
            ownerByCompanyId.put(((Number) row[0]).intValue(), ((Number) row[1]).intValue());
        }
        return companies.findAll().stream()
                .filter(c -> q.isEmpty() || (c.getCity() != null && c.getCity().trim().toLowerCase(java.util.Locale.ROOT).contains(q)))
                .filter(c -> {
                    if (radiusKm == null) return true;
                    Double d = GeoDistance.km(latitude, longitude, c.getLatitude(), c.getLongitude());
                    return d != null && d <= radiusKm;
                })
                .map(c -> CompanyResponse.from(c, ownerByCompanyId.get(c.getId()))).toList();
    }

    @GetMapping("/{id}")
    public CompanyResponse get(@PathVariable int id) { return CompanyResponse.from(company(id), owners); }

    @PostMapping
    @Transactional
    public ResponseEntity<CompanyResponse> create(@RequestBody CompanyInput input) {
        auth.adminOnly(); input.validate();
        Company company = new Company(ids.next("Company"), input.name().trim(), input.city().trim(),
                input.address(), input.description(), input.active() == null || input.active());
        company.setLatitude(input.latitude()); company.setLongitude(input.longitude());
        Company saved = companies.saveAndFlush(company);
        return ResponseEntity.created(URI.create("/api/companies/" + saved.getId())).body(CompanyResponse.from(saved, owners));
    }

    @PutMapping("/{id}")
    @Transactional
    public CompanyResponse update(@PathVariable int id, @RequestBody CompanyInput input) {
        Company company = company(id); auth.ownerOrAdmin(id); input.validate();
        company.setName(input.name().trim()); company.setCity(input.city().trim());
        company.setAddress(input.address()); company.setDescription(input.description());
        if (input.active() != null) company.setActive(input.active());
        company.setLatitude(input.latitude()); company.setLongitude(input.longitude());
        companies.saveAndFlush(company);
        companies.updateAddressDetails(id, company.getAddress(), company.getCity());
        return CompanyResponse.from(company, owners);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable int id) {
        auth.adminOnly(); Company company = company(id);
        try { companies.delete(company); companies.flush(); }
        catch (DataIntegrityViolationException error) { throw new ResponseStatusException(HttpStatus.CONFLICT, "Company has related records."); }
        return ResponseEntity.noContent().build();
    }

    private Company company(int id) {
        return companies.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found."));
    }
}
