package com.jugueterialuquitas.proyectofinal.Model;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "t_usuario")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Integer id;
    @Column(name = "correo_electronico", nullable = false, unique = true, length = 150)
    private String correoElectronico;
    @Column(name = "contrasena", nullable = false, length = 255)
    private String contrasena;
    @Column(name = "rol", nullable = false, length = 20)
    private String rol;
    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;

    @PrePersist
    protected void onCreate() {
        if (fechaRegistro == null)
            fechaRegistro = LocalDateTime.now();
    }

    public Usuario() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getCorreoElectronico() {
        return correoElectronico;
    }

    public void setCorreoElectronico(String v) {
        correoElectronico = v;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String v) {
        contrasena = v;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String v) {
        rol = v;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime v) {
        fechaRegistro = v;
    }
}