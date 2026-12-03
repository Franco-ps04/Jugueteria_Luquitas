package com.jugueterialuquitas.proyectofinal.Config;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import com.jugueterialuquitas.proyectofinal.Repository.*;

@ControllerAdvice
public class NavModelAdvice {
    private final ClienteRepository clientes;
    private final AdministradorRepository admins;

    public NavModelAdvice(ClienteRepository c, AdministradorRepository a) {
        clientes = c;
        admins = a;
    }

    private Authentication auth() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    @ModelAttribute("usuarioAutenticado")
    public boolean autenticado() {
        var a = auth();
        return a != null && a.isAuthenticated() && !(a instanceof AnonymousAuthenticationToken);
    }

    @ModelAttribute("usuarioActual")
    public String actual() {
        var a = auth();
        if (a != null && a.isAuthenticated() && !(a instanceof AnonymousAuthenticationToken)) {
            String correo = a.getName();
            return clientes.findByUsuario_CorreoElectronico(correo).map(x -> x.getNombre())
                    .or(() -> admins.findByUsuario_CorreoElectronico(correo).map(x -> x.getNombre()))
                    .filter(x -> x != null && !x.isBlank()).orElse(correo);
        }
        return "";
    }

    @ModelAttribute("usuarioRol")
    public String rol() {
        var a = auth();
        if (a != null && a.isAuthenticated() && !(a instanceof AnonymousAuthenticationToken))
            return a.getAuthorities().stream().map(GrantedAuthority::getAuthority).filter(x -> x.startsWith("ROLE_"))
                    .map(x -> x.substring(5)).findFirst().orElse("");
        return "";
    }
}
