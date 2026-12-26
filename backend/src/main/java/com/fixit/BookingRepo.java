package com.fixit;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface BookingRepo extends JpaRepository<Booking, Long> {
    List<Booking> findByCustomerIdOrderByScheduledAtDesc(Long userId);
    List<Booking> findByProviderUserIdOrderByScheduledAtDesc(Long userId);

    List<Booking> findByProviderIdAndStatusIn(Long providerId, List<Booking.Status> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = ?1")
    Optional<Booking> lock(Long id);
}
