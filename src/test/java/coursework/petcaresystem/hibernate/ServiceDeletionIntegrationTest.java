package coursework.petcaresystem.hibernate;

import coursework.petcaresystem.enums.PetSize;
import coursework.petcaresystem.enums.PetSpecies;
import coursework.petcaresystem.model.Client;
import coursework.petcaresystem.model.Company;
import coursework.petcaresystem.model.Employee;
import coursework.petcaresystem.model.Pet;
import coursework.petcaresystem.model.Reservation;
import coursework.petcaresystem.model.Service;
import coursework.petcaresystem.model.User;
import coursework.petcaresystem.security.PasswordUtil;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ServiceDeletionIntegrationTest {
    @Test
    void deletingBookedServicePreservesReservationHistory() {
        assumeTrue(Boolean.getBoolean("petcare.db.it"));
        EntityManagerFactory factory = Persistence.createEntityManagerFactory("PetCare");
        GenericHibernate db = new GenericHibernate(factory);
        int companyId = db.readAll(Company.class).stream().mapToInt(Company::getId).max().orElse(0) + 1;
        int firstUserId = db.readAll(User.class).stream().mapToInt(User::getId).max().orElse(0) + 1;
        int petId = db.readAll(Pet.class).stream().mapToInt(Pet::getId).max().orElse(0) + 1;
        int serviceId = db.readAll(Service.class).stream().mapToInt(Service::getId).max().orElse(0) + 1;
        int reservationId = db.readAll(Reservation.class).stream().mapToInt(Reservation::getId).max().orElse(0) + 1;
        String suffix = Long.toString(System.nanoTime());
        boolean companyCreated = false, clientCreated = false, employeeCreated = false;
        boolean petCreated = false, serviceCreated = false, reservationCreated = false;
        try {
            Company company = new Company(companyId, "Test " + suffix, "Vilnius", "Street", "", true);
            Client client = new Client(firstUserId, "audit-client-" + suffix, PasswordUtil.hash("test"),
                    "Test", "Client", "test@example.com", "", false);
            Employee employee = new Employee(firstUserId + 1, "audit-employee-" + suffix,
                    PasswordUtil.hash("test"), "Test", "Employee", "test2@example.com", "", "", true, false);
            employee.setCompany(company);
            Pet pet = new Pet(petId, "Audit pet", PetSpecies.DOG, "Mixed", PetSize.SMALL, "");
            pet.setOwner(client);
            Service service = new Service(serviceId, "Audit service", "", 10, 30, true);
            service.setCompany(company);
            service.assignEmployee(employee);
            db.create(company); companyCreated = true;
            db.create(client); clientCreated = true;
            db.create(employee); employeeCreated = true;
            db.create(pet); petCreated = true;
            db.create(service); serviceCreated = true;
            pet.setOwner(null);
            Reservation invalid = new Reservation(reservationId, "2026-11-12", "12:00",
                    client, pet, service, employee);
            assertThrows(RuntimeException.class, () -> db.create(invalid));
            pet.setOwner(client);
            Reservation booking = new Reservation(reservationId, "2026-11-12", "12:00",
                    client, pet, service, employee);
            db.create(booking); reservationCreated = true;

            db.delete(Service.class, serviceId);

            Service storedService = db.read(Service.class, serviceId);
            assertNotNull(storedService);
            assertFalse(storedService.isActive());
            assertEquals(serviceId, db.read(Reservation.class, reservationId).getService().getId());
        } finally {
            if (reservationCreated) db.delete(Reservation.class, reservationId);
            if (serviceCreated) db.delete(Service.class, serviceId);
            if (petCreated) db.delete(Pet.class, petId);
            if (employeeCreated) db.delete(User.class, firstUserId + 1);
            if (clientCreated) db.delete(User.class, firstUserId);
            if (companyCreated) db.delete(Company.class, companyId);
            factory.close();
        }
    }
}
