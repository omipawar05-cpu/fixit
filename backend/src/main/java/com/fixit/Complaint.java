package com.fixit;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name = "complaints")
public class Complaint {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long bookingId, userId;
    public String message, response;
    public LocalDateTime createdAt = LocalDateTime.now();
}
