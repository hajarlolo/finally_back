package com.geston_abonnement.backend.model.dto;

import com.geston_abonnement.backend.model.entity.Permission;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleResponse {
    private Long id;
    private String name;
    private Set<Permission> permissions;
    private Long userCount;
}
