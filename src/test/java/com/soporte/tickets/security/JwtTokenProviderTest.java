package com.soporte.tickets.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtTokenProviderTest {

    private static final String SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
    private static final String OTRO_SECRET = "5A7134743777217A25432A462D4A614E645267556B58703272357538782F4125";

    private JwtTokenProvider tokenProvider;

    @BeforeEach
    void setUp() {
        tokenProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(tokenProvider, "secretKey", SECRET);
        ReflectionTestUtils.setField(tokenProvider, "jwtExpirationInMs", 86400000L);
    }

    private Authentication autenticacion(String email) {
        UserDetails userDetails = new User(email, "password",
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_USUARIO")));
        return new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
    }

    @Test
    @DisplayName("Genera un token válido cuyo subject es el email del usuario autenticado")
    void deberiaGenerarTokenValido() {
        String token = tokenProvider.generarToken(autenticacion("ana@test.com"));

        assertTrue(tokenProvider.validarToken(token));
        assertEquals("ana@test.com", tokenProvider.obtenerUsernameDelJWT(token));
    }

    @Test
    @DisplayName("Rechaza un token firmado con otra clave secreta")
    void deberiaRechazarTokenConFirmaInvalida() {
        JwtTokenProvider otroProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(otroProvider, "secretKey", OTRO_SECRET);
        ReflectionTestUtils.setField(otroProvider, "jwtExpirationInMs", 86400000L);

        String tokenAjeno = otroProvider.generarToken(autenticacion("ana@test.com"));

        assertFalse(tokenProvider.validarToken(tokenAjeno));
    }

    @Test
    @DisplayName("Rechaza un token expirado")
    void deberiaRechazarTokenExpirado() {
        ReflectionTestUtils.setField(tokenProvider, "jwtExpirationInMs", -1000L);

        String tokenExpirado = tokenProvider.generarToken(autenticacion("ana@test.com"));

        assertFalse(tokenProvider.validarToken(tokenExpirado));
    }

    @Test
    @DisplayName("Rechaza un token con formato inválido, vacío o nulo")
    void deberiaRechazarTokensMalformados() {
        assertFalse(tokenProvider.validarToken("esto-no-es-un-jwt"));
        assertFalse(tokenProvider.validarToken(""));
        assertFalse(tokenProvider.validarToken(null));
    }

    @Test
    @DisplayName("Rechaza un token sin firma (algoritmo none)")
    void deberiaRechazarTokenNoSoportado() {
        String tokenSinFirma = Jwts.builder()
                .setSubject("ana@test.com")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 60000))
                .compact();

        assertFalse(tokenProvider.validarToken(tokenSinFirma));
    }

    @Test
    @DisplayName("La expiración del token respeta el tiempo configurado")
    void deberiaAplicarLaExpiracionConfigurada() {
        long expiracionMs = 60000L;
        ReflectionTestUtils.setField(tokenProvider, "jwtExpirationInMs", expiracionMs);
        long antes = System.currentTimeMillis();

        String token = tokenProvider.generarToken(autenticacion("ana@test.com"));

        Date expiracion = Jwts.parserBuilder()
                .setSigningKey(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET)))
                .build()
                .parseClaimsJws(token)
                .getBody()
                .getExpiration();

        assertTrue(expiracion.getTime() >= antes + expiracionMs - 1000);
        assertTrue(expiracion.getTime() <= System.currentTimeMillis() + expiracionMs + 1000);
        assertEquals(SignatureAlgorithm.HS256.getValue(),
                Jwts.parserBuilder()
                        .setSigningKey(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET)))
                        .build()
                        .parseClaimsJws(token)
                        .getHeader()
                        .getAlgorithm());
    }
}
