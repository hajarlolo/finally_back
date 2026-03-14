package com.geston_abonnement.backend.service;

import com.geston_abonnement.backend.model.dto.AuthResponse;
import com.geston_abonnement.backend.model.dto.LoginRequest;
import com.geston_abonnement.backend.model.dto.RegisterRequest;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
}




