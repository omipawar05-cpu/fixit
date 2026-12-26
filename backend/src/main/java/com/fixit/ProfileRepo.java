package com.fixit;

import java.util.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;

public interface ProfileRepo extends JpaRepository<ProviderProfile, Long> {
    @EntityGraph(attributePaths = "user")
    List<ProviderProfile> findByStatus(ProviderProfile.Status status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProviderProfile p where p.id = ?1")
    Optional<ProviderProfile> lock(Long id);
    Optional<ProviderProfile> findByUserId(Long userId);
}
