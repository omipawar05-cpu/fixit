package com.fixit;

import jakarta.persistence.*;

@Entity @Table(name = "users")
public class User {
    public enum Role { CUSTOMER, PROVIDER, ADMIN }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String name, email, phone, passwordHash, address;
    @Enumerated(EnumType.STRING)
    public Role role;
}
