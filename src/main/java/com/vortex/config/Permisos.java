package com.vortex.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.util.AntPathMatcher;

import com.vortex.entity.Rol;

/**
 * Matriz de permisos de VORTEX en un solo lugar (HU-04).
 * La usan:
 *  - SesionInterceptor: para rechazar una pagina aunque se escriba la direccion a mano
 *  - ModeloGlobal: para armar el menu lateral solo con las opciones del rol
 * La primera regla que coincide con la ruta es la que manda.
 */
public final class Permisos {

    private static final AntPathMatcher MATCHER = new AntPathMatcher();

    /** Rutas que se pueden ver sin iniciar sesion. */
    private static final List<String> PUBLICAS = List.of(
            "/", "/catalogo", "/catalogo/**", "/login", "/registro", "/logout",
            "/css/**", "/js/**", "/img/**", "/favicon.ico", "/error", "/error/**");

    private static final String ADMIN = Rol.ADMINISTRADOR;
    private static final String CLIENTE = Rol.CLIENTE;
    private static final String PUBLICADOR = Rol.PUBLICADOR;
    private static final String MODERADOR = Rol.MODERADOR;
    private static final String SOPORTE = Rol.SOPORTE;
    private static final Set<String> TODOS = Set.of(ADMIN, CLIENTE, PUBLICADOR, MODERADOR, SOPORTE);

    private record Regla(String patron, Set<String> roles) { }

    private static final List<Regla> REGLAS = List.of(
            // Usuarios: el Administrador gestiona; Soporte solo consulta el listado
            new Regla("/usuarios/lista", Set.of(ADMIN, SOPORTE)),
            new Regla("/usuarios", Set.of(ADMIN)),
            new Regla("/usuarios/**", Set.of(ADMIN)),
            // Juegos: Administrador y Publicador registran; el Moderador consulta
            new Regla("/juegos/nuevo", Set.of(ADMIN, PUBLICADOR)),
            new Regla("/juegos/editar/**", Set.of(ADMIN, PUBLICADOR)),
            new Regla("/juegos/guardar", Set.of(ADMIN, PUBLICADOR)),
            new Regla("/juegos/eliminar/**", Set.of(ADMIN, PUBLICADOR)),
            new Regla("/juegos", Set.of(ADMIN, PUBLICADOR, MODERADOR)),
            new Regla("/juegos/lista", Set.of(ADMIN, PUBLICADOR, MODERADOR)),
            // Categorias y estudios: solo el Administrador
            new Regla("/categorias", Set.of(ADMIN)),
            new Regla("/categorias/**", Set.of(ADMIN)),
            new Regla("/estudios", Set.of(ADMIN)),
            new Regla("/estudios/**", Set.of(ADMIN)),
            // Sprint 2: carrito, biblioteca y pago solo para el Cliente
            new Regla("/carrito", Set.of(CLIENTE)),
            new Regla("/carrito/**", Set.of(CLIENTE)),
            new Regla("/biblioteca", Set.of(CLIENTE)),
            new Regla("/compras/nuevo", Set.of(CLIENTE)),
            new Regla("/compras/confirmar", Set.of(CLIENTE)),
            // Compras: el Cliente ve las suyas; Administrador y Soporte ven todas
            new Regla("/compras", Set.of(CLIENTE, ADMIN, SOPORTE)),
            new Regla("/compras/**", Set.of(CLIENTE, ADMIN, SOPORTE)),
            // Sprint 3 - HU-12/13: reseñas (solo el Cliente escribe; Moderador y Administrador ocultan)
            new Regla("/resenas/nuevo", Set.of(CLIENTE)),
            new Regla("/resenas/guardar", Set.of(CLIENTE)),
            new Regla("/resenas/eliminar/**", Set.of(CLIENTE)),
            new Regla("/resenas/ocultar/**", Set.of(MODERADOR, ADMIN)),
            new Regla("/resenas/mostrar/**", Set.of(MODERADOR, ADMIN)),
            new Regla("/resenas", Set.of(CLIENTE, MODERADOR, ADMIN)),
            new Regla("/resenas/**", Set.of(CLIENTE, MODERADOR, ADMIN)),
            // HU-12: aprobar o rechazar juegos nuevos
            new Regla("/moderacion", Set.of(MODERADOR, ADMIN)),
            new Regla("/moderacion/**", Set.of(MODERADOR, ADMIN)),
            // HU-14: reembolsos; solo Soporte aprueba o rechaza
            new Regla("/reembolsos/nuevo", Set.of(CLIENTE)),
            new Regla("/reembolsos/solicitar", Set.of(CLIENTE)),
            new Regla("/reembolsos/resolver/**", Set.of(SOPORTE)),
            new Regla("/reembolsos", Set.of(CLIENTE, SOPORTE, ADMIN)),
            new Regla("/reembolsos/**", Set.of(CLIENTE, SOPORTE, ADMIN)),
            // HU-15: reporte de ventas del Publicador (el Administrador ve todos los estudios)
            new Regla("/reportes", Set.of(PUBLICADOR, ADMIN)),
            new Regla("/reportes/**", Set.of(PUBLICADOR, ADMIN)),
            // HU-16: auditoria y rendimiento solo para el Administrador
            new Regla("/auditoria", Set.of(ADMIN)),
            new Regla("/auditoria/**", Set.of(ADMIN)),
            // Cualquier otra pagina interna: cualquier rol con sesion
            new Regla("/**", TODOS));

    private Permisos() {
    }

    public static boolean esPublica(String ruta) {
        return PUBLICAS.stream().anyMatch(p -> MATCHER.match(p, ruta));
    }

    public static boolean permite(String rol, String ruta) {
        for (Regla regla : REGLAS) {
            if (MATCHER.match(regla.patron(), ruta)) {
                return regla.roles().contains(rol);
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ menu lateral

    /** Opcion simple del menu. */
    public record Enlace(String titulo, String url, boolean activo) {
        public String getTitulo() { return titulo; }
        public String getUrl() { return url; }
        public boolean isActivo() { return activo; }
    }

    /** Grupo desplegable del menu (una entidad con sus 3 paginas) o enlace directo si no tiene hijos. */
    public record Grupo(String clave, String titulo, String icono, String url, boolean activo, List<Enlace> hijos) {
        public String getClave() { return clave; }
        public String getTitulo() { return titulo; }
        public String getIcono() { return icono; }
        public String getUrl() { return url; }
        public boolean isActivo() { return activo; }
        public List<Enlace> getHijos() { return hijos; }
        public boolean isDesplegable() { return !hijos.isEmpty(); }
    }

    /** Arma el menu del rol; ruta = pagina actual, para marcar la opcion activa. */
    public static List<Grupo> menu(String rol, String ruta) {
        List<Grupo> menu = new ArrayList<>();
        menu.add(new Grupo("panel", "Panel", "bi-grid-1x2-fill", "/panel", ruta.equals("/panel"), List.of()));
        menu.add(new Grupo("tienda", "Tienda", "bi-shop", "/", ruta.equals("/"), List.of()));
        menu.add(new Grupo("catalogo", "Catálogo completo", "bi-grid-3x3-gap-fill", "/catalogo",
                ruta.startsWith("/catalogo"), List.of()));
        if (permite(rol, "/carrito")) {
            menu.add(new Grupo("carrito", "Carrito", "bi-cart3", "/carrito", ruta.startsWith("/carrito"), List.of()));
        }
        if (permite(rol, "/biblioteca")) {
            menu.add(new Grupo("biblioteca", "Mi biblioteca", "bi-collection-play-fill", "/biblioteca",
                    ruta.equals("/biblioteca"), List.of()));
        }
        agregarEntidad(menu, rol, ruta, "compras", Rol.CLIENTE.equals(rol) ? "Mis compras" : "Ventas",
                "bi-receipt", "/compras", "Pagar carrito", "Historial");
        agregarEntidad(menu, rol, ruta, "resenas", Rol.CLIENTE.equals(rol) ? "Mis reseñas" : "Reseñas",
                "bi-star-half", "/resenas", "Escribir reseña", Rol.CLIENTE.equals(rol) ? "Mis reseñas" : "Listado");
        agregarEntidad(menu, rol, ruta, "reembolsos", "Reembolsos", "bi-arrow-counterclockwise", "/reembolsos",
                "Solicitar", Rol.CLIENTE.equals(rol) ? "Mis solicitudes" : "Solicitudes");
        agregarEntidad(menu, rol, ruta, "moderacion", "Moderación", "bi-shield-check", "/moderacion",
                null, "Cola de revisión");
        agregarEntidad(menu, rol, ruta, "reportes", "Reporte de ventas", "bi-graph-up-arrow", "/reportes",
                null, "Ventas por fecha");
        agregarEntidad(menu, rol, ruta, "juegos", "Juegos", "bi-controller", "/juegos", "Registrar", "Listado");
        agregarEntidad(menu, rol, ruta, "categorias", "Categorías", "bi-tags-fill", "/categorias", "Registrar", "Listado");
        agregarEntidad(menu, rol, ruta, "estudios", "Estudios", "bi-building-fill", "/estudios", "Registrar", "Listado");
        agregarEntidad(menu, rol, ruta, "usuarios", "Usuarios", "bi-people-fill", "/usuarios", "Registrar", "Listado");
        if (permite(rol, "/auditoria")) {
            List<Enlace> hijos = new ArrayList<>();
            agregarSiPermite(hijos, rol, ruta, "Resumen", "/auditoria");
            agregarSiPermite(hijos, rol, ruta, "Registro de acciones", "/auditoria/lista");
            agregarSiPermite(hijos, rol, ruta, "Rendimiento", "/auditoria/rendimiento");
            menu.add(new Grupo("auditoria", "Auditoría", "bi-journal-text", "/auditoria",
                    ruta.startsWith("/auditoria"), hijos));
        }
        return menu;
    }

    private static void agregarEntidad(List<Grupo> menu, String rol, String ruta, String clave, String titulo,
                                       String icono, String base, String tituloFormulario, String tituloLista) {
        List<Enlace> hijos = new ArrayList<>();
        agregarSiPermite(hijos, rol, ruta, "Resumen", base);
        if (tituloFormulario != null) {
            agregarSiPermite(hijos, rol, ruta, tituloFormulario, base + "/nuevo");
        }
        agregarSiPermite(hijos, rol, ruta, tituloLista, base + "/lista");
        if (!hijos.isEmpty()) {
            boolean activo = ruta.equals(base) || ruta.startsWith(base + "/");
            menu.add(new Grupo(clave, titulo, icono, hijos.get(0).url(), activo, hijos));
        }
    }

    private static void agregarSiPermite(List<Enlace> hijos, String rol, String ruta, String titulo, String url) {
        if (permite(rol, url)) {
            boolean activo = ruta.equals(url) || (url.endsWith("/nuevo") && ruta.contains("/editar/"));
            hijos.add(new Enlace(titulo, url, activo));
        }
    }
}
