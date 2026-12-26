package com.fixit;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class HistoryController {
    record Step(String status, LocalDateTime at) {}

    private final BookingRepo bookings;
    private final HistoryRepo history;

    HistoryController(BookingRepo bookings, HistoryRepo history) {
        this.bookings = bookings; this.history = history;
    }

    @GetMapping("/api/bookings/{id}/history")
    @Transactional(readOnly = true)
    List<Step> steps(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        String me = jwt.getSubject();
        bookings.findById(id)
            .filter(b -> b.customer.id.toString().equals(me) || b.provider.user.id.toString().equals(me))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return history.findByBookingIdOrderById(id).stream()
            .map(h -> new Step(h.status, h.changedAt)).toList();
    }
}
