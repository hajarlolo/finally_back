package com.geston_abonnement.backend.controller;

import com.geston_abonnement.backend.model.dto.ClientDTO;
import com.geston_abonnement.backend.service.ClientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.List;

@RestController
@RequestMapping({"/api/clients", "/api/client"})
@RequiredArgsConstructor
public class ClientController {
    private final ClientService clientService;

    @GetMapping
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('client:read')")
    public ResponseEntity<List<ClientDTO>> getAllClients() {
        return ResponseEntity.ok(clientService.getAllClients());
    }

    @GetMapping("/active")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('client:read')")
    public ResponseEntity<List<ClientDTO>> getActiveClients() {
        return ResponseEntity.ok(clientService.getActiveClients());
    }

    @GetMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('client:read')")
    public ResponseEntity<ClientDTO> getClientById(@PathVariable Long id) {
        return ResponseEntity.ok(clientService.getClientById(id));
    }

    @PostMapping
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('client:create')")
    public ResponseEntity<ClientDTO> createClient(@Valid @RequestBody ClientDTO clientDTO) {
        return ResponseEntity.ok(clientService.createClient(clientDTO));
    }

    @PutMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('client:edit')")
    public ResponseEntity<ClientDTO> updateClient(@PathVariable Long id, @Valid @RequestBody ClientDTO clientDTO) {
        return ResponseEntity.ok(clientService.updateClient(id, clientDTO));
    }

    @DeleteMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('client:delete')")
    public ResponseEntity<Void> deleteClient(@PathVariable Long id) {
        clientService.deleteClient(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/export/pdf")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('client:read')")
    public ResponseEntity<byte[]> exportClientsPdf() {
        byte[] data = clientService.exportClientsToPdf();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=clients.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(data);
    }

/*     @GetMapping("/export")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('client:read')")
    public ResponseEntity<byte[]> exportClients(@RequestParam(defaultValue = "excel") String format) {
        String normalizedFormat = format == null ? "" : format.trim().replace("\"", "").toLowerCase(Locale.ROOT);

        if ("pdf".equals(normalizedFormat)) {
            byte[] data = clientService.exportClientsToPdf();
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=clients.pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(data);
        } else if ("excel".equals(normalizedFormat) || "xlsx".equals(normalizedFormat) || "xls".equals(normalizedFormat)) {
            byte[] data = clientService.exportClientsToExcel();
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=clients.xlsx")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(data);
        } else {
            throw new IllegalArgumentException("Format non supporté: " + format + ". Utilisez PDF ou EXCEL.");
        }
    } */

    @GetMapping("/export/excel")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('client:read')")
    public ResponseEntity<byte[]> exportClientsExcel() {
        byte[] data = clientService.exportClientsToExcel();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=clients.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(data);
    }
}
