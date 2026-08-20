package com.soporte.tickets.service;

import com.soporte.tickets.dto.request.TicketCreateRequest;
import com.soporte.tickets.dto.response.TicketResponse;
import com.soporte.tickets.entity.Categoria;
import com.soporte.tickets.entity.EstadoTicket;
import com.soporte.tickets.entity.Prioridad;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TicketService {
    TicketResponse crearTicket(TicketCreateRequest request, String emailUsuario);
    TicketResponse obtenerPorId(Long id);
    TicketResponse obtenerPorId(Long id, String emailUsuario);
    TicketResponse actualizarTicket(Long id, TicketCreateRequest request);
    TicketResponse actualizarTicketPorUsuario(Long id, TicketCreateRequest request, String emailUsuario); // ✅ Añadido para validar seguridad y propiedad del ticket
    Page<TicketResponse> listarTickets(EstadoTicket estado, Categoria categoria, Prioridad prioridad, Long usuarioId, Pageable pageable);
    Page<TicketResponse> listarTicketsPorUsuario(String emailUsuario, Pageable pageable);
    TicketResponse cambiarEstado(Long id, EstadoTicket nuevoEstado);
    TicketResponse asignarTecnico(Long id, Long tecnicoId);
    void eliminarTicket(Long id);
}