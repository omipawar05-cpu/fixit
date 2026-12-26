package com.fixit;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlockedDateRepo extends JpaRepository<BlockedDate, Long> {
    List<BlockedDate> findByProviderIdAndBlockedOnGreaterThanEqualOrderByBlockedOn(Long providerId, LocalDate from);
    boolean existsByProviderIdAndBlockedOn(Long providerId, LocalDate day);
    void deleteByProviderIdAndBlockedOn(Long providerId, LocalDate day);
}
