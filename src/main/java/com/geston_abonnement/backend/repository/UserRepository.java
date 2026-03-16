package com.geston_abonnement.backend.repository;

import com.geston_abonnement.backend.model.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(@org.springframework.data.repository.query.Param("email") String email);
    Boolean existsByEmail(@org.springframework.data.repository.query.Param("email") String email);
    long countByRole(@org.springframework.data.repository.query.Param("role") com.geston_abonnement.backend.model.entity.Role role);
}




