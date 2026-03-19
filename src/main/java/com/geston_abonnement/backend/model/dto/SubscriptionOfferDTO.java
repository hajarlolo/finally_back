package com.geston_abonnement.backend.model.dto;

import com.geston_abonnement.backend.model.entity.SubscriptionOffer;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionOfferDTO {
    private Long id;
    private SubscriptionPlanDTO plan;
    private LocalDate benefitStartDate;
    private LocalDate benefitEndDate;
    private Integer planDurationAtPurchase;
    private Integer nbUserAtPurchase;
    private java.math.BigDecimal priceAtPurchase;

    public static SubscriptionOfferDTO from(SubscriptionOffer offer) {
        if (offer == null) return null;
        return new SubscriptionOfferDTO(
                offer.getId(),
                SubscriptionPlanDTO.from(offer.getPlan()),
                offer.getBenefitStartDate(),
                offer.getBenefitEndDate(),
                offer.getPlanDurationAtPurchase(),
                offer.getNbUserAtPurchase(),
                offer.getPriceAtPurchase()
        );
    }
}
