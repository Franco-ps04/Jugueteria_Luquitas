package com.jugueterialuquitas.proyectofinal.Controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.jugueterialuquitas.proyectofinal.Service.ComprobanteService;
import com.jugueterialuquitas.proyectofinal.Service.ComprobanteService.ComprobanteDetalleView;
import com.jugueterialuquitas.proyectofinal.Service.ComprobanteService.ComprobanteResumen;

@RestController
@RequestMapping("/api/comprobantes")
public class ComprobanteRestController {
    private final ComprobanteService service;

    public ComprobanteRestController(ComprobanteService service) { this.service = service; }

    @GetMapping("/mis-comprobantes")
    public List<ComprobanteResumen> misComprobantes(Authentication auth) {
        return service.misComprobantes(auth);
    }

    @GetMapping("/admin")
    public List<ComprobanteResumen> listarTodos(Authentication auth) { return service.listarTodos(auth); }

    @GetMapping("/{idComprobante}")
    public ComprobanteDetalleView obtener(@PathVariable Integer idComprobante, Authentication auth) {
        return service.obtener(idComprobante, auth);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<String> manejarError(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(ex.getReason());
    }
}
