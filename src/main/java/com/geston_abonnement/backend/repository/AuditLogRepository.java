package com.geston_abonnement.backend.repository;

import com.geston_abonnement.backend.model.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long>, JpaSpecificationExecutor<AuditLog> {
    List<AuditLog> findByEntityTypeAndEntityIdOrderByChangeDateDesc(@org.springframework.data.repository.query.Param("entityType") String entityType, @org.springframework.data.repository.query.Param("entityId") Long entityId);
    List<AuditLog> findByChangedByOrderByChangeDateDesc(@org.springframework.data.repository.query.Param("changedBy") String changedBy);
}
