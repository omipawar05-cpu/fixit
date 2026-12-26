package com.fixit;

import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationRepo notes;

    NotificationController(NotificationRepo notes) { this.notes = notes; }

    @GetMapping
    List<Notification> mine(@AuthenticationPrincipal Jwt jwt) {
        return notes.findTop30ByUserIdOrderByIdDesc(Long.valueOf(jwt.getSubject()));
    }

    @PutMapping("/read")
    @Transactional
    void read(@AuthenticationPrincipal Jwt jwt) {
        notes.findByUserIdAndSeenFalse(Long.valueOf(jwt.getSubject())).forEach(n -> n.seen = true);
    }
}
