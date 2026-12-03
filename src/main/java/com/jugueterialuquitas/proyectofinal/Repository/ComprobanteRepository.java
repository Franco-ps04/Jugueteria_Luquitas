package com.jugueterialuquitas.proyectofinal.Repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import com.jugueterialuquitas.proyectofinal.Model.Comprobante;

public interface ComprobanteRepository extends JpaRepository<Comprobante, Integer> {
    Optional<Comprobante> findByPedido_Id(Integer idPedido);
    List<Comprobante> findAllByOrderByFechaEmisionDesc();
    List<Comprobante> findByPedido_Cliente_IdOrderByFechaEmisionDesc(Integer idCliente);
}
