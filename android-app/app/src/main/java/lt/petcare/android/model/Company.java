package lt.petcare.android.model;

import org.json.JSONObject;

public class Company {
    private final int id;
    private final String name;
    private final String username;
    private final String companyCode;
    private final String website;
    private final String description;
    private final String city;
    private final String address;

    public Company(int id, String name, String username, String companyCode,
                   String website, String description, String city, String address) {
        this.id = id;
        this.name = name;
        this.username = username;
        this.companyCode = companyCode;
        this.website = website;
        this.description = description;
        this.city = city;
        this.address = address;
    }

    private static String safeStr(JSONObject json, String key) {
        if (json == null || json.isNull(key)) return "";
        String value = json.optString(key, "").trim();
        return "null".equalsIgnoreCase(value) ? "" : value;
    }

    public static Company fromJson(JSONObject json) {
        int id = json.optInt("id");
        String name = safeStr(json, "name");
        String username = safeStr(json, "username");
        String code = safeStr(json, "companyCode");
        if (code.isEmpty() && id > 0) {
            code = "#" + id;
        }
        String city = safeStr(json, "city");
        String address = safeStr(json, "address");
        String website = safeStr(json, "website");
        if (website.isEmpty()) {
            if (!city.isEmpty() && !address.isEmpty()) {
                website = city + " • " + address;
            } else if (!city.isEmpty()) {
                website = city;
            } else {
                website = address;
            }
        }
        String description = safeStr(json, "description");
        return new Company(id, name, username, code, website, description, city, address);
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getUsername() {
        return username;
    }

    public String getCompanyCode() {
        return companyCode;
    }

    public String getWebsite() {
        return website;
    }

    public String getDescription() {
        return description;
    }

    public String getCity() {
        return city;
    }

    public String getAddress() {
        return address;
    }

    @Override
    public String toString() {
        return name + " (" + city + ")";
    }
}
