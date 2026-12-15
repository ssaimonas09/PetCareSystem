package coursework.petcareapi.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeoRoutingServiceTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void normalizesLithuanianStreetSuffixesWithAndWithoutDiacritics() {
        assertEquals("Ozo g. 18", GeoRoutingService.normalizeLithuanianAddress("Ozo gatve 18"));
        assertEquals("Ozo g. 18", GeoRoutingService.normalizeLithuanianAddress("Ozo gatvė 18"));
        assertEquals("Ozo g. 18", GeoRoutingService.normalizeLithuanianAddress("Ozo g.18"));
        assertEquals("Ozo g. 18", GeoRoutingService.normalizeLithuanianAddress("Ozo g 18"));
        assertEquals("Ozo g. 18", GeoRoutingService.normalizeLithuanianAddress("Ozo gatve18"));
        assertEquals("Ozo g. 18", GeoRoutingService.normalizeLithuanianAddress("Ozo g. 18-5"));
        assertEquals("Ozo g. 18", GeoRoutingService.normalizeLithuanianAddress("Ozo gatve 18, bt. 4"));
        assertEquals("Gedimino pr. 1", GeoRoutingService.normalizeLithuanianAddress("Gedimino prospektas 1"));
        assertEquals("Laisves al. 45", GeoRoutingService.normalizeLithuanianAddress("Laisves aleja 45"));
        assertEquals("Laisvės al. 45", GeoRoutingService.normalizeLithuanianAddress("Laisvės alėja 45"));
        assertEquals("Silutes pl. 21", GeoRoutingService.normalizeLithuanianAddress("Silutes plentas 21"));
        assertEquals("Laisves a. 1", GeoRoutingService.normalizeLithuanianAddress("Laisves aikste 1"));
        assertEquals("Zemaites g. 15A", GeoRoutingService.normalizeLithuanianAddress("Zemaites gatve 15A"));
    }

    @Test
    void preservesLeadingInitialsAndHouseLetters() {
        assertEquals("G. Petkevičaitės g. 5",
                GeoRoutingService.normalizeLithuanianAddress("G. Petkevičaitės gatve 5"));
        assertEquals("A. Mickevičiaus g. 10A",
                GeoRoutingService.normalizeLithuanianAddress("A. Mickevičiaus gatvė 10A"));
    }

    @Test
    void stripsStreetSuffixAndHouseNumberAndRedundantCity() {
        assertEquals("Laisves 45", GeoRoutingService.stripStreetSuffix("Laisves g. 45"));
        assertEquals("Gedimino 1", GeoRoutingService.stripStreetSuffix("Gedimino pr. 1"));
        assertEquals("Ozo g.", GeoRoutingService.stripHouseNumber("Ozo g. 18"));
        assertEquals("Ozo g.", GeoRoutingService.stripHouseNumber("Ozo g. 18A"));
        assertEquals("Ozo gatve 18", GeoRoutingService.stripRedundantCity("Ozo gatve 18, Vilnius", "Vilnius"));
        assertEquals("Taikos pr. 28", GeoRoutingService.stripRedundantCity("Klaipeda, Taikos pr. 28", "Klaipėda"));
    }

    @Test
    void matchesCityIgnoresDiacriticsAndRejectsOtherCities() throws Exception {
        var kaunasItem = json.readTree("""
                {"address":{"road":"Laisvės al.","city":"Kaunas"},"display_name":"45, Laisvės al., Kaunas"}
                """);
        var nemaksciaiItem = json.readTree("""
                {"address":{"road":"Laisvės g.","village":"Nemakščiai"},"display_name":"45, Laisvės g., Nemakščiai"}
                """);
        var klaipedaItem = json.readTree("""
                {"address":{"road":"Taikos pr.","city":"Klaipėda"},"display_name":"28, Taikos pr., Klaipėda"}
                """);
        var cityBoundaryItem = json.readTree("""
                {"class":"boundary","type":"administrative","addresstype":"city","address":{"city":"Vilnius"}}
                """);

        assertTrue(GeoRoutingService.matchesCity(kaunasItem, "Kaunas"));
        assertFalse(GeoRoutingService.matchesCity(nemaksciaiItem, "Kaunas"));
        assertTrue(GeoRoutingService.matchesCity(klaipedaItem, "Klaipeda"));
        assertTrue(GeoRoutingService.matchesCity(klaipedaItem, "Klaipėda"));
        assertTrue(GeoRoutingService.isCityLevelResult(cityBoundaryItem));
        assertFalse(GeoRoutingService.isCityLevelResult(kaunasItem));
    }

    @Test
    void matchesQueryTokenRejectsUnrelatedGibberishAndAcceptsFoldedAndMinorTypoStreets() {
        assertTrue(GeoRoutingService.matchesQueryToken("Žirmūnų g.", "Zirmunu g. 70"));
        assertTrue(GeoRoutingService.matchesQueryToken("Laisvės al.", "Laisves gatve 45"));
        assertTrue(GeoRoutingService.matchesQueryToken("Saulėtekio al.", "Sauletikio g. 16"));
        assertTrue(GeoRoutingService.matchesQueryToken("Akropolis", "Akropolis"));
        assertFalse(GeoRoutingService.matchesQueryToken("Geležinkelio g.", "Sauletikio g. 16"));
        assertFalse(GeoRoutingService.matchesQueryToken("Gedimino pr.", "asdfghjkl 123"));
        assertFalse(GeoRoutingService.matchesQueryToken("Ozo g.", "NeegzistuojantiXyzGatve 99999"));
    }

    @Test
    void matchesSuggestionPrefixFiltersNoiseAndSupportsLithuanianPrefixes() {
        assertTrue(GeoRoutingService.matchesSuggestionPrefix("Žirmūnų g.", "Zirm"));
        assertTrue(GeoRoutingService.matchesSuggestionPrefix("Gedimino pr.", "Gedi"));
        assertTrue(GeoRoutingService.matchesSuggestionPrefix("Saulėtekio al.", "Saule"));
        assertTrue(GeoRoutingService.matchesSuggestionPrefix("Saulėtekio al.", "Sauletik"));
        assertTrue(GeoRoutingService.matchesSuggestionPrefix("Laisvės al.", "Laisv"));
        assertTrue(GeoRoutingService.matchesSuggestionPrefix("Taikos pr.", "Taik"));
        assertFalse(GeoRoutingService.matchesSuggestionPrefix("Kareivių g.", "Zirm"));
        assertFalse(GeoRoutingService.matchesSuggestionPrefix("Saulėtekio g.", "Gedi"));
        assertFalse(GeoRoutingService.matchesSuggestionPrefix("Šeškinės g.", "Sau"));
    }
}
