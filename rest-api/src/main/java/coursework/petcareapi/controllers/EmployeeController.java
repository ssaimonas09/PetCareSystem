package coursework.petcareapi.controllers;

import coursework.petcareapi.repositories.EmployeeRepository;
import coursework.petcareapi.repositories.UserRepository;
import coursework.petcareapi.repositories.CompanyRepository;
import coursework.petcareapi.repositories.IdAllocator;
import coursework.petcareapi.security.ApiAuth;
import coursework.petcaresystem.model.Company;
import coursework.petcaresystem.model.Employee;
import coursework.petcaresystem.security.PasswordUtil;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
    private final EmployeeRepository repository;
    private final UserRepository users;
    private final CompanyRepository companies;
    private final IdAllocator ids;
    private final ApiAuth auth;

    public EmployeeController(EmployeeRepository repository, UserRepository users,
                              CompanyRepository companies, IdAllocator ids, ApiAuth auth) {
        this.repository = repository;
        this.users = users;
        this.companies = companies;
        this.ids = ids;
        this.auth = auth;
    }

    @GetMapping
    public List<UserResponse> list(@RequestParam(name = "name", defaultValue = "") String name) {
        if (!auth.admin()) {
            int companyId = auth.managedCompanyId();
            return repository.findByCompany_Id(companyId).stream()
                    .filter(e -> name.isBlank() || (e.getFirstName() + " " + e.getLastName()).toLowerCase().contains(name.toLowerCase()))
                    .map(UserResponse::from).toList();
        }
        String search = name.trim();
        List<Employee> matches;
        if (search.isEmpty()) {
            matches = repository.findAll();
        } else {
            matches = repository.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(search, search);
        }

        List<UserResponse> results = new ArrayList<>();
        for (Employee employee : matches) {
            results.add(UserResponse.from(employee));
        }
        return results;
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable("id") int id) {
        Employee employee = find(id);
        if (auth.user().getId() != id && !auth.admin()) {
            if (employee.getCompany() == null) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            auth.ownerOrAdmin(employee.getCompany().getId());
        }
        return UserResponse.from(employee);
    }

    @PostMapping
    @Transactional
    public ResponseEntity<UserResponse> create(@RequestBody UserInput input) {
        input.validate(true);
        Company company = company(input.companyId());
        auth.ownerOrAdmin(company.getId());
        String passwordHash = PasswordUtil.hash(input.password());
        Employee employee = new Employee(ids.next("User"), input.username().trim(),
                passwordHash, input.firstName().trim(), input.lastName().trim(),
                input.email().trim(), input.phone(), input.description(), !Boolean.FALSE.equals(input.active()),
                Boolean.TRUE.equals(input.blocked()));
        employee.setCompany(company);

        Employee saved = save(employee);
        return ResponseEntity.created(URI.create("/api/employees/" + saved.getId()))
                .body(UserResponse.from(saved));
    }

    @PutMapping("/{id}")
    @Transactional
    public UserResponse update(@PathVariable("id") int id, @RequestBody UserInput input) {
        Employee employee = find(id);
        if (!auth.admin()) {
            if (employee.getCompany() == null) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            auth.ownerOrAdmin(employee.getCompany().getId());
        }
        input.validate(false);
        input.update(employee, auth.admin());
        if (input.companyId() != null && (employee.getCompany() == null || input.companyId() != employee.getCompany().getId())) {
            throw new IllegalArgumentException("Employee company cannot be changed after creation.");
        }
        employee.setDescription(input.description());
        if (input.active() != null) {
            employee.setActive(input.active());
        }
        return UserResponse.from(save(employee));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") int id) {
        Employee employee = find(id);
        if (!auth.admin()) {
            if (employee.getCompany() == null) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            auth.ownerOrAdmin(employee.getCompany().getId());
        }
        try {
            repository.delete(employee);
        } catch (DataIntegrityViolationException error) {
            // The existing foreign keys protect pets, reservations, services and related records.
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Employee has related records and cannot be deleted.");
        }
        return ResponseEntity.noContent().build();
    }

    private Employee find(int id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found."));
    }

    private Employee save(Employee employee) {
        try {
            return repository.saveAndFlush(employee);
        } catch (DataIntegrityViolationException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username or ID already exists. Check the username and retry.");
        }
    }

    private Company company(Integer id) {
        if (id == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "companyId is required.");
        return companies.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found."));
    }
}
