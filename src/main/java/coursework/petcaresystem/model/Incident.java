package coursework.petcaresystem.model;

import coursework.petcaresystem.enums.IncidentStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Incident {
    @Id
    private int id;
    private LocalDateTime regDate;
    private LocalDateTime dateChanged;
    @Enumerated(EnumType.STRING)
    private IncidentStatus incidentStatus;
    @Column(length = 4000)
    private String incidentMessage;
    @ManyToOne
    private Reservation reservation;
    @ManyToOne
    private Employee reporter;

    protected Incident() {
    }

    public Incident(int id, String incidentMessage, Reservation reservation, Employee reporter) {
        this.id = id;
        this.incidentMessage = incidentMessage;
        this.reservation = reservation;
        this.reporter = reporter;
        this.incidentStatus = IncidentStatus.CREATED;
        this.regDate = LocalDateTime.now();
        this.dateChanged = regDate;
    }

    public int getId() { return id; }
    public LocalDateTime getRegDate() { return regDate; }
    public LocalDateTime getDateChanged() { return dateChanged; }
    public IncidentStatus getIncidentStatus() { return incidentStatus; }
    public String getIncidentMessage() { return incidentMessage; }
    public Reservation getReservation() { return reservation; }
    public Employee getReporter() { return reporter; }
    public void setIncidentStatus(IncidentStatus value) { incidentStatus = value; dateChanged = LocalDateTime.now(); }
    public void setIncidentMessage(String value) { incidentMessage = value; dateChanged = LocalDateTime.now(); }
    public void setReservation(Reservation value) { reservation = value; }
    public void setReporter(Employee value) { reporter = value; }
}
