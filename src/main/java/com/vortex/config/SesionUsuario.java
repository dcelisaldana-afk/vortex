package com.vortex.config;

import java.io.Serializable;

import com.vortex.entity.Usuario;

/**
 * Datos del usuario conectado que se guardan en la sesion HTTP (atributo "usuario").
 * Se guarda una copia pequeña y no la entidad, para no arrastrar Hibernate a la sesion.
 */
public class SesionUsuario implements Serializable {

    public static final String ATRIBUTO = "usuario";

    private final Long id;
    private final String nombre;
    private final String correo;
    private final String rolCodigo;
    private final String rolNombre;
    private final Long estudioId;
    private final String estudioNombre;

    public SesionUsuario(Long id, String nombre, String correo, String rolCodigo, String rolNombre,
                         Long estudioId, String estudioNombre) {
        this.id = id;
        this.nombre = nombre;
        this.correo = correo;
        this.rolCodigo = rolCodigo;
        this.rolNombre = rolNombre;
        this.estudioId = estudioId;
        this.estudioNombre = estudioNombre;
    }

    public static SesionUsuario de(Usuario u) {
        return new SesionUsuario(u.getId(), u.getNombre(), u.getCorreo(),
                u.getRol().getCodigo(), u.getRol().getNombre(),
                u.getEstudio() == null ? null : u.getEstudio().getId(),
                u.getEstudio() == null ? null : u.getEstudio().getNombre());
    }

    public boolean es(String codigo) {
        return rolCodigo.equals(codigo);
    }

    /** Iniciales para el avatar del menu. */
    public String getIniciales() {
        String[] partes = nombre.trim().split("\\s+");
        String ini = partes[0].substring(0, 1);
        if (partes.length > 1) {
            ini += partes[1].substring(0, 1);
        }
        return ini.toUpperCase();
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getCorreo() { return correo; }
    public String getRolCodigo() { return rolCodigo; }
    public String getRolNombre() { return rolNombre; }
    public Long getEstudioId() { return estudioId; }
    public String getEstudioNombre() { return estudioNombre; }
}
