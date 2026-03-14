package com.geston_abonnement.backend.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsDTO {
    private long totalClients;
    private long totalActiveOffers;
    private long totalTechnologies;
    private long totalActiveSubscriptions;
}
