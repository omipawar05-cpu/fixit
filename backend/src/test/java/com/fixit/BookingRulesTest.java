package com.fixit;

import static com.fixit.Booking.Status.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BookingRulesTest {
    // every role, from and to: anything not listed here must be refused
    @Test void onlyListedChangesAreAllowed() {
        var provider = Set.of("REQUESTED>ACCEPTED", "REQUESTED>REJECTED",
                              "ACCEPTED>IN_PROGRESS", "IN_PROGRESS>COMPLETED");
        var customer = Set.of("REQUESTED>CANCELLED", "ACCEPTED>CANCELLED");
        for (var from : Booking.Status.values())
            for (var to : Booking.Status.values()) {
                String move = from + ">" + to;
                assertEquals(provider.contains(move), BookingRules.canChange(from, to, true, false), "provider " + move);
                assertEquals(customer.contains(move), BookingRules.canChange(from, to, false, true), "customer " + move);
                assertFalse(BookingRules.canChange(from, to, false, false), "stranger " + move);
            }
    }

    @Test void checksWorkingHours() {
        var tue = LocalDateTime.of(2027, 1, 5, 9, 0);
        var open = java.time.LocalTime.of(9, 0);
        var close = java.time.LocalTime.of(18, 0);
        assertTrue(BookingRules.withinHours(tue, 60, "2", open, close));
        assertTrue(BookingRules.withinHours(tue.withHour(17), 60, "2", open, close));
        assertFalse(BookingRules.withinHours(tue.withHour(17), 61, "2", open, close));
        assertFalse(BookingRules.withinHours(tue.withHour(8), 60, "2", open, close));
        assertFalse(BookingRules.withinHours(tue, 60, "1,3", open, close));
        assertFalse(BookingRules.withinHours(tue.withHour(17).withSecond(1), 60, "2", open, close));
    }

    @Test void detectsOverlaps() {
        var ten = LocalDateTime.of(2027, 1, 5, 10, 0);
        assertTrue(BookingRules.overlaps(ten, 60, ten, 60));
        assertTrue(BookingRules.overlaps(ten, 60, ten.plusMinutes(30), 60));
        assertTrue(BookingRules.overlaps(ten, 120, ten.plusMinutes(30), 30));
        assertFalse(BookingRules.overlaps(ten, 60, ten.plusMinutes(60), 60));
        assertFalse(BookingRules.overlaps(ten.plusMinutes(60), 60, ten, 60));
    }
}
