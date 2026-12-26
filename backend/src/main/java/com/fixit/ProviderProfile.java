package com.fixit;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name = "provider_profiles")
public class ProviderProfile {
    public enum Trade { ELECTRICIAN, PLUMBER, MECHANIC, TECHNICIAN }
    public enum Status { PENDING, VERIFIED, REJECTED }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @OneToOne @JoinColumn(name = "user_id")
    public User user;
    @Enumerated(EnumType.STRING) public Trade trade;
    @Enumerated(EnumType.STRING) public Status status = Status.PENDING;
    public String area, city;
    public String workDays = "1,2,3,4,5,6,7";
    public java.time.LocalTime startTime = java.time.LocalTime.of(9, 0);
    public java.time.LocalTime endTime = java.time.LocalTime.of(18, 0);
    public Long verifiedBy;
    public LocalDateTime verifiedAt;
}
