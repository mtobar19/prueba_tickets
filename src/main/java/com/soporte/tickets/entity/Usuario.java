package com.soporte.tickets.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "usuarios", indexes = {
    @Index(name = "idx_usuario_email", columnList = "email", unique = true),
    @Index(name = "idx_usuario_rol", columnList = "rol")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "password") // Seguridad: Evita la fuga inadvertida de contraseñas en los logs
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;

    // Estado del usuario para deshabilitación lógica (Soft Disable)
    @Builder.Default
    @Column(nullable = false)
    private Boolean activo = true;

    // --- AUDITORÍA Y LÍNEA DE TIEMPO ---
    @Column(name = "fecha_creacion", updatable = false, nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;

    @PrePersist
    protected void onCreate() {
        this.fechaCreacion = LocalDateTime.now();
        this.fechaActualizacion = LocalDateTime.now();
        
        if (this.activo == null) {
            this.activo = true;
        }
        
        // Normalización automática de email
        if (this.email != null) {
            this.email = this.email.trim().toLowerCase();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.fechaActualizacion = LocalDateTime.now();
        
        if (this.email != null) {
            this.email = this.email.trim().toLowerCase();
        }
    }

    // --- MÉTODOS DE LÓGICA DE DOMINIO RICO ---

    /**
     * Evalúa si el usuario está capacitado para que se le asignen tickets.
     */
    public boolean puedeAtenderTickets() {
        return Boolean.TRUE.equals(this.activo) && this.rol != null && this.rol.esPersonalTecnico();
    }

    /**
     * Desactiva la cuenta del usuario sin eliminar sus registros históricos.
     */
    public void desactivarCuenta() {
        this.activo = false;
    }

    /**
     * Reactiva la cuenta del usuario.
     */
    public void activarCuenta() {
        this.activo = true;
    }
}