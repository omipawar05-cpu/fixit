package com.fixit;

import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface BookingRepo extends JpaRepository<Booking, Long> {
    List<Booking> findByCustomerIdOrderByScheduledAtDesc(Long userId);
    List<Booking> findByProviderUserIdOrderByScheduledAtDesc(Long userId);

    List<Booking> findByProviderIdAndStatusIn(Long providerId, List<Booking.Status> statuses);

    @Query(value = "select * from bookings where id = ?1 for update", nativeQuery = true)
    Optional<Booking> lock(Long id);
}
