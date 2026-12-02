package com.vortex.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * Solicitud de reembolso de una compra (Sprint 3, HU-14).
 * El Cliente la pide; SOLO Soporte la aprueba o la rechaza (como la autorizacion del fiscal en ForenTrack).
 *
 *  Reembolso 1 ---- 1 Compra    @OneToOne  -> columna compra_id (una solicitud por compra)
 *  Reembolso * ---- 1 Usuario   @ManyToOne -> atendido_por_id (el agente de Soporte)
 */
@Entity
@Table(name = "reembolsos")
public class Reembolso {

    public static final String PENDIENTE = "PENDIENTE";
    public static final String APROBADO = "APROBADO";
    public static final String RECHAZADO = "RECHAZADO";

    /** Motivos que el Cliente puede elegir. */
    public static final java.util.List<String> MOTIVOS = java.util.List.of(
            "El juego no funciona en mi equipo",
            "Lo compré por error",
            "No es lo que esperaba",
            "Compré el juego equivocado",
            "Otro motivo");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    private Compra compra;

    @Column(nullable = false, length = 60)
    private String motivo;

    @Column(length = 500)
    private String detalle;

    @Column(nullable = false)
    private LocalDateTime fechaSolicitud;

    @Column(nullable = false, length = 12)
    private String estado = PENDIENTE;

    /** Respuesta de Soporte al Cliente (obligatoria al rechazar). */
    @Column(length = 500)
    private String respuesta;

    private LocalDateTime fechaRespuesta;

    @ManyToOne
    private Usuario atendidoPor;

    public Reembolso() {
    }

    public boolean isPendiente() { return PENDIENTE.equals(estado); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Compra getCompra() { return compra; }
    public void setCompra(Compra compra) { this.compra = compra; }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }

    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = (detalle == null || detalle.isBlank()) ? null : detalle.trim(); }

    public LocalDateTime getFechaSolicitud() { return fechaSolicitud; }
    public void setFechaSolicitud(LocalDateTime fechaSolicitud) { this.fechaSolicitud = fechaSolicitud; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getRespuesta() { return respuesta; }
    public void setRespuesta(String respuesta) { this.respuesta = respuesta; }

    public LocalDateTime getFechaRespuesta() { return fechaRespuesta; }
    public void setFechaRespuesta(LocalDateTime fechaRespuesta) { this.fechaRespuesta = fechaRespuesta; }

    public Usuario getAtendidoPor() { return atendidoPor; }
    public void setAtendidoPor(Usuario atendidoPor) { this.atendidoPor = atendidoPor; }
}
