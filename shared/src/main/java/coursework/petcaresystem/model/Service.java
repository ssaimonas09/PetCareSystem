package coursework.petcaresystem.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
public class Service {

    @Id
    private int id;
    private String name;
    private String description;
    private double price;
    private int durationMinutes;
    private boolean active;
    private String serviceType;
    private String allowedSpecies;
    private String allowedSizes;
    private String locationType;

    @ManyToOne
    private Company company;
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "Service_User",
            joinColumns = @JoinColumn(name = "Service_id"),
            inverseJoinColumns = @JoinColumn(name = "employees_id"))
    private List<Employee> employees = new ArrayList<>();
    @Transient
    private List<Reservation> reservations = new ArrayList<>();

    protected Service() {
    }

    public Service(int id, String name, String description,
                   double price, int durationMinutes,
                   boolean active) {

        this.id = id;
        this.name = name;
        this.description = description;
        setPrice(price);
        setDurationMinutes(durationMinutes);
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
    public String getServiceType() { return serviceType; }
    public String getAllowedSpecies() { return allowedSpecies; }
    public String getAllowedSizes() { return allowedSizes; }
    public String getLocationType() { return locationType; }
    public void setServiceType(String value) { serviceType = value; }
    public void setAllowedSpecies(String value) { allowedSpecies = value; }
    public void setAllowedSizes(String value) { allowedSizes = value; }
    public void setLocationType(String value) { locationType = value; }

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
        if (!Double.isFinite(price) || price < 0) {
            throw new IllegalArgumentException("Price must be nonnegative and finite.");
        }
        this.price = price;
    }

    public void setDurationMinutes(int durationMinutes) {
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("Duration must be positive.");
        }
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
