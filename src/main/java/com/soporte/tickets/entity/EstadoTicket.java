package com.soporte.tickets.entity;

import lombok.Getter;

import java.util.Set;

@Getter
public enum EstadoTicket {

    ABIERTO("Abierto", "Ticket registrado, pendiente de asignación o revisión", false),
    EN_PROCESO("En Proceso", "Un técnico está trabajando activamente en la solicitud", false),
    RESUELTO("Resuelto", "El problema ha sido atendido y espera la conformidad del usuario", false),
    CERRADO("Cerrado", "Ticket finalizado de forma definitiva", true);

    private final String nombreMostrar;
    private final String descripcion;
    private final boolean esFinal;

    // Constructor privado para inicializar los atributos del enum
    EstadoTicket(String nombreMostrar, String descripcion, boolean esFinal) {
        this.nombreMostrar = nombreMostrar;
        this.descripcion = descripcion;
        this.esFinal = esFinal;
    }

    /**
     * Valida si el flujo de transición hacia el nuevo estado es válido según el negocio.
     * Implementa la Máquina de Estados directamente en el Enum.
     */
    public boolean puedeTransicionarA(EstadoTicket nuevoEstado) {
        if (this == nuevoEstado) {
            return true; // Permitir reenvíos idempotentes
        }

        return switch (this) {
            case ABIERTO -> Set.of(EN_PROCESO, CERRADO).contains(nuevoEstado);
            case EN_PROCESO -> Set.of(RESUELTO, ABIERTO, CERRADO).contains(nuevoEstado);
            case RESUELTO -> Set.of(CERRADO, EN_PROCESO).contains(nuevoEstado); // Reabrir si la solución no satisface
            case CERRADO -> false; // Estado terminal e inmutable
        };
    }
}