package com.jugueterialuquitas.proyectofinal.Repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.jugueterialuquitas.proyectofinal.Model.Pedido;

public interface PedidoRepository extends JpaRepository<Pedido, Integer> {
    List<Pedido> findByCliente_IdOrderByFechaPedidoDesc(Integer idCliente);

    List<Pedido> findAllByOrderByFechaPedidoDesc();

    List<Pedido> findByEstadoPedidoIgnoreCaseOrderByFechaPedidoDesc(String estadoPedido);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.id = :idPedido")
    Optional<Pedido> findByIdForUpdate(@Param("idPedido") Integer idPedido);
}
