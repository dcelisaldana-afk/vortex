package com.vortex.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Juego digital del catalogo.
 *
 *  Juego * ---- 1 Estudio     @ManyToOne  -> columna estudio_id
 *  Juego * ---- * Categoria   @ManyToMany -> tabla juegos_categorias
 *
 * Sprint 3: estado de moderacion (PENDIENTE, APROBADO, RECHAZADO). Solo los APROBADOS salen en la tienda.
 */
@Entity
@Table(name = "juegos")
public class Juego {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El título es obligatorio")
    @Size(max = 80, message = "Máximo 80 caracteres")
    @Column(nullable = false, length = 80)
    private String titulo;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(min = 20, max = 2000, message = "Entre 20 y 2000 caracteres")
    @Column(nullable = false, length = 2000)
    private String descripcion;

    /** Precio en pesos colombianos. 0 = gratis. */
    @NotNull(message = "El precio es obligatorio")
    @Min(value = 0, message = "El precio no puede ser negativo")
    @Max(value = 1000000, message = "El precio máximo es $1.000.000")
    @Column(nullable = false)
    private Integer precio;

    @NotNull(message = "La fecha de lanzamiento es obligatoria")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Column(nullable = false)
    private LocalDate fechaLanzamiento;

    /** Edad minima recomendada (3, 7, 12, 16 o 18). */
    @NotNull(message = "Elige la clasificación")
    @Column(nullable = false)
    private Integer edadMinima;

    public static final String PENDIENTE = "PENDIENTE";
    public static final String APROBADO = "APROBADO";
    public static final String RECHAZADO = "RECHAZADO";

    /** Portada vertical (opcional): una URL https://... o una imagen del proyecto (/img/...). */
    @Size(max = 300, message = "Máximo 300 caracteres")
    @Pattern(regexp = "^$|^https?://.+|^/img/.+", message = "Debe empezar por http://, https:// o /img/")
    @Column(length = 300)
    private String imagenUrl;

    /** Imagen ancha 16:9 para el carrusel y la ficha (opcional). */
    @Size(max = 300, message = "Máximo 300 caracteres")
    @Pattern(regexp = "^$|^https?://.+|^/img/.+", message = "Debe empezar por http://, https:// o /img/")
    @Column(length = 300)
    private String bannerUrl;

    /** Sprint 3 (HU-13): los juegos del Publicador quedan PENDIENTES hasta que el Moderador los aprueba. */
    @Column(nullable = false, length = 12, columnDefinition = "varchar(12) default 'APROBADO'")
    private String estado = PENDIENTE;

    @Column(length = 300)
    private String motivoRechazo;

    @Column(nullable = false)
    private boolean destacado = false;

    @Column(nullable = false)
    private LocalDateTime fechaPublicacion;

    @ManyToOne(optional = false)
    private Estudio estudio;

    @ManyToMany
    @JoinTable(name = "juegos_categorias",
            joinColumns = @JoinColumn(name = "juego_id"),
            inverseJoinColumns = @JoinColumn(name = "categoria_id"))
    private List<Categoria> categorias = new ArrayList<>();

    public Juego() {
    }

    public boolean isGratis() {
        return precio != null && precio == 0;
    }

    /** Numero entre 0 y 359 para el color de la portada generada. */
    public int getTono() {
        return titulo == null ? 260 : Math.floorMod(titulo.hashCode(), 360);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo == null ? null : titulo.trim(); }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion == null ? null : descripcion.trim(); }

    public Integer getPrecio() { return precio; }
    public void setPrecio(Integer precio) { this.precio = precio; }

    public LocalDate getFechaLanzamiento() { return fechaLanzamiento; }
    public void setFechaLanzamiento(LocalDate fechaLanzamiento) { this.fechaLanzamiento = fechaLanzamiento; }

    public Integer getEdadMinima() { return edadMinima; }
    public void setEdadMinima(Integer edadMinima) { this.edadMinima = edadMinima; }

    public String getImagenUrl() { return imagenUrl; }
    public void setImagenUrl(String imagenUrl) { this.imagenUrl = (imagenUrl == null || imagenUrl.isBlank()) ? null : imagenUrl.trim(); }

    public String getBannerUrl() { return bannerUrl; }
    public void setBannerUrl(String bannerUrl) { this.bannerUrl = (bannerUrl == null || bannerUrl.isBlank()) ? null : bannerUrl.trim(); }

    /** Imagen ancha si existe; si no, la portada; si no, null (se dibuja una portada con el titulo). */
    /** Imagen horizontal para el carrusel y la ficha: el banner si existe, si no la portada. */
    public String getImagenAncha() {
        if (bannerUrl != null && !bannerUrl.isBlank()) {
            return bannerUrl;
        }
        return (imagenUrl == null || imagenUrl.isBlank()) ? null : imagenUrl;
    }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public boolean isAprobado() { return APROBADO.equals(estado); }

    public String getMotivoRechazo() { return motivoRechazo; }
    public void setMotivoRechazo(String motivoRechazo) { this.motivoRechazo = motivoRechazo; }

    public boolean isDestacado() { return destacado; }
    public void setDestacado(boolean destacado) { this.destacado = destacado; }

    public LocalDateTime getFechaPublicacion() { return fechaPublicacion; }
    public void setFechaPublicacion(LocalDateTime fechaPublicacion) { this.fechaPublicacion = fechaPublicacion; }

    public Estudio getEstudio() { return estudio; }
    public void setEstudio(Estudio estudio) { this.estudio = estudio; }

    public List<Categoria> getCategorias() { return categorias; }
    public void setCategorias(List<Categoria> categorias) { this.categorias = categorias; }
}
