package com.jugueterialuquitas.proyectofinal.Controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class TiendaController {

    @GetMapping("/")
    public String index() {
        return "index"; 
    }

    @GetMapping("/productos")
    public String productos() {
        return "productos"; 
    }

    @GetMapping("/contactos")
    public String contactos() {
        return "contactos";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }
}