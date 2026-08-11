package com.soporte.tickets.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * DTO estándar para la representación uniforme de errores de la API REST.
 * Sigue los alineamientos del estándar RFC 7807 (Problem Details for HTTP APIs).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
@JsonInclude(JsonInclude.Include.NON_NULL) // Omite atributos nulos en la respuesta JSON final
public class ErrorResponse {

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    private int status;
    private String error;
    private String message;
    private String path;

    // Detalle estructurado para errores de validación de Bean Validation (@Valid)
    private Map<String, String> detallesValidacion;

    /**
     * Método de fábrica estático para errores genéricos sin detalle de campos.
     */
    public static ErrorResponse of(int status, String error, String message, String path) {
        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(status)
                .error(error)
                .message(message)
                .path(path)
                .build();
    }

    /**
     * Método de fábrica estático para errores de validación de campos.
     */
    public static ErrorResponse ofValidation(int status, String error, String message, String path, Map<String, String> detallesValidacion) {
        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(status)
                .error(error)
                .message(message)
                .path(path)
                .detallesValidacion(detallesValidacion)
                .build();
    }
    private Map<String, String> detallesCampos;
}