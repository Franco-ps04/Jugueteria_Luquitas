package com.jugueterialuquitas.proyectofinal.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import com.jugueterialuquitas.proyectofinal.Model.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, Integer>{
    Optional<Cliente> findByUsuario_CorreoElectronico(String correoElectronico);
}
