package coursework.petcaresystem.model;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Column;

@Entity
public class Review extends Message {
    private int rating;
    @ManyToOne
    @jakarta.persistence.JoinColumn(name = "targetUser_id")
    private User targetUser;
    @ManyToOne
    @jakarta.persistence.JoinColumn(name = "targetCompany_id")
    private Company targetCompany;
    @Column(name = "reviewActive")
    private Boolean reviewActive = true;
    private Integer petBehaviorRating;
    @Column(name = "reviewSlot", unique = true, length = 80)
    private String reviewSlot;

    protected Review() {
    }

    public Review(int id, String title, String body, Reservation reservation,
                  User sender, int rating) {
        super(id, title, body, reservation, sender);
        this.rating = rating;
        this.reviewSlot = reservation.getId() + ":" + sender.getId();
    }

    public int getRating() { return rating; }
    public void setRating(int value) { rating = value; }
    public User getTargetUser() { return targetUser; }
    public Company getTargetCompany() { return targetCompany; }
    public boolean isReviewActive() { return reviewActive == null || reviewActive; }
    public Integer getPetBehaviorRating() { return petBehaviorRating; }
    public String getReviewSlot() { return reviewSlot; }
    public void setTargetUser(User value) { targetUser = value; }
    public void setTargetCompany(Company value) { targetCompany = value; }
    public void setReviewActive(boolean value) { reviewActive = value; }
    public void setPetBehaviorRating(Integer value) { petBehaviorRating = value; }
    public void setReviewSlot(String value) { reviewSlot = value; }
}
