package com.jugueterialuquitas.proyectofinal.Controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.jugueterialuquitas.proyectofinal.Service.InventarioService;
import com.jugueterialuquitas.proyectofinal.Service.InventarioService.MovimientoView;
import com.jugueterialuquitas.proyectofinal.Service.InventarioService.ProductoInventarioView;
import com.jugueterialuquitas.proyectofinal.Service.InventarioService.RegistrarAjusteRequest;
import com.jugueterialuquitas.proyectofinal.Service.InventarioService.RegistrarEntradaRequest;

@RestController
@RequestMapping("/api/inventario")
public class InventarioRestController {

    private final InventarioService service;

    public InventarioRestController(InventarioService service) {
        this.service = service;
    }

    @GetMapping
    public List<ProductoInventarioView> listarInventario() {
        return service.listarInventario();
    }

    @GetMapping("/movimientos")
    public List<MovimientoView> listarMovimientos(
            @RequestParam(required = false) String tipoMovimiento,
            @RequestParam(required = false) Integer idProducto,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {

        LocalDateTime fechaDesde = desde == null ? null : desde.atStartOfDay();
        LocalDateTime fechaHasta = hasta == null ? null : hasta.atTime(LocalTime.MAX);
        return service.listarMovimientos(tipoMovimiento, idProducto, fechaDesde, fechaHasta);
    }

    @GetMapping("/movimientos/{idMovimiento}")
    public MovimientoView obtenerMovimiento(@PathVariable Integer idMovimiento) {
        return service.obtenerMovimiento(idMovimiento);
    }

    @PostMapping("/entradas")
    public ResponseEntity<MovimientoView> registrarEntrada(
            @RequestBody RegistrarEntradaRequest request,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrarEntrada(request, auth));
    }

    @PostMapping("/ajustes")
    public ResponseEntity<MovimientoView> registrarAjuste(
            @RequestBody RegistrarAjusteRequest request,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrarAjuste(request, auth));
    }
    @org.springframework.web.bind.annotation.ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<String> manejarError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(error.getReason());
    }

}
