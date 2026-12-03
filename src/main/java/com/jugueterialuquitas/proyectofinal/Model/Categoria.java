package com.jugueterialuquitas.proyectofinal.Model;

import jakarta.persistence.*;

@Entity
@Table(name = "t_categoria")
public class Categoria {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_categoria")
    private Integer idCategoria;
    @Column(name = "nombre_categoria", nullable = false, unique = true, length = 100)
    private String nombreCategoria;
    @Column(name = "descripcion_categoria", length = 255)
    private String descripcionCategoria;

    public Categoria() {
    }

    public Categoria(String n, String d) {
        nombreCategoria = n;
        descripcionCategoria = d;
    }

    public Integer getIdCategoria() {
        return idCategoria;
    }

    public void setIdCategoria(Integer v) {
        idCategoria = v;
    }

    public String getNombreCategoria() {
        return nombreCategoria;
    }

    public void setNombreCategoria(String v) {
        nombreCategoria = v;
    }

    public String getDescripcionCategoria() {
        return descripcionCategoria;
    }

    public void setDescripcionCategoria(String v) {
        descripcionCategoria = v;
    }

    @Override
    public String toString() {
        return "Categoria{" +
                "idCategoria=" + idCategoria +
                ", nombreCategoria='" + nombreCategoria + '\'' +
                '}';
    }
}