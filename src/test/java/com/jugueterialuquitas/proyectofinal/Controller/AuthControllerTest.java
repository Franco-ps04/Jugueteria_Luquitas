package com.jugueterialuquitas.proyectofinal.Controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;

import com.jugueterialuquitas.proyectofinal.Model.Usuario;
import com.jugueterialuquitas.proyectofinal.Repository.UsuarioRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ClienteRepository;
/* import com.jugueterialuquitas.proyectofinal.Repository.ClienteRepository; */
import com.jugueterialuquitas.proyectofinal.Security.JwtService;
import com.jugueterialuquitas.proyectofinal.Service.UsuarioService;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock AuthenticationManager authenticationManager;
    @Mock UsuarioRepository usuarioRepository;
    @Mock ClienteRepository clienteRepository;
    @Mock UsuarioService usuarioService;
    @Mock JwtService jwtService;

    private AuthController controller;

    @BeforeEach
    void setUp() {
        controller = new AuthController(authenticationManager, usuarioRepository, clienteRepository, usuarioService, jwtService);
    }

    @Test
    void loginInvalidoDevuelve400() {
        ResponseEntity<?> response = controller.login(new AuthController.LoginRequest("", ""));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verifyNoInteractions(authenticationManager, usuarioRepository, jwtService);
    }

    @Test
    void loginConCredencialesInvalidasDevuelve401() {
        doThrow(new AuthenticationServiceException("invalid"))
                .when(authenticationManager).authenticate(any());

        ResponseEntity<?> response = controller.login(new AuthController.LoginRequest("cliente@test.com", "mala"));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    void loginCorrectoDevuelveTokenYRol() {
        Usuario usuario = new Usuario();
        usuario.setCorreoElectronico("cliente@test.com");
        usuario.setRol("CLIENTE");
        usuario.setContrasena("HASH");
        when(usuarioRepository.findByCorreoElectronico("cliente@test.com")).thenReturn(Optional.of(usuario));
        when(jwtService.generarToken("cliente@test.com", "CLIENTE")).thenReturn("jwt-prueba");

        ResponseEntity<?> response = controller.login(new AuthController.LoginRequest(" CLIENTE@Test.com ", "Clave123"));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        AuthController.LoginResponse body = (AuthController.LoginResponse) response.getBody();
        assertNotNull(body);
        assertEquals("jwt-prueba", body.token());
        assertEquals("CLIENTE", body.rol());
        assertEquals("Cliente", body.nombreCompleto());
    }

    @Test
    void registroCorrectoDevuelve201() {
        AuthController.RegistroRequest request = new AuthController.RegistroRequest(
                "Ana", "Pérez", "DNI", "76543210", "987654321", "cliente@test.com", "Cliente123");

        ResponseEntity<?> response = controller.registrar(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        AuthController.RegistroResponse body = (AuthController.RegistroResponse) response.getBody();
        assertEquals("CLIENTE", body.rol());
        verify(usuarioService).registrarCliente("Ana", "Pérez", "DNI", "76543210", "987654321",
                "cliente@test.com", "Cliente123");
    }

    @Test
    void registroConErrorDeValidacionDevuelve400() {
        doThrow(new IllegalArgumentException("dato inválido")).when(usuarioService)
                .registrarCliente(any(), any(), any(), any(), any(), any(), any());

        AuthController.RegistroRequest request = new AuthController.RegistroRequest(
                "Ana", "Pérez", "DNI", "123", "987654321", "cliente@test.com", "Cliente123");

        ResponseEntity<?> response = controller.registrar(request);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }
}
