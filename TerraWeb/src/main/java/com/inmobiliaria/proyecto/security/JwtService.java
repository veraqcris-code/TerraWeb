package com.inmobiliaria.proyecto.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private final String secret;
    private final long expirationMs;

    public JwtService(
            @Value("${app.jwt.secret:}") String secret,
            @Value("${app.jwt.expiration-ms:3600000}") long expirationMs) {
        this.secret = secret;
        this.expirationMs = expirationMs;
    }

    public String generarToken(UserDetails usuario) {
        asegurarConfiguracion();
        String rol = usuario.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("El usuario no tiene un rol válido."));
        Instant ahora = Instant.now();

        return Jwts.builder()
                .subject(usuario.getUsername())
                .claim("correo", usuario.getUsername())
                .claim("rol", rol)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plusMillis(expirationMs)))
                .signWith(signingKey())
                .compact();
    }

    public Claims validarToken(String token) {
        asegurarConfiguracion();
        return Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean estaConfigurado() {
        return secret != null
                && secret.getBytes(StandardCharsets.UTF_8).length >= 32
                && expirationMs >= 1000;
    }

    public long obtenerDuracionEnSegundos() {
        return expirationMs / 1000;
    }

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    private void asegurarConfiguracion() {
        if (!estaConfigurado()) {
            throw new IllegalStateException(
                    "JWT no está configurado: define JWT_SECRET con al menos 32 bytes y una expiración mínima de un segundo.");
        }
    }
}