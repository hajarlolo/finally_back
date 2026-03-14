package com.geston_abonnement.backend.scheduler;

import com.geston_abonnement.backend.model.entity.Subscription;
import com.geston_abonnement.backend.model.enums.SubscriptionStatus;
import com.geston_abonnement.backend.repository.SubscriptionRepository;
import com.geston_abonnement.backend.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

// @Component
@RequiredArgsConstructor
@Slf4j
public class SubscriptionScheduler {

    private final SubscriptionRepository subscriptionRepository;
    private final AuditService auditService;

    /**
     * Runs every day at midnight to check for expired subscriptions.
     * Cron format: "0 0 0 * * *"
     */
    @Scheduled(cron = "0 0 0 * * *")
    @Transactional
    public void checkExpiredSubscriptions() {
        log.info("Starting expiration check for subscriptions...");
        
        LocalDate today = LocalDate.now();
        List<SubscriptionStatus> activeStatuses = Arrays.asList(SubscriptionStatus.ACTIVE);
        
        List<Subscription> expiredSubscriptions = subscriptionRepository.findAllByStatusInAndEndDateBefore(activeStatuses, today);
        
        if (expiredSubscriptions.isEmpty()) {
            log.info("No subscriptions found to expire.");
            return;
        }

        for (Subscription sub : expiredSubscriptions) {
            log.info("Expiring subscription ID: {} for Client: {}", sub.getId(), sub.getClient().getNom());
            
            SubscriptionStatus oldStatus = sub.getStatus();
            sub.setStatus(SubscriptionStatus.EXPIRED);
            subscriptionRepository.save(sub);
            
            Subscription oldSubscription = new Subscription();
            oldSubscription.setStatus(oldStatus);

            auditService.logUpdate(
                "abonnement", 
                sub.getId(), 
                "Abonnement " + sub.getClient().getNom(),
                oldSubscription,
                sub,
                "Expiration automatique (date de fin atteinte)"
            );
        }
        
        log.info("Successfully expired {} subscriptions.", expiredSubscriptions.size());
    }

    /**
     * Optional: Run once at startup to catch up if the server was down.
     */
    @Scheduled(initialDelay = 5000, fixedDelay = Long.MAX_VALUE)
    public void runAtStartup() {
        checkExpiredSubscriptions();
    }
}
