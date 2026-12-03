package com.inmobiliaria.proyecto.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Date;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

class JwtServiceTest {

    private static final String SECRET = "terraweb-test-secret-with-at-least-32-bytes";

    @Test
    void tokenIncluyeCorreoRolYFechaDeExpiracion() {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        var usuario = User.withUsername("cliente@example.com")
                .password("hash")
                .roles("CLIENTE")
                .build();

        Claims claims = jwtService.validarToken(jwtService.generarToken(usuario));

        assertEquals("cliente@example.com", claims.getSubject());
        assertEquals("cliente@example.com", claims.get("correo", String.class));
        assertEquals("CLIENTE", claims.get("rol", String.class));
        assertTrue(claims.getExpiration().after(Date.from(Instant.now())));
    }

    @Test
    void rechazaTokensFirmadosConUnaClaveDistinta() {
        JwtService emisor = new JwtService(SECRET, 60_000);
        JwtService validador = new JwtService("another-test-secret-with-at-least-32-bytes", 60_000);
        var usuario = User.withUsername("admin@example.com")
                .password("hash")
                .roles("ADMIN")
                .build();
        String token = emisor.generarToken(usuario);

        assertThrows(JwtException.class, () -> validador.validarToken(token));
    }
}