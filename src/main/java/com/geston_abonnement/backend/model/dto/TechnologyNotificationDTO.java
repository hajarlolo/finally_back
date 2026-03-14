package com.geston_abonnement.backend.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO contenant les informations du client et de l'abonnement à envoyer aux APIs des technologies
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TechnologyNotificationDTO {
    private SubscriptionInfo subscription;
    private ClientInfo client;
    private PlanInfo plan;
    private TechnologyInfo technology;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SubscriptionInfo {
        private LocalDate startDate;
        private LocalDate endDate;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ClientInfo {
        private String name;
        private String email;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PlanInfo {
        private String name;
        private String type;
        private BigDecimal price;
        private Integer durationDays;
        private Integer nbUser;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TechnologyInfo {
        private String name;
    }
}
