package com.soporte.tickets.service;

import com.soporte.tickets.dto.request.AuthRequest;
import com.soporte.tickets.dto.response.AuthResponse;

public interface AuthService {
    AuthResponse login(AuthRequest request);
}