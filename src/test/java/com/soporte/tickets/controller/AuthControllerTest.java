package com.soporte.tickets.controller;

import com.soporte.tickets.dto.request.AuthRequest;
import com.soporte.tickets.dto.response.AuthResponse;
import com.soporte.tickets.service.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    private final AuthRequest request = AuthRequest.builder().email("ana@test.com").password("secreto").build();

    @Test
    @DisplayName("login responde 200 con el token generado por el servicio")
    void deberiaRetornarTokenEnLoginExitoso() {
        AuthResponse esperado = AuthResponse.builder().accessToken("jwt-token").email("ana@test.com").build();
        when(authService.login(request)).thenReturn(esperado);

        ResponseEntity<AuthResponse> response = authController.login(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(esperado, response.getBody());
    }

    @Test
    @DisplayName("login propaga el error de credenciales inválidas al manejador global")
    void deberiaPropagarCredencialesInvalidas() {
        when(authService.login(request)).thenThrow(new BadCredentialsException("Credenciales invalidas"));

        assertThrows(BadCredentialsException.class, () -> authController.login(request));
    }
}
