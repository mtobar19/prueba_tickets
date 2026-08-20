package com.soporte.tickets.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.soporte.tickets.dto.request.AsignarTecnicoRequest;
import com.soporte.tickets.dto.request.TicketCreateRequest;
import com.soporte.tickets.dto.response.TicketResponse;
import com.soporte.tickets.entity.EstadoTicket;
import com.soporte.tickets.service.TicketService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class TicketControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TicketService ticketService;

    @Test
    @DisplayName("1. Prueba de creación de ticket")
    @WithMockUser(username = "usuario@test.com", roles = {"USUARIO"})
    void deberiaCrearTicketExitosamente() throws Exception {
        TicketCreateRequest request = new TicketCreateRequest();
        request.setTitulo("Problema con internet");
        request.setDescripcion("Desde esta mañana no puedo conectarme a internet.");
        request.setCategoria(com.soporte.tickets.entity.Categoria.CONECTIVIDAD);

        TicketResponse mockResponse = new TicketResponse();
        mockResponse.setId(1L);
        mockResponse.setTitulo(request.getTitulo());
        mockResponse.setEstado(EstadoTicket.ABIERTO);

        when(ticketService.crearTicket(any(TicketCreateRequest.class), anyString())).thenReturn(mockResponse);

        mockMvc.perform(post("/api/v1/tickets")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.titulo").value("Problema con internet"));
    }

    @Test
    @DisplayName("2. Prueba de consulta de ticket inexistente")
    @WithMockUser(username = "soporte@test.com", roles = {"SOPORTE"})
    void deberiaRetornar404CuandoTicketNoExiste() throws Exception {
        Long idInexistente = 999L;
        when(ticketService.obtenerPorId(idInexistente))
                .thenThrow(new com.soporte.tickets.exception.ResourceNotFoundException("No se encontró el ticket"));

        mockMvc.perform(get("/api/v1/tickets/" + idInexistente))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("3. Prueba de asignación de técnico con ID inválido")
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void deberiaFallarAlAsignarTecnicoInvalido() throws Exception {
        AsignarTecnicoRequest request = new AsignarTecnicoRequest();
        request.setTecnicoId(99L);

        when(ticketService.asignarTecnico(any(Long.class), any(Long.class)))
                .thenThrow(new IllegalArgumentException("El usuario asignado no tiene rol SOPORTE"));

        mockMvc.perform(patch("/api/v1/tickets/1/asignar")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("4. Prueba de actualización de estado del ticket")
    @WithMockUser(username = "soporte@test.com", roles = {"SOPORTE"})
    void deberiaActualizarEstadoTicket() throws Exception {
        TicketResponse mockResponse = new TicketResponse();
        mockResponse.setId(1L);
        mockResponse.setEstado(EstadoTicket.EN_PROCESO);

        when(ticketService.cambiarEstado(1L, EstadoTicket.EN_PROCESO)).thenReturn(mockResponse);

        mockMvc.perform(patch("/api/v1/tickets/1/estado")
                .param("estado", "EN_PROCESO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_PROCESO"));
    }
}