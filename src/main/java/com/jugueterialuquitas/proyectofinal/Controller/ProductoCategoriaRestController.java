package com.jugueterialuquitas.proyectofinal.Controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.jugueterialuquitas.proyectofinal.Model.Categoria;
import com.jugueterialuquitas.proyectofinal.Model.Producto;
import com.jugueterialuquitas.proyectofinal.Service.ProductoService;

/**
 * Actualización de una relación: cambia la categoría de un producto existente.
 * Se usa PUT (y no PATCH) porque SecurityConfig ya protege PUT /api/productos/** con rol ADMINISTRADOR.
 */

@RestController
@RequestMapping("/api/productos")
public class ProductoCategoriaRestController {
    private final ProductoService productoService;

    public ProductoCategoriaRestController(ProductoService productoService) {
        this.productoService = productoService;
    }

    public record CambiarCategoriaRequest(Integer idCategoria) {
    }

    public record ProductoCategoriaResponse(Integer idProducto, String nombreJuguete,
            Integer idCategoria, String nombreCategoria) {
    }

    @PutMapping("/{idProducto}/categoria")
    public ResponseEntity<ProductoCategoriaResponse> cambiarCategoria(
            @PathVariable("idProducto") Integer idProducto, @RequestBody CambiarCategoriaRequest request) {
        if (request == null || request.idCategoria() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica idCategoria.");
        }
        Producto producto = productoService.cambiarCategoria(idProducto, request.idCategoria());
        Categoria categoria = producto.getCategoria();
        return ResponseEntity.ok(new ProductoCategoriaResponse(producto.getIdProducto(),
                producto.getNombreJuguete(), categoria.getIdCategoria(), categoria.getNombreCategoria()));
    }
}
