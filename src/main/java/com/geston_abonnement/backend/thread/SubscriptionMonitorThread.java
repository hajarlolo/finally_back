package com.geston_abonnement.backend.thread;

import com.geston_abonnement.backend.service.EmailService;
import com.geston_abonnement.backend.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.LocalDateTime;

/**
 * Background thread that monitors subscriptions and exports data periodically.
 * Runs every 5 minutes (actually 10s for testing) to:
 * 1. Export all subscriptions to JSON file
 * 2. Check for subscriptions expiring in 5 days and log warnings
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SubscriptionMonitorThread implements Runnable {
    
    private final SubscriptionService subscriptionService;
    private final EmailService emailService;
    
   private static final long SLEEP_INTERVAL_MS = 10000; // 5 minutes
    
    @Override
    public void run() {
        log.info("Subscription Monitor Thread started (Twice daily: 9:00 AM and 3:00 PM)");
        
        while (true) {
            try {
                LocalDateTime now = LocalDateTime.now();
                
                // Possible run times today
                LocalDateTime run9AM = now.withHour(9).withMinute(0).withSecond(0).withNano(0);
                LocalDateTime run3PM = now.withHour(13).withMinute(51).withSecond(0).withNano(0);
                
                LocalDateTime nextRun;
                
                if (now.isBefore(run9AM)) {
                    nextRun = run9AM;
                } else if (now.isBefore(run3PM)) {
                    nextRun = run3PM;
                } else {
                    // Next run is 9 AM tomorrow
                    nextRun = run9AM.plusDays(1);
                }
                
                long delay = java.time.Duration.between(now, nextRun).toMillis();
                log.info("Thread sleeping for {} ms until next run at {}", delay, nextRun);
                
                Thread.sleep(delay);
                
                log.info("Scheduled time reached ({})! Executing monitoring tasks...", nextRun.toLocalTime());
                
                // 1. Send notifications for each expiring offer directly to tech APIs
                subscriptionService.checkExpiringOffers();
                
                // 2. Export expiring subscriptions summary to JSON (for audit/backup)
                File expiringJsonFile = subscriptionService.exportExpiringSubscriptionsToJson(5);
                
                log.info("Daily monitoring task completed successfully");
                
            } catch (InterruptedException e) {
                log.error("Subscription Monitor Thread interrupted", e);
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("Error in Subscription Monitor Thread, retrying in 1 hour...", e);
                try {
                    Thread.sleep(3600000); // 1 hour
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        
        log.warn("Subscription Monitor Thread stopped");
    }
}
