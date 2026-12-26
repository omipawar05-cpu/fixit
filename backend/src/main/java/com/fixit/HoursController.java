package com.fixit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class HoursController {
    record Hours(@NotEmpty Set<@NotNull @Min(1) @Max(7) Integer> days,   // 1 = Monday
                 @NotNull LocalTime start, @NotNull LocalTime end) {}

    private final ProfileRepo profiles;

    HoursController(ProfileRepo profiles) { this.profiles = profiles; }

    @GetMapping("/hours")
    Hours mine(@AuthenticationPrincipal Jwt jwt) { return view(own(jwt)); }

    @GetMapping("/providers/{id}/hours")
    Hours forProvider(@PathVariable Long id) {
        return view(profiles.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
    }

    @PutMapping("/hours")
    @Transactional
    void update(@Valid @RequestBody Hours in, @AuthenticationPrincipal Jwt jwt) {
        if (!in.end().isAfter(in.start()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Closing time must be after opening time");
        ProviderProfile p = own(jwt);
        p.workDays = in.days().stream().sorted().map(String::valueOf).collect(Collectors.joining(","));
        p.startTime = in.start(); p.endTime = in.end();
    }

    private ProviderProfile own(Jwt jwt) {
        return profiles.findByUserId(Long.valueOf(jwt.getSubject()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Providers only"));
    }
    private Hours view(ProviderProfile p) {
        return new Hours(Arrays.stream(p.workDays.split(",")).map(Integer::valueOf).collect(Collectors.toSet()),
            p.startTime, p.endTime);
    }
}
