package com.soporte.tickets.entity;

import lombok.Getter;

@Getter
public enum Rol {

    ADMIN("Administrador", "Acceso total a la plataforma, gestión de usuarios y configuraciones del sistema"),
    SOPORTE("Técnico de Soporte", "Asignación, atención y resolución técnica de solicitudes de ayuda"),
    USUARIO("Usuario Final", "Registro de incidentes, seguimiento e interacción en sus propios tickets");

    private final String nombreMostrar;
    private final String descripcion;

    Rol(String nombreMostrar, String descripcion) {
        this.nombreMostrar = nombreMostrar;
        this.descripcion = descripcion;
    }

    /**
     * Retorna la autoridad con el prefijo 'ROLE_' requerida de forma nativa por Spring Security.
     * Ejemplo: "ROLE_ADMIN", "ROLE_SOPORTE", "ROLE_USUARIO"
     */
    public String getAuthority() {
        return "ROLE_" + this.name();
    }

    /**
     * Regla de Dominio: Evalúa si el rol tiene capacidad operativa para atender/resolver tickets.
     */
    public boolean esPersonalTecnico() {
        return this == SOPORTE || this == ADMIN;
    }
}