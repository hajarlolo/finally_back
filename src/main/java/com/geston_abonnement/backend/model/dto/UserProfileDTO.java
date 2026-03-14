package com.geston_abonnement.backend.model.dto;

import com.geston_abonnement.backend.model.entity.User;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileDTO {
    private Long id;
    private String email;
    private String firstName;
    private String lastName;
    private String phone;
    private Boolean emailVerified;
    private LocalDateTime createdAt;
    private String photo;
    private String role; // Added role field
    private Boolean enabled; // Added enabled field

    public static UserProfileDTO from(User user) {
        return new UserProfileDTO(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getPhone(),
                user.getEmailVerified(),
                user.getCreatedAt(),
                user.getPhoto(),
                user.getRole() != null ? user.getRole().getName() : null,
                user.getEnabled()
        );
    }
}
