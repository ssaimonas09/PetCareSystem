package coursework.petcareapi.controllers;

import coursework.petcareapi.repositories.ClientRepository;
import coursework.petcareapi.repositories.UserRepository;
import coursework.petcareapi.repositories.IdAllocator;
import coursework.petcareapi.security.ApiAuth;
import coursework.petcaresystem.model.Client;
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
@RequestMapping("/api/clients")
public class ClientController {
    private final ClientRepository repository;
    private final UserRepository users;
    private final IdAllocator ids;
    private final ApiAuth auth;

    public ClientController(ClientRepository repository, UserRepository users, IdAllocator ids, ApiAuth auth) {
        this.repository = repository;
        this.users = users;
        this.ids = ids;
        this.auth = auth;
    }

    @GetMapping
    public List<UserResponse> list(@RequestParam(name = "name", defaultValue = "") String name) {
        auth.adminOnly();
        String search = name.trim();
        List<Client> matches;
        if (search.isEmpty()) {
            matches = repository.findAll();
        } else {
            matches = repository.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(search, search);
        }

        List<UserResponse> results = new ArrayList<>();
        for (Client client : matches) {
            results.add(UserResponse.from(client));
        }
        return results;
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable("id") int id) {
        auth.selfOrAdmin(id);
        return UserResponse.from(find(id));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<UserResponse> create(@RequestBody UserInput input) {
        auth.adminOnly();
        input.validate(true);
        String passwordHash = PasswordUtil.hash(input.password());
        Client client = new Client(ids.next("User"), input.username().trim(),
                passwordHash, input.firstName().trim(), input.lastName().trim(),
                input.email().trim(), input.phone(), Boolean.TRUE.equals(input.blocked()));

        Client saved = save(client);
        return ResponseEntity.created(URI.create("/api/clients/" + saved.getId()))
                .body(UserResponse.from(saved));
    }

    @PutMapping("/{id}")
    @Transactional
    public UserResponse update(@PathVariable("id") int id, @RequestBody UserInput input) {
        auth.selfOrAdmin(id);
        Client client = find(id);
        input.validate(false);
        input.update(client, auth.admin());
        return UserResponse.from(save(client));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") int id) {
        auth.adminOnly();
        Client client = find(id);
        try {
            repository.delete(client);
        } catch (DataIntegrityViolationException error) {
            // The existing foreign keys protect pets, reservations, services and related records.
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Client has related records and cannot be deleted.");
        }
        return ResponseEntity.noContent().build();
    }

    private Client find(int id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Client not found."));
    }

    private Client save(Client client) {
        try {
            return repository.saveAndFlush(client);
        } catch (DataIntegrityViolationException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username or ID already exists. Check the username and retry.");
        }
    }
}
