package com.geston_abonnement.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.geston_abonnement.backend.model.dto.AuditLogDTO;
import com.geston_abonnement.backend.model.dto.AuditExportDTO;
import com.geston_abonnement.backend.model.entity.AuditLog;
import com.geston_abonnement.backend.model.entity.Client;
import com.geston_abonnement.backend.model.entity.Permission;
import com.geston_abonnement.backend.model.entity.Role;
import com.geston_abonnement.backend.model.entity.Subscription;
import com.geston_abonnement.backend.model.entity.SubscriptionOffer;
import com.geston_abonnement.backend.model.entity.SubscriptionPlan;
import com.geston_abonnement.backend.model.entity.Technology;
import com.geston_abonnement.backend.model.entity.User;
import com.geston_abonnement.backend.repository.AuditLogRepository;
import com.geston_abonnement.backend.repository.UserRepository;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.hibernate.Hibernate;
import org.hibernate.proxy.HibernateProxy;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {
    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logInsert(String type, Long entityId, String label, Object entity, String comment) {
        try {
            ObjectNode data = objectMapper.createObjectNode();
            try {
                data.set("new", toAuditNode(entity));
            } catch (Exception e) {
                log.warn("Could not serialize 'new' entity for audit: {}", e.getMessage());
                ObjectNode errorNode = objectMapper.createObjectNode();
                errorNode.put("_error", e.getMessage());
                data.set("new", errorNode);
            }
            saveLog(type, entityId, label, "INSERT", data.toString(), comment);
        } catch (Exception e) {
            log.error("Error logging insert audit: {}", e.getMessage());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logDelete(String type, Long entityId, String label, Object entity, String comment) {
        try {
            ObjectNode data = objectMapper.createObjectNode();
            try {
                data.set("old", toAuditNode(entity));
            } catch (Exception e) {
                log.warn("Could not serialize 'old' entity for audit: {}", e.getMessage());
                ObjectNode errorNode = objectMapper.createObjectNode();
                errorNode.put("_error", e.getMessage());
                data.set("old", errorNode);
            }
            saveLog(type, entityId, label, "DELETE", data.toString(), comment);
        } catch (Exception e) {
            log.error("Error logging delete audit: {}", e.getMessage());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logUpdate(String type, Long entityId, String label, Object oldEntity, Object newEntity,
            String comment) {
        try {
            JsonNode oldNode = null;
            JsonNode newNode = null;
            try {
                oldNode = toAuditNode(oldEntity);
                newNode = toAuditNode(newEntity);
            } catch (Exception e) {
                log.warn("Could not serialize entities for update audit comparison: {}", e.getMessage());
            }

            ObjectNode changes = objectMapper.createObjectNode();
            ObjectNode payload = objectMapper.createObjectNode();

            if (oldNode != null && newNode != null) {
                Iterator<Map.Entry<String, JsonNode>> fields = newNode.fields();
                while (fields.hasNext()) {
                    Map.Entry<String, JsonNode> field = fields.next();
                    String fieldName = field.getKey();
                    JsonNode newValue = field.getValue();
                    JsonNode oldValue = oldNode.get(fieldName);

                    if (oldValue == null || !oldValue.equals(newValue)) {
                        ObjectNode diff = objectMapper.createObjectNode();
                        diff.set("old", oldValue);
                        diff.set("new", newValue);
                        changes.set(fieldName, diff);
                    }
                }

                payload.set("old", oldNode);
                payload.set("new", newNode);
                payload.set("changes", changes);
            } else {
                payload.put("_error", "Serialization error during comparison");

                if (oldNode != null) {
                    payload.set("old", oldNode);
                }
                if (newNode != null) {
                    payload.set("new", newNode);
                }
            }

            if (!changes.isEmpty() || payload.has("_error")) {
                saveLog(type, entityId, label, "UPDATE", payload.toString(), comment);
            }
        } catch (Exception e) {
            log.error("Error logging update audit: {}", e.getMessage());
        }
    }

    private void saveLog(String type, Long entityId, String label, String action, String jsonContent, String comment) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            User currentUser = null;

            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
                currentUser = userRepository.findByEmail(auth.getName()).orElse(null);
            }

            AuditLog logEntry = AuditLog.builder()
                    .entityType(type)
                    .entityId(entityId)
                    .entityLabel(label)
                    .action(action)
                    .data(jsonContent)
                    .changedBy(currentUser != null ? currentUser.getFirstName() + " " + currentUser.getLastName()
                            : "SYSTEM")
                    .roleName(currentUser != null && currentUser.getRole() != null ? currentUser.getRole().getName()
                            : "SYSTEM")
                    .comment(comment)
                    .build();

            auditLogRepository.save(logEntry);
        } catch (Exception e) {
            log.error("CRITICAL: Failed to save audit log record to database: {}", e.getMessage());
        }
    }

    private JsonNode toAuditNode(Object source) {
        return objectMapper.valueToTree(normalizeForAudit(source));
    }

    private Object normalizeForAudit(Object source) {
        if (source == null) {
            return null;
        }

        Object unwrapped = unwrapHibernateProxy(source);

        if (unwrapped instanceof Subscription subscription) {
            return mapSubscription(subscription);
        }
        if (unwrapped instanceof SubscriptionOffer offer) {
            return mapSubscriptionOffer(offer);
        }
        if (unwrapped instanceof SubscriptionPlan plan) {
            return mapSubscriptionPlan(plan);
        }
        if (unwrapped instanceof Client client) {
            return mapClient(client);
        }
        if (unwrapped instanceof User user) {
            return mapUser(user);
        }
        if (unwrapped instanceof Technology technology) {
            return mapTechnology(technology);
        }
        if (unwrapped instanceof Role role) {
            return mapRole(role);
        }

        return unwrapped;
    }

    private Object unwrapHibernateProxy(Object source) {
        if (source instanceof HibernateProxy proxy) {
            if (!Hibernate.isInitialized(proxy)) {
                Map<String, Object> proxyInfo = new LinkedHashMap<>();
                proxyInfo.put("id", proxy.getHibernateLazyInitializer().getIdentifier());
                proxyInfo.put("_entity", proxy.getHibernateLazyInitializer().getEntityName());
                return proxyInfo;
            }
            return proxy.getHibernateLazyInitializer().getImplementation();
        }
        return source;
    }

    private Map<String, Object> mapSubscription(Subscription subscription) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", subscription.getId());
        out.put("price", subscription.getPrice());
        out.put("startDate", subscription.getStartDate());
        out.put("endDate", subscription.getEndDate());
        out.put("status", subscription.getStatus() != null ? subscription.getStatus().name() : null);
        out.put("createdAt", subscription.getCreatedAt());
        out.put("updatedAt", subscription.getUpdatedAt());

        Client client = subscription.getClient();
        out.put("clientId", extractEntityId(client));
        if (client != null && Hibernate.isInitialized(client)) {
            out.put("clientName", client.getNom());
        }

        if (subscription.getOffers() != null && Hibernate.isInitialized(subscription.getOffers())) {
            out.put("offers", subscription.getOffers().stream().map(this::mapSubscriptionOffer).toList());
        }

        return out;
    }

    private Map<String, Object> mapSubscriptionOffer(SubscriptionOffer offer) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", offer.getId());
        out.put("benefitStartDate", offer.getBenefitStartDate());
        out.put("benefitEndDate", offer.getBenefitEndDate());
        out.put("planDurationAtPurchase", offer.getPlanDurationAtPurchase());
        out.put("nbUserAtPurchase", offer.getNbUserAtPurchase());
        out.put("priceAtPurchase", offer.getPriceAtPurchase());
        out.put("notificationSent", offer.getNotificationSent());

        SubscriptionPlan plan = offer.getPlan();
        out.put("planId", extractEntityId(plan));
        if (plan != null && Hibernate.isInitialized(plan)) {
            out.put("planName", plan.getName());
        }

        return out;
    }

    private Map<String, Object> mapSubscriptionPlan(SubscriptionPlan plan) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", plan.getId());
        out.put("name", plan.getName());
        out.put("description", plan.getDescription());
        out.put("price", plan.getPrice());
        out.put("duration", plan.getDuration());
        out.put("active", plan.getActive());
        out.put("nbuser", plan.getNbuser());
        out.put("type", plan.getType() != null ? plan.getType().name() : null);
        out.put("commercialStartDate", plan.getCommercialStartDate());
        out.put("commercialEndDate", plan.getCommercialEndDate());
        out.put("createdAt", plan.getCreatedAt());

        Technology technology = plan.getTechnology();
        out.put("technologyId", extractEntityId(technology));
        if (technology != null && Hibernate.isInitialized(technology)) {
            out.put("technologyName", technology.getNom());
        }

        return out;
    }

    private Map<String, Object> mapClient(Client client) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", client.getId());
        out.put("nom", client.getNom());
        out.put("email", client.getEmail());
        out.put("tel", client.getTel());
        out.put("secteur", client.getSecteur());
        out.put("statut", client.getStatut());
        out.put("createdAt", client.getCreatedAt());
        out.put("updatedAt", client.getUpdatedAt());
        return out;
    }

    private Map<String, Object> mapUser(User user) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", user.getId());
        out.put("email", user.getEmail());
        out.put("firstName", user.getFirstName());
        out.put("lastName", user.getLastName());
        out.put("phone", user.getPhone());
        out.put("enabled", user.getEnabled());
        out.put("emailVerified", user.getEmailVerified());
        out.put("createdAt", user.getCreatedAt());
        out.put("updatedAt", user.getUpdatedAt());

        Role role = user.getRole();
        out.put("roleId", extractEntityId(role));
        if (role != null && Hibernate.isInitialized(role)) {
            out.put("roleName", role.getName());
        }

        return out;
    }

    private Map<String, Object> mapTechnology(Technology technology) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", technology.getId());
        out.put("nom", technology.getNom());
        out.put("categorie", technology.getCategorie());
        out.put("description", technology.getDescription());
        out.put("disponible", technology.getDisponible());
        out.put("apiUrl", technology.getApiUrl());
        out.put("createdAt", technology.getCreatedAt());
        return out;
    }

    private Map<String, Object> mapRole(Role role) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", role.getId());
        out.put("name", role.getName());

        if (role.getPermissions() != null && Hibernate.isInitialized(role.getPermissions())) {
            out.put("permissions", role.getPermissions().stream().map(Permission::getName).toList());
        }

        return out;
    }

    private Long extractEntityId(Object entity) {
        if (entity == null) {
            return null;
        }

        if (entity instanceof HibernateProxy proxy) {
            Object id = proxy.getHibernateLazyInitializer().getIdentifier();
            return convertToLong(id);
        }

        try {
            Object id = entity.getClass().getMethod("getId").invoke(entity);
            return convertToLong(id);
        } catch (Exception ignored) {
            return null;
        }
    }

    private Long convertToLong(Object id) {
        if (id instanceof Number number) {
            return number.longValue();
        }
        return null;
    }

    @Transactional(readOnly = true)
    public List<AuditLogDTO> getAllLogs() {
        return auditLogRepository.findAll().stream()
                .map(this::toAuditLogDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AuditLogDTO> getFilteredLogs(String entity, String action, String search, LocalDate fromDate,
            LocalDate toDate) {
        String normalizedEntity = entity != null && !entity.isBlank() ? entity.trim().toLowerCase(Locale.ROOT) : null;
        String normalizedAction = action != null && !action.isBlank() ? action.trim().toLowerCase(Locale.ROOT) : null;
        String normalizedSearch = search != null && !search.isBlank() ? search.trim().toLowerCase(Locale.ROOT) : null;
        LocalDateTime fromDateTime = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDateTime = toDate != null ? toDate.plusDays(1).atStartOfDay().minusNanos(1) : null;

        Specification<AuditLog> specification = (root, query, criteriaBuilder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();

            if (normalizedEntity != null) {
                predicates.add(criteriaBuilder.equal(criteriaBuilder.lower(root.get("entityType")), normalizedEntity));
            }

            if (normalizedAction != null) {
                predicates.add(criteriaBuilder.equal(criteriaBuilder.lower(root.get("action")), normalizedAction));
            }

            if (fromDateTime != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("changeDate"), fromDateTime));
            }

            if (toDateTime != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("changeDate"), toDateTime));
            }

            if (normalizedSearch != null) {
                String pattern = "%" + normalizedSearch + "%";
                jakarta.persistence.criteria.Predicate searchPredicate = criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("changedBy"), "")),
                                pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("comment"), "")),
                                pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("data"), "")),
                                pattern),
                        criteriaBuilder.like(
                                criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("entityLabel"), "")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("roleName"), "")),
                                pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("action"), "")),
                                pattern),
                        criteriaBuilder.like(
                                criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("entityType"), "")), pattern),
                        criteriaBuilder.like(criteriaBuilder.coalesce(root.get("entityId").as(String.class), ""),
                                pattern));
                predicates.add(searchPredicate);
            }

            return criteriaBuilder.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };

        return auditLogRepository.findAll(specification, Sort.by(Sort.Order.desc("changeDate"), Sort.Order.desc("id")))
                .stream()
                .filter(Objects::nonNull)
            .map(this::toAuditLogDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AuditExportDTO> getFilteredLogsForExport(String entity, String action, String search,
            LocalDate fromDate, LocalDate toDate) {
        String normalizedEntity = entity != null && !entity.isBlank() ? entity.trim().toLowerCase(Locale.ROOT) : null;
        String normalizedAction = action != null && !action.isBlank() ? action.trim().toLowerCase(Locale.ROOT) : null;
        String normalizedSearch = search != null && !search.isBlank() ? search.trim().toLowerCase(Locale.ROOT) : null;
        LocalDateTime fromDateTime = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDateTime = toDate != null ? toDate.plusDays(1).atStartOfDay().minusNanos(1) : null;

        Specification<AuditLog> specification = (root, query, criteriaBuilder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();

            if (normalizedEntity != null) {
                predicates.add(criteriaBuilder.equal(criteriaBuilder.lower(root.get("entityType")), normalizedEntity));
            }

            if (normalizedAction != null) {
                predicates.add(criteriaBuilder.equal(criteriaBuilder.lower(root.get("action")), normalizedAction));
            }

            if (fromDateTime != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("changeDate"), fromDateTime));
            }

            if (toDateTime != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("changeDate"), toDateTime));
            }

            if (normalizedSearch != null) {
                String pattern = "%" + normalizedSearch + "%";
                jakarta.persistence.criteria.Predicate searchPredicate = criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("changedBy"), "")),
                                pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("comment"), "")),
                                pattern),
                        criteriaBuilder.like(
                                criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("entityLabel"), "")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("roleName"), "")),
                                pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("action"), "")),
                                pattern),
                        criteriaBuilder.like(
                                criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("entityType"), "")), pattern),
                        criteriaBuilder.like(criteriaBuilder.coalesce(root.get("entityId").as(String.class), ""),
                                pattern));
                predicates.add(searchPredicate);
            }

            return criteriaBuilder.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };

        return auditLogRepository.findAll(specification, Sort.by(Sort.Order.desc("changeDate"), Sort.Order.desc("id")))
                .stream()
                .filter(Objects::nonNull)
                .map(AuditExportDTO::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AuditLogDTO> getLogsByEntity(String type, Long entityId) {
        return auditLogRepository.findByEntityTypeAndEntityIdOrderByChangeDateDesc(type, entityId).stream()
                .map(this::toAuditLogDto)
                .collect(Collectors.toList());
    }

    private AuditLogDTO toAuditLogDto(AuditLog logEntry) {
        String normalizedData = normalizeAuditDataForResponse(logEntry.getAction(), logEntry.getData());

        return AuditLogDTO.builder()
                .id(logEntry.getId())
                .entityType(logEntry.getEntityType())
                .entityId(logEntry.getEntityId())
                .entityLabel(logEntry.getEntityLabel())
                .action(logEntry.getAction())
                .data(normalizedData)
                .changedBy(logEntry.getChangedBy())
                .roleName(logEntry.getRoleName() != null ? logEntry.getRoleName() : "SYSTEM")
                .changeDate(logEntry.getChangeDate())
                .comment(logEntry.getComment())
                .build();
    }

    private String normalizeAuditDataForResponse(String action, String data) {
        if (data == null || data.isBlank()) {
            return data;
        }

        try {
            JsonNode root = objectMapper.readTree(data);
            if (!root.isObject()) {
                return data;
            }

            ObjectNode normalizedRoot = (ObjectNode) root;
            boolean changed = false;

            if (normalizedRoot.has("old") && normalizedRoot.get("old").isValueNode()) {
                ObjectNode oldValueNode = objectMapper.createObjectNode();
                oldValueNode.put("_value", normalizedRoot.get("old").asText());
                normalizedRoot.set("old", oldValueNode);
                changed = true;
            }

            if (normalizedRoot.has("new") && normalizedRoot.get("new").isValueNode()) {
                ObjectNode newValueNode = objectMapper.createObjectNode();
                newValueNode.put("_value", normalizedRoot.get("new").asText());
                normalizedRoot.set("new", newValueNode);
                changed = true;
            }

            if (changed) {
                return normalizedRoot.toString();
            }

            if (action == null || !"UPDATE".equalsIgnoreCase(action)) {
                return data;
            }

            if (root.has("new") || root.has("old")) {
                return data;
            }

            ObjectNode changesNode = (ObjectNode) root;
            ObjectNode oldNode = objectMapper.createObjectNode();
            ObjectNode newNode = objectMapper.createObjectNode();

            Iterator<Map.Entry<String, JsonNode>> fields = changesNode.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                JsonNode diff = field.getValue();
                if (diff != null && diff.isObject()) {
                    if (diff.has("old")) {
                        oldNode.set(field.getKey(), diff.get("old"));
                    }
                    if (diff.has("new")) {
                        newNode.set(field.getKey(), diff.get("new"));
                    }
                }
            }

            ObjectNode wrapped = objectMapper.createObjectNode();
            wrapped.set("old", oldNode);
            wrapped.set("new", newNode);
            wrapped.set("changes", changesNode);
            wrapped.put("_legacyFormat", true);
            return wrapped.toString();
        } catch (Exception e) {
            log.debug("Could not normalize legacy audit payload: {}", e.getMessage());
            return data;
        }
    }

    @Transactional(readOnly = true)
    public byte[] exportAuditLogsToPdf(String entity, String action, String search, LocalDate fromDate,
            LocalDate toDate) {
        List<AuditExportDTO> logs = getFilteredLogsForExport(entity, action, search, fromDate, toDate);

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfWriter.getInstance(document, outputStream);

            document.open();
            Font titleFont = new Font(Font.HELVETICA, 16, Font.BOLD);
            titleFont.setColor(50, 50, 50);
            Paragraph title = new Paragraph("Journal d'audit - " + (entity != null ? entity : "Tous les types"),
                    titleFont);
            title.setAlignment(Paragraph.ALIGN_CENTER);
            document.add(new Paragraph("Journal d'audit - " + entity, titleFont));
            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(9);
            table.setWidthPercentage(100);
            table.setWidths(new float[] {
                    0.7f, // ID
                    1.1f, // Action
                    1.6f, // Date
                    1.6f, // réalisé_par
                    2.3f, // Commentaire
                    0.9f, // Entity ID
                    1.8f, // Entity Label
                    1.2f, // Entity Type
                    1.0f // Rôle
            });
            table.setSpacingBefore(10f);
            table.setSpacingAfter(10f);

            // Header styling
            Font headerFont = new Font(Font.HELVETICA, 10, Font.BOLD);
            headerFont.setColor(255, 255, 255);

            addStyledPdfHeader(table, "ID", headerFont);
            addStyledPdfHeader(table, "Action", headerFont);
            addStyledPdfHeader(table, "Date", headerFont);
            addStyledPdfHeader(table, "Réalisé par", headerFont);
            addStyledPdfHeader(table, "Commentaire", headerFont);
            addStyledPdfHeader(table, "Entité ID", headerFont);
            addStyledPdfHeader(table, "Entité Label", headerFont);
            addStyledPdfHeader(table, "Type", headerFont);
            addStyledPdfHeader(table, "Rôle", headerFont);

            // Data rows with alternating colors
            Font dataFont = new Font(Font.HELVETICA, 7, Font.NORMAL);
            boolean alternate = false;
            for (AuditExportDTO logEntry : logs) {
                Font rowFont = alternate ? new Font(Font.HELVETICA, 7, Font.NORMAL) : dataFont;
                addStyledCell(table, safe(logEntry.getId()), rowFont, alternate);
                addStyledCell(table, safe(logEntry.getAction()), rowFont, alternate);
                addStyledCell(table, formatDateTime(safe(logEntry.getChangeDate())), rowFont, alternate);
                addStyledCell(table, safe(logEntry.getChangedBy()), rowFont, alternate);
                addStyledCell(table, safe(logEntry.getComment()), rowFont, alternate);
                addStyledCell(table, safe(logEntry.getEntityId()), rowFont, alternate);
                addStyledCell(table, safe(logEntry.getEntityLabel()), rowFont, alternate);
                addStyledCell(table, safe(logEntry.getEntityType()), rowFont, alternate);
                addStyledCell(table, safe(logEntry.getRoleName() != null ? logEntry.getRoleName() : ""), rowFont,
                        alternate);
                alternate = !alternate;
            }

            document.add(table);
            document.close();
            return outputStream.toByteArray();
        } catch (DocumentException e) {
            throw new RuntimeException("Erreur lors de l'export PDF du journal d'audit", e);
        } catch (Exception e) {
            throw new RuntimeException("Erreur inattendue lors de l'export PDF du journal d'audit", e);
        }
    }

    @Transactional(readOnly = true)
    public byte[] exportAuditLogsToExcel(String entity, String action, String search, LocalDate fromDate,
            LocalDate toDate) {
        List<AuditExportDTO> logs = getFilteredLogsForExport(entity, action, search, fromDate, toDate);

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("audit_logs");
            Row header = sheet.createRow(0);

            String[] columns = { "id", "action", "change_date", "changed_by", "comment", "entity_id", "entity_label",
                    "entity_type", "role_name" };
            CellStyle headerStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            for (int i = 0; i < columns.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIndex = 1;
            for (AuditExportDTO logEntry : logs) {
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(logEntry.getId() != null ? logEntry.getId() : 0L);
                row.createCell(1).setCellValue(safe(logEntry.getAction()));
                row.createCell(2).setCellValue(
                        safe(logEntry.getChangeDate() != null ? logEntry.getChangeDate().toString() : ""));
                row.createCell(3).setCellValue(safe(logEntry.getChangedBy()));
                row.createCell(4).setCellValue(safe(logEntry.getComment()));
                row.createCell(5).setCellValue(logEntry.getEntityId() != null ? logEntry.getEntityId() : 0L);
                row.createCell(6).setCellValue(safe(logEntry.getEntityLabel()));
                row.createCell(7).setCellValue(safe(logEntry.getEntityType()));
                row.createCell(8).setCellValue(safe(logEntry.getRoleName() != null ? logEntry.getRoleName() : ""));
            }

            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(outputStream);
            return outputStream.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de l'export Excel du journal d'audit", e);
        }
    }

    private void addPdfHeader(PdfPTable table, String title) {
        PdfPCell cell = new PdfPCell(new Phrase(title));
        cell.setPadding(5f);
        table.addCell(cell);
    }

    private void addStyledPdfHeader(PdfPTable table, String title, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(title, font));
        cell.setBackgroundColor(new java.awt.Color(70, 130, 180)); // Steel blue
        cell.setPadding(8f);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBorderColor(java.awt.Color.WHITE);
        table.addCell(cell);
    }

    private void addStyledCell(PdfPTable table, String content, Font font, boolean alternate) {
        PdfPCell cell = new PdfPCell(new Phrase(content, font));
        if (alternate) {
            cell.setBackgroundColor(new java.awt.Color(245, 245, 245)); // Light gray
        }
        cell.setPadding(6f);
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBorderColor(new java.awt.Color(200, 200, 200));
        table.addCell(cell);
    }

    private String safe(Object value) {
        return value == null ? "" : value.toString();
    }

    private String formatDateTime(String dateTimeStr) {
        if (dateTimeStr == null || dateTimeStr.isEmpty()) {
            return "";
        }

        // Handle ISO datetime format like "2026-02-25T09:33:35"
        if (dateTimeStr.contains("T")) {
            String[] parts = dateTimeStr.split("T");
            if (parts.length >= 2) {
                String date = parts[0];
                String time = parts[1].substring(0, Math.min(5, parts[1].length())); // Get HH:MM
                return date + " " + time;
            }
        }

        return dateTimeStr;
    }

    /**
     * @deprecated Use logInsert, logUpdate or logDelete instead
     */
    @Deprecated
    @Transactional
    public void log(String type, Long entityId, String action, String column, String oldValue, String newValue,
            String comment) {
        ObjectNode legacyData = objectMapper.createObjectNode();
        ObjectNode fieldDiff = objectMapper.createObjectNode();
        fieldDiff.put("old", oldValue);
        fieldDiff.put("new", newValue);
        legacyData.set(column != null ? column : "_legacy_", fieldDiff);

        saveLog(type, entityId, "Unknown", action, legacyData.toString(), comment);
    }
}
