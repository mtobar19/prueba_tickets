package com.soporte.tickets.service.impl;

import com.soporte.tickets.dto.request.TicketCreateRequest;
import com.soporte.tickets.dto.response.TicketResponse;
import com.soporte.tickets.entity.*;
import com.soporte.tickets.exception.ResourceNotFoundException;
import com.soporte.tickets.mapper.TicketMapper;
import com.soporte.tickets.repository.TicketRepository;
import com.soporte.tickets.repository.UsuarioRepository;
import com.soporte.tickets.service.IaService;
import com.soporte.tickets.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@SuppressWarnings("all")
public class TicketServiceImpl implements TicketService {

    private final TicketRepository ticketRepository;
    private final UsuarioRepository usuarioRepository;
    private final IaService iaService;
    private final TicketMapper ticketMapper;

    @Override
    @Transactional
    public TicketResponse crearTicket(TicketCreateRequest request, String emailUsuario) {
        Usuario solicitante = usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", "email", emailUsuario));

        Ticket ticket = Ticket.builder()
                .titulo(request.getTitulo())
                .descripcion(request.getDescripcion())
                .categoria(request.getCategoria())
                .prioridad(Prioridad.MEDIA) 
                .estado(EstadoTicket.ABIERTO)
                .usuario(solicitante)
                .build();

        // 1. La IA prioriza y clasifica el ticket
        iaService.clasificarYEnriquecerTicket(ticket);

        // 2. Se asigna automáticamente si hay técnico disponible
        List<Usuario> tecnicosDisponibles = usuarioRepository.findTecnicosConMenosCarga();
        if (!tecnicosDisponibles.isEmpty()) {
            ticket.asignarTecnico(tecnicosDisponibles.get(0));
            
            // ✅ FORZAMOS QUE SE QUEDE EN ABIERTO tras la asignación
            ticket.setEstado(EstadoTicket.ABIERTO);
        }

        Ticket ticketGuardado = ticketRepository.save(ticket);
        return ticketMapper.toResponse(ticketGuardado);
    }

    @Override
    @Transactional(readOnly = true)
    public TicketResponse obtenerPorId(Long id) {
        Ticket ticket = ticketRepository.findByIdConRelaciones(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", "id", id));
        return ticketMapper.toResponse(ticket);
    }

    @Override
    @Transactional(readOnly = true)
    public TicketResponse obtenerPorId(Long id, String emailUsuario) {
        Ticket ticket = ticketRepository.findByIdConRelaciones(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", "id", id));

        Usuario usuario = usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", "email", emailUsuario));

        if (usuario.getRol() == null || !usuario.getRol().esPersonalTecnico()) {
            if (ticket.getUsuario() == null || !ticket.getUsuario().getId().equals(usuario.getId())) {
                throw new AccessDeniedException("No tienes permisos para consultar este ticket porque no te pertenece.");
            }
        }

        return ticketMapper.toResponse(ticket);
    }

    @Override
    @Transactional
    public TicketResponse actualizarTicket(Long id, TicketCreateRequest request) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", "id", id));

        ticket.setTitulo(request.getTitulo());
        ticket.setDescripcion(request.getDescripcion());
        ticket.setCategoria(request.getCategoria());

        iaService.clasificarYEnriquecerTicket(ticket);

        Ticket ticketActualizado = ticketRepository.save(ticket);
        return ticketMapper.toResponse(ticketActualizado);
    }

    @Override
    @Transactional
    public TicketResponse actualizarTicketPorUsuario(Long id, TicketCreateRequest request, String emailUsuario) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", "id", id));

        Usuario usuario = usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", "email", emailUsuario));

        // ✅ CORREGIDO: Usando el rol en singular de la entidad Usuario y métodos de dominio
        boolean esTecnicoAdmin = (usuario.getRol() != null && usuario.getRol().esPersonalTecnico())
                || (usuario.getRol() != null && usuario.getRol().name().contains("ADMIN"))
                || (usuario.getRol() != null && usuario.getRol().name().contains("SOPORTE"));

        // Si no es técnico ni admin, validamos estrictamente que el ticket le pertenezca
        if (!esTecnicoAdmin && !ticket.getUsuario().getId().equals(usuario.getId())) {
            throw new AccessDeniedException("No tienes permisos para modificar este ticket porque no te pertenece.");
        }

        ticket.setTitulo(request.getTitulo());
        ticket.setDescripcion(request.getDescripcion());
        ticket.setCategoria(request.getCategoria());

        iaService.clasificarYEnriquecerTicket(ticket);

        Ticket ticketActualizado = ticketRepository.save(ticket);
        return ticketMapper.toResponse(ticketActualizado);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TicketResponse> listarTickets(EstadoTicket estado, Categoria categoria, Prioridad prioridad, Long usuarioId, Pageable pageable) {
        return ticketRepository.filtrarTickets(estado, categoria, prioridad, usuarioId, pageable)
                .map(ticketMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TicketResponse> listarTicketsPorUsuario(String emailUsuario, Pageable pageable) {
        Usuario usuario = usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", "email", emailUsuario));
        return listarTickets(null, null, null, usuario.getId(), pageable);
    }

    @Override
    @Transactional
    public TicketResponse cambiarEstado(Long id, EstadoTicket nuevoEstado) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", "id", id));

        Usuario usuarioSistema = usuarioRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", "sistema", "No hay usuarios registrados"));

        ticket.cambiarEstado(nuevoEstado, usuarioSistema, "Cambio de estado automatizado");
        
        return ticketMapper.toResponse(ticketRepository.save(ticket));
    }

    @Override
    @Transactional
    public TicketResponse asignarTecnico(Long id, Long tecnicoId) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", "id", id));

        Usuario tecnico = usuarioRepository.findById(tecnicoId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", "id", tecnicoId));

        ticket.asignarTecnico(tecnico);

        Ticket ticketActualizado = ticketRepository.save(ticket);
        
        return ticketMapper.toResponse(ticketActualizado);
    }

    @Override
    @Transactional
    public void eliminarTicket(Long id) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", "id", id));
        
        ticket.setEliminado(true);
        ticketRepository.save(ticket);
    }
}