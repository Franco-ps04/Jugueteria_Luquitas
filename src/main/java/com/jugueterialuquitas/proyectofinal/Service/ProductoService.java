package com.jugueterialuquitas.proyectofinal.Service;

import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import com.jugueterialuquitas.proyectofinal.Model.*;
import com.jugueterialuquitas.proyectofinal.Repository.*;

@Service
public class ProductoService {
    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;

    public ProductoService(ProductoRepository p, CategoriaRepository c) {
        productoRepository = p;
        categoriaRepository = c;
    }

    public List<Producto> listarTodos() {
        return productoRepository.findAll();
    }

    public Producto buscarPorId(Integer id) {
        return productoRepository.findById(id).orElse(null);
    }

    public List<Producto> listarPorCategoria(Integer id) {
        return productoRepository.findByCategoria_IdCategoria(id);
    }

    @Transactional
    public Producto guardar(Producto p) {
        if (p.getNombreJuguete() == null || p.getNombreJuguete().isBlank())
            throw new IllegalArgumentException("El nombre del producto es obligatorio.");
        if (p.getDescripcionPedagogica() == null || p.getDescripcionPedagogica().isBlank())
            throw new IllegalArgumentException("La descripción del producto es obligatoria.");
        if (p.getPrecio() == null || p.getPrecio().signum() < 0)
            throw new IllegalArgumentException("El precio debe ser un número igual o mayor que cero.");
        if (p.getStockActual() == null || p.getStockActual() < 0)
            throw new IllegalArgumentException("El stock debe ser igual o mayor que cero.");
        if (p.getCategoria() == null || p.getCategoria().getIdCategoria() == null)
            throw new IllegalArgumentException("Selecciona una categoría existente.");
        Categoria c = categoriaRepository.findById(p.getCategoria().getIdCategoria())
                .orElseThrow(() -> new IllegalArgumentException("La categoría seleccionada no existe."));
        p.setCategoria(c);
        if (p.getImagenUrl() != null) {
            p.setImagenUrl(p.getImagenUrl().trim());
            if (p.getImagenUrl().length() > 500)
                throw new IllegalArgumentException("La URL de imagen admite hasta 500 caracteres.");
        }
        p.setNombreJuguete(p.getNombreJuguete().trim());
        p.setDescripcionPedagogica(p.getDescripcionPedagogica().trim());
        return productoRepository.save(p);
    }

    /** Actualiza únicamente la relación entre un producto existente y una categoría existente. */
    @Transactional
    public Producto cambiarCategoria(Integer idProducto, Integer idCategoria) {
        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El producto no existe."));
        Categoria categoria = categoriaRepository.findById(idCategoria)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La categoría no existe."));
        producto.setCategoria(categoria);
        return productoRepository.save(producto);
    }

    @Transactional
    public void eliminar(Integer id) {
        if (!productoRepository.existsById(id))
            return;
        productoRepository.deleteById(id);
    }
}