package com.soporte.tickets.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;

/**
 * Entidad de Auditoría inmutable para el rastreo de cambios de estado de tickets.
 */
@Entity
@Table(name = "historial_estados", indexes = {
    @Index(name = "idx_historial_ticket_id", columnList = "ticket_id"),
    @Index(name = "idx_historial_fecha_cambio", columnList = "fecha_cambio")
})
@Immutable // Garantiza a nivel de Hibernate que los registros son de SOLO LECTURA/INSERCIÓN
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA requiere constructor vacío
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class HistorialEstado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false, updatable = false)
    private Ticket ticket;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_anterior", length = 20, updatable = false)
    private EstadoTicket estadoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_nuevo", nullable = false, length = 20, updatable = false)
    private EstadoTicket estadoNuevo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_cambio_id", nullable = false, updatable = false)
    private Usuario usuarioCambio;

    @Column(name = "fecha_cambio", nullable = false, updatable = false)
    private LocalDateTime fechaCambio;

    @Column(name = "observacion", columnDefinition = "TEXT", updatable = false)
    private String observacion;

    @PrePersist
    protected void onCreate() {
        if (this.fechaCambio == null) {
            this.fechaCambio = LocalDateTime.now();
        }
    }

    /**
     * Método de fábrica estático para instanciar registros de auditoría de forma consistente.
     */
    public static HistorialEstado crear(
            Ticket ticket,
            EstadoTicket estadoAnterior,
            EstadoTicket estadoNuevo,
            Usuario usuarioCambio,
            String observacion) {

        return HistorialEstado.builder()
                .ticket(ticket)
                .estadoAnterior(estadoAnterior)
                .estadoNuevo(estadoNuevo)
                .usuarioCambio(usuarioCambio)
                .observacion(observacion)
                .fechaCambio(LocalDateTime.now())
                .build();
    }
}