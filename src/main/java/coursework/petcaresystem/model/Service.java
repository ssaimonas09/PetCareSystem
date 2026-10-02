package coursework.petcaresystem.model;

import java.util.ArrayList;
import java.util.List;

public class Service {

    private int id;
    private String name;
    private String description;
    private double price;
    private int durationMinutes;
    private boolean active;

    private Company company;
    private List<Employee> employees;
    private List<Reservation> reservations;

    public Service(int id, String name, String description,
                   double price, int durationMinutes,
                   boolean active) {

        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.durationMinutes = durationMinutes;
        this.active = active;
        this.employees = new ArrayList<>();
        this.reservations = new ArrayList<>();
    }

    public void assignEmployee(Employee employee) {
        if (employee != null && !employees.contains(employee)) {
            employees.add(employee);
        }
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public double getPrice() {
        return price;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public boolean isActive() {
        return active;
    }

    public Company getCompany() {
        return company;
    }

    public List<Employee> getEmployees() {
        return employees;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public void setCompany(Company company) {
        this.company = company;
    }
    public List<Reservation> getReservations() {
        return reservations;
    }

    @Override
    public String toString() {
        return name;
    }
}
