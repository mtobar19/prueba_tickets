package com.soporte.tickets.controller;

import com.soporte.tickets.dto.request.AsignarTecnicoRequest;
import com.soporte.tickets.dto.request.TicketCreateRequest;
import com.soporte.tickets.dto.response.TicketResponse;
import com.soporte.tickets.entity.Categoria;
import com.soporte.tickets.entity.EstadoTicket;
import com.soporte.tickets.entity.Prioridad;
import com.soporte.tickets.service.TicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tickets")
@RequiredArgsConstructor
@Tag(name = "Tickets", description = "Endpoints para creación, consulta y gestión del ciclo de vida de los tickets de soporte.")
@SecurityRequirement(name = "bearerAuth")
public class TicketController {

    private final TicketService ticketService;
    
    @Operation(
        summary = "Crear nuevo ticket de soporte",
        description = "Registra un nuevo ticket en el sistema, extrae métricas de prioridad mediante IA y asigna automáticamente un técnico según disponibilidad."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Ticket creado exitosamente",
            content = @Content(schema = @Schema(implementation = TicketResponse.class))),
        @ApiResponse(responseCode = "400", description = "Petición inválida / Datos de entrada incorrectos", content = @Content),
        @ApiResponse(responseCode = "401", description = "No autorizado - Token JWT ausente o expirado", content = @Content)
    })
    @PostMapping
    @PreAuthorize("hasAnyAuthority('USUARIO', 'SOPORTE', 'ADMIN', 'ROLE_USUARIO', 'ROLE_SOPORTE', 'ROLE_ADMIN')")
    public ResponseEntity<TicketResponse> crearTicket(
            @Valid @RequestBody TicketCreateRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        TicketResponse response = ticketService.crearTicket(request, obtenerUsername(userDetails));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @Operation(
        summary = "Obtener un ticket por ID",
        description = "Devuelve el detalle completo del ticket incluyendo el usuario solicitante, técnico asignado y datos enriquecidos por IA."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Ticket encontrado exitosamente",
            content = @Content(schema = @Schema(implementation = TicketResponse.class))),
        @ApiResponse(responseCode = "404", description = "Ticket no encontrado con el ID especificado", content = @Content)
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('USUARIO', 'SOPORTE', 'ADMIN', 'ROLE_USUARIO', 'ROLE_SOPORTE', 'ROLE_ADMIN')")
    public ResponseEntity<TicketResponse> obtenerPorId(
            @Parameter(description = "ID numérico del ticket", example = "1")
            @PathVariable Long id) {

        TicketResponse response = ticketService.obtenerPorId(id);
        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Actualizar un ticket existente",
        description = "Permite modificar los datos principales de un ticket existente (restringido al usuario propietario o personal autorizado)."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Ticket actualizado exitosamente",
            content = @Content(schema = @Schema(implementation = TicketResponse.class))),
        @ApiResponse(responseCode = "400", description = "Datos de entrada incorrectos", content = @Content),
        @ApiResponse(responseCode = "403", description = "No autorizado para modificar este ticket", content = @Content),
        @ApiResponse(responseCode = "404", description = "Ticket no encontrado", content = @Content)
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('USUARIO', 'SOPORTE', 'ADMIN', 'ROLE_USUARIO', 'ROLE_SOPORTE', 'ROLE_ADMIN')")
    public ResponseEntity<TicketResponse> actualizarTicket(
            @Parameter(description = "ID numérico del ticket a actualizar", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody TicketCreateRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        // ✅ Pasamos el email del usuario para validar si es suyo (en caso de ser rol USUARIO)
        TicketResponse response = ticketService.actualizarTicketPorUsuario(id, request, obtenerUsername(userDetails));
        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Listar y filtrar tickets",
        description = "Permite consultar los tickets aplicando filtros opcionales por estado, categoría, prioridad y usuario solicitante, soportando paginación."
    )
    @GetMapping
    @PreAuthorize("hasAnyAuthority('SOPORTE', 'ADMIN', 'ROLE_SOPORTE', 'ROLE_ADMIN')")
    public ResponseEntity<Page<TicketResponse>> listarTickets(
            @RequestParam(required = false) EstadoTicket estado,
            @RequestParam(required = false) Categoria categoria,
            @RequestParam(required = false) Prioridad prioridad,
            @RequestParam(required = false) Long usuarioId,
            @PageableDefault(size = 10, sort = "fechaCreacion") Pageable pageable) {

        Page<TicketResponse> response = ticketService.listarTickets(estado, categoria, prioridad, usuarioId, pageable);
        return ResponseEntity.ok(response);
    }
 
    @Operation(
        summary = "Cambiar el estado de un ticket",
        description = "Aplica una transición de estado (ejemplo: ABIERTO -> EN_PROCESO -> RESUELTO) validando la máquina de estados del dominio."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Estado del ticket actualizado con éxito"),
        @ApiResponse(responseCode = "409", description = "Transición de estado no permitida"),
        @ApiResponse(responseCode = "404", description = "Ticket no encontrado")
    })
    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasAnyAuthority('SOPORTE', 'ADMIN', 'ROLE_SOPORTE', 'ROLE_ADMIN')")
    public ResponseEntity<TicketResponse> cambiarEstado(
            @Parameter(description = "ID del ticket", example = "1")
            @PathVariable Long id,
            @Parameter(description = "Nuevo estado del ticket", example = "EN_PROCESO")
            @RequestParam EstadoTicket estado) {

        TicketResponse response = ticketService.cambiarEstado(id, estado);
        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Asignar técnico a un ticket",
        description = "Asigna un usuario con rol SOPORTE a un ticket existente."
    )
    @PatchMapping("/{id}/asignar")
    @PreAuthorize("hasAnyAuthority('SOPORTE', 'ADMIN', 'ROLE_SOPORTE', 'ROLE_ADMIN')")
    public ResponseEntity<TicketResponse> asignarTecnico(
            @PathVariable Long id,
            @Valid @RequestBody AsignarTecnicoRequest request) {

        TicketResponse response = ticketService.asignarTecnico(id, request.getTecnicoId());
        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Eliminar un ticket (Soft Delete)",
        description = "Realiza una baja lógica del ticket cambiando su estado de visibilidad, accesible únicamente por administradores."
    )
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ROLE_ADMIN')")
    public ResponseEntity<Void> eliminarTicket(@PathVariable Long id) {
        ticketService.eliminarTicket(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Evita un NullPointerException (HTTP 500) cuando la petición llega sin usuario
     * autenticado: se responde 401 con el formato de error de la API.
     */
    private String obtenerUsername(UserDetails userDetails) {
        if (userDetails == null) {
            throw new AuthenticationCredentialsNotFoundException(
                    "No hay un usuario autenticado asociado a la petición.");
        }
        return userDetails.getUsername();
    }
}