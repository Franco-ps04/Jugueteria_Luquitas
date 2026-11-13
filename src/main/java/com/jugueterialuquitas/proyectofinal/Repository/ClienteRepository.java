package com.jugueterialuquitas.proyectofinal.Repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import com.jugueterialuquitas.proyectofinal.Model.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, Integer> {
    Optional<Cliente> findByUsuario_CorreoElectronico(String correo);

    @EntityGraph(attributePaths = { "tipoDocumento", "usuario" })
    List<Cliente> findAllByOrderByIdAsc();
}