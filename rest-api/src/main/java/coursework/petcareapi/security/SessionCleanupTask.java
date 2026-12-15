package coursework.petcareapi.security;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Periodically removes expired bearer sessions so ApiSession does not grow unboundedly. */
@Component
public class SessionCleanupTask {
    private final JdbcTemplate jdbc;

    public SessionCleanupTask(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT1M")
    public void purgeExpiredSessions() {
        jdbc.update("DELETE FROM ApiSession WHERE expires_at <= UTC_TIMESTAMP()");
    }
}
