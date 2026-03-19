package com.geston_abonnement.backend.controller;

import com.geston_abonnement.backend.model.dto.SubscriptionDTO;
import com.geston_abonnement.backend.model.dto.SubscriptionPlanDTO;
import com.geston_abonnement.backend.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/subscriptions")
@RequiredArgsConstructor
@Tag(name = "Subscription", description = "API de gestion des abonnements")
@SecurityRequirement(name = "bearerAuth")
public class SubscriptionController {
    private final SubscriptionService subscriptionService;

    @GetMapping("/plans")
    @Operation(summary = "Obtenir la liste de tous les plans d'abonnement actifs")
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyAuthority('offer:read','subscription:create')")
    public ResponseEntity<List<SubscriptionPlanDTO>> getAllPlans() {
        return ResponseEntity.ok(subscriptionService.getAllPlans());
    }

    @GetMapping("/plans/{id}")
    @Operation(summary = "Obtenir les détails d'un plan d'abonnement")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('offer:read')")
    public ResponseEntity<SubscriptionPlanDTO> getPlanById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(subscriptionService.getPlanById(id));
    }

    // ... (Keep user specific methods separate or use generic authenticated check if no specific perm needed, usually validuser)
    
    @GetMapping("/current")
    @Operation(summary = "Obtenir l'abonnement actuel de l'utilisateur")
    @org.springframework.security.access.prepost.PreAuthorize("isAuthenticated()")
    public ResponseEntity<SubscriptionDTO> getCurrentSubscription(Authentication authentication) {
        String email = authentication.getName();
        return ResponseEntity.ok(subscriptionService.getCurrentSubscription(email));
    }

    @GetMapping("/history")
    @Operation(summary = "Obtenir l'historique des abonnements de l'utilisateur")
    @org.springframework.security.access.prepost.PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<SubscriptionDTO>> getSubscriptionHistory(Authentication authentication) {
        String email = authentication.getName();
        return ResponseEntity.ok(subscriptionService.getSubscriptionHistory(email));
    }

    @PostMapping("/subscribe")
    @Operation(summary = "Souscrire à un plan d'abonnement")
    @org.springframework.security.access.prepost.PreAuthorize("isAuthenticated()")
    public ResponseEntity<SubscriptionDTO> subscribe(
            Authentication authentication,
            @RequestBody Map<String, Object> request) {
        String email = authentication.getName();
        @SuppressWarnings("unchecked")
        List<Object> planIdsRaw = (List<Object>) request.get("planIds");
        List<Long> planIds = planIdsRaw.stream()
            .map(id -> Long.valueOf(id.toString()))
            .collect(java.util.stream.Collectors.toList());
        return ResponseEntity.ok(subscriptionService.subscribe(email, planIds));
    }

    @PutMapping("/{id}/renew")
    @Operation(summary = "Renouveler un abonnement")
    @org.springframework.security.access.prepost.PreAuthorize("isAuthenticated()")
    public ResponseEntity<SubscriptionDTO> renewSubscription(
            Authentication authentication,
            @PathVariable("id") Long id) {
        String email = authentication.getName();
        return ResponseEntity.ok(subscriptionService.renewSubscription(email, id));
    }

    @PutMapping("/{id}/cancel")
    @Operation(summary = "Annuler un abonnement")
    @org.springframework.security.access.prepost.PreAuthorize("isAuthenticated()")
    public ResponseEntity<SubscriptionDTO> cancelSubscription(
            Authentication authentication,
            @PathVariable("id") Long id) {
        String email = authentication.getName();
        return ResponseEntity.ok(subscriptionService.cancelSubscription(email, id));
    }

    // CRUD Général (Admin/Manager Subscriptions)
    @GetMapping
    @Operation(summary = "Liste de tous les abonnements (Admin)")
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyAuthority('subscription:read','subscription:create')")
    public ResponseEntity<List<SubscriptionDTO>> getAllSubscriptions() {
        return ResponseEntity.ok(subscriptionService.getAllSubscriptions());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtenir un abonnement par ID")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('subscription:read')")
    public ResponseEntity<SubscriptionDTO> getSubscriptionById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(subscriptionService.getSubscriptionById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un abonnement")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('subscription:edit')")
    public ResponseEntity<SubscriptionDTO> updateSubscription(
            @PathVariable("id") Long id,
            @RequestBody SubscriptionDTO subscriptionDTO) {
        return ResponseEntity.ok(subscriptionService.updateSubscription(id, subscriptionDTO));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un abonnement")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('subscription:delete')")
    public ResponseEntity<Void> deleteSubscription(@PathVariable("id") Long id) {
        subscriptionService.deleteSubscription(id);
        return ResponseEntity.noContent().build();
    }

    // CRUD Plans (Offres)
    @PostMapping("/plans")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('offer:create')")
    @Operation(summary = "Créer un nouveau plan d'abonnement (Admin)")
    public ResponseEntity<SubscriptionPlanDTO> createPlan(@RequestBody SubscriptionPlanDTO planDTO) {
        return ResponseEntity.ok(subscriptionService.createPlan(planDTO));
    }

    @PutMapping("/plans/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('offer:edit')")
    @Operation(summary = "Modifier un plan d'abonnement (Admin)")
    public ResponseEntity<SubscriptionPlanDTO> updatePlan(
            @PathVariable("id") Long id,
            @RequestBody SubscriptionPlanDTO planDTO) {
        return ResponseEntity.ok(subscriptionService.updatePlan(id, planDTO));
    }

    @PatchMapping("/plans/{id}/status")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('offer:edit')")
    @Operation(summary = "Basculer le statut d'un plan d'abonnement")
    public ResponseEntity<SubscriptionPlanDTO> togglePlanStatus(@PathVariable("id") Long id, @RequestParam("active") boolean active) {
        return ResponseEntity.ok(subscriptionService.updatePlanStatus(id, active));
    }

    @DeleteMapping("/plans/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('offer:delete')")
    @Operation(summary = "Supprimer un plan d'abonnement (Admin)")
    public ResponseEntity<Map<String, String>> deletePlan(@PathVariable("id") Long id) {
        String status = subscriptionService.deletePlan(id);
        return ResponseEntity.ok(Map.of("status", status));
    }

    @PostMapping
    @Operation(summary = "Créer un nouvel abonnement simple (Admin)")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('subscription:create')")
    public ResponseEntity<SubscriptionDTO> createSubscription(
            @RequestBody SubscriptionDTO subscriptionDTO) {
        SubscriptionDTO created = subscriptionService.createSubscription(subscriptionDTO);
        return ResponseEntity.ok(created);
    }

    @GetMapping("/stats")
    @Operation(summary = "Obtenir les statistiques du tableau de bord")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('subscription:read')")
    public ResponseEntity<com.geston_abonnement.backend.model.dto.DashboardStatsDTO> getDashboardStats() {
        return ResponseEntity.ok(subscriptionService.getDashboardStats());
    }
}
