package com.jugueterialuquitas.proyectofinal.Model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "t_carrito")
public class Carrito {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_carrito")
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente cliente;
    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;
    @Column(name = "monto_total_temporal", nullable = false, precision = 10, scale = 2)
    private BigDecimal montoTotalTemporal = BigDecimal.ZERO;

    @PrePersist
    protected void onCreate() {
        if (fechaCreacion == null)
            fechaCreacion = LocalDateTime.now();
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

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime v) {
        fechaCreacion = v;
    }

    public BigDecimal getMontoTotalTemporal() {
        return montoTotalTemporal;
    }

    public void setMontoTotalTemporal(BigDecimal v) {
        montoTotalTemporal = v;
    }
}