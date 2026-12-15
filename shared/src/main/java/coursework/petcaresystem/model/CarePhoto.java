package coursework.petcaresystem.model;

import jakarta.persistence.*;

@Entity
public class CarePhoto {
    @Id private int id;
    @ManyToOne private CareLog careLog;
    @Column(length = 1000) private String url;

    protected CarePhoto() {}
    public CarePhoto(int id, CareLog careLog, String url) { this.id = id; this.careLog = careLog; this.url = url; }
    public int getId() { return id; }
    public CareLog getCareLog() { return careLog; }
    public String getUrl() { return url; }
    public void setUrl(String value) { url = value; }
}
