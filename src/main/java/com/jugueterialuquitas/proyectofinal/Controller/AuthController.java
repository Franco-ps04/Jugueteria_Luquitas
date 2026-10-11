package com.jugueterialuquitas.proyectofinal.Controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.*;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;
import com.jugueterialuquitas.proyectofinal.Repository.UsuarioRepository;
import com.jugueterialuquitas.proyectofinal.Security.JwtService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthenticationManager auth;
    private final UsuarioRepository usuarios;
    private final JwtService jwt;

    public AuthController(AuthenticationManager a, UsuarioRepository u, JwtService j) {
        auth = a;
        usuarios = u;
        jwt = j;
    }

    public record LoginRequest(String correo, String contrasena) {
    }

    public record LoginResponse(String token, String correo, String rol) {
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest r) {
        try {
            auth.authenticate(new UsernamePasswordAuthenticationToken(r.correo(), r.contrasena()));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(401).body("Correo o contraseña incorrectos.");
        }
        var u = usuarios.findByCorreoElectronico(r.correo().trim()).orElseThrow();
        return ResponseEntity.ok(new LoginResponse(jwt.generarToken(u.getCorreoElectronico(), u.getRol()),
                u.getCorreoElectronico(), u.getRol()));
    }
}
