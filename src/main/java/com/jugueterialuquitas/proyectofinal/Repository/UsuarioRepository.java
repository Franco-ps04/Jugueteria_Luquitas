package com.jugueterialuquitas.proyectofinal.Repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.jugueterialuquitas.proyectofinal.Model.Usuario;


public interface UsuarioRepository extends JpaRepository<Usuario, Integer>{
    Optional<Usuario> findByCorreoElectronico(String correoElectronico);
    boolean existsByCorreoElectronico(String correoElectronico);
}
