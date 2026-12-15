package coursework.petcareapi.controllers;

import coursework.petcareapi.repositories.*;
import coursework.petcareapi.security.ApiAuth;
import coursework.petcareapi.services.GeoRoutingService;
import coursework.petcareapi.services.ServiceCatalogService;
import coursework.petcaresystem.enums.PetSize;
import coursework.petcaresystem.enums.PetSpecies;
import coursework.petcaresystem.model.Company;
import coursework.petcaresystem.model.Employee;
import coursework.petcaresystem.model.Service;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/services")
public class ServiceController {
    private final ServiceRepository services;
    private final CompanyRepository companies;
    private final EmployeeRepository employees;
    private final ReservationRepository reservations;
    private final IdAllocator ids;
    private final ApiAuth auth;
    private final ServiceCatalogService catalog;
    private final GeoRoutingService geoRouting;

    public ServiceController(ServiceRepository services, CompanyRepository companies,
                             EmployeeRepository employees, ReservationRepository reservations,
                             IdAllocator ids, ApiAuth auth, ServiceCatalogService catalog,
                             GeoRoutingService geoRouting) {
        this.services = services;
        this.companies = companies;
        this.employees = employees;
        this.reservations = reservations;
        this.ids = ids;
        this.auth = auth;
        this.catalog = catalog;
        this.geoRouting = geoRouting;
    }

    @GetMapping
    public List<ServiceResponse> list(@RequestParam(defaultValue = "") String text,
                                      @RequestParam(required = false) Integer companyId,
                                      @RequestParam(required = false) Double minPrice,
                                      @RequestParam(required = false) Double maxPrice,
                                      @RequestParam(defaultValue = "") String city,
                                      @RequestParam(defaultValue = "") String serviceType,
                                      @RequestParam(required = false) PetSpecies species,
                                      @RequestParam(required = false) PetSize size,
                                      @RequestParam(defaultValue = "") String locationType,
                                      @RequestParam(required = false) Integer maxDurationMinutes,
                                      @RequestParam(required = false) Integer minDurationMinutes,
                                      @RequestParam(required = false) Double minRating,
                                      @RequestParam(required = false) Integer minPopularity,
                                      @RequestParam(required = false) Double latitude,
                                      @RequestParam(required = false) Double longitude,
                                      @RequestParam(defaultValue = "") String originCity,
                                      @RequestParam(defaultValue = "") String originAddress,
                                      @RequestParam(required = false) Double radiusKm,
                                      @RequestParam(required = false) LocalDate date,
                                      @RequestParam(required = false) LocalTime time,
                                      @RequestParam(required = false) Boolean available,
                                      @RequestParam(required = false) Boolean active,
                                      @RequestParam(defaultValue = "name") String sort) {
        Double resolvedLat = latitude;
        Double resolvedLon = longitude;
        if (resolvedLat == null && resolvedLon == null && originAddress != null && !originAddress.isBlank()) {
            GeoRoutingService.LatLon point = geoRouting.geocode(originCity, originAddress);
            if (point == null) {
                throw new IllegalArgumentException("Nepavyko rasti nurodyto adreso. Patikrinkite gatvę ir miestą.");
            }
            resolvedLat = point.latitude();
            resolvedLon = point.longitude();
        }
        var criteria = new ServiceCatalogService.SearchCriteria(
                text, companyId, minPrice, maxPrice, city, serviceType, species, size,
                locationType, maxDurationMinutes, minDurationMinutes, minRating, minPopularity,
                resolvedLat, resolvedLon, radiusKm, date, time, available, active, sort);
        return catalog.search(criteria).stream()
                .map(m -> ServiceResponse.from(m.service()).withMetrics(m.averageRating(), m.popularity(), m.distanceKm()))
                .toList();
    }

    @GetMapping("/address-suggestions")
    public List<GeoRoutingService.AddressSuggestion> suggestAddresses(
            @RequestParam(defaultValue = "") String city,
            @RequestParam(defaultValue = "") String q) {
        return geoRouting.suggestAddresses(city, q);
    }

    @GetMapping("/{id}")
    public ServiceResponse get(@PathVariable int id) {
        return ServiceResponse.from(find(id));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<ServiceResponse> create(@RequestBody ServiceInput input) {
        input.validate();
        Company company = company(input.companyId());
        auth.ownerOrAdmin(company.getId());
        Service service = new Service(ids.next("Service"), input.name().trim(), input.description(),
                input.price(), input.durationMinutes(), input.active() == null || input.active());
        service.setCompany(company);
        assign(service, input.employeeIds());
        details(service, input);
        Service saved = services.saveAndFlush(service);
        return ResponseEntity.created(URI.create("/api/services/" + saved.getId())).body(ServiceResponse.from(saved));
    }

    @PutMapping("/{id}")
    @Transactional
    public ServiceResponse update(@PathVariable int id, @RequestBody ServiceInput input) {
        Service service = find(id);
        auth.ownerOrAdmin(service.getCompany().getId());
        input.validate();
        service.setName(input.name().trim());
        service.setDescription(input.description());
        service.setPrice(input.price());
        service.setDurationMinutes(input.durationMinutes());
        if (input.active() != null) service.setActive(input.active());
        if (input.companyId() != null && input.companyId() != service.getCompany().getId()) {
            throw new IllegalArgumentException("Service company cannot be changed after creation.");
        }
        if (input.employeeIds() != null) {
            service.getEmployees().clear();
            assign(service, input.employeeIds());
        }
        details(service, input);
        return ServiceResponse.from(services.saveAndFlush(service));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable int id) {
        Service service = find(id);
        auth.ownerOrAdmin(service.getCompany().getId());
        if (reservations.existsByService_Id(id)) {
            service.setActive(false);
            services.saveAndFlush(service);
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        try {
            services.delete(service);
            services.flush();
        } catch (DataIntegrityViolationException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Service has related records.");
        }
        return ResponseEntity.noContent().build();
    }

    private void assign(Service service, List<Integer> employeeIds) {
        if (employeeIds == null) return;
        for (int employeeId : employeeIds) {
            Employee employee = employees.findById(employeeId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found."));
            if (employee.getCompany() == null || employee.getCompany().getId() != service.getCompany().getId()) {
                throw new IllegalArgumentException("Employee must belong to the service company.");
            }
            service.assignEmployee(employee);
        }
    }

    private void details(Service service, ServiceInput input) {
        service.setServiceType(input.serviceType());
        service.setAllowedSpecies(input.allowedSpecies() == null || input.allowedSpecies().isEmpty() ? null :
                String.join(",", input.allowedSpecies().stream().map(Enum::name).toList()));
        service.setAllowedSizes(input.allowedSizes() == null || input.allowedSizes().isEmpty() ? null :
                String.join(",", input.allowedSizes().stream().map(Enum::name).toList()));
        service.setLocationType(input.locationType());
    }

    private Company company(Integer id) {
        if (id == null) throw new IllegalArgumentException("companyId is required.");
        return companies.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found."));
    }

    private Service find(int id) {
        return services.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));
    }
}
