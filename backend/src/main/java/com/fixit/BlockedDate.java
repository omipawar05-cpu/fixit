package com.fixit;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity @Table(name = "provider_blocked_dates")
public class BlockedDate {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long providerId;
    public LocalDate blockedOn;
}
