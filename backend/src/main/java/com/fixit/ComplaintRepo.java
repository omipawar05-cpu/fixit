package com.fixit;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintRepo extends JpaRepository<Complaint, Long> {
    List<Complaint> findByUserIdOrderByIdDesc(Long userId);
    List<Complaint> findAllByOrderByIdDesc();
}
