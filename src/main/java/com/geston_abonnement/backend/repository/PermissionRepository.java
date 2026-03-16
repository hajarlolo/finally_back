package com.geston_abonnement.backend.repository;

import com.geston_abonnement.backend.model.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PermissionRepository extends JpaRepository<Permission, Long> {
    Optional<Permission> findByName(@org.springframework.data.repository.query.Param("name") String name);
}
