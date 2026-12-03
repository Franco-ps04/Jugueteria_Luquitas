package com.jugueterialuquitas.proyectofinal.Controller;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.jugueterialuquitas.proyectofinal.Model.Categoria;
import com.jugueterialuquitas.proyectofinal.Model.Producto;
import com.jugueterialuquitas.proyectofinal.Service.*;

@RestController
@RequestMapping("/api/categorias")
public class CategoriaRestController {
    private final CategoriaService s;
    private final ProductoService productos;

    public CategoriaRestController(CategoriaService s, ProductoService productos) {
        this.s = s;
        this.productos = productos;
    }

    public record ProductoRelacionadoResponse(Integer idProducto, String nombreJuguete,
            String descripcionPedagogica, java.math.BigDecimal precio, Integer stockActual,
            String imagenUrl) {
    }

    public record CategoriaProductosResponse(Integer idCategoria, String nombreCategoria,
            String descripcionCategoria, List<ProductoRelacionadoResponse> productos) {
    }

    @GetMapping
    public List<Categoria> listar() {
        return s.listarTodas();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Categoria> obtener(@PathVariable("id") Integer id) {
        Categoria c = s.buscar(id);
        return c == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(c);
    }

    @GetMapping("/{id}/productos")
    public ResponseEntity<CategoriaProductosResponse> listarProductosDeCategoria(@PathVariable("id") Integer id) {
        Categoria categoria = s.buscar(id);
        if (categoria == null) {
            return ResponseEntity.notFound().build();
        }
        List<ProductoRelacionadoResponse> lista = productos.listarPorCategoria(id).stream()
                .map(this::resumenProducto)
                .toList();
        return ResponseEntity.ok(new CategoriaProductosResponse(categoria.getIdCategoria(),
                categoria.getNombreCategoria(), categoria.getDescripcionCategoria(), lista));
    }

    private ProductoRelacionadoResponse resumenProducto(Producto p) {
        return new ProductoRelacionadoResponse(p.getIdProducto(), p.getNombreJuguete(),
                p.getDescripcionPedagogica(), p.getPrecio(), p.getStockActual(), p.getImagenUrl());
    }

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Categoria c) {
        try {
            return ResponseEntity.ok(s.guardar(c));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable("id") Integer id, @RequestBody Categoria d) {
        Categoria c = s.buscar(id);
        if (c == null)
            return ResponseEntity.notFound().build();
        d.setIdCategoria(id);
        try {
            return ResponseEntity.ok(s.guardar(d));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable("id") Integer id) {
        try {
            s.eliminar(id);
            return ResponseEntity.noContent().build();
        } catch (CategoriaEnUsoException e) {
            return ResponseEntity.status(409).body(e.getMessage());
        }
    }
}
