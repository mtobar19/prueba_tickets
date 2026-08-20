package com.soporte.tickets.controller;

import com.soporte.tickets.dto.response.TicketResponse;
import com.soporte.tickets.service.TicketService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardRestControllerTest {

    @Mock
    private TicketService ticketService;

    @InjectMocks
    private DashboardRestController dashboardRestController;

    private Authentication autenticacion(String email, String... authorities) {
        return new UsernamePasswordAuthenticationToken(email, null,
                List.of(authorities).stream().map(SimpleGrantedAuthority::new).toList());
    }

    private void stubTickets(TicketResponse... tickets) {
        when(ticketService.listarTickets(isNull(), isNull(), isNull(), isNull(), any()))
                .thenReturn(new PageImpl<>(List.of(tickets)));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> cuerpo(ResponseEntity<Map<String, Object>> response) {
        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        return body;
    }

    @Test
    @DisplayName("Devuelve el panel de administrador con la bandera esAdmin activa")
    void deberiaRetornarPanelDeAdministrador() {
        stubTickets(new TicketResponse(), new TicketResponse());

        Map<String, Object> body = cuerpo(dashboardRestController.obtenerDatosDashboard(
                autenticacion("admin@test.com", "ROLE_ADMIN")));

        assertEquals("admin@test.com", body.get("username"));
        assertEquals(true, body.get("esAdmin"));
        assertEquals(true, body.get("puedeCrear"));
        assertEquals("Panel de Administrador (Todos los Tickets)", body.get("tituloPanel"));
        assertEquals(2, ((List<?>) body.get("tickets")).size());
    }

    @Test
    @DisplayName("Devuelve el panel de soporte para roles técnicos sin marcar esAdmin")
    void deberiaRetornarPanelDeSoporte() {
        stubTickets(new TicketResponse());

        Map<String, Object> body = cuerpo(dashboardRestController.obtenerDatosDashboard(
                autenticacion("soporte@test.com", "SOPORTE")));

        assertEquals("Panel de Soporte / Técnico", body.get("tituloPanel"));
        assertEquals(false, body.get("esAdmin"));
    }

    @Test
    @DisplayName("Devuelve el panel de usuario final para roles sin permisos técnicos")
    void deberiaRetornarPanelDeUsuario() {
        stubTickets(new TicketResponse());

        Map<String, Object> body = cuerpo(dashboardRestController.obtenerDatosDashboard(
                autenticacion("ana@test.com", "ROLE_USUARIO")));

        assertEquals("Panel de Usuario - Mis Tickets", body.get("tituloPanel"));
        assertFalse((Boolean) body.get("esAdmin"));
        assertTrue(body.containsKey("tickets"));
    }

    @Test
    @DisplayName("Reconoce también las autoridades sin prefijo ROLE_")
    void deberiaReconocerAutoridadesSinPrefijo() {
        stubTickets();

        Map<String, Object> body = cuerpo(dashboardRestController.obtenerDatosDashboard(
                autenticacion("admin@test.com", "ADMIN")));

        assertEquals(true, body.get("esAdmin"));
        assertTrue(((List<?>) body.get("tickets")).isEmpty());
    }
}
