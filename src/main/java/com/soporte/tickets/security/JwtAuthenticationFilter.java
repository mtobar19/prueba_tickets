package com.soporte.tickets.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filtro interceptor por petición para autenticar usuarios mediante encabezado Bearer JWT.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /** Atributo de la petición con el motivo concreto por el que se rechazó el token. */
    public static final String ATRIBUTO_ERROR_JWT = "com.soporte.tickets.jwtError";

    private final JwtTokenProvider tokenProvider;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String token = obtenerJwtDeLaPeticion(request);

        if (StringUtils.hasText(token)) {
            try {
                autenticar(request, token);
            } catch (ExpiredJwtException ex) {
                rechazar(request, "El token JWT ha expirado. Inicie sesión nuevamente.", ex);
            } catch (JwtException | IllegalArgumentException ex) {
                rechazar(request, "El token JWT recibido no es válido.", ex);
            } catch (UsernameNotFoundException ex) {
                rechazar(request, "El usuario asociado al token ya no existe.", ex);
            }
        }

        filterChain.doFilter(request, response);
    }

    private void autenticar(HttpServletRequest request, String token) {
        String username = tokenProvider.obtenerUsernameDelJWT(token);

        UserDetails userDetails = userDetailsService.loadUserByUsername(username);

        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities()
        );
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

        // Establece el contexto de seguridad para la petición actual
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    /**
     * Descarta la autenticación y deja registrado el motivo para que
     * {@link JwtAuthenticationEntryPoint} pueda informarlo en la respuesta 401.
     */
    private void rechazar(HttpServletRequest request, String motivo, Exception ex) {
        SecurityContextHolder.clearContext();
        request.setAttribute(ATRIBUTO_ERROR_JWT, motivo);
        log.warn("Token JWT rechazado en {}: {} ({}: {})", request.getRequestURI(), motivo,
                ex.getClass().getSimpleName(), ex.getMessage());
    }

    /**
     * Extrae el token eliminando el prefijo "Bearer ".
     */
    private String obtenerJwtDeLaPeticion(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        if (StringUtils.hasText(bearerToken)) {
            log.debug("Encabezado Authorization sin el prefijo 'Bearer ' en {}", request.getRequestURI());
        }
        return null;
    }
}
