package com.jugueterialuquitas.proyectofinal.Controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.jugueterialuquitas.proyectofinal.Service.PagoService;
import com.jugueterialuquitas.proyectofinal.Service.PagoService.ConfirmarEfectivoRequest;
import com.jugueterialuquitas.proyectofinal.Service.PagoService.PagoResponse;
import com.jugueterialuquitas.proyectofinal.Service.PagoService.SimularPagoRequest;

@RestController
@RequestMapping("/api/pagos")
public class PagoRestController {
    private final PagoService service;

    public PagoRestController(PagoService service) { this.service = service; }

    @PostMapping("/simular")
    public ResponseEntity<PagoResponse> simular(@RequestBody SimularPagoRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.simular(request, auth));
    }

    @GetMapping("/mis-pagos")
    public List<PagoResponse> misPagos(Authentication auth) { return service.misPagos(auth); }

    @GetMapping("/admin")
    public List<PagoResponse> listarAdmin(Authentication auth) { return service.listarAdmin(auth); }

    @GetMapping("/pedido/{idPedido}")
    public PagoResponse porPedido(@PathVariable Integer idPedido, Authentication auth) {
        return service.porPedido(idPedido, auth);
    }

    @PatchMapping("/{idPago}/confirmar-efectivo")
    public PagoResponse confirmarEfectivo(@PathVariable Integer idPago,
            @RequestBody ConfirmarEfectivoRequest request, Authentication auth) {
        return service.confirmarEfectivo(idPago, request, auth);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<String> manejarError(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(ex.getReason());
    }
}
