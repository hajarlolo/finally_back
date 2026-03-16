package com.geston_abonnement.backend.controller;

import com.geston_abonnement.backend.model.dto.AuditLogDTO;
import com.geston_abonnement.backend.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
@Tag(name = "Audit", description = "API d'archivage et logs (Admin uniquement)")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class AuditController {
    private final AuditService auditService;

    @GetMapping
    @Operation(summary = "Obtenir tous les logs d'audit (Admin)")
    public ResponseEntity<List<AuditLogDTO>> getAll(
            @RequestParam(value = "entity", required = false) String entity,
            @RequestParam(value = "action", required = false) String action,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        if (entity != null && !entity.isBlank()) {
            return ResponseEntity.ok(auditService.getFilteredLogs(entity, action, search, firstNonNull(from, fromDate), firstNonNull(to, toDate)));
        }
        return ResponseEntity.ok(auditService.getAllLogs());
    }

    @GetMapping("/{type}/{id}")
    @Operation(summary = "Obtenir les logs d'une entité spécifique")
    public ResponseEntity<List<AuditLogDTO>> getByEntity(
            @PathVariable("type") String type,
            @PathVariable("id") Long id) {
        return ResponseEntity.ok(auditService.getLogsByEntity(type, id));
    }

    @GetMapping("/export/pdf")
    @Operation(summary = "Exporter le journal d'audit en PDF")
    public ResponseEntity<byte[]> exportPdf(
            @RequestParam(value = "entity", required = false) String entity,
            @RequestParam(value = "action", required = false) String action,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        byte[] data = auditService.exportAuditLogsToPdf(entity, action, search, firstNonNull(from, fromDate), firstNonNull(to, toDate));
        String filename = entity != null && !entity.isBlank() ? "audit_logs_" + entity + ".pdf" : "audit_logs.pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                .contentType(MediaType.APPLICATION_PDF)
                .body(data);
    }

    @GetMapping("/export/excel")
    @Operation(summary = "Exporter le journal d'audit en Excel")
    public ResponseEntity<byte[]> exportExcel(
            @RequestParam(value = "entity", required = false) String entity,
            @RequestParam(value = "action", required = false) String action,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        byte[] data = auditService.exportAuditLogsToExcel(entity, action, search, firstNonNull(from, fromDate), firstNonNull(to, toDate));
        String filename = entity != null && !entity.isBlank() ? "audit_logs_" + entity + ".xlsx" : "audit_logs.xlsx";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(data);
    }
    private LocalDate firstNonNull(LocalDate primary, LocalDate secondary) {
        return primary != null ? primary : secondary;
    }
}
