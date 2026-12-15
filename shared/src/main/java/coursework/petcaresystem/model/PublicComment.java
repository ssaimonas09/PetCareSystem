package coursework.petcaresystem.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class PublicComment {
    @Id private int id;
    @ManyToOne private Company company;
    @ManyToOne @JoinColumn(name = "provider_id") private Employee provider;
    @ManyToOne private User author;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "parent_id") private PublicComment parent;
    @Column(length = 4000) private String body;
    private LocalDateTime createdAt;
    private LocalDateTime editedAt;
    private boolean deleted;

    protected PublicComment() {}
    public PublicComment(int id, CommentProfile profile, User author, PublicComment parent, String body) {
        if (profile instanceof Company c) company = c;
        else if (profile instanceof Employee e) provider = e;
        else throw new IllegalArgumentException("Select a company or caregiver profile.");
        if (parent != null && (!parent.belongsTo(profile) || parent.isDeleted()))
            throw new IllegalArgumentException("Choose a visible parent comment on the same profile.");
        this.id = id; this.author = author; this.parent = parent;
        this.body = body; this.createdAt = LocalDateTime.now();
    }
    public int getId() { return id; }
    public Company getCompany() { return company; }
    public Employee getProvider() { return provider; }
    public CommentProfile getProfile() { return company != null ? company : provider; }
    public boolean belongsTo(CommentProfile profile) {
        return profile instanceof Company c && company != null && company.getId() == c.getId()
                || profile instanceof Employee e && provider != null && provider.sameUser(e);
    }
    public User getAuthor() { return author; }
    public PublicComment getParent() { return parent; }
    public String getBody() { return body; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getEditedAt() { return editedAt; }
    public boolean isDeleted() { return deleted; }
    public void setBody(String value) { body = value; editedAt = LocalDateTime.now(); }
    public void setDeleted(boolean value) { deleted = value; }
}
