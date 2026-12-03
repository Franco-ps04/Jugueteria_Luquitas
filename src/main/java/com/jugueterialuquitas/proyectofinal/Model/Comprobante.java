package com.jugueterialuquitas.proyectofinal.Model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "t_comprobante")
public class Comprobante {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_comprobante")
    private Integer id;
    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_pedido", nullable = false, unique = true)
    private Pedido pedido;
    @Column(name = "tipo_comprobante", nullable = false, length = 20)
    private String tipoComprobante;
    @Column(name = "serie", nullable = false, length = 10)
    private String serie;
    @Column(name = "numero", nullable = false, length = 20)
    private String numero;
    @Column(name = "fecha_emision", nullable = false)
    private LocalDateTime fechaEmision;
    @Column(name = "metodo_pago", nullable = false, length = 30)
    private String metodoPago;
    @Column(name = "estado_comprobante", nullable = false, length = 20)
    private String estadoComprobante = "EMITIDO";

    @PrePersist
    protected void onCreate() {
        if (fechaEmision == null)
            fechaEmision = LocalDateTime.now();
        if (estadoComprobante == null || estadoComprobante.isBlank())
            estadoComprobante = "EMITIDO";
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer v) {
        id = v;
    }

    public Pedido getPedido() {
        return pedido;
    }

    public void setPedido(Pedido v) {
        pedido = v;
    }

    public String getTipoComprobante() {
        return tipoComprobante;
    }

    public void setTipoComprobante(String v) {
        tipoComprobante = v;
    }

    public String getSerie() {
        return serie;
    }

    public void setSerie(String v) {
        serie = v;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String v) {
        numero = v;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDateTime v) {
        fechaEmision = v;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(String v) {
        metodoPago = v;
    }

    public String getEstadoComprobante() {
        return estadoComprobante;
    }

    public void setEstadoComprobante(String v) {
        estadoComprobante = v;
    }
}