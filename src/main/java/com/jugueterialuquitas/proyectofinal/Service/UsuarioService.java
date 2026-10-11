package com.jugueterialuquitas.proyectofinal.Service;

import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.jugueterialuquitas.proyectofinal.Model.*;
import com.jugueterialuquitas.proyectofinal.Repository.*;

@Service
public class UsuarioService {
    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final AdministradorRepository administradorRepository;
    private final TipoDocumentoRepository tipoDocumentoRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository u, ClienteRepository c, AdministradorRepository a,
            TipoDocumentoRepository t, PasswordEncoder p) {
        usuarioRepository = u;
        clienteRepository = c;
        administradorRepository = a;
        tipoDocumentoRepository = t;
        passwordEncoder = p;
    }

    @Transactional
    public void registrarAdministrador(String nombre, String apellido, String correo, String contrasena) {
        correo = limpiar(correo).toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByCorreoElectronico(correo))
            return;
        Usuario u = new Usuario();
        u.setCorreoElectronico(correo);
        u.setContrasena(passwordEncoder.encode(contrasena));
        u.setRol("ADMINISTRADOR");
        usuarioRepository.save(u);
        Administrador a = new Administrador();
        a.setNombre(limpiar(nombre));
        a.setApellido(limpiar(apellido));
        a.setUsuario(u);
        administradorRepository.save(a);
    }

    @Transactional
    public void registrarCliente(String nombre, String apellido, String tipoDocumentoCodigo, String numeroDocumento,
            String telefono, String correo, String contrasena) {
        nombre = limpiar(nombre);
        apellido = limpiar(apellido);
        tipoDocumentoCodigo = limpiar(tipoDocumentoCodigo).toUpperCase(Locale.ROOT);
        numeroDocumento = limpiar(numeroDocumento);
        telefono = limpiar(telefono);
        correo = limpiar(correo).toLowerCase(Locale.ROOT);
        if (nombre.isBlank() || apellido.isBlank() || tipoDocumentoCodigo.isBlank() || numeroDocumento.isBlank() || telefono.isBlank()
                || correo.isBlank() || contrasena == null || contrasena.isBlank())
            throw new IllegalArgumentException("Completa todos los campos obligatorios.");
        if (!nombre.matches("^[\\p{L} .'-]{2,100}$") || !apellido.matches("^[\\p{L} .'-]{2,100}$"))
            throw new IllegalArgumentException("Nombre y apellido deben contener al menos 2 caracteres y solo letras.");
        if (!correo.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
            throw new IllegalArgumentException("Ingresa un correo electrónico válido.");
        if (contrasena.length() < 6)
            throw new IllegalArgumentException("La contraseña debe tener al menos 6 caracteres.");
        if (!telefono.isBlank() && !telefono.matches("^9[0-9]{8}$"))
            throw new IllegalArgumentException("El teléfono debe tener 9 dígitos y comenzar con 9.");
        validarDocumento(tipoDocumentoCodigo, numeroDocumento);
        if (usuarioRepository.existsByCorreoElectronico(correo))
            throw new IllegalArgumentException("Ya existe una cuenta con ese correo electrónico.");
        TipoDocumento td = tipoDocumentoRepository.findByAbreviaturaIgnoreCase(tipoDocumentoCodigo)
                .orElseThrow(() -> new IllegalArgumentException("Selecciona un tipo de documento válido."));
        if (!Boolean.TRUE.equals(td.getActivo()))
            throw new IllegalArgumentException("Ese tipo de documento no está disponible.");
        Usuario u = new Usuario();
        u.setCorreoElectronico(correo);
        u.setContrasena(passwordEncoder.encode(contrasena));
        u.setRol("CLIENTE");
        usuarioRepository.save(u);
        Cliente c = new Cliente();
        c.setNombre(nombre);
        c.setApellido(apellido);
        c.setTipoDocumento(td);
        c.setNumeroDocumento(numeroDocumento);
        c.setTelefono(telefono);
        c.setUsuario(u);
        clienteRepository.save(c);
    }

    private void validarDocumento(String tipo, String n) {
        boolean v = switch (tipo) {
            case "DNI" -> n.matches("^[0-9]{8}$");
            case "RUC10" -> n.matches("^10[0-9]{9}$");
            case "RUC20" -> n.matches("^20[0-9]{9}$");
            case "CE" -> n.matches("^[0-9]{9}$");
            default -> false;
        };
        if (!v)
            throw new IllegalArgumentException(switch (tipo) {
                case "DNI" -> "El DNI debe tener exactamente 8 dígitos.";
                case "RUC10" -> "El RUC 10 debe tener 11 dígitos y comenzar con 10.";
                case "RUC20" -> "El RUC 20 debe tener 11 dígitos y comenzar con 20.";
                case "CE" -> "El carnet de extranjería debe tener 9 dígitos.";
                default -> "Selecciona un tipo de documento válido.";
            });
    }

    private String limpiar(String v) {
        return v == null ? "" : v.trim();
    }
}
