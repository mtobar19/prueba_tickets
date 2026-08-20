package com.soporte.tickets.controller;

import com.soporte.tickets.dto.response.TicketResponse;

import com.soporte.tickets.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardRestController {

    private final TicketService ticketService;

    @GetMapping("/data")
    public ResponseEntity<Map<String, Object>> obtenerDatosDashboard(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AuthenticationCredentialsNotFoundException(
                    "Debe autenticarse para consultar los datos del panel.");
        }

        String email = authentication.getName();

        // Determinar roles basándose en la configuración de seguridad de tu TicketController
        boolean esAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ADMIN"));

        boolean esTecnico = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SOPORTE") || a.getAuthority().equals("SOPORTE") || a.getAuthority().equals("ROLE_TECNICO") || a.getAuthority().equals("TECNICO"));

        Map<String, Object> response = new HashMap<>();
        response.put("username", email);
        response.put("esAdmin", esAdmin); // <--- ¡Obligatorio para que el frontend pinte el botón eliminar al admin!
        response.put("puedeCrear", true);

        List<TicketResponse> ticketsDto;

        if (esAdmin) {
            response.put("tituloPanel", "Panel de Administrador (Todos los Tickets)");
            ticketsDto = ticketService.listarTickets(null, null, null, null, Pageable.unpaged()).getContent();
        } else if (esTecnico) {
            response.put("tituloPanel", "Panel de Soporte / Técnico");
            ticketsDto = ticketService.listarTickets(null, null, null, null, Pageable.unpaged()).getContent();
        } else {
            response.put("tituloPanel", "Panel de Usuario - Mis Tickets");
            ticketsDto = ticketService.listarTickets(null, null, null, null, Pageable.unpaged()).getContent();
        }

        response.put("tickets", ticketsDto);
        return ResponseEntity.ok(response);
    }
}