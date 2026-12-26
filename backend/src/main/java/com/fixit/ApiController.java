package com.fixit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class ApiController {
    record Register(@NotBlank String name, @NotBlank @Email String email,
                    @NotNull @Pattern(regexp = "[0-9]{10}") String phone,
                    @NotNull @Size(min = 8, max = 72) String password, @NotNull User.Role role,
                    ProviderProfile.Trade trade, String area, String city) {}
    record Login(@NotBlank String email, @NotBlank String password) {}
    record Session(String token, String name, User.Role role) {}
    record ProviderView(Long id, String name, String category, String area, String city,
                        String phone, boolean verified, double rating, int reviewCount) {}

    private final UserRepo users;
    private final ProfileRepo profiles;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwt;
    private final ReviewRepo reviews;
    @org.springframework.beans.factory.annotation.Autowired
    private Notifier notifier;

    ApiController(UserRepo users, ProfileRepo profiles, PasswordEncoder passwords, JwtEncoder jwt, ReviewRepo reviews) {
        this.reviews = reviews;
        this.users = users; this.profiles = profiles; this.passwords = passwords; this.jwt = jwt;
    }

    @PostMapping("/auth/register")
    @Transactional
    Session register(@Valid @RequestBody Register in) {
        if (in.role() == User.Role.ADMIN) throw bad("Choose customer or provider");
        User u = new User();
        u.name = in.name(); u.email = in.email().toLowerCase(); u.phone = in.phone();
        u.passwordHash = passwords.encode(in.password()); u.role = in.role();
        users.save(u);
        if (u.role == User.Role.PROVIDER) {
            if (in.trade() == null || blank(in.area()) || blank(in.city())) throw bad("Trade, area and city are required");
            ProviderProfile p = new ProviderProfile();
            p.user = u; p.trade = in.trade(); p.area = in.area(); p.city = in.city();
            profiles.save(p);
        }
        return session(u);
    }

    @PostMapping("/auth/login")
    Session login(@Valid @RequestBody Login in) {
        return users.findByEmail(in.email().toLowerCase())
            .filter(u -> passwords.matches(in.password(), u.passwordHash))
            .map(this::session)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password"));
    }

    @GetMapping("/providers")
    List<ProviderView> search(@RequestParam(defaultValue = "") String category,
                              @RequestParam(defaultValue = "") String place) {
        String q = place.trim().toLowerCase();
        Map<Object, Object[]> totals = new HashMap<>();
        reviews.totals().forEach(t -> totals.put(t[0], t));
        return profiles.findByStatus(ProviderProfile.Status.VERIFIED).stream()
            .filter(p -> category.isEmpty() || p.trade.name().equalsIgnoreCase(category))
            .filter(p -> (p.area + " " + p.city).toLowerCase().contains(q))
            .map(p -> new ProviderView(p.id, p.user.name,
                p.trade.name().charAt(0) + p.trade.name().substring(1).toLowerCase(),
                p.area, p.city, null, p.status == ProviderProfile.Status.VERIFIED,
                totals.containsKey(p.id) ? ((Number) totals.get(p.id)[1]).doubleValue() : 0,
                totals.containsKey(p.id) ? ((Number) totals.get(p.id)[2]).intValue() : 0))
            .sorted(Comparator.comparing(ProviderView::verified).reversed())
            .toList();
    }

    @GetMapping("/admin/providers")
    @Transactional(readOnly = true)
    List<ProviderView> pending() {
        return profiles.findByStatus(ProviderProfile.Status.PENDING).stream()
            .map(p -> new ProviderView(p.id, p.user.name, p.trade.name(), p.area, p.city,
                p.user.phone, false, 0, 0)).toList();
    }

    @PutMapping("/admin/providers/{id}")
    @Transactional
    void verify(@PathVariable Long id, @RequestParam ProviderProfile.Status status,
                @AuthenticationPrincipal Jwt admin) {
        ProviderProfile p = profiles.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (status == ProviderProfile.Status.PENDING)
            throw bad("A provider can only be verified or rejected");
        p.status = status;
        p.verifiedBy = Long.valueOf(admin.getSubject());
        p.verifiedAt = LocalDateTime.now();
        notifier.send(p.user.id, "Your listing was " + status.name().toLowerCase());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Map<String, String> duplicate() {
        return Map.of("message", "That email or phone number is already registered");
    }

    private Session session(User u) {
        var claims = JwtClaimsSet.builder().subject(u.id.toString()).claim("role", u.role.name())
            .expiresAt(Instant.now().plus(Duration.ofHours(8))).build();
        String token = jwt.encode(JwtEncoderParameters.from(
            JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new Session(token, u.name, u.role);
    }
    private static boolean blank(String s) { return s == null || s.isBlank(); }
    private static ResponseStatusException bad(String m) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, m);
    }
}
