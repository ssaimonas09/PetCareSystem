package coursework.petcaresystem.validation;

import coursework.petcaresystem.enums.ReservationStatus;
import coursework.petcaresystem.model.Client;
import coursework.petcaresystem.model.Employee;
import coursework.petcaresystem.model.Pet;
import coursework.petcaresystem.model.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

public final class ReservationRules {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);

    private ReservationRules() {
    }

    public static void validate(String date, String time, Client client, Pet pet,
                                Service service, Employee employee, boolean creating,
                                ReservationStatus previousStatus, ReservationStatus nextStatus) {
        LocalDateTime start = validateCore(date, time, client, pet, service, employee);

        if (creating) {
            if (start.isBefore(LocalDateTime.now())) {
                throw new IllegalArgumentException("New reservations must be in the future.");
            }
            if (client.isBlocked() || employee.isBlocked() || !employee.isActive()
                    || !service.isActive() || !service.getCompany().isActive()) {
                throw new IllegalArgumentException("The client, employee, company and service must be available.");
            }
            if (nextStatus != ReservationStatus.PENDING) {
                throw new IllegalArgumentException("New reservations must start as pending.");
            }
        } else if (!canTransition(previousStatus, nextStatus)) {
            throw new IllegalArgumentException("This reservation status change is not allowed.");
        }
    }

    public static LocalDateTime validateCore(String date, String time, Client client, Pet pet,
                                             Service service, Employee employee) {
        if (client == null || pet == null || service == null || employee == null) {
            throw new IllegalArgumentException("Choose a client, pet, service and employee.");
        }

        LocalDate day;
        LocalTime hour;
        try {
            day = LocalDate.parse(date, DATE);
            hour = LocalTime.parse(time, TIME);
        } catch (DateTimeParseException | NullPointerException error) {
            throw new IllegalArgumentException("Use a valid date (YYYY-MM-DD) and time (HH:mm).");
        }

        if (pet.getOwner() == null || !pet.getOwner().sameUser(client)) {
            throw new IllegalArgumentException("The pet must belong to the selected client.");
        }
        if (service.getCompany() == null || employee.getCompany() == null
                || service.getCompany().getId() != employee.getCompany().getId()
                || service.getEmployees().stream().noneMatch(assigned -> assigned.sameUser(employee))) {
            throw new IllegalArgumentException("The employee must be assigned to this service and company.");
        }
        if (pet.getSpecies() != null && !matchesCsv(service.getAllowedSpecies(), pet.getSpecies().name())) {
            throw new IllegalArgumentException("This service is not available for the selected pet species.");
        }
        if (pet.getSize() != null && !matchesCsv(service.getAllowedSizes(), pet.getSize().name())) {
            throw new IllegalArgumentException("This service is not available for the selected pet size.");
        }

        return LocalDateTime.of(day, hour);
    }

    private static boolean matchesCsv(String csv, String expected) {
        if (csv == null || csv.isBlank()) return true;
        for (String token : csv.split(",")) {
            if (token.trim().equalsIgnoreCase(expected)) return true;
        }
        return false;
    }

    public static boolean canTransition(ReservationStatus previous, ReservationStatus next) {
        if (previous == null || next == null) return false;
        if (previous == next) return true;
        return switch (previous) {
            case PENDING -> next == ReservationStatus.CONFIRMED
                    || next == ReservationStatus.CANCELLED || next == ReservationStatus.REJECTED;
            case CONFIRMED -> next == ReservationStatus.IN_PROGRESS || next == ReservationStatus.CANCELLED;
            case IN_PROGRESS -> next == ReservationStatus.COMPLETED;
            case COMPLETED, CANCELLED, REJECTED -> false;
        };
    }
}
