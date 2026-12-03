package com.jugueterialuquitas.proyectofinal.Controller;

import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;

import com.jugueterialuquitas.proyectofinal.Model.Usuario;
import com.jugueterialuquitas.proyectofinal.Repository.UsuarioRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ClienteRepository;
import com.jugueterialuquitas.proyectofinal.Security.JwtService;
import com.jugueterialuquitas.proyectofinal.Service.UsuarioService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthenticationManager auth;
    private final UsuarioRepository usuarios;
    private final ClienteRepository clientes;
    private final UsuarioService usuarioService;
    private final JwtService jwt;

    public AuthController(AuthenticationManager auth, UsuarioRepository usuarios,
            ClienteRepository clientes, UsuarioService usuarioService, JwtService jwt) {
        this.auth = auth;
        this.usuarios = usuarios;
        this.clientes = clientes;
        this.usuarioService = usuarioService;
        this.jwt = jwt;
    }

    public record LoginRequest(String correo, String contrasena) {
    }

    public record LoginResponse(String token, String correo, String rol, String nombreCompleto) {
    }

    public record PerfilResponse(String correo, String rol, String nombreCompleto) {
    }

    /** POST /api/auth/registro. */
    public record RegistroRequest(String nombre, String apellido, String tipoDocumento,
            String dniRuc, String telefono, String correo, String contrasena) {
    }

    public record RegistroResponse(String mensaje, String correo, String rol) {
    }

    public record ErrorResponse(String error) {
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody(required = false) LoginRequest request) {
        if (request == null || request.correo() == null || request.contrasena() == null
                || request.correo().isBlank() || request.contrasena().isBlank()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Ingresa correo y contraseña."));
        }

        String correo = request.correo().trim().toLowerCase(Locale.ROOT);
        try {
            auth.authenticate(new UsernamePasswordAuthenticationToken(correo, request.contrasena()));
        } catch (AuthenticationException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("Correo o contraseña incorrectos."));
        }

        Usuario usuario = usuarios.findByCorreoElectronico(correo).orElseThrow();
        return ResponseEntity.ok(new LoginResponse(
                jwt.generarToken(usuario.getCorreoElectronico(), usuario.getRol()),
                usuario.getCorreoElectronico(), usuario.getRol(), nombreVisible(usuario)));
    }

    /** Devuelve únicamente el nombre del usuario autenticado para personalizar el encabezado. */
    @GetMapping("/perfil")
    @Transactional(readOnly = true)
    public ResponseEntity<PerfilResponse> perfil(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        Usuario usuario = usuarios.findByCorreoElectronico(authentication.getName()).orElseThrow();
        return ResponseEntity.ok(new PerfilResponse(
                usuario.getCorreoElectronico(), usuario.getRol(), nombreVisible(usuario)));
    }

    private String nombreVisible(Usuario usuario) {
        if ("ADMINISTRADOR".equalsIgnoreCase(usuario.getRol())) {
            return "Administrador";
        }
        return clientes.findByUsuario_CorreoElectronico(usuario.getCorreoElectronico())
                .map(cliente -> (cliente.getNombre()).trim())
                .filter(nombre -> !nombre.isBlank())
                .orElse("Cliente");
    }

    @PostMapping("/registro")
    public ResponseEntity<?> registrar(@RequestBody(required = false) RegistroRequest request) {
        if (request == null) {
            return ResponseEntity.badRequest().body(new ErrorResponse("El cuerpo JSON es obligatorio."));
        }
        try {
            usuarioService.registrarCliente(request.nombre(), request.apellido(), request.tipoDocumento(),
                    request.dniRuc(), request.telefono(), request.correo(), request.contrasena());
            String correo = request.correo() == null ? "" : request.correo().trim().toLowerCase(Locale.ROOT);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(new RegistroResponse("Cliente registrado correctamente.", correo, "CLIENTE"));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(new ErrorResponse(ex.getMessage()));
        } catch (DataIntegrityViolationException ex) {
            // Keep DB constraints as the final guard and return a readable API response.
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ErrorResponse("No se pudo registrar el cliente porque alguno de sus datos ya existe."));
        }
    }
}
