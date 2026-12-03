package com.jugueterialuquitas.proyectofinal.Model;

import jakarta.persistence.*;

@Entity
@Table(name = "t_tipo_documento")
public class TipoDocumento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tipo_documento")
    private Integer id;
    @Column(name = "nombre", nullable = false, unique = true, length = 80)
    private String nombre;
    @Column(name = "abreviatura", nullable = false, unique = true, length = 10)
    private String abreviatura;
    @Column(name = "longitud_min", nullable = false)
    private Integer longitudMin;
    @Column(name = "longitud_max", nullable = false)
    private Integer longitudMax;
    @Column(name = "activo", nullable = false)
    private Boolean activo = true;

    public TipoDocumento() {
    }

    public TipoDocumento(String nombre, String abreviatura, Integer min, Integer max) {
        this.nombre = nombre;
        this.abreviatura = abreviatura;
        this.longitudMin = min;
        this.longitudMax = max;
        this.activo = true;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String v) {
        nombre = v;
    }

    public String getAbreviatura() {
        return abreviatura;
    }

    public void setAbreviatura(String v) {
        abreviatura = v;
    }

    public String getCodigo() {
        return abreviatura;
    }

    public void setCodigo(String v) {
        abreviatura = v;
    }

    public Integer getLongitudMin() {
        return longitudMin;
    }

    public void setLongitudMin(Integer v) {
        longitudMin = v;
    }

    public Integer getLongitudMax() {
        return longitudMax;
    }

    public void setLongitudMax(Integer v) {
        longitudMax = v;
    }

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(Boolean v) {
        activo = v;
    }
}