package com.geston_abonnement.backend.service;

import com.geston_abonnement.backend.model.dto.RegisterRequest;
import com.geston_abonnement.backend.model.dto.UserProfileDTO;
import com.geston_abonnement.backend.model.entity.User;
import com.geston_abonnement.backend.repository.UserRepository;
import com.geston_abonnement.backend.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuditService auditService;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserProfileDTO getProfile(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return UserProfileDTO.from(user);
    }

    @Override
    public UserProfileDTO updateProfile(String email, UserProfileDTO profileDTO) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        User oldUser = new User();
        oldUser.setFirstName(user.getFirstName());
        oldUser.setLastName(user.getLastName());
        oldUser.setPhone(user.getPhone());
        oldUser.setPhoto(user.getPhoto());

        user.setFirstName(profileDTO.getFirstName());
        user.setLastName(profileDTO.getLastName());
        user.setPhone(profileDTO.getPhone());
        user.setPhoto(profileDTO.getPhoto());

        user = userRepository.save(user);
        auditService.logUpdate("user", user.getId(), user.getFirstName() + " " + user.getLastName(), oldUser, user, "Mise à jour du profil par l'utilisateur");
        return UserProfileDTO.from(user);
    }

    @Override
    public UserProfileDTO update(Long id, UserProfileDTO userProfileDTO) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Snapshot for audit
        User oldUser = new User();
        oldUser.setFirstName(user.getFirstName());
        oldUser.setLastName(user.getLastName());
        oldUser.setPhone(user.getPhone());
        oldUser.setEmail(user.getEmail());
        oldUser.setPhoto(user.getPhoto());
        oldUser.setEnabled(user.getEnabled());
        oldUser.setRole(user.getRole());

        user.setFirstName(userProfileDTO.getFirstName());
        user.setLastName(userProfileDTO.getLastName());
        user.setPhone(userProfileDTO.getPhone());
        user.setEmail(userProfileDTO.getEmail());
        user.setPhoto(userProfileDTO.getPhoto());
        
        if (userProfileDTO.getEnabled() != null) {
            user.setEnabled(userProfileDTO.getEnabled());
        }

        if (userProfileDTO.getRole() != null) {
            com.geston_abonnement.backend.model.entity.Role role = roleRepository.findByName(userProfileDTO.getRole())
                    .orElseThrow(() -> new RuntimeException("Role not found: " + userProfileDTO.getRole()));
            user.setRole(role);
        }

        user = userRepository.save(user);
        auditService.logUpdate("user", user.getId(), user.getFirstName() + " " + user.getLastName(), oldUser, user, "Modification des informations utilisateur par un admin");
        return UserProfileDTO.from(user);
    }

    @Override
    public void delete(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        // Log before deletion for archive
        auditService.logDelete("user", id, user.getFirstName() + " " + user.getLastName(), user, "Suppression définitive de l'utilisateur");
        
        userRepository.deleteById(id);
    }

    @Override
    public java.util.List<UserProfileDTO> getAllUsers() {
        return userRepository.findAll().stream()
                .map(UserProfileDTO::from)
                .collect(java.util.stream.Collectors.toList());
    }


    @Override
    public UserProfileDTO getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return UserProfileDTO.from(user);
    }

    @Override
    public void updatePassword(String email, String oldPassword, String newPassword) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new RuntimeException("Ancien mot de passe incorrect");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        auditService.logUpdate("user", user.getId(), user.getFirstName() + " " + user.getLastName(), 
                Map.of("password", "********"), 
                Map.of("password", "********"), 
                "Modification du mot de passe");
    }

    @Override
    public UserProfileDTO createUser(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setPhone(request.getPhone());
        user.setEnabled(true);
        user.setEmailVerified(false);
        
        // If roleId is provided, use it; otherwise default to USER role
        com.geston_abonnement.backend.model.entity.Role role;
        if (request.getRoleId() != null) {
            role = roleRepository.findById(request.getRoleId())
                 .orElseThrow(() -> new RuntimeException("Role not found with ID: " + request.getRoleId()));
        } else {
            // Default to ADMIN role if not specified (since USER/CLIENT roles are removed)
            role = roleRepository.findByName("ADMIN")
                 .orElseThrow(() -> new RuntimeException("Default ADMIN role not found in database"));
        }
        user.setRole(role);

        user = userRepository.save(user);
        auditService.logInsert("user", user.getId(), user.getFirstName() + " " + user.getLastName(), user, "Création d'un nouvel utilisateur par admin");
        
        return UserProfileDTO.from(user);
    }
}
