package com.vortex.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Estudio desarrollador que publica juegos en VORTEX.
 * Juego -> Estudio es @ManyToOne y Usuario (Publicador) -> Estudio tambien.
 */
@Entity
@Table(name = "estudios")
public class Estudio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 60, message = "Máximo 60 caracteres")
    @Column(nullable = false, unique = true, length = 60)
    private String nombre;

    @NotBlank(message = "El país es obligatorio")
    @Size(max = 40, message = "Máximo 40 caracteres")
    @Column(nullable = false, length = 40)
    private String pais;

    @Size(max = 120, message = "Máximo 120 caracteres")
    @Column(length = 120)
    private String sitioWeb;

    public Estudio() {
    }

    public Estudio(String nombre, String pais, String sitioWeb) {
        this.nombre = nombre;
        this.pais = pais;
        this.sitioWeb = sitioWeb;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre == null ? null : nombre.trim(); }

    public String getPais() { return pais; }
    public void setPais(String pais) { this.pais = pais == null ? null : pais.trim(); }

    public String getSitioWeb() { return sitioWeb; }
    public void setSitioWeb(String sitioWeb) { this.sitioWeb = (sitioWeb == null || sitioWeb.isBlank()) ? null : sitioWeb.trim(); }
}
