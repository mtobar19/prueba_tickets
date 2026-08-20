package com.soporte.tickets.mapper;

import com.soporte.tickets.dto.response.TicketResponse;
import com.soporte.tickets.entity.Categoria;
import com.soporte.tickets.entity.EstadoTicket;
import com.soporte.tickets.entity.Prioridad;
import com.soporte.tickets.entity.Rol;
import com.soporte.tickets.entity.Ticket;
import com.soporte.tickets.entity.Usuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TicketMapperTest {

    private final TicketMapper mapper = new TicketMapper();

    private Usuario usuario(Long id, String nombre, String email, Rol rol) {
        return Usuario.builder().id(id).nombre(nombre).email(email).rol(rol).build();
    }

    @Test
    @DisplayName("Mapea todos los campos de la entidad al DTO de respuesta")
    void deberiaMapearTodosLosCampos() {
        LocalDateTime ahora = LocalDateTime.now();
        Ticket ticket = Ticket.builder()
                .id(7L)
                .codigoTicket("TCK-2026-ABCD1234")
                .titulo("Impresora sin tinta")
                .descripcion("La impresora del piso 3 no imprime")
                .estado(EstadoTicket.EN_PROCESO)
                .prioridad(Prioridad.ALTA)
                .categoria(Categoria.HARDWARE)
                .usuario(usuario(1L, "Ana", "ana@test.com", Rol.USUARIO))
                .tecnico(usuario(2L, "Beto", "beto@test.com", Rol.SOPORTE))
                .solucion("Se cambio el toner")
                .resumenIa("Resumen IA: impresora")
                .etiquetasIa(List.of("HARDWARE"))
                .procesadoPorIa(true)
                .fechaLimite(ahora.plusHours(8))
                .fechaResolucion(ahora)
                .fechaCreacion(ahora.minusHours(1))
                .fechaActualizacion(ahora)
                .build();

        TicketResponse response = mapper.toResponse(ticket);

        assertEquals(7L, response.getId());
        assertEquals("TCK-2026-ABCD1234", response.getCodigoTicket());
        assertEquals("Impresora sin tinta", response.getTitulo());
        assertEquals("La impresora del piso 3 no imprime", response.getDescripcion());
        assertEquals(EstadoTicket.EN_PROCESO, response.getEstado());
        assertEquals(Prioridad.ALTA, response.getPrioridad());
        assertEquals(Categoria.HARDWARE, response.getCategoria());
        assertEquals(1L, response.getUsuarioSolicitanteId());
        assertEquals("Ana", response.getUsuarioSolicitanteNombre());
        assertEquals("ana@test.com", response.getUsuarioSolicitanteEmail());
        assertEquals(2L, response.getTecnicoAsignadoId());
        assertEquals("Beto", response.getTecnicoAsignadoNombre());
        assertEquals("beto@test.com", response.getTecnicoAsignadoEmail());
        assertEquals("Se cambio el toner", response.getSolucion());
        assertEquals("Resumen IA: impresora", response.getResumenIa());
        assertEquals(List.of("HARDWARE"), response.getEtiquetasIa());
        assertTrue(response.getProcesadoPorIa());
        assertEquals(ahora.plusHours(8), response.getFechaLimite());
        assertEquals(ahora, response.getFechaResolucion());
        assertFalse(response.getVencidoSLA());
    }

    @Test
    @DisplayName("Deja nulos los datos de usuario y técnico cuando no están asignados")
    void deberiaMapearRelacionesNulas() {
        Ticket ticket = Ticket.builder()
                .id(1L)
                .titulo("Sin relaciones")
                .descripcion("Ticket sin usuario ni tecnico")
                .estado(EstadoTicket.ABIERTO)
                .build();

        TicketResponse response = mapper.toResponse(ticket);

        assertNull(response.getUsuarioSolicitanteId());
        assertNull(response.getUsuarioSolicitanteNombre());
        assertNull(response.getUsuarioSolicitanteEmail());
        assertNull(response.getTecnicoAsignadoId());
        assertNull(response.getTecnicoAsignadoNombre());
        assertNull(response.getTecnicoAsignadoEmail());
    }

    @Test
    @DisplayName("Marca vencidoSLA cuando la fecha límite ya pasó")
    void deberiaMarcarVencidoSla() {
        Ticket ticket = Ticket.builder()
                .id(1L)
                .titulo("Vencido")
                .descripcion("Ticket vencido")
                .estado(EstadoTicket.ABIERTO)
                .fechaLimite(LocalDateTime.now().minusHours(1))
                .build();

        assertTrue(mapper.toResponse(ticket).getVencidoSLA());
    }

    @Test
    @DisplayName("Retorna null cuando la entidad es null")
    void deberiaRetornarNullConEntidadNula() {
        assertNull(mapper.toResponse(null));
    }

    @Test
    @DisplayName("Convierte listas de entidades preservando el orden")
    void deberiaMapearListaDeTickets() {
        Ticket primero = Ticket.builder().id(1L).titulo("Uno").descripcion("d").estado(EstadoTicket.ABIERTO).build();
        Ticket segundo = Ticket.builder().id(2L).titulo("Dos").descripcion("d").estado(EstadoTicket.ABIERTO).build();

        List<TicketResponse> responses = mapper.toListResponse(List.of(primero, segundo));

        assertEquals(2, responses.size());
        assertEquals(1L, responses.get(0).getId());
        assertEquals(2L, responses.get(1).getId());
    }

    @Test
    @DisplayName("Retorna lista vacía para entradas nulas o vacías")
    void deberiaRetornarListaVaciaParaEntradasVacias() {
        assertTrue(mapper.toListResponse(null).isEmpty());
        assertTrue(mapper.toListResponse(Collections.emptyList()).isEmpty());
    }
}
