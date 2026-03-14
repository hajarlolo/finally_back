package com.geston_abonnement.backend.model.dto;

import com.geston_abonnement.backend.model.entity.AuditLog;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLogDTO {
    private Long id;
    private String entityType;
    private Long entityId;
    private String entityLabel;
    private String action;
    private String data; // JSON String
    private String changedBy;
    private String roleName;
    private LocalDateTime changeDate;
    private String comment;

    public static AuditLogDTO from(AuditLog log) {
        return AuditLogDTO.builder()
                .id(log.getId())
                .entityType(log.getEntityType())
                .entityId(log.getEntityId())
                .entityLabel(log.getEntityLabel())
                .action(log.getAction())
                .data(log.getData())
                .changedBy(log.getChangedBy())
                .roleName(log.getRoleName() != null ? log.getRoleName() : "SYSTEM")
                .changeDate(log.getChangeDate())
                .comment(log.getComment())
                .build();
    }
}
