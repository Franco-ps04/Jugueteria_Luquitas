package com.jugueterialuquitas.proyectofinal.Controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import com.jugueterialuquitas.proyectofinal.Service.UsuarioService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping ("/registrar")
public class RegistroController {
    private final UsuarioService usuarioService;

    public RegistroController (UsuarioService usuarioService){
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String registrar() {
        return "registrar";
    }

    @PostMapping("/registrar")
    public String procesarRegistro(
            @RequestParam("nombre") String nombre,
            @RequestParam("apellido") String apellido,
            @RequestParam("dniRuc") String dniRuc,
            @RequestParam("telefono") String telefono,
            @RequestParam("correo") String correo,
            @RequestParam("contrasena") String contrasena,
            Model model) {

        try {
            usuarioService.registrarCliente(
                    nombre, apellido, dniRuc, telefono, correo, contrasena
            );
            return "redirect:/login?registro=ok";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            return "registrar";
        }
    }
}
