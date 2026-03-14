package com.geston_abonnement.backend.service;

import com.geston_abonnement.backend.model.dto.TechnologyDTO;
import java.util.List;

public interface TechnologyService {
    List<TechnologyDTO> getAll();
    TechnologyDTO getById(Long id);
    TechnologyDTO create(TechnologyDTO dto);
    TechnologyDTO update(Long id, TechnologyDTO dto);
    TechnologyDTO updateStatus(Long id, boolean disponible);
    String delete(Long id);
}
