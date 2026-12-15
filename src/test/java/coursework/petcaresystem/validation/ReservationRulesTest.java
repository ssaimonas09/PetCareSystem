package coursework.petcaresystem.validation;

import coursework.petcaresystem.enums.PetSize;
import coursework.petcaresystem.enums.PetSpecies;
import coursework.petcaresystem.enums.ReservationStatus;
import coursework.petcaresystem.model.Client;
import coursework.petcaresystem.model.Company;
import coursework.petcaresystem.model.Employee;
import coursework.petcaresystem.model.Pet;
import coursework.petcaresystem.model.Service;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ReservationRulesTest {
    private Client client;
    private Pet pet;
    private Service service;
    private Employee employee;
    private String futureDate;

    @BeforeEach
    void setUp() {
        Company company = new Company(1, "Care", "Vilnius", "Street", "", true);
        client = new Client(2, "client", "hash", "A", "B", "a@example.com", "", false);
        employee = new Employee(3, "employee", "hash", "C", "D", "c@example.com", "", "Care", true, false);
        employee.setCompany(company);
        pet = new Pet(4, "Rex", PetSpecies.DOG, "Mixed", PetSize.SMALL, "");
        pet.setOwner(client);
        service = new Service(5, "Walk", "", 10, 30, true);
        service.setCompany(company);
        service.assignEmployee(employee);
        futureDate = LocalDate.now().plusDays(1).toString();
    }

    private void validate(String date, String time, boolean creating,
                          ReservationStatus previous, ReservationStatus next) {
        ReservationRules.validate(date, time, client, pet, service, employee, creating, previous, next);
    }

    @Test
    void acceptsValidReservation() {
        assertDoesNotThrow(() -> validate(futureDate, "09:30", true, null, ReservationStatus.PENDING));
    }

    @Test
    void rejectsInvalidDateTimeAndPastBooking() {
        assertThrows(IllegalArgumentException.class,
                () -> validate("2026-02-30", "09:30", true, null, ReservationStatus.PENDING));
        assertThrows(IllegalArgumentException.class,
                () -> validate(futureDate, "25:00", true, null, ReservationStatus.PENDING));
        assertThrows(IllegalArgumentException.class,
                () -> validate(LocalDate.now().minusDays(1).toString(), "09:30", true, null, ReservationStatus.PENDING));
    }

    @Test
    void rejectsAnotherClientsPetAndUnassignedEmployee() {
        pet.setOwner(new Client(9, "other", "hash", "E", "F", "e@example.com", "", false));
        assertThrows(IllegalArgumentException.class,
                () -> validate(futureDate, "09:30", true, null, ReservationStatus.PENDING));
        pet.setOwner(client);
        service.getEmployees().clear();
        assertThrows(IllegalArgumentException.class,
                () -> validate(futureDate, "09:30", true, null, ReservationStatus.PENDING));
    }

    @Test
    void rejectsBlockedOrUnavailableParticipants() {
        client.setBlocked(true);
        assertThrows(IllegalArgumentException.class,
                () -> validate(futureDate, "09:30", true, null, ReservationStatus.PENDING));
        client.setBlocked(false);
        service.setActive(false);
        assertThrows(IllegalArgumentException.class,
                () -> validate(futureDate, "09:30", true, null, ReservationStatus.PENDING));
    }

    @Test
    void rejectsIncompatiblePetSpeciesAndSize() {
        service.setAllowedSpecies("CAT");
        assertThrows(IllegalArgumentException.class,
                () -> validate(futureDate, "09:30", true, null, ReservationStatus.PENDING));
        service.setAllowedSpecies("DOG,CAT");
        service.setAllowedSizes("LARGE");
        assertThrows(IllegalArgumentException.class,
                () -> validate(futureDate, "09:30", true, null, ReservationStatus.PENDING));
        service.setAllowedSizes("SMALL,LARGE");
        assertDoesNotThrow(() -> validate(futureDate, "09:30", true, null, ReservationStatus.PENDING));
    }

    @Test
    void enforcesStatusSequence() {
        assertTrue(ReservationRules.canTransition(ReservationStatus.PENDING, ReservationStatus.CONFIRMED));
        assertTrue(ReservationRules.canTransition(ReservationStatus.CONFIRMED, ReservationStatus.IN_PROGRESS));
        assertTrue(ReservationRules.canTransition(ReservationStatus.IN_PROGRESS, ReservationStatus.COMPLETED));
        assertFalse(ReservationRules.canTransition(ReservationStatus.PENDING, ReservationStatus.COMPLETED));
        assertFalse(ReservationRules.canTransition(ReservationStatus.COMPLETED, ReservationStatus.PENDING));
        assertThrows(IllegalArgumentException.class,
                () -> validate(futureDate, "09:30", false, ReservationStatus.PENDING, ReservationStatus.COMPLETED));
    }
}
