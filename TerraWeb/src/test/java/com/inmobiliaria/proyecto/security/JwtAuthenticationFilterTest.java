package com.inmobiliaria.proyecto.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.concurrent.atomic.AtomicReference;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

class JwtAuthenticationFilterTest {

    private static final String SECRET = "terraweb-test-secret-with-at-least-32-bytes";

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void autenticaPeticionesApiConBearerSinGuardarLaAutenticacionEnSesion() throws Exception {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        UserDetails usuario = User.withUsername("cliente@example.com")
                .password("hash")
                .roles("CLIENTE")
                .build();
        UserDetailsService userDetailsService = mock(UserDetailsService.class);
        when(userDetailsService.loadUserByUsername("cliente@example.com")).thenReturn(usuario);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, userDetailsService);
        String token = jwtService.generarToken(usuario);
        MockHttpServletRequest request = solicitudApi("Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<Authentication> autenticacion = new AtomicReference<>();
        FilterChain chain = (servletRequest, servletResponse) -> autenticacion.set(
                SecurityContextHolder.getContext().getAuthentication());

        filter.doFilter(request, response, chain);

        assertNotNull(autenticacion.get());
        assertTrue(autenticacion.get().getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_CLIENTE")));
        assertEquals(200, response.getStatus());
    }

    @Test
    void tokenInvalidoSeRechazaSinContinuarConLaSesion() throws Exception {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        UserDetailsService userDetailsService = mock(UserDetailsService.class);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, userDetailsService);
        MockHttpServletRequest request = solicitudApi("Bearer token-malformado");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<Boolean> cadenaContinuada = new AtomicReference<>(false);
        FilterChain chain = (servletRequest, servletResponse) -> cadenaContinuada.set(true);

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("Token Bearer inválido"));
        assertEquals(Boolean.FALSE, cadenaContinuada.get());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    private MockHttpServletRequest solicitudApi(String authorization) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/admin/resumen");
        request.setServletPath("/api/v1/admin/resumen");
        request.addHeader("Authorization", authorization);
        return request;
    }
}