package com.inmobiliaria.proyecto.dto.auth;

public record AuthLoginResponse(
        String accessToken,
        String tokenType,
        String correo,
        String rol,
        long expiresInSeconds) {
}