package com.jugueterialuquitas.proyectofinal.Controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.jugueterialuquitas.proyectofinal.Model.Categoria;
import com.jugueterialuquitas.proyectofinal.Model.Producto;
import com.jugueterialuquitas.proyectofinal.Repository.CategoriaRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ProductoRepository;

/**
 * Actualización de una relación: cambia la categoría de un producto existente.
 * Se usa PUT (y no PATCH) porque SecurityConfig ya protege PUT /api/productos/** con rol ADMINISTRADOR.
 */
@RestController
@RequestMapping("/api/productos")
public class ProductoCategoriaRestController {
    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;

    public ProductoCategoriaRestController(ProductoRepository productoRepository,
            CategoriaRepository categoriaRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    public record CambiarCategoriaRequest(Integer idCategoria) {
    }

    public record ProductoCategoriaView(Integer idProducto, String nombreJuguete, Integer idCategoria,
            String nombreCategoria) {
    }

    @PutMapping("/{id}/categoria")
    public ResponseEntity<?> cambiarCategoria(@PathVariable("id") Integer id,
            @RequestBody CambiarCategoriaRequest body) {
        if (body == null || body.idCategoria() == null)
            return ResponseEntity.badRequest().body("Indica el idCategoria.");
        Producto p = productoRepository.findById(id).orElse(null);
        if (p == null)
            return ResponseEntity.notFound().build();
        Categoria c = categoriaRepository.findById(body.idCategoria()).orElse(null);
        if (c == null)
            return ResponseEntity.badRequest().body("La categoría seleccionada no existe.");
        p.setCategoria(c);
        productoRepository.save(p);
        return ResponseEntity.ok(new ProductoCategoriaView(p.getIdProducto(), p.getNombreJuguete(),
                c.getIdCategoria(), c.getNombreCategoria()));
    }
}