package com.fixit;

import jakarta.persistence.*;

@Entity @Table(name = "favourites")
public class Favourite {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long customerId, providerId;
}
