package coursework.petcareapi.controllers;

import coursework.petcareapi.repositories.*;
import coursework.petcareapi.security.ApiAuth;
import coursework.petcareapi.availability.Availability;
import coursework.petcaresystem.enums.ReservationStatus;
import coursework.petcaresystem.enums.UserRole;
import coursework.petcaresystem.model.*;
import coursework.petcaresystem.validation.ReservationRules;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {
    private final ReservationRepository reservations;
    private final ClientRepository clients;
    private final PetRepository pets;
    private final ServiceRepository services;
    private final EmployeeRepository employees;
    private final CompanyOwnerRepository owners;
    private final IdAllocator ids;
    private final ApiAuth auth;
    private final Availability availability;

    public ReservationController(ReservationRepository reservations, ClientRepository clients, PetRepository pets,
                                 ServiceRepository services, EmployeeRepository employees,
                                 CompanyOwnerRepository owners, IdAllocator ids, ApiAuth auth,
                                 Availability availability) {
        this.reservations = reservations; this.clients = clients; this.pets = pets;
        this.services = services; this.employees = employees; this.owners = owners; this.ids = ids; this.auth = auth;
        this.availability = availability;
    }

    private ReservationResponse toResponse(Reservation r) {
        CompanyOwner owner = r.getService() != null && r.getService().getCompany() != null
                ? owners.findByCompany_Id(r.getService().getCompany().getId()).orElse(null) : null;
        return ReservationResponse.from(r, owner);
    }

    @GetMapping
    public List<ReservationResponse> list(@RequestParam(required = false) String date,
                                          @RequestParam(required = false) ReservationStatus status) {
        List<Reservation> source = switch (auth.user().getRole()) {
            case ADMIN -> reservations.findAll();
            case CLIENT -> reservations.findByClient_Id(auth.user().getId());
            case EMPLOYEE -> reservations.findByEmployee_Id(auth.user().getId());
            case COMPANY_OWNER -> reservations.findByService_Company_Id(auth.managedCompanyId());
        };
        return source.stream().filter(r -> (auth.user().getRole() != UserRole.CLIENT || !r.isClientHidden())
                && (date == null || date.equals(r.getDate())) &&
                (status == null || status == r.getStatus())).map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    public ReservationResponse get(@PathVariable int id) {
        Reservation reservation = find(id); checkRead(reservation);
        if (auth.user().getRole() == UserRole.CLIENT && reservation.isClientHidden())
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return toResponse(reservation);
    }

    @PostMapping
    @Transactional
    public ResponseEntity<ReservationResponse> create(@RequestBody ReservationInput input) {
        if (input == null) throw new IllegalArgumentException("Reservation details are required.");
        Employee employee = lockedEmployee(input.employeeId());
        Client client = client(auth.admin() ? input.clientId() : auth.user().getId());
        if (!auth.admin() && auth.user().getRole() != UserRole.CLIENT)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only clients can book for themselves.");
        Pet pet = pet(input.petId()); Service service = service(input.serviceId());
        ReservationRules.validate(input.date(), input.time(), client, pet, service, employee,
                true, null, ReservationStatus.PENDING);
        checkOverlap(input.date(), input.time(), service, employee, 0);
        Reservation reservation = new Reservation(ids.next("Reservation"), input.date(), input.time(), client, pet, service, employee);
        Reservation saved = reservations.saveAndFlush(reservation);
        return ResponseEntity.created(URI.create("/api/reservations/" + saved.getId())).body(toResponse(saved));
    }

    @PutMapping("/{id}")
    @Transactional
    public ReservationResponse update(@PathVariable int id, @RequestBody ReservationInput input) {
        if (input == null) throw new IllegalArgumentException("Reservation details are required.");
        Employee employee = lockedEmployee(input.employeeId());
        Reservation reservation = find(id); checkWrite(reservation);
        if (!auth.admin() && reservation.getStatus() != ReservationStatus.PENDING
                && reservation.getStatus() != ReservationStatus.CONFIRMED)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending or confirmed reservations can be edited by clients.");
        Client client = auth.admin() && input.clientId() != null ? client(input.clientId()) : reservation.getClient();
        Pet pet = pet(input.petId()); Service service = service(input.serviceId());
        ReservationRules.validate(input.date(), input.time(), client, pet, service, employee,
                false, reservation.getStatus(), reservation.getStatus());
        if (!auth.admin()) {
            LocalDateTime rescheduledStart = LocalDateTime.parse(input.date() + "T" + input.time());
            if (!rescheduledStart.isAfter(LocalDateTime.now())) {
                throw new IllegalArgumentException("Rescheduled reservations must be in the future.");
            }
            if (client.isBlocked() || employee.isBlocked() || !employee.isActive()
                    || !service.isActive() || !service.getCompany().isActive()) {
                throw new IllegalArgumentException("The client, employee, company and service must be available.");
            }
        }
        checkOverlap(input.date(), input.time(), service, employee, reservation.getId());
        reservation.setClient(client); reservation.setPet(pet); reservation.setService(service);
        reservation.setEmployee(employee); reservation.setDate(input.date()); reservation.setTime(input.time());
        return toResponse(reservations.saveAndFlush(reservation));
    }

    record StatusInput(ReservationStatus status, String reason) {}

    @RequestMapping(value = "/{id}/status", method = {RequestMethod.PATCH, RequestMethod.POST})
    @Transactional
    public ReservationResponse status(@PathVariable int id, @RequestBody StatusInput input) {
        Reservation reservation = find(id); checkRead(reservation);
        ReservationStatus next = input == null ? null : input.status();
        if (!ReservationRules.canTransition(reservation.getStatus(), next))
            throw new IllegalArgumentException("Invalid reservation status transition.");
        UserRole role = auth.user().getRole();
        if (role == UserRole.CLIENT && (!reservation.getClient().sameUser(auth.user())
                || next != ReservationStatus.CANCELLED))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Client may only cancel own reservation.");
        if (role == UserRole.EMPLOYEE && !reservation.getEmployee().sameUser(auth.user()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Reservation belongs to another employee.");
        if (!auth.admin() && (next == ReservationStatus.IN_PROGRESS || next == ReservationStatus.COMPLETED))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Use care start/finish to record service execution.");
        String cleanedReason = input.reason() == null ? "" : input.reason().trim();
        if (cleanedReason.length() > 500) {
            throw new IllegalArgumentException("Reason must be at most 500 characters.");
        }
        if (next == ReservationStatus.REJECTED && cleanedReason.isEmpty()) {
            throw new IllegalArgumentException("Rejection reason is required (1–500 characters).");
        }
        if (next == ReservationStatus.CANCELLED && role == UserRole.EMPLOYEE && cleanedReason.isEmpty()) {
            throw new IllegalArgumentException("Cancellation reason is required (1–500 characters).");
        }
        reservation.setStatus(next);
        if (next == ReservationStatus.REJECTED || next == ReservationStatus.CANCELLED) {
            reservation.setStatusReason(cleanedReason.isEmpty() ? null : cleanedReason);
        } else {
            reservation.setStatusReason(null);
        }
        return toResponse(reservations.saveAndFlush(reservation));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable int id) {
        Reservation reservation = find(id); checkWrite(reservation);
        if (auth.admin()) { reservations.delete(reservation); reservations.flush(); }
        else {
            if (reservation.getStatus() == ReservationStatus.IN_PROGRESS)
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot remove care in progress.");
            if (ReservationRules.canTransition(reservation.getStatus(), ReservationStatus.CANCELLED))
                reservation.setStatus(ReservationStatus.CANCELLED);
            reservation.setClientHidden(true);
            reservations.saveAndFlush(reservation);
        }
        return ResponseEntity.noContent().build();
    }

    private void checkRead(Reservation r) {
        if (auth.admin() || r.getClient().sameUser(auth.user()) ||
                r.getEmployee().sameUser(auth.user()) ||
                auth.belongsToCompany(r.getService().getCompany().getId())) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Reservation belongs to another user.");
    }

    private void checkWrite(Reservation r) {
        if (auth.admin() || r.getClient().sameUser(auth.user())) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Reservation belongs to another client.");
    }

    private void checkOverlap(String date, String time, Service service, Employee employee, int ignoredId) {
        LocalDateTime start = LocalDateTime.parse(date + "T" + time);
        if (!availability.isAvailable(service, employee, start, ignoredId))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No available capacity at this time.");
    }

    private Reservation find(int id) { return reservations.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found.")); }
    private Client client(Integer id) { if (id == null) throw new IllegalArgumentException("clientId is required."); return clients.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Client not found.")); }
    private Pet pet(Integer id) { if (id == null) throw new IllegalArgumentException("petId is required."); return pets.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found.")); }
    private Service service(Integer id) { if (id == null) throw new IllegalArgumentException("serviceId is required."); return services.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found.")); }
    private Employee lockedEmployee(Integer id) { if (id == null) throw new IllegalArgumentException("employeeId is required."); return employees.findByIdForReservation(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found.")); }
}
