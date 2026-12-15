package coursework.petcareapi.controllers;

import coursework.petcareapi.availability.Availability;
import coursework.petcareapi.repositories.*;
import coursework.petcareapi.security.ApiAuth;
import coursework.petcaresystem.model.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@RestController
public class ScheduleController {
    private final WorkScheduleRepository schedules;
    private final ScheduleBlockRepository blocks;
    private final EmployeeRepository employees;
    private final ServiceRepository services;
    private final IdAllocator ids;
    private final ApiAuth auth;
    private final Availability availability;

    public ScheduleController(WorkScheduleRepository schedules, ScheduleBlockRepository blocks,
                              EmployeeRepository employees, ServiceRepository services, IdAllocator ids,
                              ApiAuth auth, Availability availability) {
        this.schedules = schedules; this.blocks = blocks; this.employees = employees;
        this.services = services; this.ids = ids; this.auth = auth; this.availability = availability;
    }

    record ScheduleInput(Integer dayOfWeek, LocalDate workDate, LocalTime startTime, LocalTime endTime,
                         Integer capacity, LocalTime breakStart, LocalTime breakEnd) {
        int resolvedDayOfWeek() {
            if (workDate != null) return workDate.getDayOfWeek().getValue();
            return dayOfWeek != null ? dayOfWeek : 0;
        }
        LocalDate resolvedWorkDate() {
            return workDate; // A missing date represents a recurring weekly rule.
        }
        void validate() {
            int day = resolvedDayOfWeek();
            if (day < 1 || day > 7 || startTime == null || endTime == null
                    || (!startTime.isBefore(endTime) && !endTime.equals(LocalTime.MIDNIGHT)) || capacity == null || capacity < 1 || capacity > 100)
                throw new IllegalArgumentException("Schedule requires weekday 1–7, valid hours and capacity 1–100.");
            if ((breakStart == null) != (breakEnd == null) || breakStart != null &&
                    (!breakStart.isBefore(breakEnd) || breakStart.isBefore(startTime)
                            || (!endTime.equals(LocalTime.MIDNIGHT) && breakEnd.isAfter(endTime))
                            || (breakStart.equals(startTime) && breakEnd.equals(endTime))))
                throw new IllegalArgumentException("A break must be inside the shift and leave some working time.");
        }
    }
    record ScheduleResponse(int id, int employeeId, int dayOfWeek, LocalDate workDate, LocalTime startTime, LocalTime endTime, int capacity) {
        static ScheduleResponse from(WorkSchedule s) {
            return new ScheduleResponse(s.getId(), s.getEmployee().getId(), s.getDayOfWeek(), s.getWorkDate(), s.getStartTime(), s.getEndTime(), s.getCapacity());
        }
    }
    record BlockInput(LocalDateTime startAt, LocalDateTime endAt, String reason) {
        void validate() {
            if (startAt == null || endAt == null || !startAt.isBefore(endAt) || reason == null || reason.isBlank() || reason.length() > 80)
                throw new IllegalArgumentException("Block needs valid start, end and reason.");
        }
    }
    record BlockResponse(int id, int employeeId, LocalDateTime startAt, LocalDateTime endAt, String reason) {
        static BlockResponse from(ScheduleBlock b) {
            return new BlockResponse(b.getId(), b.getEmployee().getId(), b.getStartAt(), b.getEndAt(), b.getReason());
        }
    }

    @GetMapping("/api/employees/{employeeId}/schedule")
    public List<ScheduleResponse> schedule(@PathVariable int employeeId) {
        canManage(employee(employeeId));
        return schedules.findByEmployee_Id(employeeId).stream().map(ScheduleResponse::from).toList();
    }

    @PostMapping("/api/employees/{employeeId}/schedule")
    @Transactional
    public ResponseEntity<ScheduleResponse> addSchedule(@PathVariable int employeeId, @RequestBody ScheduleInput input) {
        Employee employee = employee(employeeId); canManage(employee); input.validate();
        LocalTime firstStart = input.startTime(), firstEnd = input.endTime();
        if (input.breakStart() != null && input.workDate() == null) {
            // A weekly break is the gap between two recurring working periods.
            if (input.breakStart().equals(firstStart)) firstStart = input.breakEnd();
            else {
                if (!input.breakEnd().equals(firstEnd)) saveHours(employee, input, input.breakEnd(), firstEnd);
                firstEnd = input.breakStart();
            }
        } else if (input.breakStart() != null) {
            blocks.save(new ScheduleBlock(ids.next("ScheduleBlock"), employee, input.workDate().atTime(input.breakStart()),
                    input.workDate().atTime(input.breakEnd()), "Pietų pertrauka"));
        }
        WorkSchedule saved = saveHours(employee, input, firstStart, firstEnd);
        return ResponseEntity.created(URI.create("/api/employees/" + employeeId + "/schedule/" + saved.getId()))
                .body(ScheduleResponse.from(saved));
    }

    private WorkSchedule saveHours(Employee employee, ScheduleInput input, LocalTime start, LocalTime end) {
        return schedules.saveAndFlush(new WorkSchedule(ids.next("WorkSchedule"), employee, input.resolvedDayOfWeek(),
                input.workDate(), start, end, input.capacity()));
    }

    @PutMapping("/api/employees/{employeeId}/schedule/{id}")
    @Transactional
    public ScheduleResponse editSchedule(@PathVariable int employeeId, @PathVariable int id, @RequestBody ScheduleInput input) {
        WorkSchedule rule = schedules.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (rule.getEmployee().getId() != employeeId) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        canManage(rule.getEmployee()); input.validate();
        if (input.breakStart() != null) throw new IllegalArgumentException("Edit existing break periods separately.");
        rule.setDayOfWeek(input.resolvedDayOfWeek()); rule.setWorkDate(input.resolvedWorkDate());
        rule.setStartTime(input.startTime()); rule.setEndTime(input.endTime()); rule.setCapacity(input.capacity());
        return ScheduleResponse.from(schedules.saveAndFlush(rule));
    }

    @DeleteMapping("/api/employees/{employeeId}/schedule/{id}")
    @Transactional
    public ResponseEntity<Void> deleteSchedule(@PathVariable int employeeId, @PathVariable int id) {
        WorkSchedule rule = schedules.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (rule.getEmployee().getId() != employeeId) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        canManage(rule.getEmployee()); schedules.delete(rule); schedules.flush();
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/employees/{employeeId}/blocks")
    public List<BlockResponse> blocks(@PathVariable int employeeId) {
        canManage(employee(employeeId));
        return blocks.findByEmployee_Id(employeeId).stream().map(BlockResponse::from).toList();
    }

    @PostMapping("/api/employees/{employeeId}/blocks")
    @Transactional
    public ResponseEntity<BlockResponse> addBlock(@PathVariable int employeeId, @RequestBody BlockInput input) {
        Employee employee = employee(employeeId); canManage(employee); input.validate();
        ScheduleBlock saved = blocks.saveAndFlush(new ScheduleBlock(ids.next("ScheduleBlock"), employee,
                input.startAt(), input.endAt(), input.reason()));
        return ResponseEntity.created(URI.create("/api/employees/" + employeeId + "/blocks/" + saved.getId()))
                .body(BlockResponse.from(saved));
    }

    @PutMapping("/api/employees/{employeeId}/blocks/{id}")
    @Transactional
    public BlockResponse editBlock(@PathVariable int employeeId, @PathVariable int id, @RequestBody BlockInput input) {
        ScheduleBlock block = blocks.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (block.getEmployee().getId() != employeeId) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        canManage(block.getEmployee()); input.validate();
        block.setStartAt(input.startAt()); block.setEndAt(input.endAt()); block.setReason(input.reason());
        return BlockResponse.from(blocks.saveAndFlush(block));
    }

    @DeleteMapping("/api/employees/{employeeId}/blocks/{id}")
    @Transactional
    public ResponseEntity<Void> deleteBlock(@PathVariable int employeeId, @PathVariable int id) {
        ScheduleBlock block = blocks.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (block.getEmployee().getId() != employeeId) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        canManage(block.getEmployee()); blocks.delete(block); blocks.flush();
        return ResponseEntity.noContent().build();
    }

    record Slot(String time, int employeeId, String employeeName) {}
    record AvailableDate(String date, String firstTime, int slotCount) {}

    @GetMapping("/api/services/{serviceId}/slots")
    public List<Slot> slots(@PathVariable int serviceId, @RequestParam LocalDate date) {
        Service service = services.findById(serviceId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (date.isBefore(LocalDate.now()) || date.isAfter(LocalDate.now().plusMonths(3)))
            throw new IllegalArgumentException("Choose a date within the next three months.");
        List<Slot> result = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (Employee employee : service.getEmployees()) {
            if (!availability.bookable(service, employee)) continue;
            for (LocalTime time : availability.calendar(employee, date, date).freeStarts(date, service.getDurationMinutes(), now)) {
                result.add(new Slot(time.toString(), employee.getId(), employee.getFirstName() + " " + employee.getLastName()));
            }
        }
        result.sort(java.util.Comparator.comparing(Slot::time).thenComparingInt(Slot::employeeId));
        return result;
    }

    @GetMapping("/api/services/{serviceId}/available-dates")
    public List<AvailableDate> availableDates(
            @PathVariable int serviceId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(defaultValue = "7") int limit) {
        Service service = services.findById(serviceId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        LocalDate today = LocalDate.now();
        LocalDate maxDate = today.plusMonths(3);
        LocalDate startDay = (from == null || from.isBefore(today)) ? today : from;
        int cappedLimit = Math.max(1, Math.min(limit, 30));
        LocalDateTime now = LocalDateTime.now();
        List<AvailableDate> result = new ArrayList<>();
        var calendars = service.getEmployees().stream()
                .filter(employee -> availability.bookable(service, employee))
                .map(employee -> availability.calendar(employee, startDay, maxDate)).toList();
        for (LocalDate day = startDay; !day.isAfter(maxDate) && result.size() < cappedLimit; day = day.plusDays(1)) {
            int count = 0;
            LocalTime first = null;
            for (var calendar : calendars) {
                var times = calendar.freeStarts(day, service.getDurationMinutes(), now);
                count += times.size();
                if (!times.isEmpty() && (first == null || times.getFirst().isBefore(first))) first = times.getFirst();
            }
            if (first != null) result.add(new AvailableDate(day.toString(), first.toString(), count));
        }
        return result;
    }

    private Employee employee(int id) {
        return employees.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found."));
    }
    private void canManage(Employee employee) {
        if (auth.admin() || employee.sameUser(auth.user())) return;
        if (employee.getCompany() != null) { auth.ownerOrAdmin(employee.getCompany().getId()); return; }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}
