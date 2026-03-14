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
    List<Subscription> findByClientOrderByCreatedAtDesc(Client client);
    Optional<Subscription> findByClientAndStatus(Client client, SubscriptionStatus status);
    Optional<Subscription> findFirstByClientAndStatusOrderByEndDateDesc(Client client, SubscriptionStatus status);
    boolean existsByOffers_Plan_Id(Long planId);
    List<Subscription> findAllByStatusInAndEndDateBefore(java.util.Collection<SubscriptionStatus> statuses, java.time.LocalDate date);
    long countByStatus(SubscriptionStatus status);
}
