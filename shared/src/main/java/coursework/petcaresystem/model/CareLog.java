package coursework.petcaresystem.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class CareLog {
    @Id private int id;
    @OneToOne private Reservation reservation;
    @ManyToOne private Employee employee;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    @Column(length = 4000) private String actions;
    private Double distanceKm;
    private boolean fed;

    protected CareLog() {}
    public CareLog(int id, Reservation reservation, Employee employee) {
        this.id = id; this.reservation = reservation; this.employee = employee;
    }
    public int getId() { return id; }
    public Reservation getReservation() { return reservation; }
    public Employee getEmployee() { return employee; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public LocalDateTime getEndedAt() { return endedAt; }
    public String getActions() { return actions; }
    public Double getDistanceKm() { return distanceKm; }
    public boolean isFed() { return fed; }
    public void setStartedAt(LocalDateTime value) { startedAt = value; }
    public void setEndedAt(LocalDateTime value) { endedAt = value; }
    public void setActions(String value) { actions = value; }
    public void setDistanceKm(Double value) { distanceKm = value; }
    public void setFed(boolean value) { fed = value; }
}
