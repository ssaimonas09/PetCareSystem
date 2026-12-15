package coursework.petcaresystem.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
public class WorkSchedule {
    @Id private int id;
    @ManyToOne private Employee employee;
    private int dayOfWeek;
    private LocalDate workDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private int capacity;

    protected WorkSchedule() {}
    public WorkSchedule(int id, Employee employee, int dayOfWeek, LocalTime startTime, LocalTime endTime, int capacity) {
        this(id, employee, dayOfWeek, null, startTime, endTime, capacity);
    }
    public WorkSchedule(int id, Employee employee, int dayOfWeek, LocalDate workDate, LocalTime startTime, LocalTime endTime, int capacity) {
        this.id = id; this.employee = employee; this.dayOfWeek = dayOfWeek; this.workDate = workDate;
        this.startTime = startTime; this.endTime = endTime; this.capacity = capacity;
    }
    public int getId() { return id; }
    public Employee getEmployee() { return employee; }
    public int getDayOfWeek() { return dayOfWeek; }
    public LocalDate getWorkDate() { return workDate; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public int getCapacity() { return capacity; }
    public void setDayOfWeek(int value) { dayOfWeek = value; }
    public void setWorkDate(LocalDate value) { workDate = value; }
    public void setStartTime(LocalTime value) { startTime = value; }
    public void setEndTime(LocalTime value) { endTime = value; }
    public void setCapacity(int value) { capacity = value; }
}
