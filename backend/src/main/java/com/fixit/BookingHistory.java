package com.fixit;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name = "booking_status_history")
public class BookingHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long bookingId, changedBy;
    public String status;
    public LocalDateTime changedAt = LocalDateTime.now();

    static BookingHistory of(Booking b, Long userId) {
        BookingHistory h = new BookingHistory();
        h.bookingId = b.id; h.changedBy = userId; h.status = b.status.name();
        return h;
    }
}
