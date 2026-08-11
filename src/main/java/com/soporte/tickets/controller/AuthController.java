package com.soporte.tickets.controller;

import com.soporte.tickets.dto.request.AuthRequest;
import com.soporte.tickets.dto.response.AuthResponse;
import com.soporte.tickets.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador REST para operaciones de Autenticación y Autorización.
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticación", description = "Endpoints para inicio de sesión y obtención de JWT")
public class AuthController {

    private final AuthService authService;

    // Endpoint para iniciar sesión y obtener un token JWT 
    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión", description = "Autentica al usuario con email y password, retornando un token JWT de acceso.")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody AuthRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }
}