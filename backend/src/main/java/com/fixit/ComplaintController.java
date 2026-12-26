package com.fixit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class ComplaintController {
    record NewComplaint(@NotNull Long bookingId, @NotBlank @Size(max = 500) String message) {}
    record Answer(@NotBlank @Size(max = 500) String response) {}

    private final ComplaintRepo complaints;
    private final BookingRepo bookings;
    private final Notifier notifier;

    ComplaintController(ComplaintRepo complaints, BookingRepo bookings, Notifier notifier) {
        this.complaints = complaints; this.bookings = bookings; this.notifier = notifier;
    }

    @PostMapping("/complaints")
    @Transactional
    void file(@Valid @RequestBody NewComplaint in, @AuthenticationPrincipal Jwt jwt) {
        String me = jwt.getSubject();
        bookings.findById(in.bookingId())
            .filter(b -> b.customer.id.toString().equals(me) || b.provider.user.id.toString().equals(me))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No such booking"));
        Complaint c = new Complaint();
        c.bookingId = in.bookingId(); c.userId = Long.valueOf(me); c.message = in.message();
        complaints.save(c);
    }

    @GetMapping("/complaints")
    List<Complaint> mine(@AuthenticationPrincipal Jwt jwt) {
        return complaints.findByUserIdOrderByIdDesc(Long.valueOf(jwt.getSubject()));
    }

    @GetMapping("/admin/complaints")
    List<Complaint> all() { return complaints.findAllByOrderByIdDesc(); }

    @PutMapping("/admin/complaints/{id}")
    @Transactional
    void answer(@PathVariable Long id, @Valid @RequestBody Answer in) {
        Complaint c = complaints.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No such complaint"));
        c.response = in.response();
        notifier.send(c.userId, "Admin replied to your complaint about booking " + c.bookingId);
    }
}
