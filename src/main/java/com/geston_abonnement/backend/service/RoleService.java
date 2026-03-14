package com.geston_abonnement.backend.service;

import com.geston_abonnement.backend.model.dto.RoleResponse;
import com.geston_abonnement.backend.model.entity.Permission;
import com.geston_abonnement.backend.model.entity.Role;
import com.geston_abonnement.backend.repository.PermissionRepository;
import com.geston_abonnement.backend.repository.RoleRepository;
import com.geston_abonnement.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRepository userRepository;

    public List<RoleResponse> getAllRoles() {
        return roleRepository.findAll().stream()
            .map(role -> RoleResponse.builder()
                    .id(role.getId())
                    .name(role.getName())
                    .permissions(role.getPermissions())
                    .userCount(userRepository.countByRole(role))
                    .build())
            .collect(Collectors.toList());
    }

    public List<Permission> getAllPermissions() {
        return permissionRepository.findAll();
    }

    @Transactional
    public Role createRole(String name, List<String> permissionNames) {
        if (roleRepository.findByName(name).isPresent()) {
            throw new RuntimeException("Role already exists: " + name);
        }

        Role role = new Role();
        role.setName(name);

        Set<Permission> permissions = new HashSet<>();
        for (String permName : permissionNames) {
            Permission perm = permissionRepository.findByName(permName)
                    .orElseThrow(() -> new RuntimeException("Permission not found: " + permName));
            permissions.add(perm);
        }
        role.setPermissions(permissions);

        return roleRepository.save(role);
    }

    @Transactional
    public Role updateRole(Long roleId, String name, List<String> permissionNames) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new RuntimeException("Role not found with id: " + roleId));

        role.setName(name);

        Set<Permission> permissions = new HashSet<>();
        for (String permName : permissionNames) {
            Permission perm = permissionRepository.findByName(permName)
                    .orElseThrow(() -> new RuntimeException("Permission not found: " + permName));
            permissions.add(perm);
        }
        role.setPermissions(permissions);

        return roleRepository.save(role);
    }
    
    @Transactional
    public void deleteRole(Long roleId) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new RuntimeException("Role not found with id: " + roleId));

        long userCount = userRepository.countByRole(role);
        if (userCount > 0) {
            throw new RuntimeException("Impossible de supprimer ce rôle car il est assigné à " + userCount + " utilisateur(s).");
        }

        roleRepository.delete(role);
    }
}
