package coursework.petcareapi.security;

import coursework.petcareapi.repositories.UserRepository;
import coursework.petcaresystem.model.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Component
public class TokenFilter extends OncePerRequestFilter {
    private final JdbcTemplate jdbc;
    private final UserRepository users;

    public TokenFilter(JdbcTemplate jdbc, UserRepository users) {
        this.jdbc = jdbc;
        this.users = users;
    }

    public static String digest(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        boolean publicPath = path.equals("/api/health") || path.equals("/api/auth/login")
                || path.equals("/api/auth/register") || path.equals("/error");
        if (!publicPath) {
            String header = request.getHeader("Authorization");
            if (header == null || !header.startsWith("Bearer ") || header.length() <= 7) {
                response.sendError(401, "Bearer token required");
                return;
            }
            String hash = digest(header.substring(7));
            var ids = jdbc.queryForList("SELECT user_id FROM ApiSession WHERE token_hash = ? AND expires_at > UTC_TIMESTAMP()",
                    Integer.class, hash);
            User user = ids.isEmpty() ? null : users.findById(ids.getFirst()).orElse(null);
            if (user == null || user.isBlocked()) {
                response.sendError(401, "Invalid or expired token");
                return;
            }
            request.setAttribute("apiUser", user);
        }
        chain.doFilter(request, response);
    }
}
