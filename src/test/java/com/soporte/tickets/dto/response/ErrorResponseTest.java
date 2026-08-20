package com.soporte.tickets.dto.response;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ErrorResponseTest {

    @Test
    @DisplayName("of construye un error genérico con timestamp")
    void deberiaConstruirErrorGenerico() {
        ErrorResponse error = ErrorResponse.of(404, "NOT_FOUND", "No existe", "/api/v1/tickets/9");

        assertEquals(404, error.getStatus());
        assertEquals("NOT_FOUND", error.getError());
        assertEquals("No existe", error.getMessage());
        assertEquals("/api/v1/tickets/9", error.getPath());
        assertNotNull(error.getTimestamp());
        assertNull(error.getDetallesValidacion());
    }

    @Test
    @DisplayName("ofValidation incluye el detalle de los campos inválidos")
    void deberiaConstruirErrorDeValidacion() {
        ErrorResponse error = ErrorResponse.ofValidation(400, "VALIDATION_ERROR", "Campos invalidos",
                "/api/v1/tickets", Map.of("titulo", "obligatorio"));

        assertEquals(400, error.getStatus());
        assertEquals(Map.of("titulo", "obligatorio"), error.getDetallesValidacion());
    }

    @Test
    @DisplayName("toString expone los datos del error para trazabilidad")
    void deberiaIncluirDatosEnToString() {
        String texto = ErrorResponse.of(500, "INTERNAL_SERVER_ERROR", "Fallo", "/x").toString();

        assertFalse(texto.isBlank());
        assertEquals(true, texto.contains("INTERNAL_SERVER_ERROR"));
    }
}
