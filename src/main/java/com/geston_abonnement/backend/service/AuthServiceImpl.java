package com.geston_abonnement.backend.service;

import com.geston_abonnement.backend.model.dto.AuthResponse;
import com.geston_abonnement.backend.model.dto.LoginRequest;
import com.geston_abonnement.backend.model.dto.RegisterRequest;
import com.geston_abonnement.backend.model.entity.User;
import com.geston_abonnement.backend.repository.UserRepository;
import com.geston_abonnement.backend.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthServiceImpl implements AuthService {
    private final UserRepository userRepository;
    private final com.geston_abonnement.backend.repository.RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;

    @Override
    public AuthResponse register(RegisterRequest request) {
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
        
        com.geston_abonnement.backend.model.entity.Role role = roleRepository.findByName("ADMIN")
            .orElseThrow(() -> new RuntimeException("Default role ADMIN not initialized in database"));
        user.setRole(role);

        user = userRepository.save(user);

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        String token = tokenProvider.generateToken(authentication);

        java.util.List<String> permissions = new java.util.ArrayList<>();
        if (user.getRole().getPermissions() != null) {
            user.getRole().getPermissions().forEach(p -> permissions.add(p.getName()));
        }

        return new AuthResponse(
                token,
                "Bearer",
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getPhoto(),
                user.getPhone(),
                user.getRole().getName(),
                permissions
        );
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        String token = tokenProvider.generateToken(authentication);
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        String role = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("ADMIN")
                .replace("ROLE_", "");

        java.util.List<String> permissions = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(auth -> !auth.startsWith("ROLE_"))
                .collect(java.util.stream.Collectors.toList());

        return new AuthResponse(
                token,
                "Bearer",
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getPhoto(),
                user.getPhone(),
                role,
                permissions
        );
    }
}




