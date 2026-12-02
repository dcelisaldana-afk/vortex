package com.vortex.controller;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.vortex.config.SesionUsuario;
import com.vortex.dao.JuegoDao;
import com.vortex.dao.ResenaDao;
import com.vortex.dao.UsuarioDao;
import com.vortex.entity.Juego;
import com.vortex.entity.Resena;
import com.vortex.entity.Rol;
import com.vortex.entity.Usuario;
import com.vortex.service.AuditoriaService;

/**
 * HU-13: reseñas.
 *  - Cliente: solo reseña juegos que estan en SU biblioteca (los compro); una reseña por juego, la puede editar o borrar.
 *  - Moderador y Administrador: ven todas, ocultan las ofensivas (con motivo) o las vuelven a mostrar.
 *  GET /resenas  dashboard  |  /resenas/nuevo?juegoId=  formulario  |  /resenas/lista  listado
 */
@Controller
@RequestMapping("/resenas")
public class ResenaController {

    private final ResenaDao resenaDao;
    private final JuegoDao juegoDao;
    private final UsuarioDao usuarioDao;
    private final AuditoriaService auditoria;

    public ResenaController(ResenaDao resenaDao, JuegoDao juegoDao, UsuarioDao usuarioDao, AuditoriaService auditoria) {
        this.resenaDao = resenaDao;
        this.juegoDao = juegoDao;
        this.usuarioDao = usuarioDao;
        this.auditoria = auditoria;
    }

    private List<Resena> visiblesPara(SesionUsuario yo) {
        Sort sort = Sort.by("fecha").descending();
        return yo.es(Rol.CLIENTE) ? resenaDao.findByUsuarioId(yo.getId(), sort) : resenaDao.findAll(sort);
    }

    @GetMapping
    public String dashboard(@SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, Model model) {
        List<Resena> resenas = visiblesPara(yo);
        model.addAttribute("total", resenas.size());
        model.addAttribute("ocultas", resenas.stream().filter(r -> !r.isVisible()).count());
        model.addAttribute("promedio", resenas.isEmpty() ? 0.0
                : Math.round(resenas.stream().mapToInt(Resena::getCalificacion).average().orElse(0) * 10) / 10.0);
        long[] estrellas = new long[6];
        resenas.forEach(r -> estrellas[r.getCalificacion()]++);
        model.addAttribute("estrellas", estrellas);
        model.addAttribute("recientes", resenas.stream().limit(6).toList());
        if (yo.es(Rol.CLIENTE)) {
            model.addAttribute("sinResena", juegosSinResena(yo.getId()));
        }
        return "resenas/dashboard";
    }

    /** Juegos de la biblioteca del Cliente que todavia no reseña. */
    private List<Juego> juegosSinResena(Long usuarioId) {
        Usuario u = usuarioDao.findById(usuarioId).orElseThrow();
        Map<Long, Resena> hechas = resenaDao.findByUsuarioId(usuarioId, Sort.unsorted()).stream()
                .collect(Collectors.toMap(r -> r.getJuego().getId(), Function.identity()));
        return u.getBiblioteca().stream().filter(j -> !hechas.containsKey(j.getId()))
                .sorted(Comparator.comparing(Juego::getTitulo)).toList();
    }

    @GetMapping("/lista")
    public String lista(@SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                        @RequestParam(required = false) String q,
                        @RequestParam(required = false) String estado,
                        @RequestParam(required = false) Integer estrellas, Model model) {
        String texto = q == null ? "" : q.trim().toLowerCase();
        List<Resena> resenas = visiblesPara(yo).stream()
                .filter(r -> texto.isEmpty() || r.getJuego().getTitulo().toLowerCase().contains(texto)
                        || r.getUsuario().getNombre().toLowerCase().contains(texto)
                        || r.getComentario().toLowerCase().contains(texto))
                .filter(r -> estado == null || estado.isEmpty()
                        || ("visibles".equals(estado) == r.isVisible()))
                .filter(r -> estrellas == null || r.getCalificacion().equals(estrellas))
                .toList();
        model.addAttribute("resenas", resenas);
        model.addAttribute("q", q == null ? "" : q.trim());
        model.addAttribute("estado", estado == null ? "" : estado);
        model.addAttribute("estrellasSel", estrellas);
        model.addAttribute("modera", yo.es(Rol.MODERADOR) || yo.es(Rol.ADMINISTRADOR));
        return "resenas/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(@RequestParam(required = false) Long juegoId,
                        @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                        Model model, RedirectAttributes flash) {
        Usuario u = usuarioDao.findById(yo.getId()).orElseThrow();
        if (u.getBiblioteca().isEmpty()) {
            Mensajes.error(flash, "Solo puedes reseñar juegos que compraste. Tu biblioteca está vacía.");
            return "redirect:/catalogo";
        }
        Resena resena = new Resena();
        resena.setCalificacion(5);
        if (juegoId != null) {
            if (!usuarioDao.existsByIdAndBibliotecaId(yo.getId(), juegoId)) {
                Mensajes.error(flash, "Solo puedes reseñar juegos que están en tu biblioteca.");
                return "redirect:/resenas";
            }
            resena = resenaDao.findByUsuarioIdAndJuegoId(yo.getId(), juegoId).orElse(resena);
            resena.setJuego(juegoDao.findById(juegoId).orElseThrow());
        }
        cargarFormulario(model, u, resena);
        return "resenas/form";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam(required = false) Long juegoId,
                          @RequestParam(required = false) Integer calificacion,
                          @RequestParam(required = false) String comentario,
                          @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                          Model model, RedirectAttributes flash) {
        Usuario u = usuarioDao.findById(yo.getId()).orElseThrow();
        // RN-17: la regla se valida en el servidor, no solo escondiendo el boton
        if (juegoId == null || !usuarioDao.existsByIdAndBibliotecaId(yo.getId(), juegoId)) {
            Mensajes.error(flash, "Solo puedes reseñar juegos que están en tu biblioteca.");
            return "redirect:/resenas";
        }
        Juego juego = juegoDao.findById(juegoId).orElseThrow();
        Resena resena = resenaDao.findByUsuarioIdAndJuegoId(yo.getId(), juegoId).orElse(new Resena());
        boolean nueva = resena.getId() == null;
        String texto = comentario == null ? "" : comentario.trim();
        resena.setJuego(juego);
        resena.setCalificacion(calificacion);
        resena.setComentario(texto);

        String error = null;
        if (calificacion == null || calificacion < 1 || calificacion > 5) {
            error = "Elige una calificación de 1 a 5 estrellas.";
        } else if (texto.length() < 10 || texto.length() > 1000) {
            error = "El comentario debe tener entre 10 y 1000 caracteres.";
        }
        if (error != null) {
            model.addAttribute("error", error);
            cargarFormulario(model, u, resena);
            return "resenas/form";
        }
        resena.setUsuario(u);
        resena.setFecha(LocalDateTime.now());
        if (!nueva && !resena.isVisible()) {
            // Si la editan despues de ocultarla vuelve a la revision del Moderador: sigue oculta
            Mensajes.ok(flash, "Reseña actualizada. Sigue oculta hasta que un Moderador la revise.");
        } else {
            Mensajes.ok(flash, nueva ? "¡Gracias! Tu reseña ya aparece en la ficha del juego." : "Reseña actualizada.");
        }
        resenaDao.save(resena);
        auditoria.registrar(yo, nueva ? "RESENA_CREADA" : "RESENA_EDITADA",
                juego.getTitulo() + " · " + calificacion + " estrellas");
        return "redirect:/catalogo/juego/" + juegoId + "#resenas";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                           RedirectAttributes flash) {
        Resena r = resenaDao.findById(id).orElse(null);
        if (r == null || !r.getUsuario().getId().equals(yo.getId())) {
            Mensajes.error(flash, "Solo puedes eliminar tus propias reseñas.");
        } else {
            resenaDao.delete(r);
            auditoria.registrar(yo, "RESENA_ELIMINADA", r.getJuego().getTitulo());
            Mensajes.ok(flash, "Reseña eliminada.");
        }
        return "redirect:/resenas/lista";
    }

    @PostMapping("/ocultar/{id}")
    public String ocultar(@PathVariable Long id, @RequestParam(required = false) String motivo,
                          @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, RedirectAttributes flash) {
        Resena r = resenaDao.findById(id).orElse(null);
        String texto = motivo == null ? "" : motivo.trim();
        if (r == null) {
            Mensajes.error(flash, "La reseña no existe.");
        } else if (texto.length() < 5 || texto.length() > 200) {
            Mensajes.error(flash, "Escribe el motivo para ocultar la reseña (5 a 200 caracteres).");
        } else {
            r.setVisible(false);
            r.setMotivoOculta(texto);
            resenaDao.save(r);
            auditoria.registrar(yo, "RESENA_OCULTADA", r.getJuego().getTitulo() + " de " + r.getUsuario().getCorreo() + " · " + texto);
            Mensajes.ok(flash, "La reseña quedó oculta para el público.");
        }
        return "redirect:/resenas/lista";
    }

    @PostMapping("/mostrar/{id}")
    public String mostrar(@PathVariable Long id, @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                          RedirectAttributes flash) {
        Resena r = resenaDao.findById(id).orElse(null);
        if (r == null) {
            Mensajes.error(flash, "La reseña no existe.");
        } else {
            r.setVisible(true);
            r.setMotivoOculta(null);
            resenaDao.save(r);
            auditoria.registrar(yo, "RESENA_MOSTRADA", r.getJuego().getTitulo() + " de " + r.getUsuario().getCorreo());
            Mensajes.ok(flash, "La reseña vuelve a ser pública.");
        }
        return "redirect:/resenas/lista";
    }

    private void cargarFormulario(Model model, Usuario u, Resena resena) {
        model.addAttribute("resena", resena);
        model.addAttribute("juegos", u.getBiblioteca().stream().sorted(Comparator.comparing(Juego::getTitulo)).toList());
    }
}
