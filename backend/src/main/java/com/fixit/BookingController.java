package com.fixit;

import com.fixit.Booking.Status;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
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
public class BookingController {
    record NewService(@NotBlank @Size(max = 100) String name, @NotNull @PositiveOrZero BigDecimal price,
                      @NotNull @Min(15) @Max(480) Integer minutes) {}
    record NewBooking(@NotNull Long serviceId, @NotNull @Future LocalDateTime scheduledAt,
                      @NotBlank @Size(max = 255) String address, @Size(max = 500) String problem) {}
    record ServiceView(Long id, String name, BigDecimal price) {}
    record BookingView(Long id, String service, BigDecimal price, LocalDateTime scheduledAt,
                       String address, String problem, Status status, String person, String phone, boolean reviewed,
                       Long providerId, String cancelReason) {}

    private final ServiceRepo services;
    private final BookingRepo bookings;
    private final UserRepo users;

    BookingController(ServiceRepo services, BookingRepo bookings, UserRepo users, ProfileRepo profiles) {
        this.services = services; this.bookings = bookings; this.users = users; this.profiles = profiles;
    }
    private final ProfileRepo profiles;
    @org.springframework.beans.factory.annotation.Autowired
    private ReviewRepo reviews;
    @org.springframework.beans.factory.annotation.Autowired
    private HistoryRepo history;
    @org.springframework.beans.factory.annotation.Autowired
    private Notifier notifier;
    
    @org.springframework.beans.factory.annotation.Autowired
    private BlockedDateRepo blockedDates;

    @GetMapping("/providers/{id}/services")
    List<ServiceView> forProvider(@PathVariable Long id) {
        return services.findByProviderIdAndActiveTrue(id).stream().map(this::view).toList();
    }

    @GetMapping("/services")
    List<ServiceView> mine(@AuthenticationPrincipal Jwt jwt) {
        return services.findByProviderUserId(me(jwt, "PROVIDER")).stream().map(this::view).toList();
    }

    @PostMapping("/services")
    @Transactional
    ServiceView addService(@Valid @RequestBody NewService in, @AuthenticationPrincipal Jwt jwt) {
        Long userId = me(jwt, "PROVIDER");
        ServiceItem s = new ServiceItem();
        s.provider = profiles.findByUserId(userId).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "No profile"));
        s.name = in.name(); s.basePrice = in.price(); s.durationMinutes = in.minutes();
        return view(services.save(s));
    }

    @PostMapping("/bookings")
    @Transactional
    void book(@Valid @RequestBody NewBooking in, @AuthenticationPrincipal Jwt jwt) {
        Booking b = new Booking();
        b.customer = users.findById(me(jwt, "CUSTOMER")).orElseThrow();
        b.service = services.findById(in.serviceId())
            .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "No such service"));
        if (!b.service.active) throw error(HttpStatus.BAD_REQUEST, "This service is no longer offered");
        b.provider = b.service.provider;
        b.durationMinutes = b.service.durationMinutes;
        if (b.provider.status != ProviderProfile.Status.VERIFIED)
            throw error(HttpStatus.BAD_REQUEST, "This provider is not verified");
        if (!BookingRules.withinHours(in.scheduledAt(), b.durationMinutes, b.provider.workDays,
                b.provider.startTime, b.provider.endTime))
            throw error(HttpStatus.BAD_REQUEST, "That time is outside the provider's working hours");
        if (blockedDates.existsByProviderIdAndBlockedOn(b.provider.id, in.scheduledAt().toLocalDate()))
            throw error(HttpStatus.BAD_REQUEST, "The provider is not available on that date");
        b.quotedPrice = b.service.basePrice;
        b.scheduledAt = in.scheduledAt(); b.address = in.address(); b.problem = in.problem();
        bookings.save(b);
        history.save(BookingHistory.of(b, b.customer.id));
        notifier.send(b.provider.user.id, "New request from " + b.customer.name + " for " + b.service.name);
    }

    @GetMapping("/bookings")
    @Transactional(readOnly = true)
    List<BookingView> list(@AuthenticationPrincipal Jwt jwt) {
        boolean provider = "PROVIDER".equals(jwt.getClaimAsString("role"));
        Long id = Long.valueOf(jwt.getSubject());
        var found = provider ? bookings.findByProviderUserIdOrderByScheduledAtDesc(id)
                             : bookings.findByCustomerIdOrderByScheduledAtDesc(id);
        return found.stream().map(b -> {
            User other = provider ? b.customer : b.provider.user;
            return new BookingView(b.id, b.service.name, b.quotedPrice, b.scheduledAt,
                b.address, b.problem, b.status, other.name,
                b.status == Status.ACCEPTED || b.status == Status.IN_PROGRESS ? other.phone : null, reviews.existsByBookingId(b.id),
                b.provider.id, b.cancelReason);
        }).toList();
    }

    @PutMapping("/bookings/{id}")
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    void change(@PathVariable Long id, @RequestParam Status status,
                @RequestParam(required = false) @Size(max = 250) String reason, @AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        Booking b = bookings.lock(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "No such booking"));
        boolean allowed = BookingRules.canChange(b.status, status,
            b.provider.user.id.equals(userId), b.customer.id.equals(userId));
        if (!allowed) throw error(HttpStatus.FORBIDDEN, "That change is not allowed");
        if (status == Status.ACCEPTED) {
            profiles.lock(b.provider.id);   // one accept at a time per provider
            boolean overlaps = bookings.findByProviderIdAndStatusIn(b.provider.id,
                    List.of(Status.ACCEPTED, Status.IN_PROGRESS)).stream()
                .anyMatch(o -> BookingRules.overlaps(o.scheduledAt, o.durationMinutes,
                    b.scheduledAt, b.durationMinutes));
            if (overlaps) throw error(HttpStatus.CONFLICT, "This overlaps a job you already accepted");
        }
        if (status == Status.CANCELLED || status == Status.REJECTED) {
            if (reason != null && reason.length() > 250) throw error(HttpStatus.BAD_REQUEST, "Reason is too long");
            b.cancelReason = reason;
        }
        b.status = status;
        history.save(BookingHistory.of(b, userId));
        boolean byProvider = b.provider.user.id.equals(userId);
        notifier.send(byProvider ? b.customer.id : b.provider.user.id,
            b.service.name + " is now " + status.name().toLowerCase().replace('_', ' '));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Map<String, String> clash() {
        return Map.of("message", "Could not save. You may already have a job accepted at that time.");
    }

    private ServiceView view(ServiceItem s) { return new ServiceView(s.id, s.name, s.basePrice); }
    private Long me(Jwt jwt, String role) {
        if (!role.equals(jwt.getClaimAsString("role"))) throw error(HttpStatus.FORBIDDEN, "Not allowed");
        return Long.valueOf(jwt.getSubject());
    }
    private static ResponseStatusException error(HttpStatus s, String m) { return new ResponseStatusException(s, m); }
}
