package com.jugueterialuquitas.proyectofinal.Service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.jugueterialuquitas.proyectofinal.Model.Cliente;
import com.jugueterialuquitas.proyectofinal.Model.Usuario;
import com.jugueterialuquitas.proyectofinal.Repository.ClienteRepository;
import com.jugueterialuquitas.proyectofinal.Repository.UsuarioRepository;
import jakarta.transaction.Transactional;

@Service
public class UsuarioService {
    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository,
            ClienteRepository clienteRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.clienteRepository = clienteRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional 
    public void registrarCliente(String nombre, String apellido,
            String dniRuc, String telefono,
            String correo, String contrasena) {

        nombre = limpiar(nombre);
        apellido = limpiar(apellido);
        dniRuc = limpiar(dniRuc);
        telefono = limpiar(telefono);
        correo = limpiar(correo);

        if (nombre.isBlank() || apellido.isBlank() || dniRuc.isBlank()
                || telefono.isBlank() || correo.isBlank()
                || contrasena == null || contrasena.isBlank()) {
            throw new IllegalArgumentException("Todos los campos son obligatorios.");
        }

        if (!correo.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Ingresa un correo electrónico válido.");
        }

        if (contrasena.length() < 6) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 6 caracteres.");
        }

        if (usuarioRepository.existsByCorreoElectronico(correo)) {
            throw new IllegalArgumentException("Ya existe una cuenta con ese correo electrónico.");
        }

        Usuario usuario = new Usuario();
        usuario.setCorreoElectronico(correo);
        usuario.setContrasena(passwordEncoder.encode(contrasena));
        usuario.setRol("CLIENTE");
        usuarioRepository.save(usuario);

        Cliente cliente = new Cliente();
        cliente.setNombre(nombre);
        cliente.setApellido(apellido);
        cliente.setDniRuc(dniRuc);
        cliente.setTelefono(telefono);
        cliente.setUsuario(usuario);
        clienteRepository.save(cliente);
    }

    private String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
