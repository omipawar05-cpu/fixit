package com.fixit;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name = "notifications")
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long userId;
    public String message;
    public boolean seen;
    public LocalDateTime createdAt = LocalDateTime.now();
}
