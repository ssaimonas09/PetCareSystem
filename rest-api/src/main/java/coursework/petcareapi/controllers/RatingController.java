package coursework.petcareapi.controllers;

import coursework.petcareapi.repositories.ReviewRepository;
import coursework.petcareapi.repositories.UserRepository;
import coursework.petcareapi.security.ApiAuth;
import coursework.petcaresystem.enums.UserRole;
import coursework.petcaresystem.model.Reservation;
import coursework.petcaresystem.model.Review;
import coursework.petcaresystem.model.User;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/ratings")
public class RatingController {
    private final ReviewRepository reviews;
    private final UserRepository users;
    private final ApiAuth auth;
    public RatingController(ReviewRepository reviews, UserRepository users, ApiAuth auth) {
        this.reviews = reviews; this.users = users; this.auth = auth;
    }

    record RatingSummary(int count, Double average) {
        static RatingSummary from(List<Review> reviews) {
            var active = reviews.stream().filter(Review::isReviewActive).toList();
            return new RatingSummary(active.size(), active.isEmpty() ? null :
                    active.stream().mapToInt(Review::getRating).average().orElseThrow());
        }
    }

    record ReceivedReviewResponse(int id, int reservationId, String serviceName, String reservationDate,
                                  int senderId, String senderName, int rating, Integer petBehaviorRating,
                                  String comment, LocalDateTime createdAt) {
        static ReceivedReviewResponse from(Review review) {
            Reservation res = review.getReservation();
            User sender = review.getSender();
            String senderName = sender == null ? "" : (sender.getFirstName() + " " + sender.getLastName()).trim();
            if (senderName.isEmpty() && sender != null) senderName = sender.getUsername();
            String serviceName = res != null && res.getService() != null ? res.getService().getName() : "";
            String reservationDate = res != null ? res.getDate() : "";
            return new ReceivedReviewResponse(
                    review.getId(),
                    res != null ? res.getId() : 0,
                    serviceName,
                    reservationDate,
                    sender != null ? sender.getId() : 0,
                    senderName,
                    review.getRating(),
                    review.getPetBehaviorRating(),
                    review.getMessageBody(),
                    review.getDateCreated()
            );
        }
    }

    @GetMapping("/companies/{id}")
    public RatingSummary company(@PathVariable int id) {
        return RatingSummary.from(reviews.findByTargetCompany_Id(id));
    }

    @GetMapping("/users/{id}")
    public RatingSummary user(@PathVariable int id) {
        var target = users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (target.getRole() == UserRole.CLIENT) auth.selfOrAdmin(id);
        return RatingSummary.from(reviews.findByTargetUser_Id(id));
    }

    @GetMapping("/users/{id}/reviews")
    public List<ReceivedReviewResponse> userReviews(@PathVariable int id) {
        users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        auth.selfOrAdmin(id);
        return reviews.findByTargetUser_Id(id).stream()
                .filter(Review::isReviewActive)
                .sorted(Comparator.comparing(Review::getDateCreated, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Review::getId, Comparator.reverseOrder()))
                .map(ReceivedReviewResponse::from)
                .toList();
    }
}
