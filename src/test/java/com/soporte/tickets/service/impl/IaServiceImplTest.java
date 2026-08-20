package com.soporte.tickets.service.impl;

import com.soporte.tickets.entity.Prioridad;
import com.soporte.tickets.entity.Ticket;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IaServiceImplTest {

    private final IaServiceImpl iaService = new IaServiceImpl();

    private Ticket ticket(String titulo, String descripcion) {
        return Ticket.builder()
                .id(1L)
                .titulo(titulo)
                .descripcion(descripcion)
                .build();
    }

    @ParameterizedTest
    @ValueSource(strings = {"caído", "urgente", "servidor", "bloqueo", "critico"})
    @DisplayName("Asigna prioridad ALTA cuando el texto contiene palabras clave de alto impacto")
    void deberiaAsignarPrioridadAlta(String palabraClave) {
        Ticket ticket = ticket("Incidente", "El sistema presenta " + palabraClave + " en produccion");

        iaService.clasificarYEnriquecerTicket(ticket);

        assertEquals(Prioridad.ALTA, ticket.getPrioridad());
    }

    @ParameterizedTest
    @ValueSource(strings = {"error", "lento", "fallo", "no funciona", "sin palabras clave relevantes"})
    @DisplayName("Asigna prioridad MEDIA cuando no hay palabras clave de alto impacto")
    void deberiaAsignarPrioridadMedia(String texto) {
        Ticket ticket = ticket("Consulta", "La aplicacion " + texto);

        iaService.clasificarYEnriquecerTicket(ticket);

        assertEquals(Prioridad.MEDIA, ticket.getPrioridad());
    }

    @Test
    @DisplayName("Detecta palabras clave en el título además de la descripción")
    void deberiaDetectarPalabraClaveEnTitulo() {
        Ticket ticket = ticket("URGENTE revisar impresora", "La impresora no imprime");

        iaService.clasificarYEnriquecerTicket(ticket);

        assertEquals(Prioridad.ALTA, ticket.getPrioridad());
    }

    @Test
    @DisplayName("Genera el resumen completo cuando la descripción es corta")
    void deberiaGenerarResumenSinTruncar() {
        Ticket ticket = ticket("Titulo", "Descripcion breve");

        iaService.clasificarYEnriquecerTicket(ticket);

        assertEquals("Resumen IA: Descripcion breve", ticket.getResumenIa());
        assertTrue(ticket.getProcesadoPorIa());
    }

    @Test
    @DisplayName("Trunca el resumen a 80 caracteres cuando la descripción es larga")
    void deberiaTruncarResumenLargo() {
        String descripcion = "a".repeat(120);
        Ticket ticket = ticket("Titulo", descripcion);

        iaService.clasificarYEnriquecerTicket(ticket);

        assertEquals("Resumen IA: " + "a".repeat(80) + "...", ticket.getResumenIa());
    }

    @Test
    @DisplayName("No trunca el resumen cuando la descripción tiene exactamente 80 caracteres")
    void deberiaMantenerResumenEnLimiteExacto() {
        String descripcion = "b".repeat(80);
        Ticket ticket = ticket("Titulo", descripcion);

        iaService.clasificarYEnriquecerTicket(ticket);

        assertEquals("Resumen IA: " + descripcion, ticket.getResumenIa());
    }
}
