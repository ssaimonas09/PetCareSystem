package coursework.petcaresystem.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class Address {
    @Id
    private int id;
    private String streetAddressLine1;
    private String streetAddressLine2;
    private String city;
    private String stateOrProvince;
    private String postalCode;
    private String country;
    @ManyToOne
    private Company company;

    protected Address() {
    }

    public Address(int id, String streetAddressLine1, String streetAddressLine2,
                   String city, String stateOrProvince, String postalCode,
                   String country, Company company) {
        this.id = id;
        this.streetAddressLine1 = streetAddressLine1;
        this.streetAddressLine2 = streetAddressLine2;
        this.city = city;
        this.stateOrProvince = stateOrProvince;
        this.postalCode = postalCode;
        this.country = country;
        this.company = company;
    }

    public int getId() { return id; }
    public String getStreetAddressLine1() { return streetAddressLine1; }
    public String getStreetAddressLine2() { return streetAddressLine2; }
    public String getCity() { return city; }
    public String getStateOrProvince() { return stateOrProvince; }
    public String getPostalCode() { return postalCode; }
    public String getCountry() { return country; }
    public Company getCompany() { return company; }
    public void setStreetAddressLine1(String value) { streetAddressLine1 = value; }
    public void setStreetAddressLine2(String value) { streetAddressLine2 = value; }
    public void setCity(String value) { city = value; }
    public void setStateOrProvince(String value) { stateOrProvince = value; }
    public void setPostalCode(String value) { postalCode = value; }
    public void setCountry(String value) { country = value; }
    public void setCompany(Company value) { company = value; }
    @Override public String toString() { return streetAddressLine1 + ", " + city; }
}
