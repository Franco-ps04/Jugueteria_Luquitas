package com.jugueterialuquitas.proyectofinal.Repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.jugueterialuquitas.proyectofinal.Model.MovimientoInventario;

public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Integer> {

    @Query("""
            SELECT m
            FROM MovimientoInventario m
            WHERE (:tipoMovimiento IS NULL OR m.tipoMovimiento = :tipoMovimiento)
              AND (:fechaDesde IS NULL OR m.fechaMovimiento >= :fechaDesde)
              AND (:fechaHasta IS NULL OR m.fechaMovimiento <= :fechaHasta)
              AND (:idProducto IS NULL OR EXISTS (
                    SELECT d.id
                    FROM DetalleMovimiento d
                    WHERE d.movimiento.id = m.id
                      AND d.producto.idProducto = :idProducto
              ))
            ORDER BY m.fechaMovimiento DESC, m.id DESC
            """)
    List<MovimientoInventario> buscarConFiltros(
            @Param("tipoMovimiento") String tipoMovimiento,
            @Param("idProducto") Integer idProducto,
            @Param("fechaDesde") LocalDateTime fechaDesde,
            @Param("fechaHasta") LocalDateTime fechaHasta);
}
