package com.geston_abonnement.backend.service;

import com.geston_abonnement.backend.model.dto.SubscriptionDTO;
import com.geston_abonnement.backend.model.dto.SubscriptionPlanDTO;
import com.geston_abonnement.backend.model.dto.SubscriptionExportDTO;
import com.geston_abonnement.backend.model.dto.SubscriptionNotificationDTO;
import com.geston_abonnement.backend.model.entity.Client;
import com.geston_abonnement.backend.model.entity.Subscription;
import com.geston_abonnement.backend.model.entity.SubscriptionOffer;
import com.geston_abonnement.backend.model.entity.SubscriptionPlan;
import com.geston_abonnement.backend.model.enums.SubscriptionStatus;
import com.geston_abonnement.backend.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class SubscriptionServiceImpl implements SubscriptionService {
    private final SubscriptionPlanRepository planRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionOfferRepository offerRepository;
    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final TechnologyRepository technologyRepository;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;
    private final TechnologyNotificationService technologyNotificationService;

    @Value("${external.notification.url}")
    private String defaultNotificationUrl;

    @Override
    public void checkExpiringSubscriptions() {
        // Keep existing logic if needed, or deprecate in favor of checkExpiringOffers
    }

    @Override
    public void checkExpiringOffers() {
        LocalDate fiveDaysFromNow = LocalDate.now().plusDays(5);
        List<SubscriptionOffer> expiringOffers = offerRepository.findAllByBenefitEndDateLessThanEqualAndNotificationSentFalse(fiveDaysFromNow);

        for (SubscriptionOffer offer : expiringOffers) {
            Subscription sub = offer.getSubscription();
            
            // Send notification to the technology linked to the plan
            com.geston_abonnement.backend.model.entity.Technology tech = offer.getPlan().getTechnology();
            if (tech != null) {
                SubscriptionNotificationDTO dto = mapToNotificationDTO(offer, tech);
                String targetUrl = (tech.getApiUrl() != null && !tech.getApiUrl().trim().isEmpty()) 
                                    ? tech.getApiUrl() : defaultNotificationUrl;
                
                try {
                    sendToExternalApi(dto, targetUrl);
                    log.info("📡 Notification sent to tech [{}] at {} for offer {}", tech.getNom(), targetUrl, offer.getId());
                    
                    // NEW: Only mark as sent if we actually sent it to a valid target
                    offer.setNotificationSent(true);
                    offerRepository.save(offer);
                } catch (Exception e) {
                    log.error("❌ Failed to send notification to tech [{}]: {}", tech.getNom(), e.getMessage());
                }
            } else {
                log.warn("⚠️ Offer {} has no technology associated, skipping notification.", offer.getId());
                // We DON'T set notificationSent to true here so it can be picked up if a tech is added later
            }
        }
    }

    private SubscriptionNotificationDTO mapToNotificationDTO(SubscriptionOffer offer, com.geston_abonnement.backend.model.entity.Technology tech) {
        long days = java.time.temporal.ChronoUnit.DAYS
                .between(LocalDate.now(), offer.getBenefitEndDate());

        return new SubscriptionNotificationDTO(
                offer.getSubscription().getId(),
                offer.getId(),
                offer.getSubscription().getClient().getNom(),
                offer.getSubscription().getClient().getEmail(),
                tech.getNom(),
                offer.getBenefitEndDate(),
                days,
                offer.getPriceAtPurchase()
        );
    }

    private void sendToExternalApi(SubscriptionNotificationDTO dto, String url) {
        if (url == null || url.isEmpty()) {
            log.warn("⚠️ No API URL defined for notification");
            return;
        }

        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);

        org.springframework.http.HttpEntity<SubscriptionNotificationDTO> request =
                new org.springframework.http.HttpEntity<>(dto, headers);

        restTemplate.postForEntity(url, request, String.class);
    }


    @Override
    public List<SubscriptionPlanDTO> getAllPlans() {
        // Admin UI Rule: Show all, but frontend might filter.
        // Or if this is for sales, we should strictly filter.
        // Assuming this is for Admin management, we return all. 
        // For sales list, a method like getAvailablePlans() would be better, but we'll stick to interface.
        return planRepository.findAll().stream()
                .map(SubscriptionPlanDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    public SubscriptionPlanDTO getPlanById(Long id) {
        SubscriptionPlan plan = planRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Plan not found"));
        return SubscriptionPlanDTO.from(plan);
    }

    @Override
    public SubscriptionDTO subscribe(String userEmail, List<Long> planIds) {
        Client client = clientRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("Client not found with email: " + userEmail));
        
        List<SubscriptionPlan> plans = planRepository.findAllById(planIds);
        if (plans.isEmpty()) {
            throw new RuntimeException("No plans found");
        }

        LocalDate now = LocalDate.now();

        // 1. Validate Commercial Dates
        for (SubscriptionPlan plan : plans) {
            validatePlanAvailability(plan, now);
        }

        Subscription subscription = new Subscription();
        subscription.setClient(client);
        subscription.setStartDate(now);
        subscription.setStatus(SubscriptionStatus.ACTIVE);

        // 2. Create SubscriptionOffers (Snapshots) and Calculate Max End Date
        BigDecimal totalPrice = BigDecimal.ZERO;
        Set<SubscriptionOffer> offers = new HashSet<>();
        
        // Rule: The subscription end date is the MAX(benefit_end_date) of all selected offers
        // Typically all offers start at the same time (now)
        LocalDate maxEndDate = now;

        for (SubscriptionPlan plan : plans) {
            SubscriptionOffer offer = new SubscriptionOffer();
            offer.setSubscription(subscription);
            offer.setPlan(plan);
            offer.setPriceAtPurchase(plan.getPrice());
            offer.setPlanDurationAtPurchase(plan.getDuration());
            offer.setNbUserAtPurchase(plan.getNbuser());
            
            offer.setBenefitStartDate(now);
            LocalDate benefitEnd = calculateBenefitEndDate(now, plan.getDuration(), plan.getType());
            offer.setBenefitEndDate(benefitEnd);
            
            offers.add(offer);
            totalPrice = totalPrice.add(plan.getPrice());
            
            if (benefitEnd.isAfter(maxEndDate)) {
                maxEndDate = benefitEnd;
            }
        }
        
        subscription.setOffers(offers);
        subscription.setPrice(totalPrice);
        subscription.setEndDate(maxEndDate);

        subscription = subscriptionRepository.save(subscription);
        auditService.logInsert("abonnement", subscription.getId(), "Abonnement " + client.getNom(), subscription, "Souscription à plusieurs plans");
        return SubscriptionDTO.from(subscription);
    }

    private void validatePlanAvailability(SubscriptionPlan plan, LocalDate date) {
        if (plan.getCommercialStartDate() != null && date.isBefore(plan.getCommercialStartDate())) {
            throw new RuntimeException("L'offre " + plan.getName() + " n'est pas encore disponible.");
        }
        if (plan.getCommercialEndDate() != null && date.isAfter(plan.getCommercialEndDate())) {
            throw new RuntimeException("L'offre " + plan.getName() + " a expiré commercialement.");
        }
        if (!plan.getActive()) {
            throw new RuntimeException("L'offre " + plan.getName() + " est désactivée.");
        }
    }

    @Override
    public SubscriptionDTO getCurrentSubscription(String userEmail) {
        Client client = clientRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("Client not found"));
        Subscription subscription = subscriptionRepository
                .findFirstByClientAndStatusOrderByEndDateDesc(client, SubscriptionStatus.ACTIVE)
                .orElseThrow(() -> new RuntimeException("No active subscription found"));
        return SubscriptionDTO.from(subscription);
    }

    @Override
    public List<SubscriptionDTO> getSubscriptionHistory(String userEmail) {
        Client client = clientRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("Client not found"));
        return subscriptionRepository.findByClientOrderByCreatedAtDesc(client).stream()
                .map(SubscriptionDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    public SubscriptionDTO renewSubscription(String userEmail, Long subscriptionId) {
        Client client = clientRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("Client not found"));
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new RuntimeException("Subscription not found"));

        if (!subscription.getClient().getId().equals(client.getId())) {
            throw new RuntimeException("Unauthorized");
        }
        
        // Renewal logic: Create a NEW subscription based on the old one's plans? 
        // Or extend the current one? A renewal usually implies a new billing cycle.
        // Given the prompt "Existing subscriptions must NEVER be affected by plan expiration",
        // if we are extending the same subscription, we might just extend the offers using their original snapshots.
        // BUT, usually a renewal is a "new purchase" of the same plan.
        // Let's assume renewal extends the existing offers by their original duration.
        
        Subscription oldSubscriptionSnapshot = new Subscription(); // Shallow copy for audit (simplified)
        oldSubscriptionSnapshot.setEndDate(subscription.getEndDate());
        oldSubscriptionSnapshot.setStatus(subscription.getStatus());

        LocalDate renewalStartDate = subscription.getEndDate().plusDays(1);
        LocalDate newMaxEndDate = renewalStartDate;

        for (SubscriptionOffer offer : subscription.getOffers()) {
            // Extend the offer
             int duration = offer.getPlanDurationAtPurchase(); // Use snapshot duration
             // For renewal, we use the CURRENT plan type if possible, or assume original logic.
             // Since we didn't snapshot the type, we'll use the plan's current type.
             LocalDate benefitEnd = calculateBenefitEndDate(renewalStartDate, duration, offer.getPlan().getType());
             
             // We could create NEW offers for the new period or update existing ones. 
             // Updating existing ones keeps history clean in one object but loses the "previous period" record.
             // Ideally we create a new Subscription for the next period.
             // But the signature returns SubscriptionDTO and takes ID, implying modification or replacement.
             // Let's UPDATE the existing subscription dates for simplicity as per previous logic, 
             // but strictly calculating from snapshot values.
             
             offer.setBenefitEndDate(benefitEnd); // Extending benefit
             
             if (benefitEnd.isAfter(newMaxEndDate)) {
                 newMaxEndDate = benefitEnd;
             }
        }

        subscription.setStartDate(renewalStartDate); // This moves the whole window? 
        // Actually, usually renewal is: Old sub ends, New sub starts.
        // But if we reuse the ID, we are mutating. Let's mutate correctly.
        
        subscription.setEndDate(newMaxEndDate);
        subscription.setStatus(SubscriptionStatus.ACTIVE);

        subscription = subscriptionRepository.save(subscription);
        auditService.logUpdate("abonnement", subscription.getId(), "Abonnement " + client.getNom(), oldSubscriptionSnapshot, subscription, "Renouvellement de l'abonnement");
        return SubscriptionDTO.from(subscription);
    }

    @Override
    public SubscriptionDTO cancelSubscription(String userEmail, Long subscriptionId) {
        Client client = clientRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("Client not found"));
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new RuntimeException("Subscription not found"));

        if (!subscription.getClient().getId().equals(client.getId())) {
            throw new RuntimeException("Unauthorized");
        }

        Subscription oldSubscription = new Subscription(); // snapshot for audit
        oldSubscription.setStatus(subscription.getStatus());

        subscription.setStatus(SubscriptionStatus.CANCELLED);

        subscription = subscriptionRepository.save(subscription);
        auditService.logUpdate("abonnement", subscription.getId(), "Abonnement " + client.getNom(), oldSubscription, subscription, "Annulation de l'abonnement");
        return SubscriptionDTO.from(subscription);
    }

    @Override
    public List<SubscriptionDTO> getAllSubscriptions() {
        return subscriptionRepository.findAll().stream()
                .map(SubscriptionDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    public SubscriptionDTO getSubscriptionById(Long id) {
        Subscription subscription = subscriptionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Subscription not found"));
        return SubscriptionDTO.from(subscription);
    }

    @Override
    public SubscriptionDTO updateSubscription(Long id, SubscriptionDTO dto) {
        Subscription subscription = subscriptionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Subscription not found"));
                
        // NOTE: This admin update is dangerous with the new model. 
        // If they change plans, we need to rebuild offers.
        
        Subscription oldSubscription = new Subscription(); // Audit placeholder
        oldSubscription.setStatus(subscription.getStatus());

        if (dto.getStartDate() != null) subscription.setStartDate(dto.getStartDate());
        // End date should generally be calculated, but if admin overrides, we allow it logic-wise?
        // The prompt says "Calculated as MAX(offer.benefit_end_date)".
        // So we should NOT manually set endDate unless we update offers.
        
        if (dto.getStatus() != null) {
            subscription.setStatus(SubscriptionStatus.valueOf(dto.getStatus()));
        }

        // Handling Plan Changes
        if (dto.getPlans() != null) {
            // Remove existing offers
            subscription.getOffers().clear();
            
            // Add new offers
            List<Long> planIds = dto.getPlans().stream().map(SubscriptionPlanDTO::getId).collect(Collectors.toList());
            List<SubscriptionPlan> plans = planRepository.findAllById(planIds);
            
            BigDecimal totalPrice = BigDecimal.ZERO;
            LocalDate maxEndDate = subscription.getStartDate();
            
            for (SubscriptionPlan plan : plans) {
                SubscriptionOffer offer = new SubscriptionOffer();
                offer.setSubscription(subscription);
                offer.setPlan(plan);
                offer.setPriceAtPurchase(plan.getPrice());
                offer.setPlanDurationAtPurchase(plan.getDuration());
                offer.setNbUserAtPurchase(plan.getNbuser());
                
                offer.setBenefitStartDate(subscription.getStartDate());
                LocalDate benefitEnd = calculateBenefitEndDate(subscription.getStartDate(), plan.getDuration(), plan.getType());
                offer.setBenefitEndDate(benefitEnd);
                
                subscription.getOffers().add(offer);
                totalPrice = totalPrice.add(plan.getPrice());
                
                if (benefitEnd.isAfter(maxEndDate)) {
                    maxEndDate = benefitEnd;
                }
            }
            subscription.setPrice(totalPrice);
            subscription.setEndDate(maxEndDate);
        }

        // Auto-expire check
        if (subscription.getEndDate().isBefore(LocalDate.now()) && subscription.getStatus() == SubscriptionStatus.ACTIVE) {
            subscription.setStatus(SubscriptionStatus.EXPIRED);
        }

        subscription = subscriptionRepository.save(subscription);
        auditService.logUpdate("abonnement", subscription.getId(), "Abonnement " + subscription.getClient().getNom(), oldSubscription, subscription, "Modification admin de l'abonnement");
        return SubscriptionDTO.from(subscription);
    }

    @Override
    public void deleteSubscription(Long id) {
        Subscription subscription = subscriptionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Subscription not found"));
        
        auditService.logDelete("abonnement", id, "Abonnement " + subscription.getClient().getNom(), subscription, "Suppression de l'abonnement");
        
        subscriptionRepository.deleteById(id);
    }

    @Override
    public SubscriptionPlanDTO createPlan(SubscriptionPlanDTO planDTO) {
        SubscriptionPlan plan = new SubscriptionPlan();
        updatePlanEntity(plan, planDTO);
        plan = planRepository.save(plan);
        
        auditService.logInsert("offre", plan.getId(), plan.getName(), plan, "Création d'un nouveau plan d'abonnement");
        return SubscriptionPlanDTO.from(plan);
    }

    @Override
    public SubscriptionPlanDTO updatePlan(Long id, SubscriptionPlanDTO planDTO) {
        SubscriptionPlan plan = planRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Plan not found"));
        
        SubscriptionPlan oldState = new SubscriptionPlan();
        copyPlanState(plan, oldState);

        updatePlanEntity(plan, planDTO);
        plan = planRepository.save(plan);
        
        auditService.logUpdate("offre", plan.getId(), plan.getName(), oldState, plan, "Mise à jour du plan d'abonnement");
        
        return SubscriptionPlanDTO.from(plan);
    }

    @Override
    public SubscriptionPlanDTO updatePlanStatus(Long id, boolean active) {
        SubscriptionPlan plan = planRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Plan not found"));

        SubscriptionPlan oldState = new SubscriptionPlan();
        copyPlanState(plan, oldState);

        plan.setActive(active);
        plan = planRepository.save(plan);

        auditService.logUpdate("offre", id, plan.getName(), oldState, plan, 
                "Changement manuel du statut de l'offre (Toggle)");

        return SubscriptionPlanDTO.from(plan);
    }

    @Override
    public String deletePlan(Long id) {
        SubscriptionPlan plan = planRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Offre non trouvée"));
        LocalDate today = LocalDate.now();
        boolean inUse = offerRepository.isPlanInUse(id, today);
        
        if (inUse) {
            SubscriptionPlan oldState = new SubscriptionPlan();
            copyPlanState(plan, oldState);
            plan.setActive(false);
            planRepository.save(plan);
            auditService.logUpdate("offre", id, plan.getName(), oldState, plan, "Archivage de l'offre car liée à des abonnements");
            return "ARCHIVED_LINKED";
        } else {
            // Delete all associated SubscriptionOffer records first
            offerRepository.deleteOffersByPlanIds(List.of(id));
            
            auditService.logDelete("offre", id, plan.getName(), plan, "Suppression physique de l'offre (non utilisée)");
            planRepository.delete(plan);
            return "DELETED";
        }
    }

    private void copyPlanState(SubscriptionPlan source, SubscriptionPlan target) {
        target.setId(source.getId());
        target.setName(source.getName());
        target.setDescription(source.getDescription());
        target.setPrice(source.getPrice());
        target.setDuration(source.getDuration());
        target.setActive(source.getActive());
        target.setCommercialStartDate(source.getCommercialStartDate());
        target.setCommercialEndDate(source.getCommercialEndDate());
        target.setNbuser(source.getNbuser());
        target.setType(source.getType());
        target.setTechnology(source.getTechnology());
    }

    private void updatePlanEntity(SubscriptionPlan plan, SubscriptionPlanDTO dto) {
        plan.setName(dto.getName());
        plan.setDescription(dto.getDescription());
        plan.setPrice(dto.getPrice());
        plan.setDuration(dto.getDuration());
        plan.setActive(dto.getActive() != null ? dto.getActive() : true);
        plan.setCommercialStartDate(dto.getCommercialStartDate());
        plan.setCommercialEndDate(dto.getCommercialEndDate());
        plan.setNbuser(dto.getNbuser());
        if (dto.getType() != null) {
            plan.setType(com.geston_abonnement.backend.model.enums.SubscriptionType.valueOf(dto.getType()));
        }
        
        if (dto.getTechnology() != null && dto.getTechnology().getId() != null) {
            com.geston_abonnement.backend.model.entity.Technology tech = technologyRepository.findById(dto.getTechnology().getId())
                .orElseThrow(() -> new RuntimeException("Technology not found: " + dto.getTechnology().getId()));
            plan.setTechnology(tech);
        }
    }

    @Override
    public SubscriptionDTO createSubscription(SubscriptionDTO dto) {
        if (dto.getClientId() == null) {
            throw new RuntimeException("Client ID is required");
        }
        
        Client client = clientRepository.findById(dto.getClientId())
                .orElseThrow(() -> new RuntimeException("Client not found with ID: " + dto.getClientId()));

        if (dto.getPlans() == null || dto.getPlans().isEmpty()) {
            throw new RuntimeException("At least one plan is required");
        }

        List<Long> planIds = dto.getPlans().stream().map(SubscriptionPlanDTO::getId).collect(Collectors.toList());
        List<SubscriptionPlan> plans = planRepository.findAllById(planIds);

        if (plans.isEmpty()) {
            throw new RuntimeException("No valid plans found for provided IDs");
        }
        
        LocalDate now = dto.getStartDate() != null ? dto.getStartDate() : LocalDate.now();

        // Validate plan availability (even for admin creation, enforce logic unless strictly override needed? Prompt implies logic is universal)
        for (SubscriptionPlan plan : plans) {
            validatePlanAvailability(plan, now);
        }

        Subscription subscription = new Subscription();
        subscription.setClient(client);
        subscription.setStartDate(now);
        subscription.setStatus(dto.getStatus() != null ? SubscriptionStatus.valueOf(dto.getStatus()) : SubscriptionStatus.ACTIVE);

        Set<SubscriptionOffer> offers = new HashSet<>();
        BigDecimal totalPrice = BigDecimal.ZERO;
        LocalDate maxEndDate = now;

        for (SubscriptionPlan plan : plans) {
            SubscriptionOffer offer = new SubscriptionOffer();
            offer.setSubscription(subscription);
            offer.setPlan(plan);
            offer.setPriceAtPurchase(plan.getPrice());
            offer.setPlanDurationAtPurchase(plan.getDuration());
            offer.setNbUserAtPurchase(plan.getNbuser());
            
            offer.setBenefitStartDate(now);
            LocalDate benefitEnd = calculateBenefitEndDate(now, plan.getDuration(), plan.getType());
            offer.setBenefitEndDate(benefitEnd);
            
            offers.add(offer);
            totalPrice = totalPrice.add(plan.getPrice());
            
            if (benefitEnd.isAfter(maxEndDate)) {
                maxEndDate = benefitEnd;
            }
        }
        
        subscription.setOffers(offers);
        subscription.setPrice(totalPrice);
        subscription.setEndDate(maxEndDate);
        
        // Auto-expire check
        if (subscription.getEndDate().isBefore(LocalDate.now()) && subscription.getStatus() == SubscriptionStatus.ACTIVE) {
            subscription.setStatus(SubscriptionStatus.EXPIRED);
        }

        Subscription saved = subscriptionRepository.save(subscription);
        auditService.logInsert("abonnement", saved.getId(), "Abonnement " + client.getNom(), saved, "Création manuelle d'un abonnement");

        // Envoyer les informations du client aux APIs des technologies de manière asynchrone
        try {
            technologyNotificationService.notifyTechnologies(saved);
        } catch (Exception e) {
            log.error("Error notifying technologies for subscription ID: {}", saved.getId(), e);
            // Ne pas bloquer la création de l'abonnement si l'envoi échoue
        }

        return SubscriptionDTO.from(saved);
    }
    private LocalDate calculateBenefitEndDate(LocalDate start, int duration, com.geston_abonnement.backend.model.enums.SubscriptionType type) {
        if (type == com.geston_abonnement.backend.model.enums.SubscriptionType.Test) {
            return start.plusMonths(duration);
        } else {
            return start.plusYears(duration);
        }
    }
    
    @Override
    public File exportSubscriptionsToJson() {
        try {
            List<Subscription> subscriptions = subscriptionRepository.findAll();
            List<SubscriptionExportDTO> exportData = new ArrayList<>();
            
            for (Subscription subscription : subscriptions) {
                // Calculate days remaining
                long daysRemaining = java.time.temporal.ChronoUnit.DAYS
                        .between(LocalDate.now(), subscription.getEndDate());
                
                // Get plan names from all offers
                String planNames = subscription.getOffers().stream()
                        .map(offer -> offer.getPlan().getName())
                        .collect(Collectors.joining(", "));
                
                SubscriptionExportDTO dto = new SubscriptionExportDTO(
                    subscription.getId(),
                    subscription.getClient().getNom(),
                    subscription.getClient().getEmail(),
                    planNames,
                    subscription.getEndDate(),
                    daysRemaining
                );
                
                exportData.add(dto);
            }
            
            // Write to JSON file
            File jsonFile = new File("subscriptions.json");
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(jsonFile, exportData);
            
            log.info("📄 Exported {} subscriptions to subscriptions.json", exportData.size());
            
            return jsonFile;
            
        } catch (IOException e) {
            log.error("❌ Failed to export subscriptions to JSON", e);
            throw new RuntimeException("Failed to export subscriptions to JSON", e);
        }
    }
    @Override
    public File exportExpiringSubscriptionsToJson(int daysBefore) {
        try {
            LocalDate targetDate = LocalDate.now().plusDays(daysBefore);
            List<SubscriptionOffer> offers = offerRepository.findAllByBenefitEndDateLessThanEqualAndNotificationSentFalse(targetDate);

            List<SubscriptionExportDTO> exportData = new ArrayList<>();
            for (SubscriptionOffer offer : offers) {
                String techName = offer.getPlan().getTechnology() != null ? offer.getPlan().getTechnology().getNom() : "N/A";
                
                exportData.add(new SubscriptionExportDTO(
                    offer.getSubscription().getId(),
                    offer.getSubscription().getClient().getNom(),
                    offer.getSubscription().getClient().getEmail(),
                    "Plan: " + offer.getPlan().getName() + " (Tech: " + techName + ")",
                    offer.getBenefitEndDate(),
                    java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), offer.getBenefitEndDate())
                ));
            }

            File jsonFile = new File("expiring_offers_summary.json");
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(jsonFile, exportData);
            log.info("📄 Exported summary of {} expiring offers to {}", exportData.size(), jsonFile.getName());
            return jsonFile;
        } catch (IOException e) {
            log.error("❌ Failed to export expiring offers summary", e);
            throw new RuntimeException("Export failed", e);
        }
    }

    @Override
    public void sendExpiringSubscriptionsFileToApi(File file) {
        if (!file.exists()) return;
        
        try {
            // Read file content as string (since it's JSON)
            Object content = objectMapper.readValue(file, Object.class);
            
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
            
            org.springframework.http.HttpEntity<Object> request = new org.springframework.http.HttpEntity<>(content, headers);
            
            restTemplate.postForEntity(defaultNotificationUrl, request, String.class);
            log.info("📡 Expiring subscriptions JSON file sent to API: {}", defaultNotificationUrl);
        } catch (Exception e) {
            log.error("❌ Failed to send JSON file to API", e);
        }
    }

    @Override
    public com.geston_abonnement.backend.model.dto.DashboardStatsDTO getDashboardStats() {
        return new com.geston_abonnement.backend.model.dto.DashboardStatsDTO(
                clientRepository.count(),
                planRepository.countByActiveTrue(),
                technologyRepository.count(),
                subscriptionRepository.countByStatus(SubscriptionStatus.ACTIVE)
        );
    }
}
