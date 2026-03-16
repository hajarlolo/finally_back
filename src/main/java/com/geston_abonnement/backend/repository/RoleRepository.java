package com.geston_abonnement.backend.repository;

import com.geston_abonnement.backend.model.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(@org.springframework.data.repository.query.Param("name") String name);
}
