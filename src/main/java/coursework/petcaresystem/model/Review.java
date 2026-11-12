package coursework.petcaresystem.model;

import jakarta.persistence.Entity;

@Entity
public class Review extends Message {
    private int rating;

    protected Review() {
    }

    public Review(int id, String title, String body, Reservation reservation,
                  User sender, int rating) {
        super(id, title, body, reservation, sender);
        this.rating = rating;
    }

    public int getRating() { return rating; }
    public void setRating(int value) { rating = value; }
}
