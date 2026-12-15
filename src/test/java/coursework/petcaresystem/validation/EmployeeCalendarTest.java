package coursework.petcaresystem.validation;

import coursework.petcaresystem.model.*;
import org.junit.jupiter.api.Test;

import java.time.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeCalendarTest {
    private final LocalDate day = LocalDate.of(2030, 3, 4);
    private final Employee employee = new Employee(301, "worker", "", "", "", "", "", "", true, false);
    private final Client client = new Client(302, "client", "", "", "", "", "", false);
    private final Pet pet = new Pet(1, "Rex", null, "", null, "");

    private WorkSchedule shift(LocalDate date, String start, String end, int capacity) {
        return new WorkSchedule(1, employee, date.getDayOfWeek().getValue(), date,
                LocalTime.parse(start), LocalTime.parse(end), capacity);
    }

    private Reservation book(int id, String time, int minutes) {
        Service service = new Service(id, "Care", "", 10, minutes, true);
        return new Reservation(id, day.toString(), time, client, pet, service, employee);
    }

    @Test void adjacentBookingsUseOnlyOneOfTwoPlaces() {
        var calendar = new EmployeeCalendar(List.of(shift(day, "10:00", "12:00", 2)), List.of(),
                List.of(book(1, "10:00", 30), book(2, "10:30", 30)));
        assertTrue(calendar.hasRoom(day.atTime(10, 0), 60, 0));
        assertTrue(calendar.freeStarts(day, 60, day.atStartOfDay()).contains(LocalTime.of(10, 0)));
    }

    @Test void peakLoadAndReschedulingUseHalfOpenIntervals() {
        var calendar = new EmployeeCalendar(List.of(shift(day, "10:00", "12:00", 2)), List.of(),
                List.of(book(1, "10:00", 60), book(2, "10:15", 10)));
        assertFalse(calendar.hasRoom(day.atTime(10, 0), 30, 0));
        assertTrue(calendar.hasRoom(day.atTime(10, 0), 30, 1));
        assertTrue(calendar.hasRoom(day.atTime(10, 25), 30, 0));
    }

    @Test void midnightNeedsCoverageOnBothDays() {
        var shifts = List.of(shift(day, "22:00", "00:00", 1), shift(day.plusDays(1), "00:00", "03:00", 1));
        var booking = book(1, "23:00", 120);
        var calendar = new EmployeeCalendar(shifts, List.of(), List.of(booking));
        assertFalse(calendar.hasRoom(day.plusDays(1).atStartOfDay(), 30, 0));
        assertTrue(calendar.hasRoom(day.atTime(22, 30), 60, 1));
        assertTrue(calendar.hasRoom(day.atTime(23, 0), 180, 1));
        assertFalse(calendar.hasRoom(day.atTime(23, 0), 241, 1));
    }

    @Test void handlesBreaksOffTheHalfHourAndShiftGaps() {
        var block = new ScheduleBlock(1, employee, day.atTime(10, 15), day.atTime(10, 45), "Break");
        var shifts = List.of(shift(day, "09:15", "11:30", 1), shift(day, "12:00", "13:00", 2));
        var calendar = new EmployeeCalendar(shifts, List.of(block), List.of());
        assertTrue(calendar.hasRoom(day.atTime(9, 15), 60, 0));
        assertFalse(calendar.hasRoom(day.atTime(10, 14), 2, 0));
        assertTrue(calendar.freeStarts(day, 30, day.atTime(9, 30)).contains(LocalTime.of(10, 45)));
        assertFalse(calendar.hasRoom(day.atTime(11, 0), 75, 0));
        assertTrue(calendar.freeStarts(day.plusDays(7), 30, day.atStartOfDay()).isEmpty());
    }
}
