package coursework.petcareapi.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GeoDistanceTest {

    @Test
    void returnsNullWhenAnyCoordinateIsMissing() {
        assertNull(GeoDistance.km(null, 25.2797, 54.6872, 25.2797));
        assertNull(GeoDistance.km(54.6872, null, 54.6872, 25.2797));
        assertNull(GeoDistance.km(54.6872, 25.2797, null, 25.2797));
        assertNull(GeoDistance.km(54.6872, 25.2797, 54.6872, null));
    }

    @Test
    void returnsZeroForIdenticalCoordinates() {
        Double d = GeoDistance.km(54.6872, 25.2797, 54.6872, 25.2797);
        assertNotNull(d);
        assertEquals(0.0, d, 1e-6);
    }

    @Test
    void calculatesVilniusToKaunasDistanceAccurately() {
        Double km = GeoDistance.km(54.6872, 25.2797, 54.8985, 23.9036);
        assertNotNull(km);
        assertTrue(km > 85.0 && km < 100.0, "Expected ~91 km between Vilnius and Kaunas, got " + km);
    }
}
