package com.geston_abonnement.backend.model.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/* @Data
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionExportDTO {
    private String tech;
    private String client;
    
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;
    
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;
    
    private Integer nbUsers;
} */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SubscriptionExportDTO {

    private Long subscriptionId;
    private String clientName;
    private String clientEmail;
    private String planName;
    private LocalDate endDate;
    private long daysRemaining;
}
    
