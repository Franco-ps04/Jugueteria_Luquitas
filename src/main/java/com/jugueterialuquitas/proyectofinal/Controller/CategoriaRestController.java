package com.jugueterialuquitas.proyectofinal.Controller;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.jugueterialuquitas.proyectofinal.Model.Categoria;
import com.jugueterialuquitas.proyectofinal.Service.*;

@RestController
@RequestMapping("/api/categorias")
public class CategoriaRestController {
    private final CategoriaService s;

    public CategoriaRestController(CategoriaService s) {
        this.s = s;
    }

    @GetMapping
    public List<Categoria> listar() {
        return s.listarTodas();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Categoria> obtener(@PathVariable(value = "id") Integer id) {
        Categoria c = s.buscar(id);
        return c == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(c);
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
    public ResponseEntity<?> actualizar(@PathVariable(value = "id") Integer id, @RequestBody Categoria d) {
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
    public ResponseEntity<?> eliminar(@PathVariable(value = "id") Integer id) {
        try {
            s.eliminar(id);
            return ResponseEntity.noContent().build();
        } catch (CategoriaEnUsoException e) {
            return ResponseEntity.status(409).body(e.getMessage());
        }
    }
}
