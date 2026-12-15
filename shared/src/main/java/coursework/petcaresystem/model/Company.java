package coursework.petcaresystem.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Transient;

import java.util.ArrayList;
import java.util.List;

@Entity
public class Company implements CommentProfile {

    @Id
    private int id;
    private String name;
    private String city;
    private String address;
    private String description;
    private boolean active;
    private Double latitude;
    private Double longitude;

    @Transient
    private CompanyOwner owner;

    @Transient
    private List<Employee> employees = new ArrayList<>();

    @Transient
    private List<Service> services = new ArrayList<>();

    public Company() {
    }

    public Company(int id, String name, String city,
                   String address, String description,
                   boolean active) {

        this.id = id;
        this.name = name;
        this.city = city;
        this.address = address;
        this.description = description;
        this.active = active;
        this.employees = new ArrayList<>();
        this.services = new ArrayList<>();
    }

    public void addEmployee(Employee employee) {
        if (employee != null && !employees.contains(employee)) {
            employees.add(employee);
            employee.setCompany(this);
        }
    }

    public void addService(Service service) {
        if (service != null && !services.contains(service)) {
            services.add(service);
            service.setCompany(this);
        }
    }

    @Override public int profileId() { return getId(); }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCity() {
        return city;
    }

    public String getAddress() {
        return address;
    }

    public String getDescription() {
        return description;
    }

    public boolean isActive() {
        return active;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public CompanyOwner getOwner() {
        return owner;
    }

    public List<Employee> getEmployees() {
        return employees;
    }

    public List<Service> getServices() {
        return services;
    }


    public void setName(String name) {
        this.name = name;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public void setOwner(CompanyOwner owner) {
        this.owner = owner;
    }

    @Override
    public String toString() {
        return name;
    }
}
