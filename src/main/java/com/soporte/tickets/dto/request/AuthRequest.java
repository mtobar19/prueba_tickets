package com.soporte.tickets.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthRequest {

    // Email del usuario para autenticación, obligatorio y con validación de formato
    @NotBlank(message = "El email de usuario es obligatorio")
    @Email(message = "Debe proporcionar una dirección de correo válida")
    private String email;
    
    // Contraseña del usuario para autenticación, obligatorio
    @NotBlank(message = "La contraseña es obligatoria")
    private String password;
}