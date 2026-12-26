package com.fixit;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceRepo extends JpaRepository<ServiceItem, Long> {
    List<ServiceItem> findByProviderIdAndActiveTrue(Long providerId);
    List<ServiceItem> findByProviderUserId(Long userId);
}
