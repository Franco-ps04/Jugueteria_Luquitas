package com.jugueterialuquitas.proyectofinal.Security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.jugueterialuquitas.proyectofinal.Model.Usuario;
import com.jugueterialuquitas.proyectofinal.Repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioDetailsServiceTest {

    @Mock
    UsuarioRepository repository;
    private UsuarioDetailsService service;

    @BeforeEach
    void setUp() {
        service = new UsuarioDetailsService(repository);
    }

    @Test
    void cargaUsuarioYAsignaRole() {
        Usuario u = new Usuario();
        u.setCorreoElectronico("cliente@test.com");
        u.setContrasena("HASH");
        u.setRol("CLIENTE");
        when(repository.findByCorreoElectronico("cliente@test.com")).thenReturn(Optional.of(u));

        var details = service.loadUserByUsername(" CLIENTE@Test.com ");

        assertEquals("cliente@test.com", details.getUsername());
        assertEquals("HASH", details.getPassword());
        assertTrue(details.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CLIENTE")));
    }

    @Test
    void usuarioInexistenteLanzaExcepcion() {
        when(repository.findByCorreoElectronico("nadie@test.com")).thenReturn(Optional.empty());
        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("nadie@test.com"));
    }
}
