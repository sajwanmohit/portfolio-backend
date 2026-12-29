package com.mohit.portfolio_backend.repository;

import com.mohit.portfolio_backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, Long> {
    List<User> findAllByCentralSubject(UUID centralSubject);
}