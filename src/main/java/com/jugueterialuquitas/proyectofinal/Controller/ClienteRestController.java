package com.jugueterialuquitas.proyectofinal.Controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.jugueterialuquitas.proyectofinal.Model.Cliente;
import com.jugueterialuquitas.proyectofinal.Repository.ClienteRepository;

@RestController
@RequestMapping("/api/clientes")
public class ClienteRestController {
    private final ClienteRepository repository;

    public ClienteRestController(ClienteRepository repository) {
        this.repository = repository;
    }

    public record ClienteView(Integer id, String nombre, String apellido,
                              String tipoDocumento, String numeroDocumento,
                              String telefono, String correo, String rol) {}

    @GetMapping("/{id}")
    public ResponseEntity<ClienteView> obtener(@PathVariable("id") Integer id) {
        return repository.findById(id)
                .map(this::toView)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    private ClienteView toView(Cliente cliente) {
        return new ClienteView(
                cliente.getId(),
                cliente.getNombre(),
                cliente.getApellido(),
                cliente.getTipoDocumento().getCodigo(),
                cliente.getNumeroDocumento(),
                cliente.getTelefono(),
                cliente.getUsuario().getCorreoElectronico(),
                cliente.getUsuario().getRol());
    }
}
