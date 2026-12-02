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
import com.vortex.dao.CompraDao;
import com.vortex.dao.ReembolsoDao;
import com.vortex.entity.Compra;
import com.vortex.entity.Reembolso;
import com.vortex.entity.Rol;
import com.vortex.service.AuditoriaService;
import com.vortex.service.CompraException;
import com.vortex.service.CorreoService;
import com.vortex.service.ReembolsoService;

/**
 * HU-14: reembolsos dentro de 14 dias.
 *  - Cliente: solicita (formulario) y sigue el estado de sus solicitudes.
 *  - Soporte: atiende (aprueba o rechaza con respuesta) -> el Cliente recibe un correo.
 *  - Administrador: solo consulta.
 *  GET /reembolsos  dashboard  |  /reembolsos/nuevo  formulario  |  /reembolsos/lista  listado  |  /reembolsos/ver/{id}
 */
@Controller
@RequestMapping("/reembolsos")
public class ReembolsoController {

    private final ReembolsoDao reembolsoDao;
    private final CompraDao compraDao;
    private final ReembolsoService reembolsoService;
    private final CorreoService correoService;
    private final AuditoriaService auditoria;

    public ReembolsoController(ReembolsoDao reembolsoDao, CompraDao compraDao, ReembolsoService reembolsoService,
                               CorreoService correoService, AuditoriaService auditoria) {
        this.reembolsoDao = reembolsoDao;
        this.compraDao = compraDao;
        this.reembolsoService = reembolsoService;
        this.correoService = correoService;
        this.auditoria = auditoria;
    }

    private List<Reembolso> visiblesPara(SesionUsuario yo) {
        Sort sort = Sort.by("fechaSolicitud").descending();
        return yo.es(Rol.CLIENTE) ? reembolsoDao.findByCompraUsuarioId(yo.getId(), sort) : reembolsoDao.findAll(sort);
    }

    /** Compras del Cliente que todavia se pueden reembolsar. */
    private List<Compra> elegibles(Long usuarioId) {
        return compraDao.findByUsuarioId(usuarioId, Sort.by("fecha").descending()).stream()
                .filter(c -> reembolsoService.motivoNoReembolsable(c) == null).toList();
    }

    @GetMapping
    public String dashboard(@SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, Model model) {
        List<Reembolso> lista = visiblesPara(yo);
        model.addAttribute("total", lista.size());
        model.addAttribute("pendientes", lista.stream().filter(Reembolso::isPendiente).count());
        model.addAttribute("aprobados", lista.stream().filter(r -> Reembolso.APROBADO.equals(r.getEstado())).count());
        model.addAttribute("rechazados", lista.stream().filter(r -> Reembolso.RECHAZADO.equals(r.getEstado())).count());
        model.addAttribute("devuelto", lista.stream().filter(r -> Reembolso.APROBADO.equals(r.getEstado()))
                .mapToInt(r -> r.getCompra().getTotal()).sum());
        model.addAttribute("recientes", lista.stream().limit(6).toList());
        model.addAttribute("esCliente", yo.es(Rol.CLIENTE));
        model.addAttribute("esSoporte", yo.es(Rol.SOPORTE));
        if (yo.es(Rol.CLIENTE)) {
            model.addAttribute("elegibles", elegibles(yo.getId()).size());
        }
        return "reembolsos/dashboard";
    }

    @GetMapping("/lista")
    public String lista(@SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                        @RequestParam(required = false) String estado, Model model) {
        List<Reembolso> lista = visiblesPara(yo).stream()
                .filter(r -> estado == null || estado.isEmpty() || r.getEstado().equals(estado)).toList();
        model.addAttribute("reembolsos", lista);
        model.addAttribute("estado", estado == null ? "" : estado);
        model.addAttribute("esCliente", yo.es(Rol.CLIENTE));
        model.addAttribute("esSoporte", yo.es(Rol.SOPORTE));
        return "reembolsos/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(@RequestParam(required = false) Long compraId,
                        @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                        Model model, RedirectAttributes flash) {
        List<Compra> elegibles = elegibles(yo.getId());
        if (elegibles.isEmpty()) {
            Mensajes.error(flash, "No tienes compras que se puedan reembolsar: deben ser pagadas, no gratis y de los últimos 14 días.");
            return "redirect:/reembolsos";
        }
        model.addAttribute("compras", elegibles);
        model.addAttribute("compraSel", compraId != null ? compraId : elegibles.get(0).getId());
        model.addAttribute("motivos", Reembolso.MOTIVOS);
        model.addAttribute("motivoSel", "");
        model.addAttribute("detalle", "");
        return "reembolsos/form";
    }

    @PostMapping("/solicitar")
    public String solicitar(@RequestParam(required = false) Long compraId,
                            @RequestParam(required = false) String motivo,
                            @RequestParam(required = false) String detalle,
                            @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                            Model model, RedirectAttributes flash) {
        try {
            Reembolso r = reembolsoService.solicitar(yo.getId(), compraId, motivo, detalle);
            Reembolso completo = reembolsoDao.findById(r.getId()).orElse(r);
            correoService.enviarSolicitudReembolso(completo);
            auditoria.registrar(yo, "REEMBOLSO_SOLICITADO", completo.getCompra().getReferencia() + " · " + motivo);
            Mensajes.ok(flash, "Solicitud enviada. Soporte la revisará y te responderá por correo.");
            return "redirect:/reembolsos/ver/" + r.getId();
        } catch (CompraException e) {
            List<Compra> elegibles = elegibles(yo.getId());
            if (elegibles.isEmpty()) {
                Mensajes.error(flash, e.getMessage());
                return "redirect:/reembolsos";
            }
            model.addAttribute("error", e.getMessage());
            model.addAttribute("compras", elegibles);
            model.addAttribute("compraSel", compraId);
            model.addAttribute("motivos", Reembolso.MOTIVOS);
            model.addAttribute("motivoSel", motivo == null ? "" : motivo);
            model.addAttribute("detalle", detalle == null ? "" : detalle);
            return "reembolsos/form";
        }
    }

    @GetMapping("/ver/{id}")
    public String ver(@PathVariable Long id, @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                      Model model, RedirectAttributes flash) {
        Reembolso r = reembolsoDao.findById(id).orElse(null);
        if (r == null || (yo.es(Rol.CLIENTE) && !r.getCompra().getUsuario().getId().equals(yo.getId()))) {
            Mensajes.error(flash, "Esa solicitud no existe.");
            return "redirect:/reembolsos/lista";
        }
        model.addAttribute("r", r);
        model.addAttribute("puedeResolver", yo.es(Rol.SOPORTE) && r.isPendiente());
        return "reembolsos/detalle";
    }

    @PostMapping("/resolver/{id}")
    public String resolver(@PathVariable Long id, @RequestParam String decision,
                           @RequestParam(required = false) String respuesta,
                           @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, RedirectAttributes flash) {
        boolean aprobar = "aprobar".equals(decision);
        try {
            reembolsoService.resolver(id, yo.getId(), aprobar, respuesta);
            Reembolso r = reembolsoDao.findById(id).orElseThrow();
            boolean enviado = correoService.enviarRespuestaReembolso(r);
            auditoria.registrar(yo, aprobar ? "REEMBOLSO_APROBADO" : "REEMBOLSO_RECHAZADO",
                    r.getCompra().getReferencia() + " de " + r.getCompra().getUsuario().getCorreo());
            Mensajes.ok(flash, (aprobar ? "Reembolso aprobado." : "Reembolso rechazado.")
                    + (enviado ? " Se envió la respuesta por correo al cliente." : " La respuesta quedó registrada (correo simulado)."));
        } catch (CompraException e) {
            Mensajes.error(flash, e.getMessage());
        }
        return "redirect:/reembolsos/ver/" + id;
    }
}
