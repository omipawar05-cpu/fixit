package com.fixit;

import java.util.List;
import org.springframework.data.jpa.repository.*;

public interface ReviewRepo extends JpaRepository<Review, Long> {
    boolean existsByBookingId(Long bookingId);

    @EntityGraph(attributePaths = "booking.customer")
    List<Review> findByBookingProviderIdOrderByIdDesc(Long providerId);

    List<Review> findByBookingCustomerIdOrderByIdDesc(Long userId);
    List<Review> findByBookingProviderUserIdOrderByIdDesc(Long userId);

    @Query("select r.booking.provider.id, avg(r.stars), count(r) from Review r group by r.booking.provider.id")
    List<Object[]> totals();
}
