package com.jugueterialuquitas.proyectofinal.Repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.jugueterialuquitas.proyectofinal.Model.DetallePedido;

public interface DetallePedidoRepository extends JpaRepository<DetallePedido, Integer> {
    List<DetallePedido> findByPedido_Id(Integer idPedido);

    List<DetallePedido> findByProducto_IdProducto(Integer idProducto);
}