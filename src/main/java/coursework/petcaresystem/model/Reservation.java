package coursework.petcaresystem.model;

import coursework.petcaresystem.enums.ReservationStatus;

public class Reservation {

    private int id;
    private String date;
    private String time;

    private Client client;
    private Pet pet;
    private Service service;
    private Employee employee;

    private ReservationStatus status;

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
}
