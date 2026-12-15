package coursework.petcaresystem.controllers;

import coursework.petcaresystem.model.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;
import java.util.Locale;

/** Pure text-search filtering helpers for the desktop workspace tables. */
final class MainTableFilter {
    private MainTableFilter() {}

    static boolean matchesSearch(String text, Object... values) {
        String needle = text.toLowerCase(Locale.ROOT);
        for (Object value : values) {
            if (value != null && value.toString().toLowerCase(Locale.ROOT).contains(needle)) {
                return true;
            }
        }
        return false;
    }

    static ObservableList<Company> filterCompanies(List<Company> source, String text) {
        ObservableList<Company> matches = FXCollections.observableArrayList();
        for (Company c : source) {
            if (matchesSearch(text, c.getName(), c.getCity(), c.getAddress(),
                    c.getDescription(), c.isActive(),
                    c.getOwner() == null ? null : c.getOwner().toString())) {
                matches.add(c);
            }
        }
        return matches;
    }

    static ObservableList<Pet> filterPets(List<Pet> source, String text) {
        ObservableList<Pet> matches = FXCollections.observableArrayList();
        for (Pet p : source) {
            if (matchesSearch(text, p.getName(), p.getSpecies(), p.getBreed(),
                    p.getSize(), p.getOwner() == null ? null : p.getOwner().toString())) {
                matches.add(p);
            }
        }
        return matches;
    }

    static ObservableList<Service> filterServices(List<Service> source, String text) {
        ObservableList<Service> matches = FXCollections.observableArrayList();
        for (Service s : source) {
            if (matchesSearch(text, s.getName(), s.getDescription(),
                    s.getServiceType(), s.getLocationType(),
                    s.getAllowedSpecies(), s.getAllowedSizes(),
                    s.getPrice(), s.getDurationMinutes(), s.isActive(),
                    s.getCompany() == null ? null : s.getCompany().getName())) {
                matches.add(s);
            }
        }
        return matches;
    }

    static ObservableList<Reservation> filterReservations(List<Reservation> source, String text) {
        ObservableList<Reservation> matches = FXCollections.observableArrayList();
        for (Reservation r : source) {
            if (matchesSearch(text, r.getDate(), r.getTime(),
                    r.getClient(), r.getPet(), r.getService(),
                    r.getEmployee(), r.getStatus())) {
                matches.add(r);
            }
        }
        return matches;
    }

    static ObservableList<User> filterUsers(List<User> source, String text) {
        ObservableList<User> matches = FXCollections.observableArrayList();
        for (User u : source) {
            if (matchesSearch(text, u.getUsername(), u.getFirstName(),
                    u.getLastName(), u.getEmail(), u.getPhone(), u.getRole())) {
                matches.add(u);
            }
        }
        return matches;
    }
}
