package com.soporte.tickets.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TicketTest {

    private final Usuario usuario = Usuario.builder().id(1L).nombre("Ana").email("ana@test.com").rol(Rol.USUARIO).build();
    private final Usuario tecnico = Usuario.builder().id(2L).nombre("Beto").email("beto@test.com").rol(Rol.SOPORTE).build();

    private Ticket ticket(EstadoTicket estado) {
        return Ticket.builder()
                .id(1L)
                .titulo("Titulo")
                .descripcion("Descripcion")
                .categoria(Categoria.SOFTWARE)
                .prioridad(Prioridad.ALTA)
                .estado(estado)
                .usuario(usuario)
                .build();
    }

    @Test
    @DisplayName("onCreate inicializa fechas, código legible, estado y calcula la fecha límite del SLA")
    void deberiaInicializarValoresPorDefectoAlPersistir() {
        Ticket ticket = Ticket.builder()
                .titulo("Titulo")
                .descripcion("Descripcion")
                .categoria(Categoria.HARDWARE)
                .prioridad(Prioridad.CRITICA)
                .usuario(usuario)
                .build();

        ticket.onCreate();

        assertNotNull(ticket.getFechaCreacion());
        assertNotNull(ticket.getFechaActualizacion());
        assertEquals(EstadoTicket.ABIERTO, ticket.getEstado());
        assertFalse(ticket.getProcesadoPorIa());
        assertFalse(ticket.getEliminado());
        assertTrue(ticket.getCodigoTicket().startsWith("TCK-" + LocalDateTime.now().getYear() + "-"));
        assertEquals(ticket.getFechaCreacion().plusHours(Prioridad.CRITICA.getTiempoSlaHoras()), ticket.getFechaLimite());
    }

    @Test
    @DisplayName("onCreate respeta el código de ticket y la fecha límite ya asignados")
    void deberiaConservarValoresYaAsignadosAlPersistir() {
        LocalDateTime fechaLimite = LocalDateTime.now().plusDays(5);
        Ticket ticket = Ticket.builder()
                .titulo("Titulo")
                .descripcion("Descripcion")
                .codigoTicket("TCK-MANUAL-1")
                .prioridad(Prioridad.BAJA)
                .fechaLimite(fechaLimite)
                .estado(EstadoTicket.EN_PROCESO)
                .build();

        ticket.onCreate();

        assertEquals("TCK-MANUAL-1", ticket.getCodigoTicket());
        assertEquals(fechaLimite, ticket.getFechaLimite());
        assertEquals(EstadoTicket.EN_PROCESO, ticket.getEstado());
    }

    @Test
    @DisplayName("onUpdate refresca la fecha de actualización")
    void deberiaRefrescarFechaDeActualizacion() {
        Ticket ticket = ticket(EstadoTicket.ABIERTO);
        ticket.setFechaActualizacion(LocalDateTime.now().minusDays(1));

        ticket.onUpdate();

        assertTrue(ticket.getFechaActualizacion().isAfter(LocalDateTime.now().minusMinutes(1)));
    }

    @Test
    @DisplayName("cambiarEstado registra el historial de auditoría de la transición")
    void deberiaRegistrarHistorialAlCambiarEstado() {
        Ticket ticket = ticket(EstadoTicket.ABIERTO);

        ticket.cambiarEstado(EstadoTicket.EN_PROCESO, tecnico, "Se inicia atencion");

        assertEquals(EstadoTicket.EN_PROCESO, ticket.getEstado());
        assertEquals(1, ticket.getHistorial().size());
        HistorialEstado registro = ticket.getHistorial().get(0);
        assertEquals(EstadoTicket.ABIERTO, registro.getEstadoAnterior());
        assertEquals(EstadoTicket.EN_PROCESO, registro.getEstadoNuevo());
        assertEquals(tecnico, registro.getUsuarioCambio());
        assertEquals("Se inicia atencion", registro.getObservacion());
        assertNotNull(registro.getFechaCambio());
        assertEquals(ticket, registro.getTicket());
    }

    @Test
    @DisplayName("cambiarEstado fija la fecha de resolución al resolver y la limpia al reabrir")
    void deberiaGestionarFechaDeResolucion() {
        Ticket ticket = ticket(EstadoTicket.EN_PROCESO);

        ticket.cambiarEstado(EstadoTicket.RESUELTO, tecnico, "Resuelto");
        LocalDateTime fechaResolucion = ticket.getFechaResolucion();
        assertNotNull(fechaResolucion);

        ticket.cambiarEstado(EstadoTicket.CERRADO, tecnico, "Cerrado");
        assertEquals(fechaResolucion, ticket.getFechaResolucion());

        Ticket reabierto = ticket(EstadoTicket.RESUELTO);
        reabierto.setFechaResolucion(LocalDateTime.now());
        reabierto.cambiarEstado(EstadoTicket.EN_PROCESO, tecnico, "Reabierto");
        assertNull(reabierto.getFechaResolucion());
    }

    @Test
    @DisplayName("cambiarEstado rechaza transiciones no permitidas por la máquina de estados")
    void deberiaRechazarTransicionInvalida() {
        Ticket ticket = ticket(EstadoTicket.CERRADO);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> ticket.cambiarEstado(EstadoTicket.ABIERTO, tecnico, "Reapertura invalida"));

        assertTrue(ex.getMessage().contains("Transición de estado no permitida"));
        assertEquals(EstadoTicket.CERRADO, ticket.getEstado());
        assertTrue(ticket.getHistorial().isEmpty());
    }

    @Test
    @DisplayName("asignarTecnico pasa el ticket de ABIERTO a EN_PROCESO")
    void deberiaAsignarTecnicoYAvanzarEstado() {
        Ticket ticket = ticket(EstadoTicket.ABIERTO);

        ticket.asignarTecnico(tecnico);

        assertEquals(tecnico, ticket.getTecnico());
        assertEquals(EstadoTicket.EN_PROCESO, ticket.getEstado());
    }

    @Test
    @DisplayName("asignarTecnico no altera el estado cuando el ticket ya está en proceso")
    void deberiaMantenerEstadoSiNoEstaAbierto() {
        Ticket ticket = ticket(EstadoTicket.RESUELTO);

        ticket.asignarTecnico(tecnico);

        assertEquals(EstadoTicket.RESUELTO, ticket.getEstado());
    }

    @Test
    @DisplayName("asignarTecnico permite desasignar con null sin cambiar el estado")
    void deberiaPermitirDesasignarTecnico() {
        Ticket ticket = ticket(EstadoTicket.ABIERTO);
        ticket.setTecnico(tecnico);

        ticket.asignarTecnico(null);

        assertNull(ticket.getTecnico());
        assertEquals(EstadoTicket.ABIERTO, ticket.getEstado());
    }

    @Test
    @DisplayName("asignarTecnico rechaza usuarios sin rol técnico")
    void deberiaRechazarTecnicoSinRolTecnico() {
        Ticket ticket = ticket(EstadoTicket.ABIERTO);

        assertThrows(IllegalArgumentException.class, () -> ticket.asignarTecnico(usuario));
        assertNull(ticket.getTecnico());
    }

    @Test
    @DisplayName("estaVencidoSLA solo es true en tickets no finalizados cuya fecha límite pasó")
    void deberiaEvaluarVencimientoDeSla() {
        Ticket vencido = ticket(EstadoTicket.ABIERTO);
        vencido.setFechaLimite(LocalDateTime.now().minusHours(1));
        assertTrue(vencido.estaVencidoSLA());

        Ticket enPlazo = ticket(EstadoTicket.ABIERTO);
        enPlazo.setFechaLimite(LocalDateTime.now().plusHours(1));
        assertFalse(enPlazo.estaVencidoSLA());

        Ticket sinFechaLimite = ticket(EstadoTicket.ABIERTO);
        assertFalse(sinFechaLimite.estaVencidoSLA());

        Ticket cerrado = ticket(EstadoTicket.CERRADO);
        cerrado.setFechaLimite(LocalDateTime.now().minusHours(1));
        assertFalse(cerrado.estaVencidoSLA());
    }
}
