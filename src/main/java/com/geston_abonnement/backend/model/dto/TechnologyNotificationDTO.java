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

    private ClientInfo client;
    private SubscriptionInfo subscription;

    @Builder
    @Data
    public static class ClientInfo {
        private String name;
        private String technology;
        private AdminUser adminUser;
    }

    @Builder
    @Data
    public static class AdminUser {
        private String username;
        private String fullName;
        private String email;
        private String password;
    }

    @Builder
    @Data
    public static class SubscriptionInfo {
        private LocalDate startDate;
        private LocalDate endDate;
        private String status;
    }
}
