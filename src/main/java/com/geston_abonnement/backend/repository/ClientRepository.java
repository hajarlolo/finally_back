package com.geston_abonnement.backend.repository;

import com.geston_abonnement.backend.model.entity.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {
    Optional<Client> findByEmail(@org.springframework.data.repository.query.Param("email") String email);
    boolean existsByEmail(@org.springframework.data.repository.query.Param("email") String email);
    List<Client> findByStatutTrue();
}
