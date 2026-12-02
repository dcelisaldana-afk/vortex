package com.vortex.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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

/**
 * Usuario del sistema. La contraseña NUNCA se guarda en texto plano:
 * se guarda el hash SHA-256 de (sal + contraseña) y la sal aleatoria.
 *
 *  Usuario * ---- 1 Rol       @ManyToOne (obligatorio)
 *  Usuario * ---- 1 Estudio   @ManyToOne (solo para el rol Publicador)
 *  Usuario * ---- * Juego     @ManyToMany (biblioteca del cliente, tabla usuarios_juegos) [Sprint 2]
 */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false, unique = true, length = 100)
    private String correo;

    @Column(nullable = false, length = 64)
    private String passwordHash;

    @Column(nullable = false, length = 32)
    private String sal;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(nullable = false)
    private LocalDateTime fechaRegistro;

    private LocalDateTime ultimoAcceso;

    @ManyToOne(optional = false)
    private Rol rol;

    @ManyToOne
    private Estudio estudio;

    // Biblioteca: juegos que el cliente ya compro (Sprint 2, HU-11)
    @ManyToMany
    @JoinTable(name = "usuarios_juegos",
            joinColumns = @JoinColumn(name = "usuario_id"),
            inverseJoinColumns = @JoinColumn(name = "juego_id"))
    private List<Juego> biblioteca = new ArrayList<>();

    public Usuario() {
    }

    public boolean esRol(String codigo) {
        return rol != null && rol.getCodigo().equals(codigo);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getSal() { return sal; }
    public void setSal(String sal) { this.sal = sal; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDateTime fechaRegistro) { this.fechaRegistro = fechaRegistro; }

    public LocalDateTime getUltimoAcceso() { return ultimoAcceso; }
    public void setUltimoAcceso(LocalDateTime ultimoAcceso) { this.ultimoAcceso = ultimoAcceso; }

    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }

    public List<Juego> getBiblioteca() { return biblioteca; }
    public void setBiblioteca(List<Juego> biblioteca) { this.biblioteca = biblioteca; }

    public Estudio getEstudio() { return estudio; }
    public void setEstudio(Estudio estudio) { this.estudio = estudio; }
}
