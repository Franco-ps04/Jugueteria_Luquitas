package com.jugueterialuquitas.proyectofinal.Repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.jugueterialuquitas.proyectofinal.Model.Producto;

public interface ProductoRepository extends JpaRepository<Producto, Integer> {
    List<Producto> findByCategoria_IdCategoria(Integer idCategoria);
    List<Producto> findAllByOrderByNombreJugueteAsc();
    boolean existsByCategoria_IdCategoria(Integer idCategoria);
    long countByCategoria_IdCategoria(Integer idCategoria);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.idProducto = :id")
    Optional<Producto> findByIdForUpdate(@Param("id") Integer id);
}
