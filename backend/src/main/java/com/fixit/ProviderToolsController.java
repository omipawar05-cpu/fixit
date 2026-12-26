package com.fixit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class ProviderToolsController {
    record Edit(@NotBlank @Size(max = 100) String name, @NotNull @PositiveOrZero BigDecimal price,
                @NotNull @Min(15) @Max(480) Integer minutes, @NotNull Boolean active) {}
    record MyService(Long id, String name, BigDecimal price, int minutes, boolean active) {}
    record Place(@NotBlank @Size(max = 100) String area, @NotBlank @Size(max = 100) String city) {}

    private final ServiceRepo services;
    private final ProfileRepo profiles;

    ProviderToolsController(ServiceRepo services, ProfileRepo profiles) {
        this.services = services; this.profiles = profiles;
    }

    @GetMapping("/my/services")
    @Transactional(readOnly = true)
    List<MyService> mine(@AuthenticationPrincipal Jwt jwt) {
        return services.findByProviderUserId(profile(jwt).user.id).stream()
            .map(s -> new MyService(s.id, s.name, s.basePrice, s.durationMinutes, s.active)).toList();
    }

    @PutMapping("/services/{id}")
    @Transactional
    void edit(@PathVariable Long id, @Valid @RequestBody Edit in, @AuthenticationPrincipal Jwt jwt) {
        Long me = profile(jwt).id;
        ServiceItem s = services.findById(id)
            .filter(x -> x.provider.id.equals(me))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No such service"));
        s.name = in.name(); s.basePrice = in.price();
        s.durationMinutes = in.minutes(); s.active = in.active();
    }

    @GetMapping("/profile")
    @Transactional(readOnly = true)
    Place get(@AuthenticationPrincipal Jwt jwt) {
        ProviderProfile p = profile(jwt);
        return new Place(p.area, p.city);
    }

    @PutMapping("/profile")
    @Transactional
    void update(@Valid @RequestBody Place in, @AuthenticationPrincipal Jwt jwt) {
        ProviderProfile p = profile(jwt);
        p.area = in.area(); p.city = in.city();
    }

    // only providers have a profile, so this also blocks other roles
    private ProviderProfile profile(Jwt jwt) {
        return profiles.findByUserId(Long.valueOf(jwt.getSubject()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Providers only"));
    }
}
