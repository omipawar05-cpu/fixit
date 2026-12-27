package com.fixit;

import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface ProfileRepo extends JpaRepository<ProviderProfile, Long> {
    @EntityGraph(attributePaths = "user")
    List<ProviderProfile> findByStatus(ProviderProfile.Status status);

    @Query(value = "select * from provider_profiles where id = ?1 for update", nativeQuery = true)
    Optional<ProviderProfile> lock(Long id);
    Optional<ProviderProfile> findByUserId(Long userId);
}
