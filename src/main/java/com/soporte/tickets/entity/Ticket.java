package com.soporte.tickets.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "tickets", indexes = {
    @Index(name = "idx_ticket_codigo", columnList = "codigo_ticket", unique = true),
    @Index(name = "idx_ticket_estado_prioridad", columnList = "estado, prioridad"),
    @Index(name = "idx_ticket_usuario", columnList = "usuario_id"),
    @Index(name = "idx_ticket_tecnico", columnList = "tecnico_id")
})
@SQLRestriction("eliminado = false") // Implementación de Soft Delete a nivel de Hibernate
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version // Control de Concurrencia Optimista (Optimistic Locking)
    private Long version;

    // Código legible para el usuario final (ej: TCK-2026-A1B2C3D4)
    @Column(name = "codigo_ticket", unique = true, nullable = false, length = 30)
    private String codigoTicket;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoTicket estado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Prioridad prioridad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Categoria categoria;

    // Usuario solicitante
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    // Técnico encargado
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tecnico_id")
    private Usuario tecnico;

    // Explicación técnica de la solución aplicada
    @Column(columnDefinition = "TEXT")
    private String solucion;

    // --- INTEGRACIÓN CON MÓDULO IA ---
    @Column(name = "resumen_ia", columnDefinition = "TEXT")
    private String resumenIa;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "ticket_etiquetas_ia", joinColumns = @JoinColumn(name = "ticket_id"))
    @Column(name = "etiqueta")
    @Builder.Default
    private List<String> etiquetasIa = new ArrayList<>();

    @Builder.Default
    @Column(name = "procesado_por_ia", nullable = false)
    private Boolean procesadoPorIa = false;

    // --- SOFT DELETE ---
    @Builder.Default
    @Column(nullable = false)
    private Boolean eliminado = false;

    // --- TIEMPOS Y AUDITORÍA ---
    @Column(name = "fecha_limite")
    private LocalDateTime fechaLimite;

    @Column(name = "fecha_resolucion")
    private LocalDateTime fechaResolucion;

    @Column(name = "fecha_creacion", updatable = false, nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;

    // Relación bidireccional con el historial de cambios
    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<HistorialEstado> historial = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        this.fechaCreacion = LocalDateTime.now();
        this.fechaActualizacion = LocalDateTime.now();

        if (this.estado == null) {
            this.estado = EstadoTicket.ABIERTO;
        }
        if (this.procesadoPorIa == null) {
            this.procesadoPorIa = false;
        }
        if (this.eliminado == null) {
            this.eliminado = false;
        }
        // Generar código único legible si no fue asignado
        if (this.codigoTicket == null || this.codigoTicket.isBlank()) {
            this.codigoTicket = "TCK-" + LocalDateTime.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        // Cálculo automático del SLA límite según la Prioridad asignada
        if (this.prioridad != null && this.fechaLimite == null) {
            this.fechaLimite = this.fechaCreacion.plusHours(this.prioridad.getTiempoSlaHoras());
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.fechaActualizacion = LocalDateTime.now();
    }

    // --- MÉTODOS DE LÓGICA DE DOMINIO RICO ---

    /**
     * Realiza el cambio de estado usando la máquina de estados encapsulada en EstadoTicket
     * y genera automáticamente el registro de auditoría.
     */
    public void cambiarEstado(EstadoTicket nuevoEstado, Usuario usuarioQueCambia, String observacion) {
        if (!this.estado.puedeTransicionarA(nuevoEstado)) {
            throw new IllegalStateException(
                String.format("Transición de estado no permitida: no se puede pasar de %s a %s",
                    this.estado.getNombreMostrar(),
                    nuevoEstado.getNombreMostrar())
            );
        }

        EstadoTicket estadoAnterior = this.estado;
        this.estado = nuevoEstado;

        // Gestión de fecha de resolución
        if (nuevoEstado == EstadoTicket.RESUELTO || nuevoEstado == EstadoTicket.CERRADO) {
            if (this.fechaResolucion == null) {
                this.fechaResolucion = LocalDateTime.now();
            }
        } else {
            this.fechaResolucion = null; // Si el ticket se reabre, se limpia la fecha de resolución
        }

        // Auditoría automática en el historial
        HistorialEstado registroAuditoria = HistorialEstado.crear(this, estadoAnterior, nuevoEstado, usuarioQueCambia, observacion);
        this.historial.add(registroAuditoria);
    }

    /**
     * Asigna un técnico al ticket validando que posea el rol correspondiente.
     */
    public void asignarTecnico(Usuario nuevoTecnico) {
        if (nuevoTecnico != null && !nuevoTecnico.getRol().esPersonalTecnico()) {
            throw new IllegalArgumentException("El usuario asignado debe tener rol de técnico (SOPORTE o ADMIN)");
        }
        this.tecnico = nuevoTecnico;
        if (this.estado == EstadoTicket.ABIERTO && nuevoTecnico != null) {
            this.estado = EstadoTicket.EN_PROCESO;
        }
    }

    /**
     * Verifica si el ticket ha sobrepasado su acuerdo de nivel de servicio (SLA).
     */
    public boolean estaVencidoSLA() {
        if (this.fechaLimite == null || this.estado.isEsFinal()) {
            return false;
        }
        return LocalDateTime.now().isAfter(this.fechaLimite);
    }
}