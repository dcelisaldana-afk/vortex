package com.vortex.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.SessionAttribute;

import com.vortex.config.SesionUsuario;
import com.vortex.dao.CompraDao;
import com.vortex.dao.ResenaDao;
import com.vortex.dao.ReembolsoDao;
import com.vortex.dao.AuditoriaDao;
import com.vortex.entity.Juego;
import com.vortex.entity.Reembolso;
import java.time.LocalDate;

import com.vortex.dao.CategoriaDao;
import com.vortex.dao.EstudioDao;
import com.vortex.dao.JuegoDao;
import com.vortex.dao.UsuarioDao;

/** Panel de bienvenida de cada rol, con los totales del sistema. */
@Controller
public class PanelController {

    private final JuegoDao juegoDao;
    private final CategoriaDao categoriaDao;
    private final EstudioDao estudioDao;
    private final UsuarioDao usuarioDao;
    private final CompraDao compraDao;
    private final ResenaDao resenaDao;
    private final ReembolsoDao reembolsoDao;
    private final AuditoriaDao auditoriaDao;

    public PanelController(JuegoDao juegoDao, CategoriaDao categoriaDao, EstudioDao estudioDao, UsuarioDao usuarioDao,
                           CompraDao compraDao, ResenaDao resenaDao, ReembolsoDao reembolsoDao, AuditoriaDao auditoriaDao) {
        this.resenaDao = resenaDao;
        this.reembolsoDao = reembolsoDao;
        this.auditoriaDao = auditoriaDao;
        this.juegoDao = juegoDao;
        this.categoriaDao = categoriaDao;
        this.estudioDao = estudioDao;
        this.usuarioDao = usuarioDao;
        this.compraDao = compraDao;
    }

    @GetMapping("/panel")
    public String panel(@SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, Model model) {
        model.addAttribute("totalJuegos", juegoDao.countByEstado(Juego.APROBADO));
        model.addAttribute("totalCategorias", categoriaDao.count());
        model.addAttribute("totalEstudios", estudioDao.count());
        model.addAttribute("totalUsuarios", usuarioDao.count());
        model.addAttribute("recientes", juegoDao.findTop5ByEstadoOrderByFechaPublicacionDesc(Juego.APROBADO));
        // Sprint 2: datos del Cliente y totales de ventas
        model.addAttribute("misCompras", compraDao.countByUsuarioId(yo.getId()));
        model.addAttribute("miBiblioteca", usuarioDao.findById(yo.getId()).map(u -> u.getBiblioteca().size()).orElse(0));
        model.addAttribute("totalGastado", compraDao.totalGastado(yo.getId()));
        model.addAttribute("totalCompras", compraDao.count());
        model.addAttribute("totalVendido", compraDao.totalVendido());
        // Sprint 3: pendientes de cada rol
        model.addAttribute("juegosPendientes", juegoDao.countByEstado(Juego.PENDIENTE));
        model.addAttribute("resenasOcultas", resenaDao.countByVisible(false));
        model.addAttribute("totalResenas", resenaDao.count());
        model.addAttribute("reembolsosPendientes", reembolsoDao.countByEstado(Reembolso.PENDIENTE));
        model.addAttribute("misResenas", resenaDao.countByUsuarioId(yo.getId()));
        model.addAttribute("accionesHoy", auditoriaDao.countByFechaAfter(LocalDate.now().atStartOfDay()));
        if (yo.getEstudioId() != null) {
            model.addAttribute("juegosEstudio", juegoDao.countByEstudioId(yo.getEstudioId()));
            model.addAttribute("ventasEstudio", compraDao.ventasPorJuego(yo.getEstudioId(), LocalDate.now().minusDays(29).atStartOfDay(),
                    LocalDate.now().plusDays(1).atStartOfDay()).stream().mapToLong(f -> ((Number) f[3]).longValue()).sum());
        }
        return "panel";
    }
}
