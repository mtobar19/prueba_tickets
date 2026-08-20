package com.soporte.tickets.security;

import com.soporte.tickets.entity.Rol;
import com.soporte.tickets.entity.Usuario;
import com.soporte.tickets.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private CustomUserDetailsService userDetailsService;

    @Test
    @DisplayName("Carga el usuario con su autoridad prefijada con ROLE_")
    void deberiaCargarUsuarioConAutoridad() {
        Usuario usuario = Usuario.builder()
                .id(1L).nombre("Beto").email("beto@test.com").password("hash").rol(Rol.SOPORTE).build();
        when(usuarioRepository.findByEmail("beto@test.com")).thenReturn(Optional.of(usuario));

        UserDetails userDetails = userDetailsService.loadUserByUsername("beto@test.com");

        assertEquals("beto@test.com", userDetails.getUsername());
        assertEquals("hash", userDetails.getPassword());
        assertEquals(1, userDetails.getAuthorities().size());
        assertTrue(userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SOPORTE")));
    }

    @Test
    @DisplayName("Lanza UsernameNotFoundException cuando el email no existe")
    void deberiaFallarConEmailInexistente() {
        when(usuarioRepository.findByEmail("fantasma@test.com")).thenReturn(Optional.empty());

        UsernameNotFoundException ex = assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("fantasma@test.com"));

        assertTrue(ex.getMessage().contains("fantasma@test.com"));
    }
}
