package com.jugueterialuquitas.proyectofinal.Model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "t_contacto")
public class Contacto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_contacto")
    private Integer id;
    @Column(name = "nombre_remitente", nullable = false, length = 150)
    private String nombreRemitente;
    @Column(name = "correo_remitente", nullable = false, length = 150)
    private String correoRemitente;
    @Column(name = "asunto", nullable = false, length = 150)
    private String asunto;
    @Column(name = "mensaje", nullable = false, columnDefinition = "TEXT")
    private String mensaje;
    @Column(name = "fecha_envio", nullable = false)
    private LocalDateTime fechaEnvio;

    @PrePersist
    protected void onCreate() {
        if (fechaEnvio == null)
            fechaEnvio = LocalDateTime.now();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer v) {
        id = v;
    }

    public String getNombreRemitente() {
        return nombreRemitente;
    }

    public void setNombreRemitente(String v) {
        nombreRemitente = v;
    }

    public String getCorreoRemitente() {
        return correoRemitente;
    }

    public void setCorreoRemitente(String v) {
        correoRemitente = v;
    }

    public String getAsunto() {
        return asunto;
    }

    public void setAsunto(String v) {
        asunto = v;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String v) {
        mensaje = v;
    }

    public LocalDateTime getFechaEnvio() {
        return fechaEnvio;
    }

    public void setFechaEnvio(LocalDateTime v) {
        fechaEnvio = v;
    }
}