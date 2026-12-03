package com.jugueterialuquitas.proyectofinal.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jugueterialuquitas.proyectofinal.Model.DetalleMovimiento;

public interface DetalleMovimientoRepository extends JpaRepository<DetalleMovimiento, Integer> {
    List<DetalleMovimiento> findByMovimiento_IdOrderByIdAsc(Integer idMovimiento);
}
