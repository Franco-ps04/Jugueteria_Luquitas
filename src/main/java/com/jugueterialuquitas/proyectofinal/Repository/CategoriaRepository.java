package com.jugueterialuquitas.proyectofinal.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.jugueterialuquitas.proyectofinal.Model.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {
    boolean existsByNombreCategoriaIgnoreCase(String nombre);
}