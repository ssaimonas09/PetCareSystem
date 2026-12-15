package coursework.petcareapi.repositories;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;

/** Uses the same monotonic counters as the desktop application. */
@Component
public class IdAllocator {
    private final JdbcTemplate jdbc;

    public IdAllocator(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public int next(String entityName) {
        if (!java.util.Set.of("User", "Company", "Pet", "Service", "Reservation", "Message", "Incident", "Address",
                "WorkSchedule", "ScheduleBlock", "CareLog", "CarePhoto", "PublicComment")
                .contains(entityName)) {
            throw new IllegalArgumentException("Unknown entity counter: " + entityName);
        }
        return jdbc.execute((ConnectionCallback<Integer>) connection -> {
            try (var update = connection.prepareStatement(
                    "UPDATE EntityIdCounter SET last_id = LAST_INSERT_ID(last_id + 1) WHERE entity_name = ?")) {
                update.setString(1, entityName);
                if (update.executeUpdate() != 1) {
                    throw new IllegalStateException("Missing ID counter for " + entityName);
                }
            }
            try (var query = connection.prepareStatement("SELECT LAST_INSERT_ID()");
                 ResultSet result = query.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        });
    }
}
