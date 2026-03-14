package com.geston_abonnement.backend.model.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EntityListeners(AuditingEntityListener.class)
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entity_type", nullable = false, length = 50)
    private String entityType; 

    @Column(name = "entity_id", nullable = false)
    private Long entityId;

    @Column(name = "entity_label", length = 150)
    private String entityLabel; 

    @Column(nullable = false, length = 20)
    private String action; 

    @Column(name = "data", columnDefinition = "LONGTEXT")
    private String data; 

    @Column(name = "changed_by", nullable = false)
    private String changedBy;

    @Column(name = "role_name")
    private String roleName;

    @CreatedDate
    @Column(name = "change_date", updatable = false)
    private LocalDateTime changeDate;

    @Column(columnDefinition = "TEXT")
    private String comment;
}
