package com.vortex.controller;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.vortex.config.SesionUsuario;
import com.vortex.dao.CategoriaDao;
import com.vortex.dao.DetalleCompraDao;
import com.vortex.dao.EstudioDao;
import com.vortex.dao.JuegoDao;
import com.vortex.dao.UsuarioDao;
import com.vortex.dao.ResenaDao;
import com.vortex.service.AuditoriaService;
import com.vortex.entity.Categoria;
import com.vortex.entity.Estudio;
import com.vortex.entity.Juego;
import com.vortex.entity.Rol;

import jakarta.validation.Valid;

/**
 * HU-05: gestion de juegos.
 *  - Administrador: todos los juegos, elige el estudio.
 *  - Publicador: solo los juegos de SU estudio (el estudio se pone solo).
 *  - Moderador: solo consulta (dashboard y listado).
 *  GET /juegos  dashboard  |  /juegos/nuevo  formulario  |  /juegos/lista  listado
 */
@Controller
@RequestMapping("/juegos")
public class JuegoController {

    static final List<Integer> CLASIFICACIONES = List.of(3, 7, 12, 16, 18);

    private final JuegoDao juegoDao;
    private final EstudioDao estudioDao;
    private final CategoriaDao categoriaDao;
    private final DetalleCompraDao detalleCompraDao;
    private final UsuarioDao usuarioDao;
    private final ResenaDao resenaDao;
    private final AuditoriaService auditoria;

    public JuegoController(JuegoDao juegoDao, EstudioDao estudioDao, CategoriaDao categoriaDao,
                           DetalleCompraDao detalleCompraDao, UsuarioDao usuarioDao, ResenaDao resenaDao,
                           AuditoriaService auditoria) {
        this.resenaDao = resenaDao;
        this.auditoria = auditoria;
        this.juegoDao = juegoDao;
        this.estudioDao = estudioDao;
        this.categoriaDao = categoriaDao;
        this.detalleCompraDao = detalleCompraDao;
        this.usuarioDao = usuarioDao;
    }

    /** Juegos que el usuario puede ver en el modulo: el Publicador solo los de su estudio. */
    private List<Juego> juegosVisibles(SesionUsuario yo, Sort sort) {
        if (yo.es(Rol.PUBLICADOR)) {
            return yo.getEstudioId() == null ? List.of() : juegoDao.findByEstudioId(yo.getEstudioId(), sort);
        }
        return juegoDao.findAll(sort);
    }

    /** ¿Puede este usuario modificar este juego? */
    private boolean puedeModificar(SesionUsuario yo, Juego juego) {
        if (yo.es(Rol.ADMINISTRADOR)) {
            return true;
        }
        return yo.es(Rol.PUBLICADOR) && yo.getEstudioId() != null
                && juego.getEstudio() != null && yo.getEstudioId().equals(juego.getEstudio().getId());
    }

    @GetMapping
    public String dashboard(@SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, Model model) {
        List<Juego> juegos = juegosVisibles(yo, Sort.by("fechaPublicacion").descending());
        model.addAttribute("total", juegos.size());
        model.addAttribute("gratis", juegos.stream().filter(Juego::isGratis).count());
        model.addAttribute("destacados", juegos.stream().filter(Juego::isDestacado).count());
        model.addAttribute("precioPromedio", Math.round(juegos.stream().filter(j -> !j.isGratis())
                .mapToInt(Juego::getPrecio).average().orElse(0)));
        model.addAttribute("recientes", juegos.stream().limit(6).toList());
        // Sprint 3: estado de moderacion
        model.addAttribute("pendientes", juegos.stream().filter(j -> Juego.PENDIENTE.equals(j.getEstado())).count());
        model.addAttribute("rechazados", juegos.stream().filter(j -> Juego.RECHAZADO.equals(j.getEstado())).toList());
        return "juegos/dashboard";
    }

    @GetMapping("/lista")
    public String lista(@SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                        @RequestParam(required = false) String q,
                        @RequestParam(required = false) String estado,
                        @RequestParam(defaultValue = "1") int pagina, Model model) {
        String texto = (q == null) ? "" : q.trim().toLowerCase();
        List<Juego> juegos = juegosVisibles(yo, Sort.by("titulo")).stream()
                .filter(j -> texto.isEmpty() || j.getTitulo().toLowerCase().contains(texto)
                        || j.getEstudio().getNombre().toLowerCase().contains(texto))
                .filter(j -> estado == null || estado.isEmpty() || estado.equals(j.getEstado()))
                .toList();
        model.addAttribute("estado", estado == null ? "" : estado);
        // Sprint 3: con 300 juegos el listado se pagina (25 por pagina) para cumplir los 300 ms
        int porPagina = 25;
        int paginas = Math.max(1, (juegos.size() + porPagina - 1) / porPagina);
        int actual = Math.min(Math.max(1, pagina), paginas);
        model.addAttribute("encontrados", juegos.size());
        model.addAttribute("pagina", actual);
        model.addAttribute("paginas", paginas);
        juegos = juegos.subList((actual - 1) * porPagina, Math.min(juegos.size(), actual * porPagina));
        model.addAttribute("juegos", juegos);
        model.addAttribute("q", q == null ? "" : q.trim());
        model.addAttribute("puedeEditar", yo.es(Rol.ADMINISTRADOR) || yo.es(Rol.PUBLICADOR));
        return "juegos/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(@SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, Model model, RedirectAttributes flash) {
        if (yo.es(Rol.PUBLICADOR) && yo.getEstudioId() == null) {
            Mensajes.error(flash, "Tu usuario no tiene un estudio asignado. Pídele al Administrador que te asigne uno.");
            return "redirect:/juegos";
        }
        Juego juego = new Juego();
        juego.setEdadMinima(12);
        cargarFormulario(model, juego, yo.getEstudioId(), List.of());
        return "juegos/form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                         Model model, RedirectAttributes flash) {
        Juego juego = juegoDao.findById(id).orElse(null);
        if (juego == null || !puedeModificar(yo, juego)) {
            Mensajes.error(flash, juego == null ? "El juego no existe" : "Solo puedes editar los juegos de tu estudio");
            return "redirect:/juegos/lista";
        }
        cargarFormulario(model, juego, juego.getEstudio().getId(),
                juego.getCategorias().stream().map(Categoria::getId).toList());
        return "juegos/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("juego") Juego juego, BindingResult result,
                          @RequestParam(required = false) Long estudioId,
                          @RequestParam(required = false) List<Long> categoriaIds,
                          @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                          Model model, RedirectAttributes flash) {
        List<Long> idsCategorias = (categoriaIds == null) ? List.of() : categoriaIds;

        // Al editar se comprueba el juego que esta guardado, no el que llega del formulario
        Juego guardado = null;
        if (juego.getId() != null) {
            guardado = juegoDao.findById(juego.getId()).orElse(null);
            if (guardado == null || !puedeModificar(yo, guardado)) {
                Mensajes.error(flash, "No puedes modificar ese juego");
                return "redirect:/juegos/lista";
            }
        }
        // El Publicador siempre publica con su propio estudio
        Long idEstudio = yo.es(Rol.PUBLICADOR) ? yo.getEstudioId() : estudioId;
        Estudio estudio = (idEstudio == null) ? null : estudioDao.findById(idEstudio).orElse(null);
        if (estudio == null) {
            result.reject("estudio.requerido", "Elige el estudio que publica el juego");
        }
        if (idsCategorias.isEmpty() || idsCategorias.size() > 4) {
            result.reject("categorias.cantidad", "Elige entre 1 y 4 categorías");
        }
        if (juego.getEdadMinima() != null && !CLASIFICACIONES.contains(juego.getEdadMinima())) {
            result.rejectValue("edadMinima", "edad.invalida", "Clasificación no válida");
        }
        if (result.hasErrors()) {
            cargarFormulario(model, juego, idEstudio, idsCategorias);
            return "juegos/form";
        }

        juego.setEstudio(estudio);
        juego.setCategorias(new ArrayList<>(categoriaDao.findAllById(idsCategorias)));
        juego.setFechaPublicacion(guardado == null ? LocalDateTime.now() : guardado.getFechaPublicacion());
        if (yo.es(Rol.PUBLICADOR)) {
            // Solo el Administrador decide que juegos salen destacados en la portada
            juego.setDestacado(guardado != null && guardado.isDestacado());
        }
        boolean nuevo = juego.getId() == null;
        // Sprint 3 - HU-12: el estado lo decide el servidor, nunca el formulario
        String mensaje;
        if (yo.es(Rol.ADMINISTRADOR)) {
            juego.setEstado(guardado == null ? Juego.APROBADO : guardado.getEstado());
            juego.setMotivoRechazo(guardado == null ? null : guardado.getMotivoRechazo());
            mensaje = nuevo ? "Juego publicado en el catálogo" : "Juego actualizado";
        } else if (guardado == null || Juego.RECHAZADO.equals(guardado.getEstado())) {
            // Juego nuevo del Publicador, o uno rechazado que corrige: va a la cola del Moderador
            juego.setEstado(Juego.PENDIENTE);
            juego.setMotivoRechazo(null);
            juego.setDestacado(false);
            mensaje = nuevo ? "Juego enviado a revisión. Aparecerá en la tienda cuando un Moderador lo apruebe."
                    : "Correcciones enviadas. El juego vuelve a la cola de revisión.";
        } else {
            juego.setEstado(guardado.getEstado());
            juego.setMotivoRechazo(guardado.getMotivoRechazo());
            mensaje = "Juego actualizado";
        }
        juegoDao.save(juego);
        auditoria.registrar(yo, nuevo ? "JUEGO_CREADO" : "JUEGO_EDITADO", juego.getTitulo() + " · estado " + juego.getEstado());
        Mensajes.ok(flash, mensaje);
        return "redirect:/juegos/lista";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, RedirectAttributes flash) {
        Juego juego = juegoDao.findById(id).orElse(null);
        if (juego == null) {
            Mensajes.error(flash, "El juego no existe");
        } else if (!puedeModificar(yo, juego)) {
            Mensajes.error(flash, "Solo puedes eliminar los juegos de tu estudio");
        } else if (detalleCompraDao.existsByJuegoId(id) || usuarioDao.existsByBibliotecaId(id)) {
            // Sprint 2: un juego vendido esta en compras y bibliotecas; borrarlo romperia el historial
            Mensajes.error(flash, "No se puede eliminar: el juego ya fue comprado por clientes.");
        } else if (resenaDao.existsByJuegoId(id)) {
            Mensajes.error(flash, "No se puede eliminar: el juego tiene reseñas de clientes.");
        } else {
            juegoDao.delete(juego);
            auditoria.registrar(yo, "JUEGO_ELIMINADO", juego.getTitulo());
            Mensajes.ok(flash, "Juego eliminado del catálogo");
        }
        return "redirect:/juegos/lista";
    }

    private void cargarFormulario(Model model, Juego juego, Long estudioId, List<Long> categoriaIds) {
        model.addAttribute("juego", juego);
        model.addAttribute("estudios", estudioDao.findAll(Sort.by("nombre")));
        model.addAttribute("categorias", categoriaDao.findAll(Sort.by("nombre")));
        model.addAttribute("estudioSeleccionado", estudioId);
        model.addAttribute("categoriasSeleccionadas", categoriaIds);
        model.addAttribute("clasificaciones", CLASIFICACIONES);
    }
}
