package com.geston_abonnement.backend.repository;

import com.geston_abonnement.backend.model.entity.SubscriptionPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, Long> {
    List<SubscriptionPlan> findByActiveTrue();
    boolean existsByTechnology_Id(Long techId);
    long countByActiveTrue();
}




