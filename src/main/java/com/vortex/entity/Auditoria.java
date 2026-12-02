package com.vortex.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Registro de auditoria (Sprint 3, HU-16): quien hizo que, cuando y desde que IP.
 * Se guardan el correo y el rol como texto (y no una relacion) para que el registro
 * no cambie aunque el usuario se edite despues. Nadie puede editar ni borrar registros.
 */
@Entity
@Table(name = "auditoria")
public class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(nullable = false, length = 100)
    private String usuario;

    @Column(nullable = false, length = 20)
    private String rol;

    /** Codigo de la accion, por ejemplo LOGIN, COMPRA, JUEGO_APROBADO, REEMBOLSO_APROBADO. */
    @Column(nullable = false, length = 30)
    private String accion;

    @Column(nullable = false, length = 400)
    private String detalle;

    @Column(length = 45)
    private String ip;

    public Auditoria() {
    }

    public Auditoria(String usuario, String rol, String accion, String detalle, String ip) {
        this(LocalDateTime.now(), usuario, rol, accion, detalle, ip);
    }

    /** Con fecha explicita: la usan los datos de prueba para simular dias anteriores. */
    public Auditoria(LocalDateTime fecha, String usuario, String rol, String accion, String detalle, String ip) {
        this.fecha = fecha;
        this.usuario = usuario;
        this.rol = rol;
        this.accion = accion;
        String texto = detalle == null ? "" : detalle;
        this.detalle = texto.length() > 400 ? texto.substring(0, 400) : texto;
        this.ip = ip;
    }

    public Long getId() { return id; }
    public LocalDateTime getFecha() { return fecha; }
    public String getUsuario() { return usuario; }
    public String getRol() { return rol; }
    public String getAccion() { return accion; }
    public String getDetalle() { return detalle; }
    public String getIp() { return ip; }

    /** Grupo de la accion para el color de la etiqueta: LOGIN_FALLIDO -> LOGIN. */
    public String getGrupo() {
        int i = accion.indexOf('_');
        return (i < 0 ? accion : accion.substring(0, i)).toLowerCase();
    }
}
