package com.soporte.tickets.mapper;

import com.soporte.tickets.dto.response.TicketResponse;
import com.soporte.tickets.entity.Ticket;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * Componente Mapper desacoplado para transformar entidades de dominio Ticket 
 * hacia DTOs de respuesta HTTP.
 */
@Component
public class TicketMapper {

    /**
     * Mapea una entidad Ticket a TicketResponse alineado con las reglas del dominio.
     */
    public TicketResponse toResponse(Ticket ticket) {
        if (ticket == null) {
            return null;
        }

        return TicketResponse.builder()
                .id(ticket.getId())
                .codigoTicket(ticket.getCodigoTicket())
                .titulo(ticket.getTitulo())
                .descripcion(ticket.getDescripcion())
                .estado(ticket.getEstado())
                .prioridad(ticket.getPrioridad())
                .categoria(ticket.getCategoria())
                
                // Mapeo del Usuario Solicitante
                .usuarioSolicitanteId(ticket.getUsuario() != null ? ticket.getUsuario().getId() : null)
                .usuarioSolicitanteNombre(ticket.getUsuario() != null ? ticket.getUsuario().getNombre() : null)
                .usuarioSolicitanteEmail(ticket.getUsuario() != null ? ticket.getUsuario().getEmail() : null)
                
                // Mapeo del Técnico Asignado
                .tecnicoAsignadoId(ticket.getTecnico() != null ? ticket.getTecnico().getId() : null)
                .tecnicoAsignadoNombre(ticket.getTecnico() != null ? ticket.getTecnico().getNombre() : null)
                .tecnicoAsignadoEmail(ticket.getTecnico() != null ? ticket.getTecnico().getEmail() : null)
                
                // Solución e Integración IA
                .solucion(ticket.getSolucion())
                .resumenIa(ticket.getResumenIa())
                .etiquetasIa(ticket.getEtiquetasIa())
                .procesadoPorIa(ticket.getProcesadoPorIa())
                
                // Tiempos y Control de SLA
                .fechaLimite(ticket.getFechaLimite())
                .fechaResolucion(ticket.getFechaResolucion())
                .vencidoSLA(ticket.estaVencidoSLA())
                .fechaCreacion(ticket.getFechaCreacion())
                .fechaActualizacion(ticket.getFechaActualizacion())
                .build();
    }

    /**
     * Convierte de forma masiva una lista de entidades Ticket a DTOs TicketResponse.
     */
    public List<TicketResponse> toListResponse(List<Ticket> tickets) {
        if (tickets == null || tickets.isEmpty()) {
            return Collections.emptyList();
        }

        return tickets.stream()
                .map(this::toResponse)
                .toList();
    }
}