package com.fixit;

import org.springframework.stereotype.Component;

@Component
public class Notifier {
    private final NotificationRepo notes;

    Notifier(NotificationRepo notes) { this.notes = notes; }

    void send(Long userId, String message) {
        Notification n = new Notification();
        n.userId = userId;
        n.message = message.length() > 255 ? message.substring(0, 255) : message;
        notes.save(n);
    }
}
