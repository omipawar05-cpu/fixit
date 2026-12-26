package com.fixit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class ReviewController {
    record NewReview(@Min(1) @Max(5) int stars, @Size(max = 250) String comment) {}
    record ReviewView(Long id, String author, int stars, String comment, String reply) {}
    record MyReview(Long id, String person, String service, int stars, String comment, String reply) {}
    record Reply(@NotBlank @Size(max = 250) String reply) {}
    @org.springframework.beans.factory.annotation.Autowired
    private Notifier notifier;

    private final ReviewRepo reviews;
    private final BookingRepo bookings;

    ReviewController(ReviewRepo reviews, BookingRepo bookings) {
        this.reviews = reviews; this.bookings = bookings;
    }

    @PostMapping("/bookings/{id}/review")
    @Transactional
    void add(@PathVariable Long id, @Valid @RequestBody NewReview in, @AuthenticationPrincipal Jwt jwt) {
        Booking b = bookings.findById(id)
            .filter(x -> x.customer.id.toString().equals(jwt.getSubject()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No such booking"));
        if (b.status != Booking.Status.COMPLETED)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only completed jobs can be reviewed");
        Review r = new Review();
        r.booking = b; r.stars = in.stars(); r.comment = in.comment();
        reviews.save(r);
        notifier.send(b.provider.user.id, "New " + in.stars() + " star review from " + b.customer.name);
    }

    @GetMapping("/providers/{id}/reviews")
    @Transactional(readOnly = true)
    List<ReviewView> list(@PathVariable Long id) {
        return reviews.findByBookingProviderIdOrderByIdDesc(id).stream()
            .map(r -> new ReviewView(r.id, r.booking.customer.name, r.stars, r.comment, r.reply)).toList();
    }

    @GetMapping("/my/reviews")
    @Transactional(readOnly = true)
    List<MyReview> mine(@AuthenticationPrincipal Jwt jwt) {
        boolean provider = "PROVIDER".equals(jwt.getClaimAsString("role"));
        Long me = Long.valueOf(jwt.getSubject());
        var found = provider ? reviews.findByBookingProviderUserIdOrderByIdDesc(me)
                             : reviews.findByBookingCustomerIdOrderByIdDesc(me);
        return found.stream().map(r -> new MyReview(r.id,
            provider ? r.booking.customer.name : r.booking.provider.user.name,
            r.booking.service.name, r.stars, r.comment, r.reply)).toList();
    }

    @PutMapping("/reviews/{id}/reply")
    @Transactional
    void reply(@PathVariable Long id, @Valid @RequestBody Reply in, @AuthenticationPrincipal Jwt jwt) {
        Review r = reviews.findById(id)
            .filter(x -> x.booking.provider.user.id.toString().equals(jwt.getSubject()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No such review"));
        r.reply = in.reply();
        notifier.send(r.booking.customer.id, r.booking.provider.user.name + " replied to your review");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Map<String, String> twice() {
        return Map.of("message", "You have already reviewed this job");
    }
}
