package com.soporte.tickets.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsuarioTest {

    @Test
    @DisplayName("onCreate normaliza el email, activa la cuenta e inicializa las fechas de auditoría")
    void deberiaNormalizarDatosAlPersistir() {
        Usuario usuario = Usuario.builder()
                .nombre("Ana")
                .email("  ANA@Test.COM  ")
                .password("hash")
                .rol(Rol.USUARIO)
                .activo(null)
                .build();

        usuario.onCreate();

        assertEquals("ana@test.com", usuario.getEmail());
        assertTrue(usuario.getActivo());
        assertNotNull(usuario.getFechaCreacion());
        assertNotNull(usuario.getFechaActualizacion());
    }

    @Test
    @DisplayName("onUpdate normaliza el email y refresca la fecha de actualización")
    void deberiaNormalizarDatosAlActualizar() {
        Usuario usuario = Usuario.builder().email("Beto@TEST.com ").rol(Rol.SOPORTE).build();
        usuario.setFechaActualizacion(LocalDateTime.now().minusDays(1));

        usuario.onUpdate();

        assertEquals("beto@test.com", usuario.getEmail());
        assertTrue(usuario.getFechaActualizacion().isAfter(LocalDateTime.now().minusMinutes(1)));
    }

    @Test
    @DisplayName("puedeAtenderTickets solo admite personal técnico activo")
    void deberiaEvaluarCapacidadDeAtencion() {
        assertTrue(Usuario.builder().rol(Rol.SOPORTE).activo(true).build().puedeAtenderTickets());
        assertTrue(Usuario.builder().rol(Rol.ADMIN).activo(true).build().puedeAtenderTickets());
        assertFalse(Usuario.builder().rol(Rol.USUARIO).activo(true).build().puedeAtenderTickets());
        assertFalse(Usuario.builder().rol(Rol.SOPORTE).activo(false).build().puedeAtenderTickets());
        assertFalse(Usuario.builder().rol(Rol.SOPORTE).activo(null).build().puedeAtenderTickets());
        assertFalse(Usuario.builder().rol(null).activo(true).build().puedeAtenderTickets());
    }

    @Test
    @DisplayName("desactivarCuenta y activarCuenta alternan el estado lógico del usuario")
    void deberiaAlternarEstadoDeLaCuenta() {
        Usuario usuario = Usuario.builder().rol(Rol.USUARIO).activo(true).build();

        usuario.desactivarCuenta();
        assertFalse(usuario.getActivo());

        usuario.activarCuenta();
        assertTrue(usuario.getActivo());
    }

    @Test
    @DisplayName("toString no expone la contraseña del usuario")
    void deberiaOcultarPasswordEnToString() {
        Usuario usuario = Usuario.builder().nombre("Ana").email("ana@test.com").password("super-secreto").rol(Rol.USUARIO).build();

        assertFalse(usuario.toString().contains("super-secreto"));
    }
}
