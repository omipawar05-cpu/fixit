package com.fixit;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoryRepo extends JpaRepository<BookingHistory, Long> {
    List<BookingHistory> findByBookingIdOrderById(Long bookingId);
}
