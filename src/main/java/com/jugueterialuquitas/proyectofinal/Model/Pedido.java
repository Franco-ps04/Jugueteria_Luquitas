package com.jugueterialuquitas.proyectofinal.Model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "t_pedido")
public class Pedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pedido")
    private Integer id;
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente cliente;
    @Column(name = "fecha_pedido", nullable = false)
    private LocalDateTime fechaPedido;
    @Column(name = "estado_pedido", nullable = false, length = 30)
    private String estadoPedido;
    @Column(name = "subtotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;
    @Column(name = "igv", nullable = false, precision = 10, scale = 2)
    private BigDecimal igv = BigDecimal.ZERO;
    @Column(name = "total", nullable = false, precision = 10, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;
    @Column(name = "modalidad_entrega", nullable = false, length = 20)
    private String modalidadEntrega = "RECOJO_TIENDA";
    @Column(name = "fecha_listo_recojo")
    private LocalDateTime fechaListoRecojo;
    @Column(name = "fecha_entrega")
    private LocalDateTime fechaEntrega;

    @PrePersist
    protected void onCreate() {
        if (fechaPedido == null)
            fechaPedido = LocalDateTime.now();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer v) {
        id = v;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente v) {
        cliente = v;
    }

    public LocalDateTime getFechaPedido() {
        return fechaPedido;
    }

    public void setFechaPedido(LocalDateTime v) {
        fechaPedido = v;
    }

    public String getEstadoPedido() {
        return estadoPedido;
    }

    public void setEstadoPedido(String v) {
        estadoPedido = v;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal v) {
        subtotal = v;
    }

    public BigDecimal getIgv() {
        return igv;
    }

    public void setIgv(BigDecimal v) {
        igv = v;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal v) {
        total = v;
    }

    public String getModalidadEntrega() { return modalidadEntrega; }
    public void setModalidadEntrega(String v) { modalidadEntrega = v; }
    public LocalDateTime getFechaListoRecojo() { return fechaListoRecojo; }
    public void setFechaListoRecojo(LocalDateTime v) { fechaListoRecojo = v; }
    public LocalDateTime getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(LocalDateTime v) { fechaEntrega = v; }
}