package com.geston_abonnement.backend.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SubscriptionNotificationDTO {

    private Long subscriptionId;
    private Long offerId;
    private String clientName;
    private String clientEmail;
    private String technologyName;
    private LocalDate endDate;
    private long daysRemaining;
    private BigDecimal price;
}
