package com.jugueterialuquitas.proyectofinal.Service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.jugueterialuquitas.proyectofinal.Model.Administrador;
import com.jugueterialuquitas.proyectofinal.Model.Cliente;
import com.jugueterialuquitas.proyectofinal.Model.TipoDocumento;
import com.jugueterialuquitas.proyectofinal.Model.Usuario;
import com.jugueterialuquitas.proyectofinal.Repository.AdministradorRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ClienteRepository;
import com.jugueterialuquitas.proyectofinal.Repository.TipoDocumentoRepository;
import com.jugueterialuquitas.proyectofinal.Repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock UsuarioRepository usuarioRepository;
    @Mock ClienteRepository clienteRepository;
    @Mock AdministradorRepository administradorRepository;
    @Mock TipoDocumentoRepository tipoDocumentoRepository;
    @Mock PasswordEncoder passwordEncoder;

    private UsuarioService service;
    private TipoDocumento dni;

    @BeforeEach
    void setUp() {
        service = new UsuarioService(usuarioRepository, clienteRepository, administradorRepository,
                tipoDocumentoRepository, passwordEncoder);
        dni = new TipoDocumento("Documento Nacional de Identidad", "DNI", 8, 8);
        dni.setActivo(true);
    }

    @Test
    void registrarClienteGuardaUsuarioYClienteConRolCliente() {
        when(passwordEncoder.encode(any())).thenReturn("$2a$10$hash-prueba");
        when(usuarioRepository.existsByCorreoElectronico("cliente@test.com")).thenReturn(false);
        when(tipoDocumentoRepository.findByAbreviaturaIgnoreCase("DNI")).thenReturn(Optional.of(dni));

        service.registrarCliente(" Ana ", " Pérez ", " dni ", "76543210", "987654321",
                " CLIENTE@Test.com ", "Cliente123");

        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        ArgumentCaptor<Cliente> clienteCaptor = ArgumentCaptor.forClass(Cliente.class);
        verify(usuarioRepository).save(usuarioCaptor.capture());
        verify(clienteRepository).save(clienteCaptor.capture());

        assertEquals("cliente@test.com", usuarioCaptor.getValue().getCorreoElectronico());
        assertEquals("CLIENTE", usuarioCaptor.getValue().getRol());
        assertEquals("$2a$10$hash-prueba", usuarioCaptor.getValue().getContrasena());
        assertEquals("Ana", clienteCaptor.getValue().getNombre());
        assertEquals("Pérez", clienteCaptor.getValue().getApellido());
        assertSame(dni, clienteCaptor.getValue().getTipoDocumento());
        assertSame(usuarioCaptor.getValue(), clienteCaptor.getValue().getUsuario());
    }

    @Test
    void registrarClienteRechazaCorreoInvalido() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.registrarCliente("Ana", "Pérez", "DNI", "76543210", "987654321",
                        "correo-invalido", "Cliente123"));
        assertEquals("Ingresa un correo electrónico válido.", ex.getMessage());
        verifyNoInteractions(usuarioRepository, clienteRepository, tipoDocumentoRepository);
    }

    @Test
    void registrarClienteRechazaContrasenaCorta() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.registrarCliente("Ana", "Pérez", "DNI", "76543210", "987654321",
                        "cliente@test.com", "12345"));
        assertEquals("La contraseña debe tener al menos 6 caracteres.", ex.getMessage());
    }

    @Test
    void registrarClienteRechazaDocumentoInvalido() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.registrarCliente("Ana", "Pérez", "DNI", "123", "987654321",
                        "cliente@test.com", "Cliente123"));
        assertEquals("El DNI debe tener exactamente 8 dígitos.", ex.getMessage());
    }

    @Test
    void registrarClienteRechazaCorreoDuplicado() {
        when(usuarioRepository.existsByCorreoElectronico("cliente@test.com")).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.registrarCliente("Ana", "Pérez", "DNI", "76543210", "987654321",
                        "cliente@test.com", "Cliente123"));
        assertEquals("Ya existe una cuenta con ese correo electrónico.", ex.getMessage());
        verifyNoInteractions(tipoDocumentoRepository, clienteRepository);
    }

    @Test
    void registrarAdministradorGuardaUsuarioYAdministrador() {
        when(usuarioRepository.existsByCorreoElectronico("admin@test.com")).thenReturn(false);

        service.registrarAdministrador(" Admin ", " Principal ", " admin@test.com ", "Admin123");

        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        ArgumentCaptor<Administrador> adminCaptor = ArgumentCaptor.forClass(Administrador.class);
        verify(usuarioRepository).save(usuarioCaptor.capture());
        verify(administradorRepository).save(adminCaptor.capture());

        assertEquals("ADMINISTRADOR", usuarioCaptor.getValue().getRol());
        assertEquals("admin@test.com", usuarioCaptor.getValue().getCorreoElectronico());
        assertEquals("Admin", adminCaptor.getValue().getNombre());
        assertEquals("Principal", adminCaptor.getValue().getApellido());
        assertSame(usuarioCaptor.getValue(), adminCaptor.getValue().getUsuario());
    }
}
