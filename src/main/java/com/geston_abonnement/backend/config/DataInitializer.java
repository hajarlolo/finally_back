package com.geston_abonnement.backend.config;

import com.geston_abonnement.backend.model.entity.User;
import com.geston_abonnement.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {
    private final org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final com.geston_abonnement.backend.repository.TechnologyRepository technologyRepository;
    private final com.geston_abonnement.backend.repository.SubscriptionPlanRepository planRepository;
    private final com.geston_abonnement.backend.repository.RoleRepository roleRepository;
    private final com.geston_abonnement.backend.repository.PermissionRepository permissionRepository;

    @Override
    public void run(String... args) {


        // Initialize Permissions first (needed for Roles)
        // Permissions pour les offres
        initializePermission("offer:read", "Can view offers");
        initializePermission("offer:create", "Can create offers");
        initializePermission("offer:edit", "Can edit offers");
        initializePermission("offer:delete", "Can delete offers");
        
        // Permissions pour les utilisateurs
        initializePermission("user:read", "Can view users");
        initializePermission("user:create", "Can create users");
        initializePermission("user:edit", "Can edit users");
        initializePermission("user:delete", "Can delete users");
        
        // Permissions pour les abonnements
        initializePermission("subscription:read", "Can view subscriptions");
        initializePermission("subscription:create", "Can create subscriptions");
        initializePermission("subscription:edit", "Can edit subscriptions");
        initializePermission("subscription:delete", "Can delete subscriptions");
        
        // Permissions pour les technologies
        initializePermission("technology:read", "Can view technologies");
        initializePermission("technology:create", "Can create technologies");
        initializePermission("technology:edit", "Can edit technologies");
        initializePermission("technology:delete", "Can delete technologies");
        
        // Permissions pour les clients
        initializePermission("client:read", "Can view clients");
        initializePermission("client:create", "Can create clients");
        initializePermission("client:edit", "Can edit clients");
        initializePermission("client:delete", "Can delete clients");
        
        // Permission dashboard
        initializePermission("dashboard:read", "Can view dashboard");

        // Permission audit
        initializePermission("audit:read", "Can view audit logs");

        // Permission history
        initializePermission("history:read", "Can view version history");
        
        // Permission profile (Access for all authenticated users)
        initializePermission("profile:read", "Can view own profile");
        initializePermission("profile:edit", "Can modify own profile");

        // Initialize Roles
        com.geston_abonnement.backend.model.entity.Role adminRole = initializeRole("ADMIN", 
            java.util.List.of(
                "dashboard:read", "profile:read", "profile:edit",
                "offer:read", "offer:create", "offer:edit", "offer:delete", 
                "user:read", "user:create", "user:edit", "user:delete",
                "subscription:read", "subscription:create", "subscription:edit", "subscription:delete",
                "technology:read", "technology:create", "technology:edit", "technology:delete",
                "client:read", "client:create", "client:edit", "client:delete",
                "audit:read", "history:read"
            )
        );


        // Migration: Users role (Enums) -> role_id (FK)
        try {
            // Check if 'role' column exists using metadata or just try query
            Integer roleColCount = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'gestion_abonnement' AND TABLE_NAME = 'users' AND COLUMN_NAME = 'role'",
                Integer.class
            );

            if (roleColCount != null && roleColCount > 0) {
                 System.out.println("Processing User Role Migration...");
                 // Update role_id based on role string (role column)
                 // Map string 'ADMIN' to corresponding Role ID
                 jdbcTemplate.update("UPDATE users u SET u.role_id = ? WHERE u.role = 'ADMIN' AND u.role_id IS NULL", adminRole.getId());
                 
                 System.out.println("✅ Migrated existing admin users to new Role structure.");
            }
        } catch (Exception e) {
             System.out.println("ℹ️ User Role Migration skipped or failed: " + e.getMessage());
        }

        // Créer un utilisateur de test s'il n'existe pas
        if (!userRepository.existsByEmail("admin@test.com")) {
            User admin = new User();
            admin.setEmail("admin@test.com");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setFirstName("Admin");
            admin.setLastName("Test");
            admin.setPhone("0600112233");
            admin.setEnabled(true);
            admin.setEmailVerified(true);
            admin.setCreatedAt(LocalDateTime.now());
            admin.setUpdatedAt(LocalDateTime.now());
            admin.setRole(adminRole); // Assign Role Entity
            userRepository.save(admin);
            System.out.println("✅ Utilisateur admin créé: admin@test.com / admin123");
        }
        
        // ... (Keep Technology and Plan initialization)
        if (technologyRepository.count() == 0) {
            com.geston_abonnement.backend.model.entity.Technology javaTech = new com.geston_abonnement.backend.model.entity.Technology();
            javaTech.setNom("Java Spring Boot");
            javaTech.setCategorie("Backend");
            javaTech.setDescription("Framework Java pour applications d'entreprise");
            javaTech.setDisponible(true);
            javaTech.setCreatedAt(LocalDateTime.now());
            javaTech = technologyRepository.save(javaTech);

            com.geston_abonnement.backend.model.entity.Technology angularTech = new com.geston_abonnement.backend.model.entity.Technology();
            angularTech.setNom("Angular");
            angularTech.setCategorie("Frontend");
            angularTech.setDescription("Framework TypeScript pour le web");
            angularTech.setDisponible(true);
            angularTech.setCreatedAt(LocalDateTime.now());
            angularTech = technologyRepository.save(angularTech);

            System.out.println("✅ Technologies initiales créées");

            // Créer des plans pour ces technologies
            if (planRepository.count() == 0) {
                com.geston_abonnement.backend.model.entity.SubscriptionPlan basicPlan = new com.geston_abonnement.backend.model.entity.SubscriptionPlan();
                basicPlan.setName("Plan Basique");
                basicPlan.setDescription("Accès limité aux ressources");
                basicPlan.setPrice(new java.math.BigDecimal("29.99"));
                basicPlan.setDuration(30);
                basicPlan.setType(com.geston_abonnement.backend.model.enums.SubscriptionType.Test);
                basicPlan.setNbuser(5);
                basicPlan.setActive(true);
                basicPlan.setTechnology(javaTech);
                basicPlan.setCreatedAt(LocalDateTime.now());
                basicPlan.setCommercialStartDate(java.time.LocalDate.now());
                basicPlan.setCommercialEndDate(java.time.LocalDate.now().plusYears(1));
                planRepository.save(basicPlan);

                com.geston_abonnement.backend.model.entity.SubscriptionPlan premiumPlan = new com.geston_abonnement.backend.model.entity.SubscriptionPlan();
                premiumPlan.setName("Plan Premium");
                premiumPlan.setDescription("Accès complet et support prioritaire");
                premiumPlan.setPrice(new java.math.BigDecimal("99.99"));
                premiumPlan.setDuration(1);
                premiumPlan.setType(com.geston_abonnement.backend.model.enums.SubscriptionType.Fonctionnel);
                premiumPlan.setNbuser(50);
                premiumPlan.setActive(true);
                premiumPlan.setTechnology(javaTech);
                premiumPlan.setCreatedAt(LocalDateTime.now());
                premiumPlan.setCommercialStartDate(java.time.LocalDate.now());
                premiumPlan.setCommercialEndDate(java.time.LocalDate.now().plusYears(1));
                planRepository.save(premiumPlan);

                System.out.println("✅ Plans d'abonnement initiaux créés");
            }
        }
    }
    
    @org.springframework.transaction.annotation.Transactional
    protected com.geston_abonnement.backend.model.entity.Permission initializePermission(String name, String description) {
        return permissionRepository.findByName(name).orElseGet(() -> {
            com.geston_abonnement.backend.model.entity.Permission p = new com.geston_abonnement.backend.model.entity.Permission();
            p.setName(name);
            p.setDescription(description);
            return permissionRepository.save(p);
        });
    }

    @org.springframework.transaction.annotation.Transactional
    protected com.geston_abonnement.backend.model.entity.Role initializeRole(String name, java.util.List<String> permissionNames) {
        com.geston_abonnement.backend.model.entity.Role r = roleRepository.findByName(name)
            .orElse(new com.geston_abonnement.backend.model.entity.Role());
        
        if (r.getId() == null) {
            r.setName(name);
        }
        
        java.util.Set<com.geston_abonnement.backend.model.entity.Permission> perms = new java.util.HashSet<>();
        for (String pName : permissionNames) {
            permissionRepository.findByName(pName).ifPresent(perms::add);
        }
        r.setPermissions(perms);
        
        return roleRepository.save(r);
    }
}
