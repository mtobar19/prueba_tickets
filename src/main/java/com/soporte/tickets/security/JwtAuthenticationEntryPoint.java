package com.soporte.tickets.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.soporte.tickets.dto.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Componente que captura los intentos de acceso no autorizados (HTTP 401)
 * y responde con la estructura JSON estándar RFC 7807 (ErrorResponse).
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request, 
                         HttpServletResponse response, 
                         AuthenticationException authException) throws IOException {

        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

        ErrorResponse errorDetails = ErrorResponse.of(
                HttpStatus.UNAUTHORIZED.value(),
                "UNAUTHORIZED",
                "Acceso denegado. Debe proporcionar un token JWT válido para acceder a este recurso.",
                request.getRequestURI()
        );

        objectMapper.writeValue(response.getOutputStream(), errorDetails);
    }
}