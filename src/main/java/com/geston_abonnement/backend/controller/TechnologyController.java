package com.geston_abonnement.backend.controller;

import com.geston_abonnement.backend.model.dto.TechnologyDTO;
import com.geston_abonnement.backend.service.TechnologyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/technologies")
@RequiredArgsConstructor
@Tag(name = "Technology", description = "API de gestion des technologies")
@SecurityRequirement(name = "bearerAuth")
public class TechnologyController {
    private final TechnologyService technologyService;

    @GetMapping
    @Operation(summary = "Obtenir toutes les technologies")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('technology:read')")
    public ResponseEntity<List<TechnologyDTO>> getAll() {
        return ResponseEntity.ok(technologyService.getAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtenir une technologie par ID")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('technology:read')")
    public ResponseEntity<TechnologyDTO> getById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(technologyService.getById(id));
    }

    @PostMapping
    @Operation(summary = "Créer une nouvelle technologie")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('technology:create')")
    public ResponseEntity<TechnologyDTO> create(@RequestBody TechnologyDTO dto) {
        return ResponseEntity.ok(technologyService.create(dto));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Mettre à jour une technologie")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('technology:edit')")
    public ResponseEntity<TechnologyDTO> update(@PathVariable("id") Long id, @RequestBody TechnologyDTO dto) {
        return ResponseEntity.ok(technologyService.update(id, dto));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Basculer la disponibilité d'une technologie")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('technology:edit')")
    public ResponseEntity<TechnologyDTO> toggleStatus(@PathVariable("id") Long id, @RequestParam("disponible") boolean disponible) {
        return ResponseEntity.ok(technologyService.updateStatus(id, disponible));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une technologie")
    // @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('technology:delete')")
    public ResponseEntity<java.util.Map<String, String>> delete(@PathVariable("id") Long id) {
        String status = technologyService.delete(id);
        return ResponseEntity.ok(java.util.Map.of("status", status));
    }
}
