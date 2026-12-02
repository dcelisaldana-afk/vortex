package com.vortex.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.SessionAttribute;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.vortex.config.SesionUsuario;
import com.vortex.service.AuditoriaService;
import com.vortex.dao.EstudioDao;
import com.vortex.dao.JuegoDao;
import com.vortex.dao.UsuarioDao;
import com.vortex.entity.Estudio;

import jakarta.validation.Valid;

/**
 * HU-06 (Administrador): estudios desarrolladores.
 *  GET /estudios  dashboard  |  /estudios/nuevo  formulario  |  /estudios/lista  listado
 */
@Controller
@RequestMapping("/estudios")
public class EstudioController {

    private final EstudioDao estudioDao;
    private final JuegoDao juegoDao;
    private final UsuarioDao usuarioDao;

    private final AuditoriaService auditoria;

    public EstudioController(EstudioDao estudioDao, JuegoDao juegoDao, UsuarioDao usuarioDao, AuditoriaService auditoria) {
        this.auditoria = auditoria;
        this.estudioDao = estudioDao;
        this.juegoDao = juegoDao;
        this.usuarioDao = usuarioDao;
    }

    private Map<Long, Long> juegosPorEstudio(List<Estudio> estudios) {
        Map<Long, Long> mapa = new HashMap<>();
        for (Estudio e : estudios) {
            mapa.put(e.getId(), juegoDao.countByEstudioId(e.getId()));
        }
        return mapa;
    }

    @GetMapping
    public String dashboard(Model model) {
        List<Estudio> estudios = estudioDao.findAll(Sort.by("nombre"));
        Map<Long, Long> conteo = juegosPorEstudio(estudios);
        model.addAttribute("estudios", estudios);
        model.addAttribute("conteo", conteo);
        model.addAttribute("total", estudios.size());
        model.addAttribute("paises", estudios.stream().map(Estudio::getPais).distinct().count());
        model.addAttribute("maximo", conteo.values().stream().mapToLong(Long::longValue).max().orElse(0));
        return "estudios/dashboard";
    }

    @GetMapping("/lista")
    public String lista(Model model) {
        List<Estudio> estudios = estudioDao.findAll(Sort.by("nombre"));
        model.addAttribute("estudios", estudios);
        model.addAttribute("conteo", juegosPorEstudio(estudios));
        return "estudios/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("estudio", new Estudio());
        return "estudios/form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes flash) {
        Estudio estudio = estudioDao.findById(id).orElse(null);
        if (estudio == null) {
            Mensajes.error(flash, "El estudio no existe");
            return "redirect:/estudios/lista";
        }
        model.addAttribute("estudio", estudio);
        return "estudios/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("estudio") Estudio estudio, BindingResult result,
                          @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, RedirectAttributes flash) {
        if (estudio.getNombre() != null && !estudio.getNombre().isBlank()) {
            boolean repetido = estudio.getId() == null
                    ? estudioDao.existsByNombreIgnoreCase(estudio.getNombre())
                    : estudioDao.existsByNombreIgnoreCaseAndIdNot(estudio.getNombre(), estudio.getId());
            if (repetido) {
                result.rejectValue("nombre", "nombre.repetido", "Ya existe un estudio con ese nombre");
            }
        }
        if (estudio.getSitioWeb() != null && !estudio.getSitioWeb().matches("^https?://.+")) {
            result.rejectValue("sitioWeb", "web.invalida", "Debe empezar por http:// o https://");
        }
        if (result.hasErrors()) {
            return "estudios/form";
        }
        boolean nuevo = estudio.getId() == null;
        estudioDao.save(estudio);
        auditoria.registrar(yo, nuevo ? "ESTUDIO_CREADO" : "ESTUDIO_EDITADO", estudio.getNombre());
        Mensajes.ok(flash, nuevo ? "Estudio creado" : "Estudio actualizado");
        return "redirect:/estudios/lista";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                           RedirectAttributes flash) {
        if (!estudioDao.existsById(id)) {
            Mensajes.error(flash, "El estudio no existe");
        } else if (juegoDao.existsByEstudioId(id)) {
            Mensajes.error(flash, "No se puede eliminar: el estudio tiene juegos publicados.");
        } else if (usuarioDao.existsByEstudioId(id)) {
            Mensajes.error(flash, "No se puede eliminar: hay publicadores asignados a este estudio.");
        } else {
            auditoria.registrar(yo, "ESTUDIO_ELIMINADO", estudioDao.findById(id).map(Estudio::getNombre).orElse("#" + id));
            estudioDao.deleteById(id);
            Mensajes.ok(flash, "Estudio eliminado");
        }
        return "redirect:/estudios/lista";
    }
}
