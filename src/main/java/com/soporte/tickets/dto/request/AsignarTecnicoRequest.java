package com.soporte.tickets.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AsignarTecnicoRequest {
 // ID del técnico a asignar al ticket, obligatorio para la operación
    @NotNull(message = "El ID del técnico es obligatorio")
    private Long tecnicoId;
}