package com.geston_abonnement.backend.model.dto;

import com.geston_abonnement.backend.model.entity.SubscriptionPlan;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionPlanDTO {
    private Long id;
    private TechnologyDTO technology;
    private String name;
    private String description;
    private BigDecimal price;
    private Integer duration;
    private Boolean active;
    private Integer nbuser;
    private String type;
    private java.time.LocalDate commercialStartDate;
    private java.time.LocalDate commercialEndDate;
    private java.time.LocalDate benefitStartDate; // Contextual for subscription
    private java.time.LocalDate benefitEndDate;   // Contextual for subscription
    private LocalDateTime createdAt;

    public static SubscriptionPlanDTO from(SubscriptionPlan plan) {
        if (plan == null) return null;
        return new SubscriptionPlanDTO(
                plan.getId(),
                TechnologyDTO.from(plan.getTechnology()),
                plan.getName(),
                plan.getDescription(),
                plan.getPrice(),
                plan.getDuration(),
                plan.getActive(),
                plan.getNbuser(),
                plan.getType().name(),
                plan.getCommercialStartDate(),
                plan.getCommercialEndDate(),
                null, // benefitStartDate
                null, // benefitEndDate
                plan.getCreatedAt()
        );
    }

    public static SubscriptionPlanDTO from(com.geston_abonnement.backend.model.entity.SubscriptionOffer offer) {
        if (offer == null || offer.getPlan() == null) return null;
        SubscriptionPlanDTO dto = from(offer.getPlan());
        dto.setBenefitStartDate(offer.getBenefitStartDate());
        dto.setBenefitEndDate(offer.getBenefitEndDate());
        return dto;
    }
}
