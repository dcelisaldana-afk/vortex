package com.vortex.controller;

import java.util.List;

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
import com.vortex.entity.Juego;
import com.vortex.service.AuditoriaService;

/**
 * HU-12: el Moderador revisa los juegos que suben los Publicadores antes de que salgan en la tienda.
 *  GET  /moderacion             resumen (pendientes, aprobados, rechazados, reseñas ocultas)
 *  GET  /moderacion/lista       cola de revision con filtro por estado
 *  POST /moderacion/aprobar/{id}    |   POST /moderacion/rechazar/{id} (motivo obligatorio)
 */
@Controller
@RequestMapping("/moderacion")
public class ModeracionController {

    private final JuegoDao juegoDao;
    private final ResenaDao resenaDao;
    private final AuditoriaService auditoria;

    public ModeracionController(JuegoDao juegoDao, ResenaDao resenaDao, AuditoriaService auditoria) {
        this.juegoDao = juegoDao;
        this.resenaDao = resenaDao;
        this.auditoria = auditoria;
    }

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("pendientes", juegoDao.countByEstado(Juego.PENDIENTE));
        model.addAttribute("aprobados", juegoDao.countByEstado(Juego.APROBADO));
        model.addAttribute("rechazados", juegoDao.countByEstado(Juego.RECHAZADO));
        model.addAttribute("resenasOcultas", resenaDao.countByVisible(false));
        model.addAttribute("cola", juegoDao.findByEstado(Juego.PENDIENTE, Sort.by("fechaPublicacion")).stream().limit(5).toList());
        return "moderacion/dashboard";
    }

    @GetMapping("/lista")
    public String lista(@RequestParam(defaultValue = Juego.PENDIENTE) String estado, Model model) {
        String est = List.of(Juego.PENDIENTE, Juego.APROBADO, Juego.RECHAZADO).contains(estado) ? estado : Juego.PENDIENTE;
        Sort sort = Juego.PENDIENTE.equals(est) ? Sort.by("fechaPublicacion") : Sort.by("fechaPublicacion").descending();
        List<Juego> juegos = juegoDao.findByEstado(est, sort);
        model.addAttribute("juegos", Juego.APROBADO.equals(est) ? juegos.stream().limit(60).toList() : juegos);
        model.addAttribute("totalEstado", juegos.size());
        model.addAttribute("estado", est);
        return "moderacion/lista";
    }

    @PostMapping("/aprobar/{id}")
    public String aprobar(@PathVariable Long id, @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                          RedirectAttributes flash) {
        Juego juego = juegoDao.findById(id).orElse(null);
        if (juego == null) {
            Mensajes.error(flash, "El juego no existe.");
        } else {
            juego.setEstado(Juego.APROBADO);
            juego.setMotivoRechazo(null);
            juegoDao.save(juego);
            auditoria.registrar(yo, "JUEGO_APROBADO", juego.getTitulo() + " (" + juego.getEstudio().getNombre() + ")");
            Mensajes.ok(flash, "«" + juego.getTitulo() + "» fue aprobado y ya aparece en la tienda.");
        }
        return "redirect:/moderacion/lista";
    }

    @PostMapping("/rechazar/{id}")
    public String rechazar(@PathVariable Long id, @RequestParam(required = false) String motivo,
                           @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, RedirectAttributes flash) {
        Juego juego = juegoDao.findById(id).orElse(null);
        String texto = motivo == null ? "" : motivo.trim();
        if (juego == null) {
            Mensajes.error(flash, "El juego no existe.");
        } else if (texto.length() < 10 || texto.length() > 300) {
            Mensajes.error(flash, "Para rechazar escribe el motivo al Publicador (10 a 300 caracteres).");
        } else {
            juego.setEstado(Juego.RECHAZADO);
            juego.setMotivoRechazo(texto);
            juego.setDestacado(false);
            juegoDao.save(juego);
            auditoria.registrar(yo, "JUEGO_RECHAZADO", juego.getTitulo() + " · " + texto);
            Mensajes.ok(flash, "«" + juego.getTitulo() + "» fue rechazado. El Publicador verá el motivo.");
        }
        return "redirect:/moderacion/lista";
    }
}
