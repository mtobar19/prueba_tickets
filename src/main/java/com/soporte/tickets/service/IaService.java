package com.soporte.tickets.service;

import com.soporte.tickets.entity.Ticket;

public interface IaService {
    
    /**
     * Analiza el ticket mediante IA, generando un resumen,
     * sugiriendo prioridad y asignando etiquetas clave.
     */
    void clasificarYEnriquecerTicket(Ticket ticket);
}