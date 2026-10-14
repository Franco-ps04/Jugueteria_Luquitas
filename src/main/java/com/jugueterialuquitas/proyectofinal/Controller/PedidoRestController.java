package com.jugueterialuquitas.proyectofinal.Controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.jugueterialuquitas.proyectofinal.Service.PedidoService;
import com.jugueterialuquitas.proyectofinal.Service.PedidoService.CrearPedidoRequest;
import com.jugueterialuquitas.proyectofinal.Service.PedidoService.ItemRequest;
import com.jugueterialuquitas.proyectofinal.Service.PedidoService.PedidoDetalleView;
import com.jugueterialuquitas.proyectofinal.Service.PedidoService.PedidoResumen;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoRestController {
    private final PedidoService service;

    public PedidoRestController(PedidoService service) {
        this.service = service;
    }

    // ----- LECTURAS -----

    @GetMapping("/mis-pedidos")
    public List<PedidoResumen> misPedidos(Authentication auth) {
        return service.misPedidos(auth);
    }

    @GetMapping("/cliente/{idCliente}")
    public List<PedidoResumen> pedidosDeCliente(@PathVariable("idCliente") Integer idCliente, Authentication auth) {
        return service.pedidosDeCliente(idCliente, auth);
    }

    @GetMapping("/producto/{idProducto}")
    public List<PedidoResumen> pedidosConProducto(@PathVariable("idProducto") Integer idProducto, Authentication auth) {
        return service.pedidosConProducto(idProducto, auth);
    }

    @GetMapping("/{idPedido}")
    public PedidoDetalleView obtener(@PathVariable("idPedido") Integer idPedido, Authentication auth) {
        return service.obtener(idPedido, auth);
    }

    // ----- ESCRITURAS -----

    @PostMapping
    public ResponseEntity<PedidoDetalleView> crear(@RequestBody CrearPedidoRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(request, auth));
    }

    @PostMapping("/{idPedido}/detalles")
    public ResponseEntity<PedidoDetalleView> agregarDetalle(@PathVariable("idPedido") Integer idPedido,
            @RequestBody ItemRequest item, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.agregarDetalle(idPedido, item, auth));
    }

    // Devuelve el mensaje de error como texto, igual que los otros controladores del proyecto
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<String> manejarError(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(e.getReason());
    }
}
