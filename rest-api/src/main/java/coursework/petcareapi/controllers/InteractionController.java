package coursework.petcareapi.controllers;

import coursework.petcareapi.repositories.*;
import coursework.petcareapi.security.ApiAuth;
import coursework.petcaresystem.enums.ReservationStatus;
import coursework.petcaresystem.enums.UserRole;
import coursework.petcaresystem.model.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/reservations/{reservationId}")
public class InteractionController {
    private final ReservationRepository reservations;
    private final MessageRepository messages;
    private final ReviewRepository reviews;
    private final CompanyOwnerRepository owners;
    private final UserRepository users;
    private final CompanyRepository companies;
    private final IdAllocator ids;
    private final ApiAuth auth;

    public InteractionController(ReservationRepository reservations, MessageRepository messages,
                                 ReviewRepository reviews, CompanyOwnerRepository owners, UserRepository users,
                                 CompanyRepository companies, IdAllocator ids, ApiAuth auth) {
        this.reservations = reservations; this.messages = messages; this.reviews = reviews;
        this.owners = owners; this.users = users; this.companies = companies; this.ids = ids; this.auth = auth;
    }

    record MessageInput(String title, String text, Integer recipientId) {}
    record MessageResponse(int id, int reservationId, int senderId, String senderName,
                           Integer recipientId, String recipientName,
                           String title, String text, LocalDateTime sentAt, LocalDateTime readAt,
                           boolean edited, boolean unread) {
        static MessageResponse from(Message m, int viewerId) {
            User s = m.getSender();
            User r = m.getRecipient();
            String sName = s == null ? "" : (s.getFirstName() + " " + s.getLastName()).trim();
            if (sName.isEmpty() && s != null) sName = s.getUsername();
            String rName = r == null ? null : (r.getFirstName() + " " + r.getLastName()).trim();
            if (rName != null && rName.isEmpty()) rName = r.getUsername();
            return new MessageResponse(m.getId(), m.getReservation().getId(), s.getId(), sName,
                    r == null ? null : r.getId(), rName, m.getMessageTitle(),
                    m.getMessageBody(), m.getDateCreated(), m.getReadAt(), m.isEdited(), m.getReadAt() == null
                    && s.getId() != viewerId
                    && (r == null || r.getId() == viewerId));
        }
    }

    @GetMapping("/messages")
    public List<MessageResponse> messages(@PathVariable int reservationId) {
        Reservation reservation = reservation(reservationId); checkParticipant(reservation);
        return messages.findByReservation_IdOrderByDateCreatedAsc(reservationId).stream()
                .filter(m -> !(m instanceof Review))
                .filter(m -> m.getRecipient() == null || m.getRecipient().sameUser(auth.user())
                        || m.getSender().sameUser(auth.user()) || auth.admin())
                .map(m -> MessageResponse.from(m, auth.user().getId())).toList();
    }

    @PostMapping("/messages")
    @Transactional
    public ResponseEntity<MessageResponse> send(@PathVariable int reservationId, @RequestBody MessageInput input) {
        Reservation reservation = reservation(reservationId); checkParticipant(reservation);
        if (input == null || input.text() == null || input.text().isBlank() || input.text().length() > 4000)
            throw new IllegalArgumentException("Message text must contain 1–4000 characters.");
        if (input.title() != null && input.title().length() > 255)
            throw new IllegalArgumentException("Message title is too long.");
        if (input.recipientId() == null || !participantIds(reservation).contains(input.recipientId())
                || input.recipientId().intValue() == auth.user().getId())
            throw new IllegalArgumentException("Recipient must be another reservation participant.");
        User recipient = users.findById(input.recipientId()).orElseThrow();
        Message message = new Message(ids.next("Message"), input.title(), input.text().trim(), reservation, auth.user());
        message.setRecipient(recipient);
        Message saved = messages.saveAndFlush(message);
        return ResponseEntity.created(URI.create("/api/reservations/" + reservationId + "/messages/" + saved.getId()))
                .body(MessageResponse.from(saved, auth.user().getId()));
    }

    @PutMapping("/messages/{messageId}")
    @Transactional
    public MessageResponse edit(@PathVariable int reservationId, @PathVariable int messageId, @RequestBody MessageInput input) {
        Message message = message(reservationId, messageId);
        if (message instanceof Review || !message.getSender().sameUser(auth.user()) && !auth.admin())
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the sender may edit a message.");
        if (input == null || input.text() == null || input.text().isBlank() || input.text().length() > 4000)
            throw new IllegalArgumentException("Message text must contain 1–4000 characters.");
        message.setMessageBody(input.text().trim());
        if (input.title() != null) message.setMessageTitle(input.title());
        return MessageResponse.from(messages.saveAndFlush(message), auth.user().getId());
    }

    @DeleteMapping("/messages/{messageId}")
    @Transactional
    public ResponseEntity<Void> deleteMessage(@PathVariable int reservationId, @PathVariable int messageId) {
        auth.adminOnly();
        Message message = message(reservationId, messageId);
        if (message instanceof Review) throw new ResponseStatusException(HttpStatus.CONFLICT, "Use review removal endpoint.");
        messages.delete(message); messages.flush();
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/messages/{messageId}/read")
    @Transactional
    public MessageResponse markRead(@PathVariable int reservationId, @PathVariable int messageId) {
        Message message = message(reservationId, messageId);
        checkParticipant(message.getReservation());
        if (message.getSender().sameUser(auth.user()) ||
            message.getRecipient() != null && !message.getRecipient().sameUser(auth.user()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the recipient may mark the message as read.");
        message.markReadNow();
        return MessageResponse.from(messages.saveAndFlush(message), auth.user().getId());
    }

    record ReviewInput(Integer rating, String comment, Integer targetUserId, Integer targetCompanyId,
                       Integer petBehaviorRating, Integer senderId) {}
    record ReviewResponse(int id, int reservationId, int senderId, Integer targetUserId,
                          Integer targetCompanyId, int rating, Integer petBehaviorRating, String comment, boolean active) {
        static ReviewResponse from(Review review) {
            return new ReviewResponse(review.getId(), review.getReservation().getId(), review.getSender().getId(),
                    review.getTargetUser() == null ? null : review.getTargetUser().getId(),
                    review.getTargetCompany() == null ? null : review.getTargetCompany().getId(),
                    review.getRating(), review.getPetBehaviorRating(), review.getMessageBody(), review.isReviewActive());
        }
    }

    @GetMapping("/reviews")
    public List<ReviewResponse> reviews(@PathVariable int reservationId) {
        Reservation reservation = reservation(reservationId); checkParticipant(reservation);
        return reviews.findByReservation_Id(reservationId).stream().filter(Review::isReviewActive)
                .map(ReviewResponse::from).toList();
    }

    @PostMapping("/reviews")
    @Transactional
    public ResponseEntity<ReviewResponse> review(@PathVariable int reservationId, @RequestBody ReviewInput input) {
        Reservation reservation = reservation(reservationId); checkParticipant(reservation);
        if (reservation.getStatus() != ReservationStatus.COMPLETED)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Review is allowed only after completion.");
        User reviewer = auth.admin() && input != null && input.senderId() != null
                ? users.findById(input.senderId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reviewer not found."))
                : auth.user();
        if (reviewer.getRole() != UserRole.CLIENT && reviewer.getRole() != UserRole.EMPLOYEE
                || !participantIds(reservation).contains(reviewer.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only participating client or employee may review.");
        if (reviews.existsByReservation_IdAndSender_Id(reservationId, reviewer.getId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This participant already reviewed the reservation.");
        if (input == null || input.rating() == null || input.rating() < 1 || input.rating() > 5)
            throw new IllegalArgumentException("Rating must be 1–5.");
        if (input.comment() != null && input.comment().length() > 4000)
            throw new IllegalArgumentException("Review comment is too long.");
        if (input.petBehaviorRating() != null && (input.petBehaviorRating() < 1 || input.petBehaviorRating() > 5))
            throw new IllegalArgumentException("Pet behavior rating must be 1–5.");
        boolean userTarget = input.targetUserId() != null;
        boolean companyTarget = input.targetCompanyId() != null;
        if (userTarget == companyTarget) throw new IllegalArgumentException("Choose exactly one review target.");
        if (reviewer.getRole() == UserRole.CLIENT) {
            if (userTarget && input.targetUserId().intValue() != reservation.getEmployee().getId()
                    || companyTarget && input.targetCompanyId() != reservation.getService().getCompany().getId())
                throw new IllegalArgumentException("Client may rate this employee or company.");
        } else if (!userTarget || input.targetUserId().intValue() != reservation.getClient().getId()) {
            throw new IllegalArgumentException("Employee may rate this client.");
        }
        Review review = new Review(ids.next("Message"), "Review", input.comment(), reservation, reviewer, input.rating());
        if (reviewer.getRole() == UserRole.EMPLOYEE) review.setPetBehaviorRating(input.petBehaviorRating());
        if (userTarget) review.setTargetUser(users.findById(input.targetUserId()).orElseThrow());
        else review.setTargetCompany(companies.findById(input.targetCompanyId()).orElseThrow());
        Review saved = reviews.saveAndFlush(review);
        return ResponseEntity.created(URI.create("/api/reservations/" + reservationId + "/reviews/" + saved.getId()))
                .body(ReviewResponse.from(saved));
    }

    @DeleteMapping("/reviews/{reviewId}")
    @Transactional
    public ResponseEntity<Void> hideReview(@PathVariable int reservationId, @PathVariable int reviewId) {
        auth.adminOnly();
        Review review = reviews.findById(reviewId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (review.getReservation().getId() != reservationId) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        review.setReviewActive(false); reviews.saveAndFlush(review);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/reviews/{reviewId}")
    @Transactional
    public ReviewResponse editReview(@PathVariable int reservationId, @PathVariable int reviewId,
                                     @RequestBody ReviewInput input) {
        auth.adminOnly();
        Review review = reviews.findById(reviewId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (review.getReservation().getId() != reservationId) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (input == null || input.rating() == null || input.rating() < 1 || input.rating() > 5
                || input.comment() != null && input.comment().length() > 4000)
            throw new IllegalArgumentException("Rating must be 1–5 and comment at most 4000 characters.");
        review.setRating(input.rating()); review.setMessageBody(input.comment());
        if (input.petBehaviorRating() != null) review.setPetBehaviorRating(input.petBehaviorRating());
        return ReviewResponse.from(reviews.saveAndFlush(review));
    }

    private Message message(int reservationId, int id) {
        return messages.findForUpdate(id, reservationId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private Reservation reservation(int id) {
        return reservations.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found."));
    }

    private List<Integer> participantIds(Reservation reservation) {
        var ids = new java.util.ArrayList<Integer>();
        ids.add(reservation.getClient().getId()); ids.add(reservation.getEmployee().getId());
        owners.findByCompany_Id(reservation.getService().getCompany().getId()).ifPresent(o -> ids.add(o.getId()));
        return ids;
    }

    private void checkParticipant(Reservation reservation) {
        if (auth.admin() || participantIds(reservation).contains(auth.user().getId())) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Reservation belongs to another user.");
    }
}
