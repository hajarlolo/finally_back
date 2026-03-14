package com.geston_abonnement.backend.service;

import com.geston_abonnement.backend.model.dto.UserProfileDTO;

public interface UserService {
    UserProfileDTO getProfile(String email);
    UserProfileDTO updateProfile(String email, UserProfileDTO profileDTO);
    UserProfileDTO update(Long id, UserProfileDTO userProfileDTO);
    void delete(Long id);
    java.util.List<UserProfileDTO> getAllUsers();
    UserProfileDTO getUserById(Long id);
    void updatePassword(String email, String oldPassword, String newPassword);
    UserProfileDTO createUser(com.geston_abonnement.backend.model.dto.RegisterRequest request);
}




