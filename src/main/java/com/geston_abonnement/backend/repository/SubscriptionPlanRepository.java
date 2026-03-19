package com.geston_abonnement.backend.repository;

import com.geston_abonnement.backend.model.entity.SubscriptionPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, Long> {
    List<SubscriptionPlan> findByActiveTrue();
    boolean existsByTechnology_Id(@org.springframework.data.repository.query.Param("techId") Long techId);

    long countByActiveTrue();

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM SubscriptionPlan p WHERE p.id IN :ids")
    void deletePlansByIds(@Param("ids") List<Long> ids);
}




