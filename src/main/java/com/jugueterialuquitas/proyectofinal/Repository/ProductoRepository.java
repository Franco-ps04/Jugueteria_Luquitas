package com.jugueterialuquitas.proyectofinal.Repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.jugueterialuquitas.proyectofinal.Model.Producto;

public interface ProductoRepository extends JpaRepository<Producto, Integer> {
    List<Producto> findByCategoria_IdCategoria(Integer idCategoria);
    boolean existsByCategoria_IdCategoria(Integer idCategoria);
    long countByCategoria_IdCategoria(Integer idCategoria);
}