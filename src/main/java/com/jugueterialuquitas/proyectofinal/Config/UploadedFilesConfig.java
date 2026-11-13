package com.jugueterialuquitas.proyectofinal.Config;

import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class UploadedFilesConfig implements WebMvcConfigurer {
    @Value("${app.upload-dir:uploads}")
    private String directorioBase;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path directorio = Paths.get(directorioBase).toAbsolutePath().normalize();
        String ubicacion = directorio.toUri().toString();
        if (!ubicacion.endsWith("/")) {
            ubicacion += "/";
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations(ubicacion);
    }
}
