package coursework.petcareapi.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import coursework.petcareapi.util.GeoDistance;
import coursework.petcaresystem.model.Company;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Resolves Lithuanian street addresses via OpenStreetMap Nominatim (with Lithuanian street-type
 * normalization, diacritic-insensitive matching, city validation, and Photon fallback) and computes
 * real driving road distances via OSRM, with automatic Haversine fallback when offline.
 */
@Service
public class GeoRoutingService {
    private static final String USER_AGENT = "PetCareSystem/1.0 (coursework)";
    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final Pattern DOT_BEFORE_DIGIT = Pattern.compile("\\.(\\d)");
    private static final Pattern SUFFIX_BEFORE_DIGIT = Pattern.compile(
            "(?iu)\\b(gatv[eė]|prospektas|al[eė]ja|plentas|skersgatvis|aik[sš]t[eė]|kelias|takas)(\\d)");
    private static final Pattern APARTMENT_WORD_SUFFIX = Pattern.compile(
            "(?iu)(?:,?\\s+(?:bt\\.?|but\\.?|butas|k\\.?|kab\\.?)\\s*\\d+[a-zA-Z]?)$");
    private static final Pattern APARTMENT_DASH_SUFFIX = Pattern.compile("(\\b\\d+[a-zA-Z]?)-\\d+\\b");
    private static final Pattern TRAILING_HOUSE_NUMBER = Pattern.compile("\\s+\\d+[a-zA-Z]?$");
    private static final Pattern LEADING_HOUSE_NUMBER = Pattern.compile("^\\d+[a-zA-Z]?\\s+");
    private static final Pattern MULTI_SPACE = Pattern.compile("\\s+");
    private static final Set<String> CANONICAL_SUFFIXES = Set.of(
            "g.", "pr.", "al.", "pl.", "skg.", "a.", "kel.", "tak.", "bulv.", "kr.");
    private static final Set<String> CITY_LEVEL_TYPES = Set.of(
            "city", "town", "municipality", "county", "state", "country", "administrative");

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();
    private final ObjectMapper json;
    private final Map<String, Optional<LatLon>> geocodeCache = new ConcurrentHashMap<>();
    private final Map<String, List<AddressSuggestion>> suggestionCache = new ConcurrentHashMap<>();
    private final Map<String, Map<Integer, Double>> roadDistanceCache = new ConcurrentHashMap<>();
    private final Object nominatimLock = new Object();
    private long lastNominatimCallMs = 0L;

    public GeoRoutingService(ObjectMapper json) {
        this.json = json;
    }

    public record LatLon(double latitude, double longitude, String displayName) {}

    public record AddressSuggestion(
            String label,
            String subtitle,
            boolean hasHouseNumber,
            double latitude,
            double longitude) {}

    public List<AddressSuggestion> suggestAddresses(String city, String query) {
        String c = city == null ? "" : city.trim();
        String raw = query == null ? "" : query.trim();
        if (raw.length() < 2) return List.of();

        String cleaned = stripRedundantCity(raw, c);
        String normalized = normalizeLithuanianAddress(cleaned);
        if (normalized.length() < 2) return List.of();

        String cacheKey = foldText(c) + "|" + foldText(normalized);
        List<AddressSuggestion> cached = suggestionCache.get(cacheKey);
        if (cached != null) return cached;

        boolean hasDigits = normalized.chars().anyMatch(Character::isDigit);
        String bareQuery = stripStreetSuffix(normalized);
        String searchText = !bareQuery.isEmpty() ? bareQuery : normalized;

        List<AddressSuggestion> results = List.of();
        if (!hasDigits) {
            results = fetchPhotonSuggestions(searchText, c, false, true);
        }
        if (results.isEmpty()) {
            results = fetchPhotonSuggestions(searchText, c, hasDigits, false);
        }
        if (!results.isEmpty()) {
            suggestionCache.put(cacheKey, results);
        }
        return results;
    }

    private List<AddressSuggestion> fetchPhotonSuggestions(String query, String expectedCity,
                                                           boolean includeHouseNumbers, boolean streetLayerOnly) {
        try {
            String targetCity = foldText(expectedCity);
            String fullQuery = expectedCity == null || expectedCity.isBlank()
                    ? query
                    : query + " " + expectedCity;
            StringBuilder url = new StringBuilder(
                    "https://photon.komoot.io/api/?limit=15&bbox=20.9,53.8,26.9,56.5&q=")
                    .append(URLEncoder.encode(fullQuery, StandardCharsets.UTF_8));
            if (streetLayerOnly) {
                url.append("&layer=street");
            }
            double[] bias = LT_CITY_CENTERS.get(targetCity);
            if (bias != null) {
                url.append(String.format(Locale.ROOT, "&lat=%.4f&lon=%.4f", bias[0], bias[1]));
            }
            HttpRequest request = HttpRequest.newBuilder(URI.create(url.toString()))
                    .header("User-Agent", USER_AGENT)
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) return List.of();

            JsonNode features = json.readTree(response.body()).path("features");
            if (!features.isArray() || features.isEmpty()) return List.of();

            Map<String, AddressSuggestion> unique = new LinkedHashMap<>();
            for (JsonNode feature : features) {
                JsonNode props = feature.path("properties");
                String type = props.path("type").asText("").toLowerCase(Locale.ROOT);
                if (CITY_LEVEL_TYPES.contains(type)) continue;

                String featureCity = firstNonEmpty(
                        props.path("city").asText(""),
                        props.path("town").asText(""),
                        props.path("village").asText(""));
                if (!targetCity.isEmpty() && !foldText(featureCity).equals(targetCity)) continue;

                String street = props.path("street").asText("").trim();
                String name = props.path("name").asText("").trim();
                String house = props.path("housenumber").asText("").trim();
                String baseStreet = !street.isEmpty() ? street : name;
                if (baseStreet.isEmpty()) continue;

                String canonicalStreet = normalizeLithuanianAddress(baseStreet);
                if (!matchesSuggestionPrefix(canonicalStreet, query)) continue;

                boolean withHouse = includeHouseNumbers && !house.isEmpty();
                String label = withHouse ? (canonicalStreet + " " + house) : canonicalStreet;
                String dedupKey = foldText(label);
                if (unique.containsKey(dedupKey)) continue;

                JsonNode coords = feature.path("geometry").path("coordinates");
                if (!coords.isArray() || coords.size() < 2) continue;
                double lon = coords.get(0).asDouble();
                double lat = coords.get(1).asDouble();

                String district = firstNonEmpty(
                        props.path("district").asText(""),
                        props.path("locality").asText(""));
                String subtitle = !district.isEmpty() && !foldText(district).equals(foldText(featureCity))
                        ? (featureCity.isEmpty() ? district : district + ", " + featureCity)
                        : featureCity;

                unique.put(dedupKey, new AddressSuggestion(label, subtitle, withHouse, lat, lon));
                if (unique.size() >= 6) break;
            }
            return List.copyOf(unique.values());
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private static String firstNonEmpty(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v.trim();
        }
        return "";
    }

    static boolean matchesSuggestionPrefix(String candidateStreet, String query) {
        String foldedCandidate = foldText(candidateStreet);
        if (foldedCandidate.isEmpty()) return false;
        String bareQuery = stripStreetSuffix(normalizeLithuanianAddress(query));
        String[] candidateWords = foldedCandidate.split("[\\s.,/\"„“-]+");
        boolean sawWord = false;
        for (String token : foldText(bareQuery).split("[\\s.,/-]+")) {
            if (token.length() < 2 || token.chars().allMatch(Character::isDigit)) continue;
            sawWord = true;
            boolean matchedToken = false;
            int maxEdits = token.length() >= 8 ? 2 : (token.length() >= 5 ? 1 : 0);
            for (String cw : candidateWords) {
                if (cw.length() < 2 || cw.chars().allMatch(Character::isDigit)) continue;
                if (cw.startsWith(token) || (token.length() >= 4 && cw.contains(token))) {
                    matchedToken = true;
                    break;
                }
                if (maxEdits > 0 && Math.abs(cw.length() - token.length()) <= maxEdits
                        && levenshtein(token, cw) <= maxEdits) {
                    matchedToken = true;
                    break;
                }
                if (maxEdits > 0 && cw.length() > token.length()
                        && levenshtein(token, cw.substring(0, token.length())) <= 1) {
                    matchedToken = true;
                    break;
                }
            }
            if (!matchedToken) return false;
        }
        return sawWord;
    }

    public LatLon geocode(String city, String address) {
        String c = city == null ? "" : city.trim();
        String a = address == null ? "" : address.trim();
        if (c.isEmpty() && a.isEmpty()) return null;

        String cleanedAddress = stripRedundantCity(a, c);
        String normalizedAddress = normalizeLithuanianAddress(cleanedAddress);
        String cacheKey = foldText(c) + "|" + foldText(normalizedAddress);
        Optional<LatLon> cached = geocodeCache.get(cacheKey);
        if (cached != null) return cached.orElse(null);

        LatLon resolved = normalizedAddress.isEmpty()
                ? resolveCityOnly(c)
                : resolveStreetAddress(c, normalizedAddress);

        if (resolved != null) {
            geocodeCache.put(cacheKey, Optional.of(resolved));
        }
        return resolved;
    }

    private LatLon resolveCityOnly(String city) {
        LatLon resolved = fetchNominatimStructured(null, city, true);
        if (resolved == null) {
            resolved = fetchNominatimFreeText(city + ", Lithuania", city, false);
        }
        return resolved;
    }

    private static final Map<String, double[]> LT_CITY_CENTERS = Map.of(
            "vilnius", new double[]{54.6872, 25.2797},
            "kaunas", new double[]{54.8985, 23.9036},
            "klaipeda", new double[]{55.7033, 21.1443},
            "siauliai", new double[]{55.9349, 23.3137},
            "panevezys", new double[]{55.7348, 24.3575},
            "alytus", new double[]{54.3963, 24.0459},
            "marijampole", new double[]{54.5599, 23.3541},
            "palanga", new double[]{55.9175, 21.0686},
            "druskininkai", new double[]{54.0157, 23.9870}
    );

    private LatLon resolveStreetAddress(String city, String normalizedAddress) {
        String withoutSuffix = stripStreetSuffix(normalizedAddress);

        // 1: Structured Nominatim search with normalized street suffix (e.g., "Ozo g. 18")
        LatLon match = fetchNominatimStructured(normalizedAddress, city, false);
        if (match != null) return match;

        // 2: Suffix-stripped structured Nominatim (e.g., "Laisves gatve 45" -> "Laisves 45" -> "Laisvės al. 45")
        if (!withoutSuffix.isEmpty() && !withoutSuffix.equalsIgnoreCase(normalizedAddress)) {
            match = fetchNominatimStructured(withoutSuffix, city, false);
            if (match != null) return match;
        }

        // 3: Photon OSM geocoder with city coordinate bias (fast, diacritic-tolerant, separate rate-limit)
        String photonStreet = !withoutSuffix.isEmpty() ? withoutSuffix : normalizedAddress;
        match = fetchPhoton(photonStreet, city);
        if (match != null) return match;

        // 4: Free-text Nominatim search (handles landmarks, squares, districts such as "Akropolis")
        String freeTextQuery = city.isEmpty()
                ? normalizedAddress + ", Lithuania"
                : normalizedAddress + ", " + city + ", Lithuania";
        match = fetchNominatimFreeText(freeTextQuery, city, true, normalizedAddress);
        if (match != null) return match;

        // 5: If a specific house number wasn't mapped in OSM, resolve the street itself in the same city
        String streetOnly = stripHouseNumber(normalizedAddress);
        if (!streetOnly.isEmpty() && !streetOnly.equalsIgnoreCase(normalizedAddress)) {
            match = fetchNominatimStructured(streetOnly, city, false);
            if (match != null) return match;
            String streetOnlyBare = stripStreetSuffix(streetOnly);
            if (!streetOnlyBare.isEmpty() && !streetOnlyBare.equalsIgnoreCase(streetOnly)) {
                return fetchNominatimStructured(streetOnlyBare, city, false);
            }
        }
        return null;
    }

    public Map<Integer, Double> roadDistancesKm(double originLat, double originLon, List<Company> companies) {
        Map<Integer, Company> unique = new LinkedHashMap<>();
        for (Company c : companies) {
            if (c != null && c.getLatitude() != null && c.getLongitude() != null) {
                unique.putIfAbsent(c.getId(), c);
            }
        }
        if (unique.isEmpty()) return Map.of();

        List<Company> targets = new ArrayList<>(unique.values());
        StringBuilder cacheKey = new StringBuilder(String.format(Locale.ROOT, "%.4f,%.4f", originLat, originLon));
        for (Company c : targets) {
            cacheKey.append('|').append(c.getId()).append(':')
                    .append(String.format(Locale.ROOT, "%.4f,%.4f", c.getLatitude(), c.getLongitude()));
        }
        Map<Integer, Double> cached = roadDistanceCache.get(cacheKey.toString());
        if (cached != null) return cached;

        Map<Integer, Double> result = fetchOsrmTableKm(originLat, originLon, targets);
        boolean usedOsrm = !result.isEmpty();
        for (Company c : targets) {
            if (!result.containsKey(c.getId())) {
                Double fallback = GeoDistance.km(originLat, originLon, c.getLatitude(), c.getLongitude());
                if (fallback != null) result.put(c.getId(), fallback);
            }
        }
        if (usedOsrm) {
            roadDistanceCache.put(cacheKey.toString(), Map.copyOf(result));
        }
        return result;
    }

    private LatLon fetchNominatimStructured(String street, String city, boolean allowCityLevel) {
        StringBuilder url = new StringBuilder(
                "https://nominatim.openstreetmap.org/search?format=json&addressdetails=1&limit=10&countrycodes=lt");
        if (street != null && !street.isBlank()) {
            url.append("&street=").append(URLEncoder.encode(street, StandardCharsets.UTF_8));
        }
        if (city != null && !city.isBlank()) {
            url.append("&city=").append(URLEncoder.encode(city, StandardCharsets.UTF_8));
        }
        return executeNominatim(url.toString(), city, !allowCityLevel, street);
    }

    private LatLon fetchNominatimFreeText(String query, String expectedCity, boolean rejectCityLevel) {
        return fetchNominatimFreeText(query, expectedCity, rejectCityLevel, null);
    }

    private LatLon fetchNominatimFreeText(String query, String expectedCity, boolean rejectCityLevel, String streetCheck) {
        String url = "https://nominatim.openstreetmap.org/search?format=json&addressdetails=1&limit=10&countrycodes=lt&q="
                + URLEncoder.encode(query, StandardCharsets.UTF_8);
        return executeNominatim(url, expectedCity, rejectCityLevel, streetCheck);
    }

    private LatLon executeNominatim(String url, String expectedCity, boolean rejectCityLevel, String streetCheck) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .header("User-Agent", USER_AGENT)
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
            HttpResponse<String> response = sendThrottledNominatim(request);
            if (response != null && (response.statusCode() == 429 || response.statusCode() == 629)) {
                response = sendThrottledNominatim(request);
            }
            if (response == null || response.statusCode() != 200) return null;
            JsonNode arr = json.readTree(response.body());
            if (!arr.isArray() || arr.isEmpty()) return null;
            for (JsonNode item : arr) {
                if (rejectCityLevel && isCityLevelResult(item)) continue;
                if (!matchesCity(item, expectedCity)) continue;
                String display = item.path("display_name").asText("");
                if (streetCheck != null && !streetCheck.isBlank() && !matchesQueryToken(display, streetCheck)) {
                    continue;
                }
                double lat = Double.parseDouble(item.path("lat").asText());
                double lon = Double.parseDouble(item.path("lon").asText());
                return new LatLon(lat, lon, display);
            }
            return null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private HttpResponse<String> sendThrottledNominatim(HttpRequest request) throws Exception {
        synchronized (nominatimLock) {
            long now = System.currentTimeMillis();
            long waitMs = 1050L - (now - lastNominatimCallMs);
            if (waitMs > 0) {
                Thread.sleep(waitMs);
            }
            lastNominatimCallMs = System.currentTimeMillis();
        }
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private LatLon fetchPhoton(String street, String expectedCity) {
        try {
            String query = expectedCity == null || expectedCity.isBlank()
                    ? street
                    : street + " " + expectedCity;
            String targetCity = foldText(expectedCity);
            StringBuilder url = new StringBuilder(
                    "https://photon.komoot.io/api/?limit=10&bbox=20.9,53.8,26.9,56.5&q=")
                    .append(URLEncoder.encode(query, StandardCharsets.UTF_8));
            double[] bias = LT_CITY_CENTERS.get(targetCity);
            if (bias != null) {
                url.append(String.format(Locale.ROOT, "&lat=%.4f&lon=%.4f", bias[0], bias[1]));
            }
            HttpRequest request = HttpRequest.newBuilder(URI.create(url.toString()))
                    .header("User-Agent", USER_AGENT)
                    .timeout(Duration.ofSeconds(4))
                    .GET()
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) return null;
            JsonNode features = json.readTree(response.body()).path("features");
            if (!features.isArray() || features.isEmpty()) return null;
            for (JsonNode feature : features) {
                JsonNode props = feature.path("properties");
                String type = props.path("type").asText("").toLowerCase(Locale.ROOT);
                if (CITY_LEVEL_TYPES.contains(type)) continue;
                if (!targetCity.isEmpty()) {
                    String fc = foldText(props.path("city").asText(""));
                    if (!fc.equals(targetCity)) continue;
                }
                String streetOrName = (props.path("street").asText("") + " " + props.path("name").asText("")).trim();
                if (!matchesQueryToken(streetOrName, street)) continue;
                JsonNode coords = feature.path("geometry").path("coordinates");
                if (!coords.isArray() || coords.size() < 2) continue;
                double lon = coords.get(0).asDouble();
                double lat = coords.get(1).asDouble();
                String label = props.path("street").asText(props.path("name").asText(""));
                return new LatLon(lat, lon, label);
            }
            return null;
        } catch (Exception ignored) {
            return null;
        }
    }

    static boolean matchesQueryToken(String candidateText, String query) {
        String foldedCandidate = foldText(candidateText);
        if (foldedCandidate.isEmpty()) return false;
        String bareQuery = stripStreetSuffix(normalizeLithuanianAddress(query));
        String[] candidateWords = foldedCandidate.split("[\\s.,/\"„“-]+");
        boolean sawWord = false;
        for (String token : foldText(bareQuery).split("[\\s.,/-]+")) {
            if (token.length() < 3 || token.chars().allMatch(Character::isDigit)) continue;
            sawWord = true;
            String stem = token.length() > 5 ? token.substring(0, token.length() - 1) : token;
            if (foldedCandidate.contains(stem)) return true;
            int maxEdits = token.length() >= 8 ? 2 : (token.length() >= 5 ? 1 : 0);
            if (maxEdits > 0) {
                for (String cw : candidateWords) {
                    if (cw.length() < 4 || cw.chars().allMatch(Character::isDigit)) continue;
                    if (Math.abs(cw.length() - token.length()) <= maxEdits
                            && levenshtein(token, cw) <= maxEdits) {
                        return true;
                    }
                }
            }
        }
        return !sawWord;
    }

    static int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] curr = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            curr[0] = i;
            char ca = a.charAt(i - 1);
            for (int j = 1; j <= b.length(); j++) {
                int cost = ca == b.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(Math.min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] tmp = prev;
            prev = curr;
            curr = tmp;
        }
        return prev[b.length()];
    }

    private Map<Integer, Double> fetchOsrmTableKm(double originLat, double originLon, List<Company> targets) {
        Map<Integer, Double> result = new HashMap<>();
        try {
            StringBuilder coords = new StringBuilder(String.format(Locale.ROOT, "%.6f,%.6f", originLon, originLat));
            for (Company c : targets) {
                coords.append(';').append(String.format(Locale.ROOT, "%.6f,%.6f", c.getLongitude(), c.getLatitude()));
            }
            String url = "https://router.project-osrm.org/table/v1/driving/" + coords + "?sources=0&annotations=distance";
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .header("User-Agent", USER_AGENT)
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) return result;
            JsonNode root = json.readTree(response.body());
            JsonNode row = root.path("distances").path(0);
            if (!row.isArray() || row.size() < targets.size() + 1) return result;
            for (int i = 0; i < targets.size(); i++) {
                JsonNode cell = row.get(i + 1);
                if (cell != null && cell.isNumber()) {
                    double km = Math.round(cell.asDouble() / 10.0) / 100.0;
                    result.put(targets.get(i).getId(), km);
                }
            }
        } catch (Exception ignored) {
            // Fall back to Haversine in caller
        }
        return result;
    }

    static String foldText(String raw) {
        if (raw == null) return "";
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) return "";
        return COMBINING_MARKS.matcher(Normalizer.normalize(trimmed, Normalizer.Form.NFD)).replaceAll("");
    }

    static String stripRedundantCity(String address, String city) {
        if (address == null) return "";
        String trimmed = address.trim();
        String targetCity = foldText(city);
        if (trimmed.isEmpty() || targetCity.isEmpty()) return trimmed;

        String[] parts = trimmed.split(",");
        if (parts.length < 2) return trimmed;
        List<String> kept = new ArrayList<>();
        for (String part : parts) {
            String p = part.trim();
            String folded = foldText(p).replaceAll("\\bm\\.?$", "").trim();
            if (!p.isEmpty() && !folded.equals(targetCity) && !folded.equals("lietuva") && !folded.equals("lithuania")) {
                kept.add(p);
            }
        }
        return kept.isEmpty() ? trimmed : String.join(" ", kept);
    }

    static String normalizeLithuanianAddress(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        if (s.isEmpty()) return "";

        s = s.replace(',', ' ').replace(';', ' ');
        s = DOT_BEFORE_DIGIT.matcher(s).replaceAll(". $1");
        s = SUFFIX_BEFORE_DIGIT.matcher(s).replaceAll("$1 $2");
        s = APARTMENT_WORD_SUFFIX.matcher(s).replaceAll("");
        s = APARTMENT_DASH_SUFFIX.matcher(s).replaceAll("$1");
        s = MULTI_SPACE.matcher(s).replaceAll(" ").trim();
        if (s.isEmpty()) return "";

        String[] tokens = s.split(" ");
        List<String> out = new ArrayList<>(tokens.length);
        for (int i = 0; i < tokens.length; i++) {
            String token = tokens[i];
            String core = foldText(token).replaceAll("[.,]+$", "");
            String mapped = mapStreetSuffix(core, i > 0);
            out.add(mapped != null ? mapped : token);
        }
        return String.join(" ", out);
    }

    private static String mapStreetSuffix(String foldedWord, boolean allowShortAbbrev) {
        return switch (foldedWord) {
            case "gatve", "gatves", "gatvei", "gatveje", "gatv", "gtv" -> "g.";
            case "prospektas", "prospekto", "prospektui", "prospekte", "prosp" -> "pr.";
            case "aleja", "alejos", "alejai", "alejoje" -> "al.";
            case "plentas", "plento", "plentui", "plente" -> "pl.";
            case "skersgatvis", "skersgatvio", "skersgatviui", "skersgatvyje", "skg" -> "skg.";
            case "aikste", "aikstes", "aikstei", "aiksteje", "aikst" -> "a.";
            case "kelias", "kelio", "keliui", "kelyje", "kel" -> "kel.";
            case "takas", "tako", "takui", "take", "tak" -> "tak.";
            case "bulvaras", "bulvaro", "bulvare", "bulv" -> "bulv.";
            case "krantine", "krantines", "krantineje" -> "kr.";
            case "g", "gt" -> allowShortAbbrev ? "g." : null;
            case "pr" -> allowShortAbbrev ? "pr." : null;
            case "al" -> allowShortAbbrev ? "al." : null;
            case "pl" -> allowShortAbbrev ? "pl." : null;
            default -> null;
        };
    }

    static String stripStreetSuffix(String normalized) {
        if (normalized == null || normalized.isBlank()) return "";
        String[] tokens = normalized.trim().split("\\s+");
        List<String> kept = new ArrayList<>(tokens.length);
        for (int i = 0; i < tokens.length; i++) {
            String lower = tokens[i].toLowerCase(Locale.ROOT);
            if (i > 0 && CANONICAL_SUFFIXES.contains(lower)) continue;
            kept.add(tokens[i]);
        }
        return String.join(" ", kept);
    }

    static String stripHouseNumber(String street) {
        if (street == null || street.isBlank()) return "";
        String s = TRAILING_HOUSE_NUMBER.matcher(street.trim()).replaceAll("").trim();
        s = LEADING_HOUSE_NUMBER.matcher(s).replaceAll("").trim();
        return s;
    }

    static boolean matchesCity(JsonNode item, String expectedCity) {
        String target = foldText(expectedCity);
        if (target.isEmpty()) return true;
        if (item == null) return false;

        JsonNode addr = item.path("address");
        if (addr.isObject()) {
            String[] localityKeys = {"city", "town", "village"};
            boolean sawLocality = false;
            for (String key : localityKeys) {
                String val = foldText(addr.path(key).asText(""));
                if (!val.isEmpty()) {
                    sawLocality = true;
                    if (val.equals(target)) return true;
                }
            }
            if (sawLocality) return false;
        }

        String display = item.path("display_name").asText("");
        for (String part : display.split(",")) {
            if (foldText(part).equals(target)) return true;
        }
        return false;
    }

    static boolean isCityLevelResult(JsonNode item) {
        if (item == null) return false;
        String addressType = item.path("addresstype").asText("").toLowerCase(Locale.ROOT);
        if (CITY_LEVEL_TYPES.contains(addressType)) return true;
        String clazz = item.path("class").asText("").toLowerCase(Locale.ROOT);
        String type = item.path("type").asText("").toLowerCase(Locale.ROOT);
        return "boundary".equals(clazz) && "administrative".equals(type);
    }
}
