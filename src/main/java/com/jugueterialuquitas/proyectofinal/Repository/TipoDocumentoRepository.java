package com.jugueterialuquitas.proyectofinal.Repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.jugueterialuquitas.proyectofinal.Model.TipoDocumento;

public interface TipoDocumentoRepository extends JpaRepository<TipoDocumento, Integer> {
    Optional<TipoDocumento> findByAbreviatura(String abreviatura);

    Optional<TipoDocumento> findByAbreviaturaIgnoreCase(String abreviatura);
}