package coursework.petcaresystem.hibernate;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

class SchemaValidationIntegrationTest {
    @Test
    void desktopModelValidatesAgainstMigratedSchema() {
        String schema = System.getProperty("petcare.validate.schema");
        assumeTrue(schema != null && schema.matches("[a-zA-Z0-9_]+"));
        try (EntityManagerFactory ignored = Persistence.createEntityManagerFactory("PetCare", Map.of(
                "jakarta.persistence.jdbc.url", "jdbc:mysql://localhost:3306/" + schema,
                "hibernate.hbm2ddl.auto", "validate"))) {
            // Creating the factory validates the entire mapped model.
        }
    }
}
