package com.soporte.tickets.exception;

import com.soporte.tickets.dto.response.ErrorResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/tickets/1");

    private ErrorResponse cuerpo(ResponseEntity<ErrorResponse> response, HttpStatus esperado) {
        assertEquals(esperado, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertNotNull(body.getTimestamp());
        assertEquals("/api/v1/tickets/1", body.getPath());
        assertEquals(esperado.value(), body.getStatus());
        return body;
    }

    @Test
    @DisplayName("Traduce ResourceNotFoundException a 404 conservando el mensaje")
    void deberiaManejarRecursoNoEncontrado() {
        ErrorResponse body = cuerpo(
                handler.handleResourceNotFound(new ResourceNotFoundException("Ticket", "id", 1L), request),
                HttpStatus.NOT_FOUND);

        assertEquals("NOT_FOUND", body.getError());
        assertTrue(body.getMessage().contains("Ticket no encontrado con id: '1'"));
    }

    @Test
    @DisplayName("Traduce IllegalArgumentException a 400")
    void deberiaManejarArgumentoInvalido() {
        ErrorResponse body = cuerpo(
                handler.handleIllegalArgument(new IllegalArgumentException("Rol invalido"), request),
                HttpStatus.BAD_REQUEST);

        assertEquals("BAD_REQUEST", body.getError());
        assertEquals("Rol invalido", body.getMessage());
    }

    @Test
    @DisplayName("Traduce errores de validación a 400 detallando los campos inválidos")
    void deberiaManejarErroresDeValidacion() throws Exception {
        BindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "ticketCreateRequest");
        bindingResult.addError(new FieldError("ticketCreateRequest", "titulo", "El título del ticket es obligatorio"));
        bindingResult.addError(new FieldError("ticketCreateRequest", "categoria", "La categoría es obligatoria"));
        Method metodo = GlobalExceptionHandlerTest.class.getDeclaredMethod("deberiaManejarErroresDeValidacion");
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(
                new org.springframework.core.MethodParameter(metodo, -1), bindingResult);

        ErrorResponse body = cuerpo(handler.handleValidation(ex, request), HttpStatus.BAD_REQUEST);

        assertEquals("VALIDATION_ERROR", body.getError());
        assertEquals(2, body.getDetallesCampos().size());
        assertEquals("El título del ticket es obligatorio", body.getDetallesCampos().get("titulo"));
        assertEquals("La categoría es obligatoria", body.getDetallesCampos().get("categoria"));
    }

    @Test
    @DisplayName("Traduce BadCredentialsException a 401 sin filtrar detalles internos")
    void deberiaManejarCredencialesInvalidas() {
        ErrorResponse body = cuerpo(
                handler.handleBadCredentials(new BadCredentialsException("hash mismatch"), request),
                HttpStatus.UNAUTHORIZED);

        assertEquals("UNAUTHORIZED", body.getError());
        assertEquals("Correo electrónico o contraseña incorrectos.", body.getMessage());
    }

    @Test
    @DisplayName("Traduce AccessDeniedException a 403")
    void deberiaManejarAccesoDenegado() {
        ErrorResponse body = cuerpo(
                handler.handleAccessDenied(new AccessDeniedException("sin permisos"), request),
                HttpStatus.FORBIDDEN);

        assertEquals("FORBIDDEN", body.getError());
        assertEquals("No tienes permisos suficientes para realizar esta acción.", body.getMessage());
    }

    @Test
    @DisplayName("Traduce excepciones no controladas a 500 con mensaje genérico")
    void deberiaManejarErrorInterno() {
        ErrorResponse body = cuerpo(
                handler.handleGenericException(new RuntimeException("NullPointer en capa X"), request),
                HttpStatus.INTERNAL_SERVER_ERROR);

        assertEquals("INTERNAL_SERVER_ERROR", body.getError());
        assertTrue(body.getMessage().contains("error interno"));
    }

    @Test
    @DisplayName("ResourceNotFoundException admite mensaje libre")
    void deberiaAceptarMensajeLibre() {
        assertEquals("No se encontró el ticket", new ResourceNotFoundException("No se encontró el ticket").getMessage());
    }
}
