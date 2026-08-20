package com.soporte.tickets.exception;

import com.soporte.tickets.dto.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // Recurso No Encontrado (HTTP 404)
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return construir(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage(), request, ex);
    }

    // Argumentos Inválidos (HTTP 400)
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex, HttpServletRequest request) {
        return construir(HttpStatus.BAD_REQUEST, "BAD_REQUEST", ex.getMessage(), request, ex);
    }

    // Reglas de Negocio Violadas, ej. transición de estado no permitida (HTTP 409)
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalState(IllegalStateException ex, HttpServletRequest request) {
        return construir(HttpStatus.CONFLICT, "CONFLICT", ex.getMessage(), request, ex);
    }

    //  Fallo de Validaciones DTO - @Valid (HTTP 400)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errores.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        for (ObjectError objectError : ex.getBindingResult().getGlobalErrors()) {
            errores.put(objectError.getObjectName(), objectError.getDefaultMessage());
        }

        log.warn("Validación fallida en {}: {}", request.getRequestURI(), errores);

        ErrorResponse error = ErrorResponse.ofValidation(
                HttpStatus.BAD_REQUEST.value(),
                "VALIDATION_ERROR",
                "Uno o varios campos del formulario contienen errores de validación.",
                request.getRequestURI(),
                errores
        );

        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    // Violación de restricciones en parámetros anotados con @Validated (HTTP 400)
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(violacion ->
                errores.put(String.valueOf(violacion.getPropertyPath()), violacion.getMessage()));

        log.warn("Restricciones de validación incumplidas en {}: {}", request.getRequestURI(), errores);

        ErrorResponse error = ErrorResponse.ofValidation(
                HttpStatus.BAD_REQUEST.value(),
                "VALIDATION_ERROR",
                "Uno o varios parámetros de la petición no son válidos.",
                request.getRequestURI(),
                errores
        );

        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    // Parámetro obligatorio ausente (HTTP 400)
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParam(MissingServletRequestParameterException ex, HttpServletRequest request) {
        String mensaje = String.format("Falta el parámetro obligatorio '%s' de tipo %s.",
                ex.getParameterName(), ex.getParameterType());
        return construir(HttpStatus.BAD_REQUEST, "BAD_REQUEST", mensaje, request, ex);
    }

    // Tipo de parámetro incorrecto, ej. un enum inexistente (HTTP 400)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String tipoEsperado = ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "desconocido";
        String mensaje = String.format("El valor '%s' no es válido para el parámetro '%s' (se esperaba %s).",
                ex.getValue(), ex.getName(), tipoEsperado);
        return construir(HttpStatus.BAD_REQUEST, "BAD_REQUEST", mensaje, request, ex);
    }

    // Cuerpo de la petición ilegible o JSON malformado (HTTP 400)
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        return construir(HttpStatus.BAD_REQUEST, "BAD_REQUEST",
                "El cuerpo de la petición está ausente o no tiene un formato JSON válido.", request, ex);
    }

    // Método HTTP no soportado por el endpoint (HTTP 405)
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return construir(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", ex.getMessage(), request, ex);
    }

    // Ruta o recurso estático inexistente (HTTP 404)
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(NoResourceFoundException ex, HttpServletRequest request) {
        return construir(HttpStatus.NOT_FOUND, "NOT_FOUND",
                "No existe el recurso solicitado: " + request.getRequestURI(), request, ex);
    }

    // Credenciales de Login Incorrectas (HTTP 401)
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex, HttpServletRequest request) {
        log.warn("Intento de autenticación fallido en {}: {}", request.getRequestURI(), ex.getMessage());
        ErrorResponse error = ErrorResponse.of(
                HttpStatus.UNAUTHORIZED.value(),
                "UNAUTHORIZED",
                "Correo electrónico o contraseña incorrectos.",
                request.getRequestURI()
        );
        return new ResponseEntity<>(error, HttpStatus.UNAUTHORIZED);
    }

    // Cualquier otro fallo de autenticación, ej. usuario inexistente o token ausente (HTTP 401)
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
        log.warn("Autenticación rechazada en {}: {}", request.getRequestURI(), ex.getMessage());
        ErrorResponse error = ErrorResponse.of(
                HttpStatus.UNAUTHORIZED.value(),
                "UNAUTHORIZED",
                "No se pudo autenticar la petición. Inicie sesión nuevamente.",
                request.getRequestURI()
        );
        return new ResponseEntity<>(error, HttpStatus.UNAUTHORIZED);
    }

    // Acceso Prohibido por Roles - @PreAuthorize (HTTP 403)
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        log.warn("Acceso denegado en {}: {}", request.getRequestURI(), ex.getMessage());
        ErrorResponse error = ErrorResponse.of(
                HttpStatus.FORBIDDEN.value(),
                "FORBIDDEN",
                ex.getMessage() != null ? ex.getMessage() : "No tienes permisos suficientes para realizar esta acción.",
                request.getRequestURI()
        );
        return new ResponseEntity<>(error, HttpStatus.FORBIDDEN);
    }

    // Conflicto de integridad en base de datos, ej. clave duplicada (HTTP 409)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.error("Violación de integridad de datos en {}: ", request.getRequestURI(), ex);
        ErrorResponse error = ErrorResponse.of(
                HttpStatus.CONFLICT.value(),
                "CONFLICT",
                "La operación viola una restricción de integridad de los datos.",
                request.getRequestURI()
        );
        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }

    // Conflicto de concurrencia sobre la misma entidad - @Version (HTTP 409)
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLocking(OptimisticLockingFailureException ex, HttpServletRequest request) {
        log.warn("Conflicto de concurrencia optimista en {}: {}", request.getRequestURI(), ex.getMessage());
        ErrorResponse error = ErrorResponse.of(
                HttpStatus.CONFLICT.value(),
                "CONFLICT",
                "El registro fue modificado por otro usuario. Recargue los datos e intente de nuevo.",
                request.getRequestURI()
        );
        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }

    // Excepciones que ya declaran su propio código de estado HTTP
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleResponseStatus(ResponseStatusException ex, HttpServletRequest request) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        return construir(status, status.name(), ex.getReason(), request, ex);
    }

    // Captura de Errores Inesperados del Servidor (HTTP 500)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex, HttpServletRequest request) {
        log.error("Error no controlado en {}: ", request.getRequestURI(), ex);

        ErrorResponse error = ErrorResponse.of(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "INTERNAL_SERVER_ERROR",
                "Ocurrió un error interno en el servidor. Por favor intenta más tarde.",
                request.getRequestURI()
        );

        return new ResponseEntity<>(error, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    /**
     * Construye la respuesta de error dejando siempre rastro en el log:
     * los errores de cliente (4xx) se registran como advertencia y los de servidor con la traza completa.
     */
    private ResponseEntity<ErrorResponse> construir(HttpStatus status, String codigo, String mensaje,
                                                    HttpServletRequest request, Exception ex) {
        if (status.is5xxServerError()) {
            log.error("{} en {}: ", status.value(), request.getRequestURI(), ex);
        } else {
            log.warn("{} en {}: {} ({})", status.value(), request.getRequestURI(), mensaje,
                    ex.getClass().getSimpleName());
        }

        ErrorResponse error = ErrorResponse.of(
                status.value(),
                codigo,
                mensaje != null ? mensaje : status.getReasonPhrase(),
                request.getRequestURI()
        );

        return new ResponseEntity<>(error, status);
    }
}
