package com.jugueterialuquitas.proyectofinal.Config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import com.jugueterialuquitas.proyectofinal.Model.TipoDocumento;
import com.jugueterialuquitas.proyectofinal.Repository.TipoDocumentoRepository;

@Configuration
public class CatalogSeeder {
    @Bean
    CommandLineRunner sembrarTipos(TipoDocumentoRepository r) {
        return args -> {
            if (r.count() == 0) {
                r.save(new TipoDocumento("Documento Nacional de Identidad", "DNI", 8, 8));
                r.save(new TipoDocumento("RUC 10 - Persona natural", "RUC10", 11, 11));
                r.save(new TipoDocumento("RUC 20 - Persona jurídica", "RUC20", 11, 11));
                r.save(new TipoDocumento("Carnet de Extranjería", "CE", 9, 9));
            }
        };
    }
}
