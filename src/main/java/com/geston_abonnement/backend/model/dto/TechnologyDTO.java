package com.geston_abonnement.backend.model.dto;

import com.geston_abonnement.backend.model.entity.Technology;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TechnologyDTO {
    private Long id;
    private String nom;
    private String categorie;
    private String description;
    private String photo;
    private Boolean disponible;
    private LocalDateTime createdAt;
    private String apiUrl;

    public static TechnologyDTO from(Technology tech) {
        if (tech == null) return null;
        return new TechnologyDTO(
                tech.getId(),
                tech.getNom(),
                tech.getCategorie(),
                tech.getDescription(),
                tech.getPhoto(),
                tech.getDisponible(),
                tech.getCreatedAt(),
                tech.getApiUrl()
        );
    }
}
