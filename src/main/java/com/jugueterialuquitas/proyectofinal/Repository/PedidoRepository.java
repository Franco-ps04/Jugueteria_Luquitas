package com.jugueterialuquitas.proyectofinal.Repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.jugueterialuquitas.proyectofinal.Model.Pedido;

public interface PedidoRepository extends JpaRepository<Pedido, Integer> {
    List<Pedido> findByCliente_IdOrderByFechaPedidoDesc(Integer idCliente);
}