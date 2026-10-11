package com.jugueterialuquitas.proyectofinal.Repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.jugueterialuquitas.proyectofinal.Model.Administrador;

public interface AdministradorRepository extends JpaRepository<Administrador, Integer> {
    Optional<Administrador> findByUsuario_CorreoElectronico(String correo);
}