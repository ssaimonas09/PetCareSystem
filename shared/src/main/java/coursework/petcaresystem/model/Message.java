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
    @ManyToOne
    @jakarta.persistence.JoinColumn(name = "recipient_id")
    private User recipient;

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
    public boolean isUnreadFor(User viewer) {
        return viewer != null && sender != null && readAt == null && !sender.sameUser(viewer)
                && (recipient == null || recipient.sameUser(viewer));
    }
    public void markReadNow() {
        // Both applications return the same timestamp as the stored MariaDB value.
        if (readAt == null) readAt = LocalDateTime.now().withNano(0);
    }
    public LocalDateTime getReadAt() { return readAt; }
    public boolean isEdited() { return edited; }
    public Reservation getReservation() { return reservation; }
    public User getSender() { return sender; }
    public User getRecipient() { return recipient; }
    public void setMessageTitle(String value) { messageTitle = value; edited = true; }
    public void setMessageBody(String value) { messageBody = value; edited = true; }
    public void setReadAt(LocalDateTime value) { readAt = value; }
    public void setReservation(Reservation value) { reservation = value; }
    public void setSender(User value) { sender = value; }
    public void setRecipient(User value) { recipient = value; }
}
