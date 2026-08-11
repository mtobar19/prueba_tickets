package com.soporte.tickets.dto.request;

import com.soporte.tickets.entity.Categoria;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketCreateRequest {

    // Título del ticket, obligatorio y con validación de longitud
    @NotBlank(message = "El título del ticket es obligatorio")
    @Size(min = 5, max = 150, message = "El título debe tener entre 5 y 150 caracteres")
    private String titulo;

    // Descripción detallada del ticket, obligatorio y con validación de longitud
    @NotBlank(message = "La descripción detallada es obligatoria")
    @Size(min = 10, max = 2000, message = "La descripción debe contener al menos 10 caracteres")
    private String descripcion;

    // Categoría del ticket, obligatorio para la operación
    @NotNull(message = "La categoría es obligatoria")
    private Categoria categoria;
}