package com.fixit;

import com.fixit.Booking.Status;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

final class BookingRules {
    static boolean canChange(Status from, Status to, boolean isProvider, boolean isCustomer) {
        if (isProvider) return switch (from) {
            case REQUESTED -> to == Status.ACCEPTED || to == Status.REJECTED;
            case ACCEPTED -> to == Status.IN_PROGRESS;
            case IN_PROGRESS -> to == Status.COMPLETED;
            default -> false;
        };
        return isCustomer && to == Status.CANCELLED
            && (from == Status.REQUESTED || from == Status.ACCEPTED);
    }

    static boolean withinHours(LocalDateTime start, int minutes, String days,
                               LocalTime from, LocalTime to) {
        if (!List.of(days.split(",")).contains(String.valueOf(start.getDayOfWeek().getValue()))) return false;
        LocalDateTime end = start.plusMinutes(minutes);
        return !start.toLocalTime().isBefore(from)
            && end.toLocalDate().equals(start.toLocalDate())
            && !end.toLocalTime().isAfter(to);
    }

    static boolean overlaps(LocalDateTime a, int aMinutes, LocalDateTime b, int bMinutes) {
        return a.isBefore(b.plusMinutes(bMinutes)) && b.isBefore(a.plusMinutes(aMinutes));
    }
}
