package com.fixit;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepo extends JpaRepository<Notification, Long> {
    List<Notification> findTop30ByUserIdOrderByIdDesc(Long userId);
    List<Notification> findByUserIdAndSeenFalse(Long userId);
}
