package coursework.petcaresystem.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
public class Message {
    @Id
    private int id;
    private String messageTitle;
    @Column(length = 4000)
    private String messageBody;
    private LocalDateTime dateCreated;
    private LocalDateTime readAt;
    private boolean edited;
    @ManyToOne
    private Reservation reservation;
    @ManyToOne
    private User sender;

    protected Message() {
    }

    public Message(int id, String messageTitle, String messageBody,
                   Reservation reservation, User sender) {
        this.id = id;
        this.messageTitle = messageTitle;
        this.messageBody = messageBody;
        this.reservation = reservation;
        this.sender = sender;
        this.dateCreated = LocalDateTime.now();
    }

    public int getId() { return id; }
    public String getMessageTitle() { return messageTitle; }
    public String getMessageBody() { return messageBody; }
    public LocalDateTime getDateCreated() { return dateCreated; }
    public LocalDateTime getReadAt() { return readAt; }
    public boolean isEdited() { return edited; }
    public Reservation getReservation() { return reservation; }
    public User getSender() { return sender; }
    public void setMessageTitle(String value) { messageTitle = value; edited = true; }
    public void setMessageBody(String value) { messageBody = value; edited = true; }
    public void setReadAt(LocalDateTime value) { readAt = value; }
    public void setReservation(Reservation value) { reservation = value; }
    public void setSender(User value) { sender = value; }
}
