
package com.jugueterialuquitas.proyectofinal.Controller;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.jugueterialuquitas.proyectofinal.Service.PedidoService;
import com.jugueterialuquitas.proyectofinal.Service.PedidoService.*;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoRestController {
    private final PedidoService s;

    public PedidoRestController(PedidoService s) {
        this.s = s;
    }

    // ----- LECTURAS -----

    @GetMapping("/mis-pedidos")
    public List<PedidoResumen> misPedidos(Authentication auth) {
        return s.misPedidos(auth);
    }

    @GetMapping("/cliente/{idCliente}")
    public List<PedidoResumen> porCliente(@PathVariable("idCliente") Integer idCliente, Authentication auth) {
        return s.pedidosDeCliente(idCliente, auth);
    }

    @GetMapping("/producto/{idProducto}")
    public List<PedidoResumen> porProducto(@PathVariable("idProducto") Integer idProducto, Authentication auth) {
        return s.pedidosConProducto(idProducto, auth);
    }

    @GetMapping("/{id}")
    public PedidoDetalleView obtener(@PathVariable("id") Integer id, Authentication auth) {
        return s.obtener(id, auth);
    }

    // ----- ESCRITURAS -----

    @PostMapping
    public ResponseEntity<PedidoDetalleView> crear(@RequestBody CrearPedidoRequest req, Authentication auth) {
        return ResponseEntity.status(201).body(s.crear(req, auth));
    }

    @PostMapping("/{id}/detalles")
    public ResponseEntity<PedidoDetalleView> agregarDetalle(@PathVariable("id") Integer id,
            @RequestBody ItemRequest item, Authentication auth) {
        return ResponseEntity.status(201).body(s.agregarDetalle(id, item, auth));
    }

    // Devuelve el mensaje de error como texto, igual que los otros controladores del proyecto
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<String> manejarError(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(e.getReason());
    }
}