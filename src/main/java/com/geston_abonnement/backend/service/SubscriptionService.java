package com.geston_abonnement.backend.service;

import com.geston_abonnement.backend.model.dto.SubscriptionDTO;
import com.geston_abonnement.backend.model.dto.SubscriptionPlanDTO;

import java.io.File;
import java.util.List;

public interface SubscriptionService {
    List<SubscriptionPlanDTO> getAllPlans();
    SubscriptionPlanDTO getPlanById(Long id);
    SubscriptionDTO subscribe(String userEmail, List<Long> planIds);
    SubscriptionDTO getCurrentSubscription(String userEmail);
    List<SubscriptionDTO> getSubscriptionHistory(String userEmail);
    SubscriptionDTO renewSubscription(String userEmail, Long subscriptionId);
    SubscriptionDTO cancelSubscription(String userEmail, Long subscriptionId);
    
    // Admin operations
    List<SubscriptionDTO> getAllSubscriptions();
    SubscriptionDTO getSubscriptionById(Long id);
    SubscriptionDTO updateSubscription(Long id, SubscriptionDTO subscriptionDTO);
    void deleteSubscription(Long id);
    
    // Plans management
    SubscriptionPlanDTO createPlan(SubscriptionPlanDTO planDTO);
    SubscriptionPlanDTO updatePlan(Long id, SubscriptionPlanDTO planDTO);
    SubscriptionPlanDTO updatePlanStatus(Long id, boolean active);
    String deletePlan(Long id);
    
    SubscriptionDTO createSubscription(SubscriptionDTO subscriptionDTO);
    
    // Background monitoring operations
    File exportSubscriptionsToJson();
    File exportExpiringSubscriptionsToJson(int daysBefore);
    void checkExpiringSubscriptions();
    void checkExpiringOffers();
    void sendExpiringSubscriptionsFileToApi(File file);
    com.geston_abonnement.backend.model.dto.DashboardStatsDTO getDashboardStats();
}