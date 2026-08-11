package com.soporte.tickets.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthResponse {
    
    // Token de acceso JWT generado tras la autenticación exitosa
    private String accessToken;
    @Builder.Default
    private String tokenType = "Bearer";
    private Long usuarioId;
    private String nombre;
    private String email;
    private String rol;
}