package com.soporte.tickets.service.impl;

import com.soporte.tickets.dto.request.AuthRequest;
import com.soporte.tickets.dto.response.AuthResponse;
import com.soporte.tickets.entity.Rol;
import com.soporte.tickets.entity.Usuario;
import com.soporte.tickets.repository.UsuarioRepository;
import com.soporte.tickets.security.JwtTokenProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private AuthServiceImpl authService;

    private AuthRequest request;

    @BeforeEach
    void setUp() {
        request = AuthRequest.builder().email("ana@test.com").password("secreto").build();
    }

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("login autentica, genera el token y devuelve los datos del usuario")
    void deberiaAutenticarYRetornarToken() {
        Authentication authentication = new UsernamePasswordAuthenticationToken("ana@test.com", "secreto");
        Usuario usuario = Usuario.builder()
                .id(1L).nombre("Ana").email("ana@test.com").rol(Rol.USUARIO).build();

        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);
        when(tokenProvider.generarToken(authentication)).thenReturn("jwt-token");
        when(usuarioRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(usuario));

        AuthResponse response = authService.login(request);

        assertEquals("jwt-token", response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(1L, response.getUsuarioId());
        assertEquals("Ana", response.getNombre());
        assertEquals("ana@test.com", response.getEmail());
        assertEquals("USUARIO", response.getRol());
        assertSame(authentication, SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    @DisplayName("login propaga BadCredentialsException cuando las credenciales son inválidas")
    void deberiaPropagarCredencialesInvalidas() {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Credenciales invalidas"));

        assertThrows(BadCredentialsException.class, () -> authService.login(request));
        verify(tokenProvider, never()).generarToken(any());
    }

    @Test
    @DisplayName("login falla cuando el usuario autenticado no existe en la base de datos")
    void deberiaFallarSiUsuarioNoExisteEnBaseDeDatos() {
        Authentication authentication = new UsernamePasswordAuthenticationToken("ana@test.com", "secreto");
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);
        when(tokenProvider.generarToken(authentication)).thenReturn("jwt-token");
        when(usuarioRepository.findByEmail("ana@test.com")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> authService.login(request));
    }
}
