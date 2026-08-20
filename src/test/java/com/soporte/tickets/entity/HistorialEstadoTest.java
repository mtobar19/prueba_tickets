package com.soporte.tickets.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class HistorialEstadoTest {

    private final Usuario usuario = Usuario.builder().id(1L).email("beto@test.com").rol(Rol.SOPORTE).build();

    @Test
    @DisplayName("crear construye el registro de auditoría con todos sus datos")
    void deberiaCrearRegistroDeAuditoria() {
        Ticket ticket = Ticket.builder().id(5L).titulo("T").descripcion("D").estado(EstadoTicket.ABIERTO).build();

        HistorialEstado historial = HistorialEstado.crear(
                ticket, EstadoTicket.ABIERTO, EstadoTicket.EN_PROCESO, usuario, "Inicio de atencion");

        assertSame(ticket, historial.getTicket());
        assertEquals(EstadoTicket.ABIERTO, historial.getEstadoAnterior());
        assertEquals(EstadoTicket.EN_PROCESO, historial.getEstadoNuevo());
        assertSame(usuario, historial.getUsuarioCambio());
        assertEquals("Inicio de atencion", historial.getObservacion());
        assertNotNull(historial.getFechaCambio());
    }

    @Test
    @DisplayName("onCreate conserva la fecha de cambio ya establecida")
    void deberiaConservarFechaDeCambioExistente() {
        HistorialEstado historial = HistorialEstado.crear(
                null, EstadoTicket.ABIERTO, EstadoTicket.CERRADO, usuario, null);
        LocalDateTime fechaOriginal = historial.getFechaCambio();

        historial.onCreate();

        assertEquals(fechaOriginal, historial.getFechaCambio());
    }
}
