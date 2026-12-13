package com.airline.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.airline.entity.AuthUser;

public interface AuthUserRepository extends JpaRepository<AuthUser, Long> {
    long countByPassenger_PassengerId(Long passengerId);
    Optional<AuthUser> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
}
