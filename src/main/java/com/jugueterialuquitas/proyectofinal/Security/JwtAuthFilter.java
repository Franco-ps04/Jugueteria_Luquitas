package com.jugueterialuquitas.proyectofinal.Security;

import java.io.IOException;
import java.util.List;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {
    private final JwtService jwt;

    public JwtAuthFilter(JwtService j) {
        jwt = j;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String h = request.getHeader("Authorization");
        if (h != null && h.startsWith("Bearer ")) {
            String token = h.substring(7);
            if (jwt.esValido(token)) {
                String correo = jwt.extraerCorreo(token), rol = jwt.extraerRol(token);
                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(correo,
                        null, List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
            }
        }
        chain.doFilter(request, response);
    }
}
