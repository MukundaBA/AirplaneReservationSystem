package com.airline.repository;

import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.airline.entity.AuthUser;

public interface AuthUserRepository extends JpaRepository<AuthUser, Long> {
    long countByPassenger_PassengerId(Long passengerId);
    Optional<AuthUser> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<AuthUser> findAllByRoleIgnoreCaseOrderByFullNameAsc(String role);
}
