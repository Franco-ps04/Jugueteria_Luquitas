package com.jugueterialuquitas.proyectofinal.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductoImagenService {
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Map<String, String> EXTENSIONES_PERMITIDAS = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif");

    private final Path directorioImagenes;

    public ProductoImagenService(@Value("${app.upload-dir:uploads}") String directorioBase) {
        this.directorioImagenes = Paths.get(directorioBase).toAbsolutePath().normalize().resolve("productos");
    }

    public String guardar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona una imagen para subir.");
        }
        if (archivo.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La imagen no debe superar los 5 MB.");
        }

        String extension = EXTENSIONES_PERMITIDAS.get(archivo.getContentType());
        if (extension == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Formato no permitido. Utiliza JPG, PNG, WEBP o GIF.");
        }

        String nombreSeguro = UUID.randomUUID() + extension;
        try {
            Files.createDirectories(directorioImagenes);
            Path destino = directorioImagenes.resolve(nombreSeguro).normalize();
            if (!destino.startsWith(directorioImagenes)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre de archivo no válido.");
            }
            try (InputStream contenido = archivo.getInputStream()) {
                Files.copy(contenido, destino);
            }
            return "/uploads/productos/" + nombreSeguro;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo guardar la imagen del producto.", e);
        }
    }
}
