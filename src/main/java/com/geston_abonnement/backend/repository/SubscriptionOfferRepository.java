package com.geston_abonnement.backend.repository;

import com.geston_abonnement.backend.model.entity.SubscriptionOffer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface SubscriptionOfferRepository extends JpaRepository<SubscriptionOffer, Long> {
    
    // Find offers expiring within the next 'days' and not yet notified
    List<SubscriptionOffer> findAllByBenefitEndDateLessThanEqualAndNotificationSentFalse(@org.springframework.data.repository.query.Param("date") LocalDate date);

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(so) > 0 FROM SubscriptionOffer so WHERE so.plan.id = :planId AND so.subscription.status = com.geston_abonnement.backend.model.enums.SubscriptionStatus.ACTIVE AND so.benefitEndDate >= :date AND so.subscription.endDate >= :date")
    boolean isPlanInUse(@org.springframework.data.repository.query.Param("planId") Long planId, @org.springframework.data.repository.query.Param("date") java.time.LocalDate date);

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(so) > 0 FROM SubscriptionOffer so WHERE so.plan.technology.id = :techId AND so.benefitEndDate >= :date AND so.subscription.status = com.geston_abonnement.backend.model.enums.SubscriptionStatus.ACTIVE AND so.subscription.endDate >= :date")
    boolean isTechnologyInUse(@org.springframework.data.repository.query.Param("techId") Long techId, @org.springframework.data.repository.query.Param("date") java.time.LocalDate date);

    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT so.plan.id FROM SubscriptionOffer so WHERE so.plan.technology.id = :techId")
    java.util.List<Long> findLinkedPlanIdsByTechnologyId(@org.springframework.data.repository.query.Param("techId") Long techId);

    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT so.plan.id FROM SubscriptionOffer so WHERE so.plan.technology.id = :techId AND so.subscription.status = com.geston_abonnement.backend.model.enums.SubscriptionStatus.ACTIVE AND so.benefitEndDate >= :date AND so.subscription.endDate >= :date")
    java.util.List<Long> findActiveLinkedPlanIdsByTechnologyId(@org.springframework.data.repository.query.Param("techId") Long techId, @org.springframework.data.repository.query.Param("date") java.time.LocalDate date);

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(so) > 0 FROM SubscriptionOffer so WHERE so.plan.id = :planId")
    boolean existsByPlanId(@org.springframework.data.repository.query.Param("planId") Long planId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM SubscriptionOffer so WHERE so.plan.id IN :planIds")
    void deleteOffersByPlanIds(@Param("planIds") List<Long> planIds);
}
