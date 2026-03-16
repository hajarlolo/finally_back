package com.geston_abonnement.backend.repository;

import com.geston_abonnement.backend.model.entity.Subscription;
import com.geston_abonnement.backend.model.entity.Client;
import com.geston_abonnement.backend.model.enums.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.time.LocalDate;
@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {
    List<Subscription> findByClientOrderByCreatedAtDesc(@org.springframework.data.repository.query.Param("client") Client client);
    Optional<Subscription> findByClientAndStatus(@org.springframework.data.repository.query.Param("client") Client client, @org.springframework.data.repository.query.Param("status") SubscriptionStatus status);
    Optional<Subscription> findFirstByClientAndStatusOrderByEndDateDesc(@org.springframework.data.repository.query.Param("client") Client client, @org.springframework.data.repository.query.Param("status") SubscriptionStatus status);
    boolean existsByOffers_Plan_Id(@org.springframework.data.repository.query.Param("planId") Long planId);
    List<Subscription> findAllByStatusInAndEndDateBefore(@org.springframework.data.repository.query.Param("statuses") java.util.Collection<SubscriptionStatus> statuses, @org.springframework.data.repository.query.Param("date") java.time.LocalDate date);
    long countByStatus(@org.springframework.data.repository.query.Param("status") SubscriptionStatus status);
}
