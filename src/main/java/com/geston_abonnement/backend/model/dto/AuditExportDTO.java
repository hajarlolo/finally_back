package com.geston_abonnement.backend.model.dto;

import com.geston_abonnement.backend.model.entity.AuditLog;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * DTO for exporting audit logs without sensitive or voluminous data.
 * Excludes the 'data' column which contains full JSON representations.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditExportDTO {
    private Long id;
    private String action;
    private LocalDateTime changeDate;
    private String changedBy;
    private String comment;
    private Long entityId;
    private String entityLabel;
    private String entityType;
    private String roleName;

    /**
     * Convert AuditLog entity to AuditExportDTO, excluding 'data' column.
     */
    public static AuditExportDTO from(AuditLog log) {
        return AuditExportDTO.builder()
                .id(log.getId())
                .action(log.getAction())
                .changeDate(log.getChangeDate())
                .changedBy(log.getChangedBy())
                .comment(log.getComment())
                .entityId(log.getEntityId())
                .entityLabel(log.getEntityLabel())
                .entityType(log.getEntityType())
                .roleName(log.getRoleName() != null ? log.getRoleName() : "SYSTEM")
                .build();
    }
}
