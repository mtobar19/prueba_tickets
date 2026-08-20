package com.soporte.tickets.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EstadoTicketTest {

    @Test
    @DisplayName("Permite las transiciones válidas desde ABIERTO")
    void deberiaValidarTransicionesDesdeAbierto() {
        assertTrue(EstadoTicket.ABIERTO.puedeTransicionarA(EstadoTicket.EN_PROCESO));
        assertTrue(EstadoTicket.ABIERTO.puedeTransicionarA(EstadoTicket.CERRADO));
        assertFalse(EstadoTicket.ABIERTO.puedeTransicionarA(EstadoTicket.RESUELTO));
    }

    @Test
    @DisplayName("Permite resolver, reabrir o cerrar desde EN_PROCESO")
    void deberiaValidarTransicionesDesdeEnProceso() {
        assertTrue(EstadoTicket.EN_PROCESO.puedeTransicionarA(EstadoTicket.RESUELTO));
        assertTrue(EstadoTicket.EN_PROCESO.puedeTransicionarA(EstadoTicket.ABIERTO));
        assertTrue(EstadoTicket.EN_PROCESO.puedeTransicionarA(EstadoTicket.CERRADO));
    }

    @Test
    @DisplayName("Permite cerrar o reabrir desde RESUELTO")
    void deberiaValidarTransicionesDesdeResuelto() {
        assertTrue(EstadoTicket.RESUELTO.puedeTransicionarA(EstadoTicket.CERRADO));
        assertTrue(EstadoTicket.RESUELTO.puedeTransicionarA(EstadoTicket.EN_PROCESO));
        assertFalse(EstadoTicket.RESUELTO.puedeTransicionarA(EstadoTicket.ABIERTO));
    }

    @Test
    @DisplayName("CERRADO es un estado terminal e inmutable")
    void deberiaBloquearTransicionesDesdeCerrado() {
        assertFalse(EstadoTicket.CERRADO.puedeTransicionarA(EstadoTicket.ABIERTO));
        assertFalse(EstadoTicket.CERRADO.puedeTransicionarA(EstadoTicket.EN_PROCESO));
        assertFalse(EstadoTicket.CERRADO.puedeTransicionarA(EstadoTicket.RESUELTO));
    }

    @Test
    @DisplayName("Las transiciones al mismo estado son idempotentes")
    void deberiaPermitirTransicionAlMismoEstado() {
        for (EstadoTicket estado : EstadoTicket.values()) {
            assertTrue(estado.puedeTransicionarA(estado));
        }
    }

    @Test
    @DisplayName("Solo CERRADO se considera estado final")
    void deberiaIdentificarEstadosFinales() {
        assertTrue(EstadoTicket.CERRADO.isEsFinal());
        assertFalse(EstadoTicket.ABIERTO.isEsFinal());
        assertFalse(EstadoTicket.EN_PROCESO.isEsFinal());
        assertFalse(EstadoTicket.RESUELTO.isEsFinal());
    }

    @Test
    @DisplayName("Expone los metadatos de presentación de cada estado")
    void deberiaExponerMetadatos() {
        assertEquals("En Proceso", EstadoTicket.EN_PROCESO.getNombreMostrar());
        assertFalse(EstadoTicket.EN_PROCESO.getDescripcion().isBlank());
    }
}
