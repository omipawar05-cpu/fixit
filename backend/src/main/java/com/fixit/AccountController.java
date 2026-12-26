package com.fixit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class AccountController {
    record Account(String name, String email, String phone, String address) {}
    record Details(@NotBlank @Size(max = 100) String name, @NotNull @Pattern(regexp = "[0-9]{10}") String phone,
                   @Size(max = 255) String address) {}
    record Passwords(@NotBlank String current, @NotNull @Size(min = 8, max = 72) String next) {}

    private final UserRepo users;
    private final FavouriteRepo favourites;
    private final PasswordEncoder encoder;

    AccountController(UserRepo users, FavouriteRepo favourites, PasswordEncoder encoder) {
        this.users = users; this.favourites = favourites; this.encoder = encoder;
    }

    @GetMapping("/account")
    Account get(@AuthenticationPrincipal Jwt jwt) {
        User u = me(jwt);
        return new Account(u.name, u.email, u.phone, u.address);
    }

    @PutMapping("/account")
    @Transactional
    void update(@Valid @RequestBody Details in, @AuthenticationPrincipal Jwt jwt) {
        User u = me(jwt);
        u.name = in.name(); u.phone = in.phone(); u.address = in.address();
    }

    @PutMapping("/account/password")
    @Transactional
    void password(@Valid @RequestBody Passwords in, @AuthenticationPrincipal Jwt jwt) {
        User u = me(jwt);
        if (!encoder.matches(in.current(), u.passwordHash))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is wrong");
        u.passwordHash = encoder.encode(in.next());
    }

    @GetMapping("/favourites")
    List<Long> favouriteIds(@AuthenticationPrincipal Jwt jwt) {
        return favourites.findByCustomerId(me(jwt).id).stream().map(f -> f.providerId).toList();
    }

    @PutMapping("/favourites/{id}")
    @Transactional
    void add(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        Long mine = me(jwt).id;
        if (favourites.existsByCustomerIdAndProviderId(mine, id)) return;
        Favourite f = new Favourite();
        f.customerId = mine; f.providerId = id;
        favourites.save(f);
    }

    @DeleteMapping("/favourites/{id}")
    @Transactional
    void remove(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        favourites.deleteByCustomerIdAndProviderId(me(jwt).id, id);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Map<String, String> clash() {
        return Map.of("message", "Could not save. That phone number may already be in use.");
    }

    private User me(Jwt jwt) {
        return users.findById(Long.valueOf(jwt.getSubject()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
