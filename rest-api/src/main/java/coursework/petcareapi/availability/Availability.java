package coursework.petcareapi.availability;

import coursework.petcareapi.repositories.*;
import coursework.petcaresystem.validation.EmployeeCalendar;
import coursework.petcaresystem.model.*;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.LocalDate;

@Component
public class Availability {
    private final WorkScheduleRepository schedules;
    private final ScheduleBlockRepository blocks;
    private final ReservationRepository reservations;

    public Availability(WorkScheduleRepository schedules, ScheduleBlockRepository blocks, ReservationRepository reservations) {
        this.schedules = schedules; this.blocks = blocks; this.reservations = reservations;
    }

    public EmployeeCalendar calendar(Employee employee, LocalDate first, LocalDate last) {
        int id = employee.getId();
        return new EmployeeCalendar(schedules.findByEmployee_Id(id), blocks.findByEmployee_Id(id),
                reservations.findByEmployee_IdAndDateBetweenAndStatusIn(id,
                        first.minusDays(EmployeeCalendar.MAX_SERVICE_DAYS).toString(),
                        last.plusDays(EmployeeCalendar.MAX_SERVICE_DAYS).toString(), EmployeeCalendar.BOOKED));
    }

    public boolean isAvailable(Service service, Employee employee, LocalDateTime start, int ignoredReservationId) {
        return bookable(service, employee) && calendar(employee, start.toLocalDate(), start.toLocalDate())
                .hasRoom(start, service.getDurationMinutes(), ignoredReservationId);
    }

    public boolean bookable(Service service, Employee employee) {
        return service.isActive() && service.getCompany().isActive() && employee.isActive() && !employee.isBlocked();
    }
}
