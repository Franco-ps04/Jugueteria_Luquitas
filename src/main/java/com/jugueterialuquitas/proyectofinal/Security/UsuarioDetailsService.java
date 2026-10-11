package com.jugueterialuquitas.proyectofinal.Security;

import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import com.jugueterialuquitas.proyectofinal.Repository.UsuarioRepository;

@Service
public class UsuarioDetailsService implements UserDetailsService {
    private final UsuarioRepository r;

    public UsuarioDetailsService(UsuarioRepository r) {
        this.r = r;
    }

    @Override
    public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {
        var u = r.findByCorreoElectronico(correo.trim().toLowerCase())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado."));
        return User.withUsername(u.getCorreoElectronico()).password(u.getContrasena())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + u.getRol()))).build();
    }
}
