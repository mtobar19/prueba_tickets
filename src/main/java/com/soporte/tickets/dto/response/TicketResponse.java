package com.soporte.tickets.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.soporte.tickets.entity.Categoria;
import com.soporte.tickets.entity.EstadoTicket;
import com.soporte.tickets.entity.Prioridad;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketResponse {

    private Long id;
    private String codigoTicket;
    private String titulo;
    private String descripcion;
    private EstadoTicket estado;
    private Prioridad prioridad;
    private Categoria categoria;

    // Usuario Solicitante
    private Long usuarioSolicitanteId;
    private String usuarioSolicitanteNombre;
    private String usuarioSolicitanteEmail;

    // Técnico Asignado
    private Long tecnicoAsignadoId;
    private String tecnicoAsignadoNombre;
    private String tecnicoAsignadoEmail;

    // Solución e Integración IA
    private String solucion;
    private String resumenIa;
    private List<String> etiquetasIa;
    private Boolean procesadoPorIa;

    // Tiempos y Control de SLA
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy HH:mm:ss")
    private LocalDateTime fechaLimite;

    // Fecha de resolución del ticket, con formato específico para la respuesta JSON
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy HH:mm:ss")
    private LocalDateTime fechaResolucion;

    private Boolean vencidoSLA;
    
    // Fecha de creación y actualización del ticket, con formato específico para la respuesta JSON
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy HH:mm:ss")
    private LocalDateTime fechaCreacion;
    
    // Fecha de última actualización del ticket, con formato específico para la respuesta JSON
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy HH:mm:ss")
    private LocalDateTime fechaActualizacion;
}