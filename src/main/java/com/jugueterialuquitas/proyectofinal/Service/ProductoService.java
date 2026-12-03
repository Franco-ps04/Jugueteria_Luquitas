package com.jugueterialuquitas.proyectofinal.Service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.jugueterialuquitas.proyectofinal.Model.Categoria;
import com.jugueterialuquitas.proyectofinal.Model.Producto;
import com.jugueterialuquitas.proyectofinal.Repository.CategoriaRepository;
import com.jugueterialuquitas.proyectofinal.Repository.ProductoRepository;

@Service
public class ProductoService {
    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;

    public ProductoService(ProductoRepository p, CategoriaRepository c) {
        productoRepository = p;
        categoriaRepository = c;
    }

    @Transactional(readOnly = true)
    public List<Producto> listarTodos() {
        return productoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Producto buscarPorId(Integer id) {
        return productoRepository.findById(id).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<Producto> listarPorCategoria(Integer id) {
        return productoRepository.findByCategoria_IdCategoria(id);
    }

    /**
     * Crea productos con stock inicial cero. El stock se administra exclusivamente
     * desde el módulo de inventario, nunca desde el formulario del catálogo.
     */
    @Transactional
    public Producto guardar(Producto p) {
        validarDatos(p);
        if (p.getIdProducto() != null) {
            throw new IllegalArgumentException("No se permite asignar manualmente el identificador del producto.");
        }
        Categoria categoria = buscarCategoria(p);
        normalizarDatos(p);
        p.setCategoria(categoria);
        p.setStockActual(0);
        return productoRepository.save(p);
    }

    /** Actualiza los datos comerciales y conserva el stock actual almacenado. */
    @Transactional
    public Producto actualizar(Integer idProducto, Producto datos) {
        validarDatos(datos);
        Categoria categoria = buscarCategoria(datos);
        normalizarDatos(datos);

        Producto existente = productoRepository.findByIdForUpdate(idProducto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El producto no existe."));

        existente.setNombreJuguete(datos.getNombreJuguete());
        existente.setDescripcionPedagogica(datos.getDescripcionPedagogica());
        existente.setPrecio(datos.getPrecio());
        existente.setImagenUrl(datos.getImagenUrl());
        existente.setCategoria(categoria);
        // No copiar stockActual desde el request: solo InventarioService lo modifica.
        return productoRepository.save(existente);
    }

    private void validarDatos(Producto p) {
        if (p == null) {
            throw new IllegalArgumentException("Los datos del producto son obligatorios.");
        }
        if (p.getNombreJuguete() == null || p.getNombreJuguete().isBlank())
            throw new IllegalArgumentException("El nombre del producto es obligatorio.");
        if (p.getNombreJuguete().trim().length() > 150)
            throw new IllegalArgumentException("El nombre admite hasta 150 caracteres.");
        if (p.getDescripcionPedagogica() == null || p.getDescripcionPedagogica().isBlank())
            throw new IllegalArgumentException("La descripción del producto es obligatoria.");
        if (p.getPrecio() == null || p.getPrecio().signum() <= 0)
            throw new IllegalArgumentException("El precio debe ser mayor que cero.");
        if (p.getCategoria() == null || p.getCategoria().getIdCategoria() == null)
            throw new IllegalArgumentException("Selecciona una categoría existente.");
    }

    private Categoria buscarCategoria(Producto p) {
        return categoriaRepository.findById(p.getCategoria().getIdCategoria())
                .orElseThrow(() -> new IllegalArgumentException("La categoría seleccionada no existe."));
    }

    private void normalizarDatos(Producto p) {
        p.setNombreJuguete(p.getNombreJuguete().trim());
        p.setDescripcionPedagogica(p.getDescripcionPedagogica().trim());
        if (p.getImagenUrl() != null) {
            p.setImagenUrl(p.getImagenUrl().trim());
            if (p.getImagenUrl().isBlank()) p.setImagenUrl(null);
            if (p.getImagenUrl() != null && p.getImagenUrl().length() > 500)
                throw new IllegalArgumentException("La URL de imagen admite hasta 500 caracteres.");
        }
    }

    @Transactional
    public Producto cambiarCategoria(Integer idProducto, Integer idCategoria) {
        Producto producto = productoRepository.findByIdForUpdate(idProducto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El producto no existe."));
        Categoria categoria = categoriaRepository.findById(idCategoria)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La categoría no existe."));
        producto.setCategoria(categoria);
        return productoRepository.save(producto);
    }

    @Transactional
    public void eliminar(Integer id) {
        if (!productoRepository.existsById(id)) return;
        productoRepository.deleteById(id);
    }
}