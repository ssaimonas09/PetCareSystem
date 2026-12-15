package coursework.petcareapi.controllers;

import coursework.petcareapi.repositories.*;
import coursework.petcareapi.security.ApiAuth;
import coursework.petcaresystem.model.Company;
import coursework.petcaresystem.model.CompanyOwner;
import coursework.petcaresystem.security.PasswordUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/company-owners")
public class CompanyOwnerController {
    private final CompanyOwnerRepository owners;
    private final CompanyRepository companies;
    private final IdAllocator ids;
    private final ApiAuth auth;

    public CompanyOwnerController(CompanyOwnerRepository owners, CompanyRepository companies, IdAllocator ids, ApiAuth auth) {
        this.owners = owners; this.companies = companies; this.ids = ids; this.auth = auth;
    }

    @GetMapping
    public List<UserResponse> list() {
        auth.adminOnly(); return owners.findAll().stream().map(UserResponse::from).toList();
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable int id) {
        auth.selfOrAdmin(id); return UserResponse.from(owner(id));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<UserResponse> create(@RequestBody UserInput input) {
        auth.adminOnly(); input.validate(true);
        Company company = company(input.companyId());
        if (owners.findByCompany_Id(company.getId()).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Company already has an owner.");
        CompanyOwner owner = new CompanyOwner(ids.next("User"), input.username().trim(), PasswordUtil.hash(input.password()),
                input.firstName().trim(), input.lastName().trim(), input.email().trim(), input.phone(), Boolean.TRUE.equals(input.blocked()));
        owner.assignCompany(company);
        CompanyOwner saved = owners.saveAndFlush(owner);
        return ResponseEntity.created(URI.create("/api/company-owners/" + saved.getId())).body(UserResponse.from(saved));
    }

    @PutMapping("/{id}")
    @Transactional
    public UserResponse update(@PathVariable int id, @RequestBody UserInput input) {
        auth.adminOnly(); CompanyOwner owner = owner(id); input.validate(false); input.update(owner, true);
        if (input.companyId() != null && (owner.getCompany() == null || input.companyId() != owner.getCompany().getId())) {
            Company company = company(input.companyId());
            if (owners.findByCompany_Id(company.getId()).isPresent())
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Company already has an owner.");
            owner.assignCompany(company);
        }
        return UserResponse.from(owners.saveAndFlush(owner));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable int id) {
        auth.adminOnly(); CompanyOwner owner = owner(id); owners.delete(owner); owners.flush();
        return ResponseEntity.noContent().build();
    }

    private CompanyOwner owner(int id) { return owners.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)); }
    private Company company(Integer id) {
        if (id == null) throw new IllegalArgumentException("companyId is required.");
        return companies.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found."));
    }
}
