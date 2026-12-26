package com.fixit;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity @Table(name = "bookings")
public class Booking {
    public enum Status { REQUESTED, ACCEPTED, IN_PROGRESS, COMPLETED, REJECTED, CANCELLED }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @ManyToOne @JoinColumn(name = "customer_id")
    public User customer;
    @ManyToOne @JoinColumn(name = "provider_id")
    public ProviderProfile provider;
    @ManyToOne @JoinColumn(name = "service_id")
    public ServiceItem service;
    public LocalDateTime scheduledAt;
    public String address, problem;
    public BigDecimal quotedPrice;
    public int durationMinutes;
    public String cancelReason;
    @Enumerated(EnumType.STRING)
    public Status status = Status.REQUESTED;
}
