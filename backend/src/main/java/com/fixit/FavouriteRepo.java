package com.fixit;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FavouriteRepo extends JpaRepository<Favourite, Long> {
    List<Favourite> findByCustomerId(Long customerId);
    boolean existsByCustomerIdAndProviderId(Long customerId, Long providerId);
    void deleteByCustomerIdAndProviderId(Long customerId, Long providerId);
}
