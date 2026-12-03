package com.jugueterialuquitas.proyectofinal.Dto;

public record CategoriaAdminView(
        Integer idCategoria,
        String nombreCategoria,
        String descripcionCategoria,
        long cantidadProductos) {
}
