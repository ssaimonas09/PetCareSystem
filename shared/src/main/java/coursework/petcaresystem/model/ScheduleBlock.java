package coursework.petcaresystem.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class ScheduleBlock {
    @Id private int id;
    @ManyToOne private Employee employee;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private String reason;

    protected ScheduleBlock() {}
    public ScheduleBlock(int id, Employee employee, LocalDateTime startAt, LocalDateTime endAt, String reason) {
        this.id = id; this.employee = employee; this.startAt = startAt; this.endAt = endAt; this.reason = reason;
    }
    public int getId() { return id; }
    public Employee getEmployee() { return employee; }
    public LocalDateTime getStartAt() { return startAt; }
    public LocalDateTime getEndAt() { return endAt; }
    public String getReason() { return reason; }
    public void setStartAt(LocalDateTime value) { startAt = value; }
    public void setEndAt(LocalDateTime value) { endAt = value; }
    public void setReason(String value) { reason = value; }
}
