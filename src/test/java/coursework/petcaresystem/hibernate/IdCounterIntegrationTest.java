package coursework.petcaresystem.hibernate;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class IdCounterIntegrationTest {
    @Test
    void idsKeepIncreasingWithoutSavedObjects() {
        assumeTrue(Boolean.getBoolean("petcare.db.it"));
        EntityManagerFactory factory = Persistence.createEntityManagerFactory("PetCare");
        try {
            GenericHibernate database = new GenericHibernate(factory);
            int first = database.nextId("Service");
            int second = database.nextId("Service");
            assertTrue(first > 0);
            assertEquals(first + 1, second);
        } finally {
            factory.close();
        }
    }
}
