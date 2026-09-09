package com.jugueterialuquitas.proyectofinal.Controller;

import com.jugueterialuquitas.proyectofinal.Model.Producto;
import com.jugueterialuquitas.proyectofinal.Service.ProductoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/productos")
public class ProductoRestController {

    @Autowired
    private ProductoService productoService;

    @GetMapping
    public List<Producto> listar() {
        return productoService.listarTodos();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Producto> obtener(@PathVariable("id") Integer id) {
        Producto producto = productoService.buscarPorId(id);
        return producto != null ? ResponseEntity.ok(producto) : ResponseEntity.notFound().build();
    }

    @GetMapping("/{id}/imagen")
    public ResponseEntity<byte[]> obtenerImagen(@PathVariable("id") Integer id) {
        Producto producto = productoService.buscarPorId(id);
        if (producto == null || producto.getImagen() == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(producto.getImagenTipo()))
                .body(producto.getImagen());
    }

    @PostMapping
    public Producto crear(@RequestBody Producto producto) {
        return productoService.guardar(producto);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Producto> actualizar(@PathVariable("id") Integer id, @RequestBody Producto datos) {
        Producto producto = productoService.buscarPorId(id);
        if (producto == null) return ResponseEntity.notFound().build();

        producto.setNombreJuguete(datos.getNombreJuguete());
        producto.setDescripcionPedagogica(datos.getDescripcionPedagogica());
        producto.setPrecio(datos.getPrecio());
        producto.setStockActual(datos.getStockActual());
        producto.setImagen(datos.getImagen());
        producto.setImagenTipo(datos.getImagenTipo());
        producto.setCategoria(datos.getCategoria());

        return ResponseEntity.ok(productoService.guardar(producto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") Integer id) {
        productoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}