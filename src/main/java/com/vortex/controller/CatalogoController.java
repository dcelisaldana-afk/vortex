package com.vortex.controller;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.vortex.config.SesionUsuario;
import com.vortex.dao.CategoriaDao;
import com.vortex.dao.DetalleCompraDao;
import com.vortex.dao.JuegoDao;
import com.vortex.dao.ResenaDao;
import com.vortex.dao.UsuarioDao;
import com.vortex.entity.Categoria;
import com.vortex.entity.Juego;
import com.vortex.entity.Resena;
import com.vortex.entity.Rol;
import com.vortex.entity.Usuario;
import com.vortex.service.Carrito;

import jakarta.servlet.http.HttpSession;

/**
 * Tienda publica (HU-07): cualquiera puede verla sin iniciar sesion. Solo muestra juegos APROBADOS (HU-12).
 *  GET /                       pagina de inicio: carrusel de destacados, novedades, mas vendidos, mejor valorados, gratis
 *  GET /catalogo               catalogo completo con busqueda, filtros, orden y paginas de 24 juegos
 *  GET /catalogo/juego/{id}    ficha del juego con sus reseñas (HU-13)
 */
@Controller
public class CatalogoController {

    static final int POR_PAGINA = 24;

    /** Promedio de estrellas de un juego: se muestra en las tarjetas. */
    public record Valoracion(double promedio, long cantidad) {
        public double getPromedio() { return promedio; }
        public long getCantidad() { return cantidad; }
        /** Estrellas llenas (redondeo a la mas cercana) para pintar ★★★★☆. */
        public int getLlenas() { return (int) Math.round(promedio); }
        public String getTexto() { return String.format(java.util.Locale.US, "%.1f", promedio); }
    }

    /** Categoria con cuantos juegos aprobados tiene: chips de la portada. */
    public record CategoriaConteo(Categoria categoria, long juegos) {
        public Categoria getCategoria() { return categoria; }
        public long getJuegos() { return juegos; }
    }

    private final JuegoDao juegoDao;
    private final CategoriaDao categoriaDao;
    private final UsuarioDao usuarioDao;
    private final ResenaDao resenaDao;
    private final DetalleCompraDao detalleCompraDao;

    public CatalogoController(JuegoDao juegoDao, CategoriaDao categoriaDao, UsuarioDao usuarioDao,
                              ResenaDao resenaDao, DetalleCompraDao detalleCompraDao) {
        this.juegoDao = juegoDao;
        this.categoriaDao = categoriaDao;
        this.usuarioDao = usuarioDao;
        this.resenaDao = resenaDao;
        this.detalleCompraDao = detalleCompraDao;
    }

    /** Ids de los juegos que el Cliente ya tiene (vacio para visitantes y otros roles). */
    private Set<Long> biblioteca(SesionUsuario yo) {
        Set<Long> ids = new HashSet<>();
        if (yo != null && yo.es(Rol.CLIENTE)) {
            Usuario u = usuarioDao.findById(yo.getId()).orElse(null);
            if (u != null) {
                u.getBiblioteca().forEach(j -> ids.add(j.getId()));
            }
        }
        return ids;
    }

    /** Promedios de todas las reseñas visibles en UNA sola consulta (no una por juego). */
    private Map<Long, Valoracion> valoraciones() {
        Map<Long, Valoracion> mapa = new HashMap<>();
        for (Object[] f : resenaDao.promedios()) {
            mapa.put((Long) f[0], new Valoracion(((Number) f[1]).doubleValue(), ((Number) f[2]).longValue()));
        }
        return mapa;
    }

    /** Busca juegos por id respetando el orden de la lista de ids. */
    private List<Juego> enOrden(List<Long> ids, int maximo) {
        List<Long> primeros = ids.stream().limit(maximo).toList();
        Map<Long, Juego> porId = new HashMap<>();
        juegoDao.findAllById(primeros).forEach(j -> porId.put(j.getId(), j));
        List<Juego> lista = new ArrayList<>();
        primeros.forEach(id -> {
            Juego j = porId.get(id);
            if (j != null && j.isAprobado()) {
                lista.add(j);
            }
        });
        return lista;
    }

    @GetMapping("/")
    public String inicio(@SessionAttribute(name = SesionUsuario.ATRIBUTO, required = false) SesionUsuario yo,
                         Model model) {
        Map<Long, Valoracion> valoraciones = valoraciones();
        List<Long> mejorValorados = valoraciones.entrySet().stream()
                .filter(e -> e.getValue().cantidad() >= 2)
                .sorted(Comparator.comparingDouble((Map.Entry<Long, Valoracion> e) -> e.getValue().promedio()).reversed()
                        .thenComparing(e -> -e.getValue().cantidad()))
                .map(Map.Entry::getKey).toList();

        List<CategoriaConteo> categorias = new ArrayList<>();
        for (Categoria c : categoriaDao.findAll(Sort.by("nombre"))) {
            categorias.add(new CategoriaConteo(c, juegoDao.countByCategoriasIdAndEstado(c.getId(), Juego.APROBADO)));
        }

        model.addAttribute("destacados", juegoDao.findByDestacadoTrueAndEstado(Juego.APROBADO).stream().limit(6).toList());
        model.addAttribute("novedades", juegoDao.findTop10ByEstadoOrderByFechaLanzamientoDesc(Juego.APROBADO));
        model.addAttribute("masVendidos", enOrden(detalleCompraDao.idsMasVendidos(), 10));
        model.addAttribute("mejorValorados", enOrden(mejorValorados, 10));
        model.addAttribute("gratis", juegoDao.findTop10ByEstadoAndPrecioOrderByTituloAsc(Juego.APROBADO, 0));
        model.addAttribute("categorias", categorias);
        model.addAttribute("valoraciones", valoraciones);
        model.addAttribute("total", juegoDao.countByEstado(Juego.APROBADO));
        model.addAttribute("totalResenas", resenaDao.countByVisible(true));
        model.addAttribute("enBiblioteca", biblioteca(yo));
        return "catalogo/inicio";
    }

    @GetMapping("/catalogo")
    public String catalogo(@RequestParam(required = false) String q,
                           @RequestParam(required = false) Long categoria,
                           @RequestParam(required = false) Integer precioMax,
                           @RequestParam(defaultValue = "recientes") String orden,
                           @RequestParam(defaultValue = "1") int pagina,
                           @SessionAttribute(name = SesionUsuario.ATRIBUTO, required = false) SesionUsuario yo,
                           Model model) {
        String texto = (q == null || q.isBlank()) ? null : q.trim();
        Sort sort = switch (orden) {
            case "precio-asc" -> Sort.by("precio").ascending().and(Sort.by("titulo"));
            case "precio-desc" -> Sort.by("precio").descending().and(Sort.by("titulo"));
            case "nombre" -> Sort.by("titulo");
            default -> Sort.by("fechaLanzamiento").descending().and(Sort.by("titulo"));
        };
        List<Juego> todos = juegoDao.buscar(texto, categoria, precioMax, sort);
        Map<Long, Valoracion> valoraciones = valoraciones();
        if ("valoracion".equals(orden)) {
            todos = todos.stream().sorted(Comparator.comparingDouble(
                    (Juego j) -> valoraciones.containsKey(j.getId()) ? valoraciones.get(j.getId()).promedio() : 0).reversed())
                    .toList();
        }
        // Paginacion (REQ-17): con 300 juegos se pintan 24 por pagina para que cargue en menos de 300 ms
        int paginas = Math.max(1, (todos.size() + POR_PAGINA - 1) / POR_PAGINA);
        int actual = Math.min(Math.max(1, pagina), paginas);
        List<Juego> juegos = todos.subList((actual - 1) * POR_PAGINA, Math.min(todos.size(), actual * POR_PAGINA));
        boolean filtrando = texto != null || categoria != null || precioMax != null;

        model.addAttribute("juegos", juegos);
        model.addAttribute("encontrados", todos.size());
        model.addAttribute("pagina", actual);
        model.addAttribute("paginas", paginas);
        model.addAttribute("categorias", categoriaDao.findAll(Sort.by("nombre")));
        model.addAttribute("q", texto == null ? "" : texto);
        model.addAttribute("categoriaSel", categoria);
        model.addAttribute("precioMax", precioMax);
        model.addAttribute("orden", orden);
        model.addAttribute("filtrando", filtrando);
        model.addAttribute("total", juegoDao.countByEstado(Juego.APROBADO));
        model.addAttribute("valoraciones", valoraciones);
        model.addAttribute("enBiblioteca", biblioteca(yo));
        return "catalogo/index";
    }

    @GetMapping("/catalogo/juego/{id}")
    public String detalle(@PathVariable Long id,
                          @SessionAttribute(name = SesionUsuario.ATRIBUTO, required = false) SesionUsuario yo,
                          HttpSession sesion, Model model, RedirectAttributes flash) {
        Juego juego = juegoDao.findById(id).orElse(null);
        if (juego == null || (!juego.isAprobado() && !puedeVistaPrevia(yo, juego))) {
            Mensajes.error(flash, "Ese juego no existe o no está disponible en la tienda");
            return "redirect:/catalogo";
        }
        Set<Long> biblioteca = biblioteca(yo);
        List<Resena> resenas = resenaDao.findByJuegoIdAndVisibleTrue(id, Sort.by("fecha").descending());
        long[] conteo = new long[6];
        resenas.forEach(r -> conteo[r.getCalificacion()]++);
        int[] barras = new int[6];
        for (int i = 1; i <= 5; i++) {
            barras[i] = resenas.isEmpty() ? 0 : (int) Math.round(conteo[i] * 100.0 / resenas.size());
        }

        model.addAttribute("juego", juego);
        model.addAttribute("vistaPrevia", !juego.isAprobado());
        // Sprint 2: estado del boton de compra
        model.addAttribute("esCliente", yo != null && yo.es(Rol.CLIENTE));
        model.addAttribute("loTiene", biblioteca.contains(id));
        model.addAttribute("enCarrito", Carrito.de(sesion).contiene(id));
        // Sprint 3 - HU-13: reseñas visibles y la del Cliente (si ya escribio una)
        model.addAttribute("resenas", resenas);
        model.addAttribute("valoracion", resenas.isEmpty() ? null
                : new Valoracion(resenas.stream().mapToInt(Resena::getCalificacion).average().orElse(0), resenas.size()));
        model.addAttribute("conteo", conteo);
        model.addAttribute("barras", barras);
        model.addAttribute("miResena", yo == null ? null : resenaDao.findByUsuarioIdAndJuegoId(yo.getId(), id).orElse(null));
        model.addAttribute("relacionados", relacionados(juego));
        model.addAttribute("valoraciones", valoraciones());
        model.addAttribute("enBiblioteca", biblioteca);
        return "catalogo/detalle";
    }

    /** El Publicador dueño, el Moderador y el Administrador pueden ver la ficha de un juego que aun no se aprueba. */
    private boolean puedeVistaPrevia(SesionUsuario yo, Juego juego) {
        if (yo == null) {
            return false;
        }
        if (yo.es(Rol.ADMINISTRADOR) || yo.es(Rol.MODERADOR)) {
            return true;
        }
        return yo.es(Rol.PUBLICADOR) && yo.getEstudioId() != null && juego.getEstudio() != null
                && yo.getEstudioId().equals(juego.getEstudio().getId());
    }

    /** Hasta 4 juegos aprobados que comparten la primera categoria. */
    private List<Juego> relacionados(Juego juego) {
        if (juego.getCategorias().isEmpty()) {
            return List.of();
        }
        Long cat = juego.getCategorias().get(0).getId();
        return juegoDao.buscar(null, cat, null, Sort.by("fechaLanzamiento").descending()).stream()
                .filter(j -> !j.getId().equals(juego.getId())).limit(4).toList();
    }
}
