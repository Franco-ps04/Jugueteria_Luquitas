package com.jugueterialuquitas.proyectofinal.Controller;

import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.jugueterialuquitas.proyectofinal.Model.Contacto;
import com.jugueterialuquitas.proyectofinal.Repository.ContactoRepository;

/** Endpoint público para recibir consultas desde el formulario de contacto. */
@RestController
@RequestMapping("/api/contactos")
public class ContactoRestController {
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private final ContactoRepository repository;

    public ContactoRestController(ContactoRepository repository) {
        this.repository = repository;
    }

    public record ContactoRequest(String nombreRemitente, String correoRemitente, String asunto, String mensaje) {}
    public record ContactoResponse(Integer id, String mensaje, String fechaEnvio) {}
    public record ErrorResponse(String error) {}

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody(required = false) ContactoRequest request) {
        if (request == null) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Completa los datos del formulario."));
        }

        String nombre = limpiar(request.nombreRemitente());
        String correo = limpiar(request.correoRemitente()).toLowerCase(Locale.ROOT);
        String asunto = limpiar(request.asunto());
        String mensaje = limpiar(request.mensaje());

        if (nombre.isEmpty() || correo.isEmpty() || asunto.isEmpty() || mensaje.isEmpty()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Todos los campos son obligatorios."));
        }
        if (nombre.length() > 150 || correo.length() > 150 || asunto.length() > 150) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Uno de los campos supera la longitud permitida."));
        }
        if (!EMAIL.matcher(correo).matches()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Ingresa un correo electrónico válido."));
        }
        if (mensaje.length() > 275) {
            return ResponseEntity.badRequest().body(new ErrorResponse("El mensaje no puede superar los 275 caracteres."));
        }

        Contacto contacto = new Contacto();
        contacto.setNombreRemitente(nombre);
        contacto.setCorreoRemitente(correo);
        contacto.setAsunto(asunto);
        contacto.setMensaje(mensaje);
        Contacto guardado = repository.save(contacto);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                new ContactoResponse(guardado.getId(), "Tu mensaje se envió correctamente.",
                        guardado.getFechaEnvio().toString()));
    }

    private String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
