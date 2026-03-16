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
    
    @org.springframework.beans.factory.annotation.Value("${monitor.schedule.time1:09:00}")
    private String scheduleTime1;

    @org.springframework.beans.factory.annotation.Value("${monitor.schedule.time2:15:00}")
    private String scheduleTime2;
    
    @Override
    public void run() {
        log.info("Subscription Monitor Thread started (Scheduled for: {} and {})", scheduleTime1, scheduleTime2);
        
        // --- FIRST RUN ON STARTUP ---
        try {
            log.info("Initial run: Executing monitoring tasks on startup...");
            subscriptionService.checkExpiringOffers();
            subscriptionService.exportExpiringSubscriptionsToJson(5);
            log.info("Initial run completed successfully.");
        } catch (Exception e) {
            log.error("Error during initial run: {}", e.getMessage());
        }
        // ----------------------------

        while (true) {
            try {
                LocalDateTime now = LocalDateTime.now();
                java.time.LocalTime time1 = java.time.LocalTime.parse(scheduleTime1);
                java.time.LocalTime time2 = java.time.LocalTime.parse(scheduleTime2);

                // Possible run times today
                LocalDateTime run1 = now.with(time1).withSecond(0).withNano(0);
                LocalDateTime run2 = now.with(time2).withSecond(0).withNano(0);
                
                LocalDateTime nextRun;
                
                if (now.isBefore(run1)) {
                    nextRun = run1;
                } else if (now.isBefore(run2)) {
                    nextRun = run2;
                } else {
                    // Next run is time1 tomorrow
                    nextRun = run1.plusDays(1);
                }
                
                long delay = java.time.Duration.between(now, nextRun).toMillis();
                log.info("Thread sleeping for {} ms until next scheduled run at {}", delay, nextRun);
                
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
