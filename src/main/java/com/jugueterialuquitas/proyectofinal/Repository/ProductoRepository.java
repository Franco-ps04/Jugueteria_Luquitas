package com.jugueterialuquitas.proyectofinal.Repository;

import com.jugueterialuquitas.proyectofinal.Model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;


public interface ProductoRepository extends JpaRepository<Producto, Integer> {
}