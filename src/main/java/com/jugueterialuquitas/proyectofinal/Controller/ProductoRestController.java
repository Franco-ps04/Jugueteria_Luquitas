package com.jugueterialuquitas.proyectofinal.Controller;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.*;
import com.jugueterialuquitas.proyectofinal.Model.*;
import com.jugueterialuquitas.proyectofinal.Service.ProductoService;
import com.jugueterialuquitas.proyectofinal.Service.ProductoImagenService;

@RestController
@RequestMapping("/api/productos")
public class ProductoRestController {
    private final ProductoService s;
    private final ProductoImagenService imagenService;

    public ProductoRestController(ProductoService s, ProductoImagenService imagenService) {
        this.s = s;
        this.imagenService = imagenService;
    }

    @PostMapping(value = "/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> subirImagen(@RequestParam("archivo") MultipartFile archivo) {
        try {
            return ResponseEntity.ok(Map.of("imagenUrl", imagenService.guardar(archivo)));
        } catch (org.springframework.web.server.ResponseStatusException e) {
            return ResponseEntity.status(e.getStatusCode()).body(e.getReason());
        }
    }

    public record ProductoResumen(Integer idProducto, String nombreJuguete, String descripcionPedagogica,
            BigDecimal precio, Integer stockActual, String imagenUrl, Categoria categoria) {
    }

    private ProductoResumen r(Producto p) {
        return new ProductoResumen(p.getIdProducto(), p.getNombreJuguete(), p.getDescripcionPedagogica(), p.getPrecio(),
                p.getStockActual(), p.getImagenUrl(), p.getCategoria());
    }

    @GetMapping
    public List<ProductoResumen> listar() {
        return s.listarTodos().stream().map(this::r).toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductoResumen> obtener(@PathVariable(value = "id") Integer id) {
        Producto p = s.buscarPorId(id);
        return p == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(r(p));
    }

    @GetMapping("/categoria/{idCategoria}")
    public List<ProductoResumen> listarPorCategoria(@PathVariable(value = "idCategoria") Integer idCategoria) {
        return s.listarPorCategoria(idCategoria).stream().map(this::r).toList();
    }

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Producto p) {
        try {
            return ResponseEntity.ok(r(s.guardar(p)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable(value = "id") Integer id, @RequestBody Producto d) {
        Producto p = s.buscarPorId(id);
        if (p == null)
            return ResponseEntity.notFound().build();
        p.setNombreJuguete(d.getNombreJuguete());
        p.setDescripcionPedagogica(d.getDescripcionPedagogica());
        p.setPrecio(d.getPrecio());
        p.setStockActual(d.getStockActual());
        p.setImagenUrl(d.getImagenUrl());
        p.setCategoria(d.getCategoria());
        try {
            return ResponseEntity.ok(r(s.guardar(p)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable(value = "id") Integer id) {
        try {
            s.eliminar(id);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.status(409)
                    .body("No se puede eliminar el producto porque tiene movimientos o pedidos relacionados.");
        }
    }
}
