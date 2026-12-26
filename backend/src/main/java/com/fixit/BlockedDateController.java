package com.fixit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class BlockedDateController {
    record Day(@NotNull @FutureOrPresent LocalDate date) {}

    private final BlockedDateRepo blocked;
    private final ProfileRepo profiles;

    BlockedDateController(BlockedDateRepo blocked, ProfileRepo profiles) {
        this.blocked = blocked; this.profiles = profiles;
    }

    @GetMapping("/blocked-dates")
    List<LocalDate> mine(@AuthenticationPrincipal Jwt jwt) { return upcoming(own(jwt)); }

    @GetMapping("/providers/{id}/blocked-dates")
    List<LocalDate> forProvider(@PathVariable Long id) { return upcoming(id); }

    @PostMapping("/blocked-dates")
    @Transactional
    void block(@Valid @RequestBody Day in, @AuthenticationPrincipal Jwt jwt) {
        Long me = own(jwt);
        if (blocked.existsByProviderIdAndBlockedOn(me, in.date())) return;
        BlockedDate d = new BlockedDate();
        d.providerId = me; d.blockedOn = in.date();
        blocked.save(d);
    }

    @DeleteMapping("/blocked-dates/{date}")
    @Transactional
    void unblock(@PathVariable LocalDate date, @AuthenticationPrincipal Jwt jwt) {
        blocked.deleteByProviderIdAndBlockedOn(own(jwt), date);
    }

    private List<LocalDate> upcoming(Long providerId) {
        return blocked.findByProviderIdAndBlockedOnGreaterThanEqualOrderByBlockedOn(providerId, LocalDate.now())
            .stream().map(d -> d.blockedOn).toList();
    }
    private Long own(Jwt jwt) {
        return profiles.findByUserId(Long.valueOf(jwt.getSubject()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Providers only")).id;
    }
}
