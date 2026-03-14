package com.geston_abonnement.backend.repository;

import com.geston_abonnement.backend.model.entity.Technology;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TechnologyRepository extends JpaRepository<Technology, Long> {
    java.util.List<Technology> findByDisponibleTrue();
}
