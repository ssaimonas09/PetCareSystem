package coursework.petcareapi.controllers;

import coursework.petcareapi.repositories.*;
import coursework.petcareapi.security.ApiAuth;
import coursework.petcaresystem.model.Administrator;
import coursework.petcaresystem.model.User;
import coursework.petcaresystem.security.PasswordUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
public class AdminController {
    private final UserRepository users;
    private final AdministratorRepository admins;
    private final IdAllocator ids;
    private final ApiAuth auth;

    public AdminController(UserRepository users, AdministratorRepository admins, IdAllocator ids, ApiAuth auth) {
        this.users = users; this.admins = admins; this.ids = ids; this.auth = auth;
    }

    @GetMapping
    public List<UserResponse> list() {
        auth.adminOnly(); return users.findAll().stream().map(UserResponse::from).toList();
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable int id) {
        auth.adminOnly(); return UserResponse.from(user(id));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<UserResponse> createAdmin(@RequestBody UserInput input) {
        auth.adminOnly(); input.validate(true);
        Administrator admin = new Administrator(ids.next("User"), input.username().trim(),
                PasswordUtil.hash(input.password()), input.firstName().trim(), input.lastName().trim(),
                input.email().trim(), input.phone(), Boolean.TRUE.equals(input.blocked()));
        Administrator saved = admins.saveAndFlush(admin);
        return ResponseEntity.created(URI.create("/api/admin/users/" + saved.getId())).body(UserResponse.from(saved));
    }

    @PutMapping("/{id}")
    @Transactional
    public UserResponse updateAdmin(@PathVariable int id, @RequestBody UserInput input) {
        auth.adminOnly();
        Administrator admin = admins.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        input.validate(false);
        if (id == auth.user().getId() && Boolean.TRUE.equals(input.blocked()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot block your own admin account.");
        input.update(admin, true);
        return UserResponse.from(admins.saveAndFlush(admin));
    }

    record BlockInput(boolean blocked) {}

    @PatchMapping("/{id}/blocked")
    @Transactional
    public UserResponse block(@PathVariable int id, @RequestBody BlockInput input) {
        auth.adminOnly();
        if (id == auth.user().getId() && input.blocked())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot block your own admin account.");
        User user = user(id); user.setBlocked(input.blocked());
        return UserResponse.from(users.saveAndFlush(user));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> deleteAdmin(@PathVariable int id) {
        auth.adminOnly();
        if (id == auth.user().getId()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot delete your own admin account.");
        Administrator admin = admins.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        admins.delete(admin); admins.flush();
        return ResponseEntity.noContent().build();
    }

    private User user(int id) { return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)); }
}
