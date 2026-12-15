package coursework.petcaresystem.validation;

import coursework.petcaresystem.enums.ReservationStatus;
import coursework.petcaresystem.model.*;
import java.time.*;
import java.util.*;

public final class EmployeeCalendar {
    public static final List<ReservationStatus> BOOKED = List.of(
            ReservationStatus.PENDING, ReservationStatus.CONFIRMED, ReservationStatus.IN_PROGRESS);
    public static final int MAX_SERVICE_DAYS = 7;

    private record Interval(LocalDateTime start, LocalDateTime end) {
        boolean overlaps(Interval other) { return start.isBefore(other.end) && other.start.isBefore(end); }
        boolean contains(LocalDateTime time) { return !time.isBefore(start) && time.isBefore(end); }
    }
    private record Booking(int id, Interval interval) {}
    private record Shift(Interval interval, int capacity) {}

    private final List<WorkSchedule> rules;
    private final List<Interval> blocks;
    private final List<Booking> bookings;

    public EmployeeCalendar(List<WorkSchedule> rules, List<ScheduleBlock> blocks, List<Reservation> reservations) {
        this.rules = List.copyOf(rules);
        this.blocks = blocks.stream().map(b -> new Interval(b.getStartAt(), b.getEndAt())).toList();
        bookings = reservations.stream().filter(r -> BOOKED.contains(r.getStatus())).map(r -> {
            LocalDateTime start = LocalDateTime.parse(r.getDate() + "T" + r.getTime());
            return new Booking(r.getId(), new Interval(start, start.plusMinutes(r.getService().getDurationMinutes())));
        }).toList();
    }

    private List<Shift> shifts(LocalDate day) {
        List<Shift> shifts = new ArrayList<>();
        for (WorkSchedule rule : rules) {
            if (rule.getDayOfWeek() != day.getDayOfWeek().getValue()
                    || rule.getWorkDate() != null && !rule.getWorkDate().equals(day)) continue;
            LocalDateTime end = rule.getEndTime().equals(LocalTime.MIDNIGHT)
                    ? day.plusDays(1).atStartOfDay() : day.atTime(rule.getEndTime());
            shifts.add(new Shift(new Interval(day.atTime(rule.getStartTime()), end), rule.getCapacity()));
        }
        return shifts;
    }

    public boolean hasRoom(LocalDateTime start, int minutes, int ignoredReservationId) {
        if (minutes <= 0) return false;
        Interval request = new Interval(start, start.plusMinutes(minutes));
        if (blocks.stream().anyMatch(request::overlaps)) return false;

        // Only check instants at which capacity or occupancy changes. End times are exclusive.
        TreeMap<LocalDateTime, Integer> changes = new TreeMap<>();
        changes.put(start, 0);
        List<Shift> working = new ArrayList<>();
        for (LocalDate day = start.toLocalDate(); day.atStartOfDay().isBefore(request.end); day = day.plusDays(1)) {
            for (Shift shift : shifts(day)) {
                if (!request.overlaps(shift.interval)) continue;
                working.add(shift);
                if (request.contains(shift.interval.start)) changes.put(shift.interval.start, 0);
                if (request.contains(shift.interval.end)) changes.put(shift.interval.end, 0);
            }
        }
        if (working.isEmpty()) return false;
        for (Booking booking : bookings) {
            Interval slot = booking.interval;
            if (booking.id == ignoredReservationId || !request.overlaps(slot)) continue;
            changes.merge(slot.start.isBefore(start) ? start : slot.start, 1, Integer::sum);
            if (slot.end.isBefore(request.end)) changes.merge(slot.end, -1, Integer::sum);
        }
        int occupied = 0;
        for (var change : changes.entrySet()) {
            occupied += change.getValue();
            int capacity = 0;
            for (Shift shift : working) {
                if (shift.interval.contains(change.getKey())) capacity = Math.max(capacity, shift.capacity);
            }
            if (occupied >= capacity) return false;
        }
        return true;
    }

    public List<LocalTime> freeStarts(LocalDate day, int minutes, LocalDateTime now) {
        SortedSet<LocalDateTime> candidates = new TreeSet<>();
        for (Shift shift : shifts(day)) {
            for (var t = shift.interval.start; t.isBefore(shift.interval.end); t = t.plusMinutes(30))
                candidates.add(t);
            // Keep the usual half-hour slots even when a shift starts off the half hour.
            LocalDateTime hour = shift.interval.start.withMinute(0).withSecond(0).withNano(0);
            for (var t = hour; t.isBefore(shift.interval.end); t = t.plusMinutes(30))
                if (shift.interval.contains(t)) candidates.add(t);
        }
        for (Interval block : blocks) if (block.end.toLocalDate().equals(day)) candidates.add(block.end);
        for (Booking booking : bookings)
            if (booking.interval.end.toLocalDate().equals(day)) candidates.add(booking.interval.end);
        return candidates.stream().filter(t -> t.isAfter(now) && hasRoom(t, minutes, 0))
                .map(LocalDateTime::toLocalTime).toList();
    }
}
