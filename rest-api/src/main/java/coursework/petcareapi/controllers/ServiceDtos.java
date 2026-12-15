package coursework.petcareapi.controllers;

import coursework.petcaresystem.model.Service;
import coursework.petcaresystem.enums.PetSpecies;
import coursework.petcaresystem.enums.PetSize;
import java.util.List;

record ServiceInput(String name, String description, Double price, Integer durationMinutes,
                    Boolean active, Integer companyId, List<Integer> employeeIds,
                    String serviceType, List<PetSpecies> allowedSpecies, List<PetSize> allowedSizes, String locationType) {
    void validate() {
        if (name == null || name.isBlank() || name.length() > 255) throw new IllegalArgumentException("Service name is required (up to 255 characters).");
        if (description != null && description.length() > 255) throw new IllegalArgumentException("Description is too long.");
        if (price == null || !Double.isFinite(price) || price < 0 || price > 999999.99) throw new IllegalArgumentException("Price must be between 0 and 999999.99 EUR.");
        if (durationMinutes == null || durationMinutes < 1 || durationMinutes > 10080) throw new IllegalArgumentException("Duration must be 1–10080 minutes.");
        if (serviceType != null && serviceType.length() > 80 || locationType != null && locationType.length() > 80)
            throw new IllegalArgumentException("Service type or location is too long.");
    }
}

record ServiceResponse(int id, String name, String description, double price, int durationMinutes,
                       boolean active, int companyId, String companyName, String companyCity, String companyAddress,
                       List<Integer> employeeIds,
                       String serviceType, List<String> allowedSpecies, List<String> allowedSizes,
                       String locationType, Double averageRating, Long popularity, Double distanceKm) {
    static ServiceResponse from(Service service) {
        var company = service.getCompany();
        return new ServiceResponse(service.getId(), service.getName(), service.getDescription(),
                service.getPrice(), service.getDurationMinutes(), service.isActive(),
                company != null ? company.getId() : 0,
                company != null ? company.getName() : null,
                company != null ? company.getCity() : null,
                company != null ? company.getAddress() : null,
                service.getEmployees().stream().map(e -> e.getId()).toList(),
                service.getServiceType(), split(service.getAllowedSpecies()), split(service.getAllowedSizes()),
                service.getLocationType(), null, null, null);
    }

    ServiceResponse withMetrics(Double rating, long popularity, Double distanceKm) {
        return new ServiceResponse(id, name, description, price, durationMinutes, active, companyId,
                companyName, companyCity, companyAddress,
                employeeIds, serviceType, allowedSpecies, allowedSizes, locationType, rating, popularity, distanceKm);
    }

    private static List<String> split(String value) {
        return value == null || value.isBlank() ? List.of() : List.of(value.split(","));
    }
}
