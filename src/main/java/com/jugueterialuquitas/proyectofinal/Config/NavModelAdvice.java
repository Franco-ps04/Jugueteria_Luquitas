package com.jugueterialuquitas.proyectofinal.Config;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/* import com.jugueterialuquitas.proyectofinal.Model.Cliente; */
import com.jugueterialuquitas.proyectofinal.Repository.ClienteRepository;

@ControllerAdvice
public class NavModelAdvice {

    private final ClienteRepository clienteRepository;

    public NavModelAdvice(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    @ModelAttribute("usuarioAutenticado")
    public boolean usuarioAutenticado() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }

    @ModelAttribute("usuarioActual")
    public String usuarioActual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {

            String correo = authentication.getName();

            return clienteRepository.findByUsuario_CorreoElectronico(correo)
                    .map(cliente -> cliente.getNombre())
                    .filter(nombre -> nombre != null && !nombre.isBlank())
                    .orElse(correo);
        }
        return "";
    }
}
