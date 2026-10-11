package com.jugueterialuquitas.proyectofinal.Security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {
    @Value("${jwt.secret}")
    private String secret;
    @Value("${jwt.expiration-ms}")
    private long expirationMs;

    private SecretKey key() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generarToken(String correo, String rol) {
        Date ahora = new Date();
        return Jwts.builder().subject(correo).claim("rol", rol).issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + expirationMs)).signWith(key()).compact();
    }

    public String extraerCorreo(String token) {
        return Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload().getSubject();
    }

    public String extraerRol(String token) {
        return Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload().get("rol", String.class);
    }

    public boolean esValido(String token) {
        try {
            Jwts.parser().verifyWith(key()).build().parseSignedClaims(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
