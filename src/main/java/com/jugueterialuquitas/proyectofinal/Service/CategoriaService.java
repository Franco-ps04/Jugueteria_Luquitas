package com.jugueterialuquitas.proyectofinal.Service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.jugueterialuquitas.proyectofinal.Dto.CategoriaAdminView;
import com.jugueterialuquitas.proyectofinal.Model.Categoria;
import com.jugueterialuquitas.proyectofinal.Repository.*;

@Service
public class CategoriaService {
    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public CategoriaService(CategoriaRepository c, ProductoRepository p) {
        categoriaRepository = c;
        productoRepository = p;
    }

    public List<Categoria> listarTodas() {
        return categoriaRepository.findAll();
    }

    public Categoria buscar(Integer id) {
        return categoriaRepository.findById(id).orElse(null);
    }

    public List<CategoriaAdminView> listarParaAdmin() {
        return categoriaRepository.findAll().stream()
                .map(c -> new CategoriaAdminView(c.getIdCategoria(), c.getNombreCategoria(),
                        c.getDescripcionCategoria(),
                        productoRepository.countByCategoria_IdCategoria(c.getIdCategoria())))
                .toList();
    }

    @Transactional
    public Categoria guardar(Categoria c) {
        String n = c.getNombreCategoria() == null ? "" : c.getNombreCategoria().trim();
        if (n.isBlank())
            throw new IllegalArgumentException("El nombre de la categoría es obligatorio.");
        if (n.length() > 100)
            throw new IllegalArgumentException("El nombre admite hasta 100 caracteres.");
        if (categoriaRepository.existsByNombreCategoriaIgnoreCase(n)) {
            boolean duplicado = categoriaRepository.findAll().stream().anyMatch(
                    x -> x.getNombreCategoria().equalsIgnoreCase(n) && !x.getIdCategoria().equals(c.getIdCategoria()));
            if (duplicado)
                throw new IllegalArgumentException("Ya existe una categoría con ese nombre.");
        }
        c.setNombreCategoria(n);
        if (c.getDescripcionCategoria() != null)
            c.setDescripcionCategoria(c.getDescripcionCategoria().trim());
        return categoriaRepository.save(c);
    }

    @Transactional
    public void eliminar(Integer id) {
        if (!categoriaRepository.existsById(id))
            return;
        if (productoRepository.existsByCategoria_IdCategoria(id))
            throw new CategoriaEnUsoException("No se puede eliminar: hay productos asociados.");
        categoriaRepository.deleteById(id);
    }
}