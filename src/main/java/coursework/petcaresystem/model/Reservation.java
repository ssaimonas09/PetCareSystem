package coursework.petcaresystem.model;

import jakarta.persistence.*;

import coursework.petcaresystem.enums.ReservationStatus;
import coursework.petcaresystem.validation.ReservationRules;

@Entity
public class Reservation {

    @Id
    private int id;
    private String date;
    private String time;

    @ManyToOne
    private Client client;
    @ManyToOne
    private Pet pet;
    @ManyToOne
    private Service service;
    @ManyToOne
    private Employee employee;

    @Enumerated(EnumType.STRING)
    private ReservationStatus status;

    protected Reservation() {
    }

    public Reservation(int id, String date, String time,
                       Client client, Pet pet,
                       Service service, Employee employee) {

        this.id = id;
        this.date = date;
        this.time = time;
        this.client = client;
        this.pet = pet;
        this.service = service;
        this.employee = employee;

        this.status = ReservationStatus.PENDING;
        client.getReservations().add(this);
        pet.getReservations().add(this);
        service.getReservations().add(this);
        employee.getReservations().add(this);
    }

    public void confirm() {
        status = ReservationStatus.CONFIRMED;
    }

    public void startService() {
        status = ReservationStatus.IN_PROGRESS;
    }

    public void complete() {
        status = ReservationStatus.COMPLETED;
    }

    public void cancel() {
        status = ReservationStatus.CANCELLED;
    }

    public void reject() {
        status = ReservationStatus.REJECTED;
    }

    public int getId() {
        return id;
    }

    public String getDate() {
        return date;
    }

    public String getTime() {
        return time;
    }

    public Client getClient() {
        return client;
    }

    public Pet getPet() {
        return pet;
    }

    public Service getService() {
        return service;
    }

    public Employee getEmployee() {
        return employee;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public void setStatus(ReservationStatus status) {
        this.status = status;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public void setTime(String time) {
        this.time = time;
    }

    @PrePersist
    @PreUpdate
    private void validateBeforeSaving() {
        ReservationRules.validateCore(date, time, client, pet, service, employee);
    }
}
