package com.geston_abonnement.backend.model.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.geston_abonnement.backend.model.enums.SubscriptionType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "subscription_plans")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Data
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class SubscriptionPlan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tech_id", nullable = false)
    private Technology technology;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private Integer duration; // mois (si Test) ou années (si Fonctionnel)

    @Column(nullable = false)
    private Boolean active = true;

    @Column(name = "commercial_start_date")
    private java.time.LocalDate commercialStartDate;

    @Column(name = "commercial_end_date")
    private java.time.LocalDate commercialEndDate;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "nbuser")
    private Integer nbuser;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubscriptionType type;
}
