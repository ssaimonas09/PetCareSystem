package coursework.petcareapi.controllers;

import coursework.petcareapi.repositories.EmployeeRepository;
import coursework.petcareapi.repositories.ReviewRepository;
import coursework.petcaresystem.model.Employee;
import coursework.petcaresystem.model.Review;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/providers")
public class ProviderController {
    private final EmployeeRepository employees;
    private final ReviewRepository reviews;

    public ProviderController(EmployeeRepository employees, ReviewRepository reviews) {
        this.employees = employees; this.reviews = reviews;
    }

    record ProviderResponse(int id, String firstName, String lastName, String description,
                            boolean active, Integer companyId, Double averageRating, int reviewCount) {}

    @GetMapping
    public List<ProviderResponse> list(@RequestParam(defaultValue = "") String name) {
        return employees.findAll().stream().filter(e -> name.isBlank() ||
                (e.getFirstName() + " " + e.getLastName()).toLowerCase().contains(name.toLowerCase()))
                .map(this::response).toList();
    }

    @GetMapping("/{id}")
    public ProviderResponse get(@PathVariable int id) {
        Employee employee = employees.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return response(employee);
    }

    private ProviderResponse response(Employee e) {
        List<Review> active = reviews.findByTargetUser_Id(e.getId()).stream().filter(Review::isReviewActive).toList();
        Double average = active.isEmpty() ? null : active.stream().mapToInt(Review::getRating).average().orElseThrow();
        return new ProviderResponse(e.getId(), e.getFirstName(), e.getLastName(), e.getDescription(),
                e.isActive(), e.getCompany() == null ? null : e.getCompany().getId(), average, active.size());
    }
}
