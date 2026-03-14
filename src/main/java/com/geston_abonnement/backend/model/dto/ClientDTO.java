package com.geston_abonnement.backend.model.dto;

import com.geston_abonnement.backend.model.entity.Client;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClientDTO {
    private Long id;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères")
    private String nom;

    private String adresse;

    @Size(max = 100, message = "Le secteur ne doit pas dépasser 100 caractères")
    private String secteur;

    private String photo;

    @Email(message = "Format d'email invalide")
    @Size(max = 255, message = "L'email ne doit pas dépasser 255 caractères")
    private String email;

    @Size(max = 20, message = "Le numéro de téléphone ne doit pas dépasser 20 caractères")
    private String tel;

    private Boolean statut;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ClientDTO from(Client client) {
        if (client == null) return null;
        return new ClientDTO(
                client.getId(),
                client.getNom(),
                client.getAdresse(),
                client.getSecteur(),
                client.getPhoto(),
                client.getEmail(),
                client.getTel(),
                client.getStatut(),
                client.getCreatedAt(),
                client.getUpdatedAt()
        );
    }
}
