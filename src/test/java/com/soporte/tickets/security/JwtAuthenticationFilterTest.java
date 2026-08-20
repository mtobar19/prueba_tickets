package com.soporte.tickets.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private UserDetailsService userDetailsService;

    @InjectMocks
    private JwtAuthenticationFilter filter;

    private final UserDetails userDetails = new User("ana@test.com", "hash",
            List.of(new SimpleGrantedAuthority("ROLE_USUARIO")));

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    private MockHttpServletRequest peticionConHeader(String header) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/tickets");
        if (header != null) {
            request.addHeader("Authorization", header);
        }
        return request;
    }

    @Test
    @DisplayName("Autentica la petición cuando el token Bearer es válido")
    void deberiaAutenticarConTokenValido() throws Exception {
        when(tokenProvider.validarToken("token-valido")).thenReturn(true);
        when(tokenProvider.obtenerUsernameDelJWT("token-valido")).thenReturn("ana@test.com");
        when(userDetailsService.loadUserByUsername("ana@test.com")).thenReturn(userDetails);
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(peticionConHeader("Bearer token-valido"), new MockHttpServletResponse(), chain);

        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("ana@test.com", SecurityContextHolder.getContext().getAuthentication().getName());
        assertNotNull(SecurityContextHolder.getContext().getAuthentication().getDetails());
    }

    @Test
    @DisplayName("No autentica cuando el token es inválido")
    void noDeberiaAutenticarConTokenInvalido() throws Exception {
        when(tokenProvider.validarToken("token-malo")).thenReturn(false);

        filter.doFilter(peticionConHeader("Bearer token-malo"), new MockHttpServletResponse(), new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(userDetailsService, never()).loadUserByUsername(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    @DisplayName("Ignora peticiones sin encabezado Authorization o con esquema distinto a Bearer")
    void deberiaIgnorarPeticionesSinBearer() throws Exception {
        filter.doFilter(peticionConHeader(null), new MockHttpServletResponse(), new MockFilterChain());
        filter.doFilter(peticionConHeader("Basic dXNlcjpwYXNz"), new MockHttpServletResponse(), new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(tokenProvider, never()).validarToken(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    @DisplayName("Continúa la cadena de filtros aunque falle la carga del usuario")
    void deberiaContinuarCadenaAnteExcepcion() throws Exception {
        when(tokenProvider.validarToken("token-valido")).thenReturn(true);
        when(tokenProvider.obtenerUsernameDelJWT("token-valido")).thenReturn("fantasma@test.com");
        when(userDetailsService.loadUserByUsername("fantasma@test.com"))
                .thenThrow(new UsernameNotFoundException("no existe"));
        MockFilterChain chain = new MockFilterChain();
        MockHttpServletRequest request = peticionConHeader("Bearer token-valido");

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals(request, chain.getRequest());
    }
}
