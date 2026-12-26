package com.fixit;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity @Table(name = "services")
public class ServiceItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @ManyToOne @JoinColumn(name = "provider_id")
    public ProviderProfile provider;
    public String name;
    public BigDecimal basePrice;
    public int durationMinutes = 60;
    public boolean active = true;
}
