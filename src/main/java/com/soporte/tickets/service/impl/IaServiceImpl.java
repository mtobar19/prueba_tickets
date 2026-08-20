package com.soporte.tickets.service.impl;

import com.soporte.tickets.entity.Prioridad;
import com.soporte.tickets.entity.Ticket;
import com.soporte.tickets.service.IaService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;


@Slf4j
@Service
public class IaServiceImpl implements IaService {

    @Override
    public void clasificarYEnriquecerTicket(Ticket ticket) {
        if (ticket == null) {
            throw new IllegalArgumentException("No se puede clasificar un ticket nulo");
        }

        log.info("🤖 Procesando ticket con IA ID: {}", ticket.getId());

        String descripcion = ticket.getDescripcion() != null ? ticket.getDescripcion() : "";
        String titulo = ticket.getTitulo() != null ? ticket.getTitulo() : "";
        String textoCompleto = (titulo + " " + descripcion).toLowerCase();

        // 1. Detección heurística de prioridad
        if (textoCompleto.contains("caído") || textoCompleto.contains("urgente") || textoCompleto.contains("servidor") || textoCompleto.contains("bloqueo") || textoCompleto.contains("critico")) {
            ticket.setPrioridad(Prioridad.ALTA);
        } else if (textoCompleto.contains("error") || textoCompleto.contains("lento") || textoCompleto.contains("fallo") || textoCompleto.contains("no funciona")) {
            ticket.setPrioridad(Prioridad.MEDIA);
        } else {
            ticket.setPrioridad(Prioridad.MEDIA);
        }

        // 2. Generación de Resumen Automático
        String resumen = "Resumen IA: " + (descripcion.length() > 80
                ? descripcion.substring(0, 80) + "..."
                : descripcion);

        ticket.setResumenIa(resumen);
        ticket.setProcesadoPorIa(true);

        // 3. Asignación automática de etiquetas clave (Opcional según tu entidad)
        // Set<String> etiquetas = new HashSet<>();
        // if (textoCompleto.contains("red") || textoCompleto.contains("wifi")) etiquetas.add("REDES");
        // if (textoCompleto.contains("servidor")) etiquetas.add("INFRAESTRUCTURA");
        // ticket.setEtiquetas(etiquetas); // Dependiendo de cómo tengas mapeada la relación

        log.info("✅ Ticket enriquecido por IA. Prioridad asignada: {}", ticket.getPrioridad());
    }
}