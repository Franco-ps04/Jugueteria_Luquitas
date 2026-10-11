package com.jugueterialuquitas.proyectofinal.Model;

import jakarta.persistence.*;

@Entity
@Table(name = "t_detalle_movimiento")
public class DetalleMovimiento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_detalle_movimiento")
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_movimiento", nullable = false)
    private MovimientoInventario movimiento;
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_producto", nullable = false)
    private Producto producto;
    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;
    @Column(name = "stock_anterior", nullable = false)
    private Integer stockAnterior;
    @Column(name = "stock_posterior", nullable = false)
    private Integer stockPosterior;

    public Integer getId() {
        return id;
    }

    public void setId(Integer v) {
        id = v;
    }

    public MovimientoInventario getMovimiento() {
        return movimiento;
    }

    public void setMovimiento(MovimientoInventario v) {
        movimiento = v;
    }

    public Producto getProducto() {
        return producto;
    }

    public void setProducto(Producto v) {
        producto = v;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer v) {
        cantidad = v;
    }

    public Integer getStockAnterior() {
        return stockAnterior;
    }

    public void setStockAnterior(Integer v) {
        stockAnterior = v;
    }

    public Integer getStockPosterior() {
        return stockPosterior;
    }

    public void setStockPosterior(Integer v) {
        stockPosterior = v;
    }
}