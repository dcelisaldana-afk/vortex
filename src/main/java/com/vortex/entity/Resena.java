package com.vortex.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Reseña de un juego (Sprint 3, HU-12). Solo la puede escribir un Cliente que compro el juego,
 * y solo una por juego (la puede editar). El Moderador la puede ocultar (HU-13).
 *
 *  Resena * ---- 1 Usuario   @ManyToOne -> columna usuario_id
 *  Resena * ---- 1 Juego     @ManyToOne -> columna juego_id
 */
@Entity
@Table(name = "resenas", uniqueConstraints = @UniqueConstraint(columnNames = {"usuario_id", "juego_id"}))
public class Resena {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Elige una calificación")
    @Min(value = 1, message = "La calificación va de 1 a 5")
    @Max(value = 5, message = "La calificación va de 1 a 5")
    @Column(nullable = false)
    private Integer calificacion;

    @NotBlank(message = "Escribe tu opinión")
    @Size(min = 10, max = 1000, message = "Entre 10 y 1000 caracteres")
    @Column(nullable = false, length = 1000)
    private String comentario;

    @Column(nullable = false)
    private LocalDateTime fecha;

    /** false cuando el Moderador la oculta. */
    @Column(nullable = false)
    private boolean visible = true;

    @Column(length = 200)
    private String motivoOculta;

    @ManyToOne(optional = false)
    private Usuario usuario;

    @ManyToOne(optional = false)
    private Juego juego;

    public Resena() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getCalificacion() { return calificacion; }
    public void setCalificacion(Integer calificacion) { this.calificacion = calificacion; }

    public String getComentario() { return comentario; }
    public void setComentario(String comentario) { this.comentario = comentario == null ? null : comentario.trim(); }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    public boolean isVisible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }

    public String getMotivoOculta() { return motivoOculta; }
    public void setMotivoOculta(String motivoOculta) { this.motivoOculta = motivoOculta; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public Juego getJuego() { return juego; }
    public void setJuego(Juego juego) { this.juego = juego; }
}
