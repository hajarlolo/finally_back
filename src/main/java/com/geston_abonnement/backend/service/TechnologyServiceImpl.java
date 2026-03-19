package com.geston_abonnement.backend.service;

import com.geston_abonnement.backend.model.dto.TechnologyDTO;
import com.geston_abonnement.backend.model.entity.Technology;
import com.geston_abonnement.backend.repository.SubscriptionPlanRepository;
import com.geston_abonnement.backend.repository.TechnologyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class TechnologyServiceImpl implements TechnologyService {

    private final TechnologyRepository repository;
    private final SubscriptionPlanRepository subscriptionPlanRepository;
    private final AuditService auditService;

    @Override
    public List<TechnologyDTO> getAll() {
        return repository.findAll().stream()
                .map(TechnologyDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    public TechnologyDTO getById(Long id) {
        Technology tech = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Technology not found"));
        return TechnologyDTO.from(tech);
    }

    @Override
    public TechnologyDTO create(TechnologyDTO dto) {
        Technology tech = new Technology();
        updateEntity(tech, dto);
        tech = repository.save(tech);
        auditService.logInsert("service", tech.getId(), tech.getNom(), tech, "Création d'un nouveau service");
        return TechnologyDTO.from(tech);
    }

    @Override
    public TechnologyDTO update(Long id, TechnologyDTO dto) {
        Technology tech = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Technology not found"));

        Technology oldState = new Technology();
        copyTechState(tech, oldState);

        updateEntity(tech, dto);
        tech = repository.save(tech);

        auditService.logUpdate("service", tech.getId(), tech.getNom(), oldState, tech, "Mise à jour du service");
        return TechnologyDTO.from(tech);
    }

    @Override
    public TechnologyDTO updateStatus(Long id, boolean disponible) {
        Technology tech = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Technology not found"));

        Technology oldState = new Technology();
        copyTechState(tech, oldState);

        tech.setDisponible(disponible);

        tech = repository.save(tech);

        // 🔥 Better log depending on action
        if (!disponible) {
            auditService.logUpdate(
                    "service",
                    id,
                    tech.getNom(),
                    oldState,
                    tech,
                    "Archivage du service (disponible → false)");
        } else {
            auditService.logUpdate(
                    "service",
                    id,
                    tech.getNom(),
                    oldState,
                    tech,
                    "Réactivation du service (false → disponible)");
        }

        return TechnologyDTO.from(tech);
    }

    @Override
    public String delete(Long id) {
        Technology tech = repository.findById(id).orElse(null);

        if (tech == null) {
            return "NOT_FOUND";
        }

        boolean hasOffers = subscriptionPlanRepository.existsByTechnology_Id(id);

        if (hasOffers) {
            return "HAS_OFFERS_CANNOT_DELETE_USE_ARCHIVE";
        }

        auditService.logDelete(
                "service",
                id,
                tech.getNom(),
                tech,
                "Suppression du service (aucune offre liée)");

        repository.delete(tech);
        return "DELETED";
    }

    private void copyTechState(Technology source, Technology target) {
        target.setId(source.getId());
        target.setNom(source.getNom());
        target.setCategorie(source.getCategorie());
        target.setDescription(source.getDescription());
        target.setPhoto(source.getPhoto());
        target.setDisponible(source.getDisponible());
        target.setApiUrl(source.getApiUrl());
    }

    private void updateEntity(Technology tech, TechnologyDTO dto) {
        tech.setNom(dto.getNom());
        tech.setCategorie(dto.getCategorie());
        tech.setDescription(dto.getDescription());
        tech.setPhoto(dto.getPhoto());
        tech.setDisponible(dto.getDisponible() != null ? dto.getDisponible() : true);
        tech.setApiUrl(dto.getApiUrl());
    }
}