package com.jugueterialuquitas.proyectofinal.Model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "t_movimiento_inventario")
public class MovimientoInventario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_movimiento")
    private Integer id;
    @Column(name = "fecha_movimiento", nullable = false)
    private LocalDateTime fechaMovimiento;
    @Column(name = "tipo_movimiento", nullable = false, length = 20)
    private String tipoMovimiento;
    @Column(name = "motivo", nullable = false, length = 150)
    private String motivo;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_administrador")
    private Administrador administrador;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_pedido")
    private Pedido pedido;
    @Column(name = "observacion", length = 255)
    private String observacion;

    @PrePersist
    protected void onCreate() {
        if (fechaMovimiento == null)
            fechaMovimiento = LocalDateTime.now();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer v) {
        id = v;
    }

    public LocalDateTime getFechaMovimiento() {
        return fechaMovimiento;
    }

    public void setFechaMovimiento(LocalDateTime v) {
        fechaMovimiento = v;
    }

    public String getTipoMovimiento() {
        return tipoMovimiento;
    }

    public void setTipoMovimiento(String v) {
        tipoMovimiento = v;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String v) {
        motivo = v;
    }

    public Administrador getAdministrador() {
        return administrador;
    }

    public void setAdministrador(Administrador v) {
        administrador = v;
    }

    public Pedido getPedido() {
        return pedido;
    }

    public void setPedido(Pedido v) {
        pedido = v;
    }

    public String getObservacion() {
        return observacion;
    }

    public void setObservacion(String v) {
        observacion = v;
    }
}