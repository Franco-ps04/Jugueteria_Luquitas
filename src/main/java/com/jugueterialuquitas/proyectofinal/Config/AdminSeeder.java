package com.jugueterialuquitas.proyectofinal.Config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import com.jugueterialuquitas.proyectofinal.Service.UsuarioService;

@Configuration
public class AdminSeeder {
    @Bean
    CommandLineRunner crearAdmin(UsuarioService s) {
        return args -> s.registrarAdministrador(
                "Admin", "Luquitas", "luquitas@gmail.com", "PizzaPlanet");
    }
}
