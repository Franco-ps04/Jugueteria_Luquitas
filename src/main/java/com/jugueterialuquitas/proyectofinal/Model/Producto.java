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

    @Column(name = "descripcion_pedagogica", nullable = false, length = 255)
    private String descripcionPedagogica;

    @Column(name = "precio", nullable = false, precision = 10, scale = 2)
    private BigDecimal precio;

    @Column(name = "stock_actual", nullable = false)
    private Integer stockActual;

    @Lob
    @Column(name = "imagen")
    private byte[] imagen;

    @Column(name = "imagen_tipo", length = 50)
    private String imagenTipo;

    @ManyToOne
    @JoinColumn(name = "t_categoria_id_categoria", nullable = false)
    private Categoria categoria;

    // ===== Constructores =====
    public Producto() {
    }

    // ===== Getters y Setters =====
    public Integer getIdProducto() {
        return idProducto;
    }

    public void setIdProducto(Integer idProducto) {
        this.idProducto = idProducto;
    }

    public String getNombreJuguete() {
        return nombreJuguete;
    }

    public void setNombreJuguete(String nombreJuguete) {
        this.nombreJuguete = nombreJuguete;
    }

    public String getDescripcionPedagogica() {
        return descripcionPedagogica;
    }

    public void setDescripcionPedagogica(String descripcionPedagogica) {
        this.descripcionPedagogica = descripcionPedagogica;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    public Integer getStockActual() {
        return stockActual;
    }

    public void setStockActual(Integer stockActual) {
        this.stockActual = stockActual;
    }

    public byte[] getImagen() {
        return imagen;
    }

    public void setImagen(byte[] imagen) {
        this.imagen = imagen;
    }

    public String getImagenTipo() {
        return imagenTipo;
    }

    public void setImagenTipo(String imagenTipo) {
        this.imagenTipo = imagenTipo;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }
}