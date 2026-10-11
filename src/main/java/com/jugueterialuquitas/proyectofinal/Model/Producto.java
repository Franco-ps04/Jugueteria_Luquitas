package com.jugueterialuquitas.proyectofinal.Model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "t_producto")
public class Producto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_producto")
    private Integer idProducto;
    @Column(name = "nombre_juguete", nullable = false, length = 150)
    private String nombreJuguete;
    @Column(name = "descripcion_pedagogica", nullable = false, columnDefinition = "TEXT")
    private String descripcionPedagogica;
    @Column(name = "precio", nullable = false, precision = 10, scale = 2)
    private BigDecimal precio;
    @Column(name = "stock_actual", nullable = false)
    private Integer stockActual;
    @Column(name = "imagen_url", length = 500)
    private String imagenUrl;
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_categoria", nullable = false)
    private Categoria categoria;

    public Producto() {
    }

    public Integer getIdProducto() {
        return idProducto;
    }

    public void setIdProducto(Integer v) {
        idProducto = v;
    }

    public String getNombreJuguete() {
        return nombreJuguete;
    }

    public void setNombreJuguete(String v) {
        nombreJuguete = v;
    }

    public String getDescripcionPedagogica() {
        return descripcionPedagogica;
    }

    public void setDescripcionPedagogica(String v) {
        descripcionPedagogica = v;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal v) {
        precio = v;
    }

    public Integer getStockActual() {
        return stockActual;
    }

    public void setStockActual(Integer v) {
        stockActual = v;
    }

    public String getImagenUrl() {
        return imagenUrl;
    }

    public void setImagenUrl(String v) {
        imagenUrl = v;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria v) {
        categoria = v;
    }
}