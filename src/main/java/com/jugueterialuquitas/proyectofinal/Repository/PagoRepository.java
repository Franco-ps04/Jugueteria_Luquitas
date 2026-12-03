package com.jugueterialuquitas.proyectofinal.Repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.jugueterialuquitas.proyectofinal.Model.Pago;

public interface PagoRepository extends JpaRepository<Pago, Integer> {
    Optional<Pago> findByPedido_Id(Integer idPedido);
    List<Pago> findAllByOrderByFechaSolicitudDesc();
    List<Pago> findByPedido_Cliente_IdOrderByFechaSolicitudDesc(Integer idCliente);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pago p where p.id = :idPago")
    Optional<Pago> findByIdForUpdate(@Param("idPago") Integer idPago);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pago p where p.pedido.id = :idPedido")
    Optional<Pago> findByPedidoIdForUpdate(@Param("idPedido") Integer idPedido);
}
