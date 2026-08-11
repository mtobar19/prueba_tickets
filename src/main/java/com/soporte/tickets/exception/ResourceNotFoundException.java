package com.soporte.tickets.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Excepción personalizada para lanzar cuando un recurso
 * solicitado no existe en la base de datos (HTTP 404).
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class ResourceNotFoundException extends RuntimeException {

    // Constructor básico (el que ya tienes)
    public ResourceNotFoundException(String message) {
        super(message);
    }

    // Constructor sobrecargado para formatear mensajes automáticamente
    public ResourceNotFoundException(String recurso, String campo, Object valor) {
        super(String.format("%s no encontrado con %s: '%s'", recurso, campo, valor));
    }
}