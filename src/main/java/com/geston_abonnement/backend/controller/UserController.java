package com.geston_abonnement.backend.controller;

import com.geston_abonnement.backend.model.dto.UserProfileDTO;
import com.geston_abonnement.backend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "User", description = "API de gestion des utilisateurs")
@SecurityRequirement(name = "bearerAuth")
public class UserController {
    private final UserService userService;

    @GetMapping("/profile")
    @Operation(summary = "Obtenir le profil de l'utilisateur connecté")
    @org.springframework.security.access.prepost.PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserProfileDTO> getProfile(Authentication authentication) {
        String email = authentication.getName();
        return ResponseEntity.ok(userService.getProfile(email));
    }

    @PutMapping("/profile")
    @Operation(summary = "Mettre à jour le profil de l'utilisateur connecté")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('profile:edit')")
    public ResponseEntity<UserProfileDTO> updateProfile(
            Authentication authentication,
            @RequestBody UserProfileDTO profileDTO) {
        String email = authentication.getName();
        return ResponseEntity.ok(userService.updateProfile(email, profileDTO));
    }

    @PostMapping("/updatepass")
    @Operation(summary = "Modifier le mot de passe")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('profile:edit')")
    public ResponseEntity<Void> updatePassword(
            Authentication authentication,
            @RequestBody com.geston_abonnement.backend.model.dto.ChangePasswordRequest request) {
        String email = authentication.getName();
        userService.updatePassword(email, request.getOldPassword(), request.getNewPassword());
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('user:edit')")
    @Operation(summary = "Modifier un utilisateur par ID (Admin)")
    public ResponseEntity<UserProfileDTO> modifier(
            @PathVariable("id") Long id,
            @RequestBody UserProfileDTO profileDTO) {
        return ResponseEntity.ok(userService.update(id, profileDTO));
    }

    @DeleteMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('user:delete')")
    @Operation(summary = "Supprimer un utilisateur (Admin)")
    public ResponseEntity<Void> supprimer(@PathVariable("id") Long id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('user:create')")
    @Operation(summary = "Créer un nouvel utilisateur (Admin)")
    public ResponseEntity<UserProfileDTO> create(@RequestBody @Valid com.geston_abonnement.backend.model.dto.RegisterRequest request) {
        return ResponseEntity.ok(userService.createUser(request));
    }

    @GetMapping
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('user:read')")
    @Operation(summary = "Obtenir la liste de tous les utilisateurs (Admin)")
    public ResponseEntity<java.util.List<com.geston_abonnement.backend.model.dto.UserProfileDTO>> getAll() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('user:read')")
    @Operation(summary = "Obtenir les détails d'un utilisateur par ID (Admin)")
    public ResponseEntity<UserProfileDTO> getUserById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }
}




