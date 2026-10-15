package com.jugueterialuquitas.proyectofinal.Security;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private JwtService service;

    @BeforeEach
    void setUp() throws Exception {
        service = new JwtService();
        setField(service, "secret", "01234567890123456789012345678901");
        setField(service, "expirationMs", 3600000L);
    }

    @Test
    void generarTokenIncluyeCorreoYRol() {
        String token = service.generarToken("cliente@test.com", "CLIENTE");
        assertFalse(token.isBlank());
        assertEquals("cliente@test.com", service.extraerCorreo(token));
        assertEquals("CLIENTE", service.extraerRol(token));
    }

    @Test
    void tokenGeneradoEsValido() {
        String token = service.generarToken("admin@test.com", "ADMINISTRADOR");
        assertTrue(service.esValido(token));
    }

    @Test
    void tokenAlteradoEsInvalido() {
        String token = service.generarToken("admin@test.com", "ADMINISTRADOR");
        String alterado = token.substring(0, token.length() - 2) + "xx";
        assertFalse(service.esValido(alterado));
    }

    @Test
    void tokenInvalidoNoExtraeCorreo() {
        assertThrows(Exception.class, () -> service.extraerCorreo("token-invalido"));
    }

    private void setField(Object target, String name, Object value) throws Exception {
        Field field = JwtService.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
