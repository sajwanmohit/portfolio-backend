package com.mohit.portfolio_backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String username;

    private String password;

    private String role; // ADMIN

    @Column(name = "central_subject")
    private UUID centralSubject;

    @Column(nullable = false)
    private boolean enabled = true;
}