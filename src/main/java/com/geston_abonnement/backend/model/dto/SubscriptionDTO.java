package com.geston_abonnement.backend.model.dto;

import com.geston_abonnement.backend.model.entity.Subscription;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionDTO {
    private Long id;
    private java.math.BigDecimal price;
    private Long clientId; // Changed from userId to match terminology
    private List<SubscriptionPlanDTO> plans; 
    private LocalDate startDate;
    private LocalDate endDate;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static SubscriptionDTO from(Subscription subscription) {
        if (subscription == null) return null;
        return new SubscriptionDTO(
                subscription.getId(),
                subscription.getPrice(),
                subscription.getClient() != null ? subscription.getClient().getId() : null,
                subscription.getOffers() != null ? 
                    subscription.getOffers().stream().map(SubscriptionPlanDTO::from).collect(Collectors.toList()) : null,
                subscription.getStartDate(),
                subscription.getEndDate(),
                subscription.getStatus() != null ? subscription.getStatus().name() : null,
                subscription.getCreatedAt(),
                subscription.getUpdatedAt()
        );
    }
}
