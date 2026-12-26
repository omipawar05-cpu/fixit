package com.fixit;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity @Table(name = "reviews")
public class Review {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @OneToOne @JoinColumn(name = "booking_id")
    public Booking booking;
    @JdbcTypeCode(SqlTypes.TINYINT)
    public int stars;
    public String comment, reply;
}
