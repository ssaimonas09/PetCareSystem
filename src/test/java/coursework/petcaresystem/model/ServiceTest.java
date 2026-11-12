package coursework.petcaresystem.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class ServiceTest {
    @Test
    void rejectsInvalidPriceAndDuration() {
        assertThrows(IllegalArgumentException.class,
                () -> new Service(1, "Walk", "", -1, 30, true));
        assertThrows(IllegalArgumentException.class,
                () -> new Service(1, "Walk", "", Double.NaN, 30, true));
        assertThrows(IllegalArgumentException.class,
                () -> new Service(1, "Walk", "", 10, 0, true));
        Service service = new Service(1, "Walk", "", 10, 30, true);
        assertThrows(IllegalArgumentException.class, () -> service.setPrice(Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> service.setDurationMinutes(-1));
    }
}
