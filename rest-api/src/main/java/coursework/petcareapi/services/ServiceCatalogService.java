package coursework.petcareapi.services;

import coursework.petcareapi.availability.Availability;
import coursework.petcareapi.repositories.ReservationRepository;
import coursework.petcareapi.repositories.ReviewRepository;
import coursework.petcareapi.repositories.ServiceRepository;
import coursework.petcareapi.util.GeoDistance;
import coursework.petcaresystem.enums.PetSize;
import coursework.petcaresystem.enums.PetSpecies;
import coursework.petcaresystem.model.Company;
import coursework.petcaresystem.model.Employee;
import coursework.petcaresystem.model.Service;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Business-layer service for searching, filtering, scoring, and sorting pet-care services.
 * Preloads ratings and reservation counts in bulk to keep query complexity O(1) per request.
 */
@org.springframework.stereotype.Service
public class ServiceCatalogService {
    private final ServiceRepository services;
    private final ReservationRepository reservations;
    private final ReviewRepository reviews;
    private final Availability availability;
    private final GeoRoutingService geoRouting;

    public ServiceCatalogService(ServiceRepository services, ReservationRepository reservations,
                                 ReviewRepository reviews, Availability availability,
                                 GeoRoutingService geoRouting) {
        this.services = services;
        this.reservations = reservations;
        this.reviews = reviews;
        this.availability = availability;
        this.geoRouting = geoRouting;
    }

    public record SearchCriteria(
            String text, Integer companyId, Double minPrice, Double maxPrice,
            String city, String serviceType, PetSpecies species, PetSize size,
            String locationType, Integer maxDurationMinutes, Integer minDurationMinutes,
            Double minRating, Integer minPopularity, Double latitude, Double longitude, Double radiusKm,
            LocalDate date, LocalTime time, Boolean available, Boolean active, String sort) {

        public void validate() {
            if (minPrice != null && (minPrice < 0 || !Double.isFinite(minPrice))
                    || maxPrice != null && (maxPrice < 0 || !Double.isFinite(maxPrice))
                    || minPrice != null && maxPrice != null && minPrice > maxPrice) {
                throw new IllegalArgumentException("Invalid price range.");
            }
            if (minDurationMinutes != null && minDurationMinutes <= 0
                    || maxDurationMinutes != null && maxDurationMinutes <= 0
                    || minDurationMinutes != null && maxDurationMinutes != null && minDurationMinutes > maxDurationMinutes) {
                throw new IllegalArgumentException("Invalid duration range.");
            }
            if (minPopularity != null && minPopularity < 0) {
                throw new IllegalArgumentException("Invalid minimum popularity filter.");
            }
            if ((latitude == null) != (longitude == null)
                    || latitude != null && (!Double.isFinite(latitude) || latitude < -90 || latitude > 90)
                    || longitude != null && (!Double.isFinite(longitude) || longitude < -180 || longitude > 180)
                    || radiusKm != null && (!Double.isFinite(radiusKm) || radiusKm < 0 || latitude == null)
                    || (available != null || date != null || time != null) && (date == null || time == null)
                    || minRating != null && (!Double.isFinite(minRating) || minRating < 1 || minRating > 5)) {
                throw new IllegalArgumentException("Invalid location, availability or rating filter.");
            }
            if (date != null && time != null) {
                LocalDateTime requested = LocalDateTime.of(date, time);
                if (!requested.isAfter(LocalDateTime.now()) || date.isAfter(LocalDate.now().plusMonths(3))) {
                    throw new IllegalArgumentException("Choose a future date and time within the next three months.");
                }
            }
        }
    }

    public record ServiceWithMetrics(Service service, Double averageRating, long popularity, Double distanceKm) {}

    public List<ServiceWithMetrics> search(SearchCriteria criteria) {
        criteria.validate();
        String qText = foldText(criteria.text());
        String qCity = foldText(criteria.city());
        String qServiceType = normalizeServiceType(criteria.serviceType());
        String qLocationType = normalizeLocationType(criteria.locationType());
        Boolean availabilityFilter = criteria.available() != null
                ? criteria.available()
                : (criteria.date() != null ? Boolean.TRUE : null);

        List<Service> matches = new ArrayList<>(services.findAllWithCompanyAndEmployees());
        Map<Integer, Double> ratingsByService = preloadServiceRatings(matches);
        Map<Integer, Long> bookingsByService = preloadBookingCounts();
        Map<Integer, Double> distancesByService = computeDistances(matches, criteria.latitude(), criteria.longitude());

        matches.removeIf(s -> criteria.companyId() != null && (s.getCompany() == null || s.getCompany().getId() != criteria.companyId())
                || !qText.isEmpty() && !foldText((s.getName() == null ? "" : s.getName()) + " "
                        + (s.getDescription() == null ? "" : s.getDescription())).contains(qText)
                || criteria.minPrice() != null && s.getPrice() < criteria.minPrice()
                || criteria.maxPrice() != null && s.getPrice() > criteria.maxPrice()
                || !qCity.isEmpty() && (s.getCompany() == null || s.getCompany().getCity() == null
                        || !foldText(s.getCompany().getCity()).contains(qCity))
                || !qServiceType.isEmpty() && !normalizeServiceType(s.getServiceType()).equalsIgnoreCase(qServiceType)
                || criteria.species() != null && !matchesCsvEnum(s.getAllowedSpecies(), criteria.species().name())
                || criteria.size() != null && !matchesCsvEnum(s.getAllowedSizes(), criteria.size().name())
                || !qLocationType.isEmpty() && !normalizeLocationType(s.getLocationType()).equalsIgnoreCase(qLocationType)
                || criteria.maxDurationMinutes() != null && s.getDurationMinutes() > criteria.maxDurationMinutes()
                || criteria.minDurationMinutes() != null && s.getDurationMinutes() < criteria.minDurationMinutes()
                || criteria.minRating() != null && (ratingsByService.get(s.getId()) == null || ratingsByService.get(s.getId()) < criteria.minRating())
                || criteria.minPopularity() != null && bookingsByService.getOrDefault(s.getId(), 0L) < criteria.minPopularity()
                || criteria.radiusKm() != null && (distancesByService.get(s.getId()) == null || distancesByService.get(s.getId()) > criteria.radiusKm())
                || availabilityFilter != null && s.getEmployees().stream().anyMatch(e ->
                        availability.isAvailable(s, e, LocalDateTime.of(criteria.date(), criteria.time()), 0)) != availabilityFilter
                || criteria.active() != null && s.isActive() != criteria.active());

        matches.sort(buildComparator(criteria.sort(), criteria.latitude(), ratingsByService, bookingsByService, distancesByService));

        return matches.stream()
                .map(s -> new ServiceWithMetrics(
                        s,
                        ratingsByService.get(s.getId()),
                        bookingsByService.getOrDefault(s.getId(), 0L),
                        distancesByService.get(s.getId())))
                .toList();
    }

    private Comparator<Service> buildComparator(String sort, Double latitude,
                                                Map<Integer, Double> ratings,
                                                Map<Integer, Long> bookings,
                                                Map<Integer, Double> distances) {
        return switch (sort == null ? "name" : sort) {
            case "price" -> Comparator.comparingDouble(Service::getPrice);
            case "duration" -> Comparator.comparingInt(Service::getDurationMinutes);
            case "name" -> Comparator.comparing(Service::getName, String.CASE_INSENSITIVE_ORDER);
            case "rating" -> Comparator.comparing((Service s) -> ratings.get(s.getId()),
                    Comparator.nullsLast(Comparator.reverseOrder()));
            case "popularity" -> Comparator.comparingLong((Service s) -> bookings.getOrDefault(s.getId(), 0L)).reversed()
                    .thenComparing(Service::getName, String.CASE_INSENSITIVE_ORDER);
            case "distance" -> {
                if (latitude == null) throw new IllegalArgumentException("distance sort requires latitude and longitude.");
                yield Comparator.comparing((Service s) -> distances.get(s.getId()),
                        Comparator.nullsLast(Comparator.naturalOrder()));
            }
            default -> throw new IllegalArgumentException("sort must be name, price, duration, rating, popularity or distance.");
        };
    }

    private Map<Integer, Double> computeDistances(List<Service> list, Double latitude, Double longitude) {
        Map<Integer, Double> result = new HashMap<>();
        if (latitude == null || longitude == null) return result;
        List<Company> companies = list.stream()
                .map(Service::getCompany)
                .filter(c -> c != null && c.getLatitude() != null && c.getLongitude() != null)
                .toList();
        Map<Integer, Double> byCompany = geoRouting.roadDistancesKm(latitude, longitude, companies);
        for (Service s : list) {
            if (s.getCompany() != null) {
                Double d = byCompany.get(s.getCompany().getId());
                if (d == null) {
                    d = GeoDistance.km(latitude, longitude, s.getCompany().getLatitude(), s.getCompany().getLongitude());
                }
                if (d != null) result.put(s.getId(), d);
            }
        }
        return result;
    }

    private Map<Integer, Double> preloadServiceRatings(List<Service> list) {
        Map<Integer, List<Integer>> byService = groupRatings(reviews.findActiveServiceRatings());
        Map<Integer, Double> result = new HashMap<>();
        for (Service service : list) {
            List<Integer> ratings = byService.getOrDefault(service.getId(), List.of());
            if (!ratings.isEmpty()) {
                long sum = 0;
                for (int r : ratings) sum += r;
                result.put(service.getId(), (double) sum / ratings.size());
            }
        }
        return result;
    }

    private static Map<Integer, List<Integer>> groupRatings(List<Object[]> rows) {
        Map<Integer, List<Integer>> map = new HashMap<>();
        for (Object[] row : rows) {
            Integer key = ((Number) row[0]).intValue();
            Integer value = ((Number) row[1]).intValue();
            map.computeIfAbsent(key, k -> new ArrayList<>()).add(value);
        }
        return map;
    }

    private Map<Integer, Long> preloadBookingCounts() {
        Map<Integer, Long> counts = new HashMap<>();
        for (Object[] row : reservations.countGroupedByService()) {
            counts.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
        }
        return counts;
    }

    private static boolean matchesCsvEnum(String csv, String expected) {
        if (csv == null || csv.isBlank()) return true;
        for (String token : csv.split(",")) {
            if (token.trim().equalsIgnoreCase(expected)) return true;
        }
        return false;
    }

    public static String normalizeServiceType(String raw) {
        if (raw == null) return "";
        String value = raw.trim();
        if (value.isEmpty()) return "";
        String lower = value.toLowerCase(Locale.ROOT);
        return switch (lower) {
            case "walking", "vedžiojimas", "vedziojimas" -> "WALKING";
            case "pet_sitting", "sitting", "priežiūra namuose", "prieziura namuose" -> "PET_SITTING";
            case "boarding", "gyvūnų viešbutis", "gyvunu viesbutis", "viešbutis", "viesbutis" -> "BOARDING";
            case "grooming", "kirpimas ir higiena", "kirpimas" -> "GROOMING";
            case "training", "dresūra", "dresura" -> "TRAINING";
            case "daycare", "dienos priežiūra", "dienos prieziura" -> "DAYCARE";
            case "vet", "veterinary", "veterinarinė priežiūra", "veterinarine prieziura" -> "VET";
            default -> value.toUpperCase(Locale.ROOT);
        };
    }

    public static String normalizeLocationType(String raw) {
        if (raw == null) return "";
        String value = raw.trim();
        if (value.isEmpty()) return "";
        String lower = value.toLowerCase(Locale.ROOT);
        return switch (lower) {
            case "outdoor", "lauke" -> "OUTDOOR";
            case "indoor", "patalpose" -> "INDOOR";
            case "at_client_home", "client_home", "kliento namuose" -> "AT_CLIENT_HOME";
            case "at_provider", "provider_facility", "facility", "paslaugų teikėjo patalpose", "paslaugu teikejo patalpose" -> "AT_PROVIDER";
            case "both", "lauke arba patalpose" -> "BOTH";
            default -> value.toUpperCase(Locale.ROOT);
        };
    }

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private static String foldText(String raw) {
        if (raw == null) return "";
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) return "";
        return COMBINING_MARKS.matcher(Normalizer.normalize(trimmed, Normalizer.Form.NFD)).replaceAll("");
    }
}
