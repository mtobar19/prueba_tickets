package com.soporte.tickets.entity;

import lombok.Getter;

@Getter
public enum Prioridad {

    BAJA("Baja", "Problemas menores o solicitudes de información sin impacto en la operación", 1, 48, "#28A745"),
    MEDIA("Media", "Inconvenientes que reducen la eficiencia pero permiten continuar trabajando", 2, 24, "#FFC107"),
    ALTA("Alta", "Fallas que impiden realizar tareas críticas a un usuario o grupo reduciendo la producción", 3, 8, "#FD7E14"),
    CRITICA("Crítica", "Interrupción total de servicios esenciales en producción que paralizan la operación", 4, 2, "#DC3545");

    private final String nombreMostrar; // Nombre legible para mostrar en interfaces de usuario
    private final String descripcion; // Descripción detallada del impacto y contexto de la prioridad
    private final int nivelImpacto;  // Para comparaciones u ordenamientos
    private final int tiempoSlaHoras; // SLA de resolución asignado
    private final String codigoColorHex; // Para etiquetado visual en frontend/UI

    Prioridad(String nombreMostrar, String descripcion, int nivelImpacto, int tiempoSlaHoras, String codigoColorHex) {
        this.nombreMostrar = nombreMostrar;
        this.descripcion = descripcion;
        this.nivelImpacto = nivelImpacto;
        this.tiempoSlaHoras = tiempoSlaHoras;
        this.codigoColorHex = codigoColorHex;
    }

    /**
     * Evalúa si la prioridad actual supera o iguala un umbral específico.
     */
    public boolean esMayorOIgualQue(Prioridad otraPrioridad) {
        return this.nivelImpacto >= otraPrioridad.getNivelImpacto();
    }
}