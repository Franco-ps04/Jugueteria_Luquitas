package com.jugueterialuquitas.proyectofinal.Controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import com.jugueterialuquitas.proyectofinal.Repository.TipoDocumentoRepository;
import com.jugueterialuquitas.proyectofinal.Service.UsuarioService;

@Controller
@RequestMapping("/registrar")
public class RegistroController {
    private final UsuarioService usuarios;
    private final TipoDocumentoRepository tipos;

    public RegistroController(UsuarioService u, TipoDocumentoRepository t) {
        usuarios = u;
        tipos = t;
    }

    @GetMapping
    public String registrar(Model m) {
        m.addAttribute("tiposDocumento",
                tipos.findAll().stream().filter(t -> Boolean.TRUE.equals(t.getActivo())).toList());
        return "registrar";
    }

    @PostMapping
    public String procesar(@RequestParam("nombre") String nombre, @RequestParam("apellido") String apellido,
            @RequestParam("tipoDocumento") String tipoDocumento, @RequestParam("dniRuc") String dniRuc,
            @RequestParam("telefono") String telefono, @RequestParam("correo") String correo,
            @RequestParam("contrasena") String contrasena, Model m) {
        try {
            usuarios.registrarCliente(nombre, apellido, tipoDocumento, dniRuc, telefono, correo, contrasena);
            return "redirect:/login?registro=ok";
        } catch (IllegalArgumentException e) {
            m.addAttribute("error", e.getMessage());
            m.addAttribute("tiposDocumento",
                    tipos.findAll().stream().filter(t -> Boolean.TRUE.equals(t.getActivo())).toList());
            m.addAttribute("nombreIngresado", nombre);
            m.addAttribute("apellidoIngresado", apellido);
            m.addAttribute("documentoIngresado", dniRuc);
            m.addAttribute("tipoDocumentoIngresado", tipoDocumento);
            m.addAttribute("telefonoIngresado", telefono);
            m.addAttribute("correoIngresado", correo);
            return "registrar";
        }
    }
}
