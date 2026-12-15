package coursework.petcareapi.controllers;

import coursework.petcareapi.repositories.IdAllocator;
import coursework.petcareapi.repositories.UserRepository;
import coursework.petcareapi.security.ApiAuth;
import coursework.petcareapi.security.TokenFilter;
import coursework.petcaresystem.model.Client;
import coursework.petcaresystem.model.User;
import coursework.petcaresystem.security.PasswordUtil;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository users;
    private final IdAllocator ids;
    private final JdbcTemplate jdbc;
    private final ApiAuth auth;
    private final SecureRandom random = new SecureRandom();

    public AuthController(UserRepository users, IdAllocator ids, JdbcTemplate jdbc, ApiAuth auth) {
        this.users = users;
        this.ids = ids;
        this.jdbc = jdbc;
        this.auth = auth;
    }

    record LoginInput(String username, String password) {}
    record LoginResponse(String token, Instant expiresAt, UserResponse user) {}

    @PostMapping("/login")
    @Transactional
    public LoginResponse login(@RequestBody LoginInput input) {
        if (input == null || input.username() == null || input.password() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username and password are required.");
        User user = users.findByUsername(input.username().trim()).orElse(null);
        if (user == null || user.isBlocked() || !PasswordUtil.verify(input.password(), user.getPasswordHash()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials or blocked account.");
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expiry = Instant.now().plusSeconds(30L * 24 * 3600);
        jdbc.update("INSERT INTO ApiSession (token_hash, user_id, expires_at) VALUES (?, ?, DATE_ADD(UTC_TIMESTAMP(), INTERVAL 30 DAY))",
                TokenFilter.digest(token), user.getId());
        return new LoginResponse(token, expiry, UserResponse.from(user));
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public UserResponse register(@RequestBody UserInput input) {
        if (input == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Registration details are required.");
        input.validate(true);
        if (input.password().length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 8 characters.");
        }
        Client client = new Client(ids.next("User"), input.username().trim(), PasswordUtil.hash(input.password()),
                input.firstName().trim(), input.lastName().trim(), input.email().trim(), input.phone(), false);
        try { return UserResponse.from(users.saveAndFlush(client)); }
        catch (DataIntegrityViolationException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists.");
        }
    }

    @GetMapping("/me")
    public UserResponse me() { return UserResponse.from(auth.user()); }

    @PostMapping("/logout")
    public void logout(@RequestHeader(value = "Authorization", required = false) String header) {
        if (header != null && header.startsWith("Bearer ") && header.length() > 7) {
            jdbc.update("DELETE FROM ApiSession WHERE token_hash = ?", TokenFilter.digest(header.substring(7)));
        }
    }
}
