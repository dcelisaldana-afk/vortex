package com.vortex.controller;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;

import com.vortex.config.SesionUsuario;
import com.vortex.dao.CompraDao;
import com.vortex.dao.ResenaDao;
import com.vortex.dao.UsuarioDao;
import com.vortex.entity.Compra;
import com.vortex.entity.DetalleCompra;
import com.vortex.entity.Juego;
import com.vortex.entity.Usuario;

/**
 * HU-11: biblioteca del Cliente (Usuario @ManyToMany Juego, tabla usuarios_juegos).
 *  GET /biblioteca   juegos comprados, con la fecha de compra
 */
@Controller
public class BibliotecaController {

    private final UsuarioDao usuarioDao;
    private final CompraDao compraDao;
    private final ResenaDao resenaDao;

    public BibliotecaController(UsuarioDao usuarioDao, CompraDao compraDao, ResenaDao resenaDao) {
        this.resenaDao = resenaDao;
        this.usuarioDao = usuarioDao;
        this.compraDao = compraDao;
    }

    @GetMapping("/biblioteca")
    public String biblioteca(@SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                             @RequestParam(defaultValue = "recientes") String orden, Model model) {
        Usuario usuario = usuarioDao.findById(yo.getId()).orElseThrow();

        // Fecha en que se compro cada juego (sale del historial de compras)
        Map<Long, LocalDateTime> fechaCompra = new HashMap<>();
        for (Compra c : compraDao.findByUsuarioId(yo.getId(), Sort.by("fecha"))) {
            if (!c.isPagada()) {
                continue; // las compras reembolsadas ya no dan acceso al juego
            }
            for (DetalleCompra d : c.getDetalles()) {
                fechaCompra.putIfAbsent(d.getJuego().getId(), c.getFecha());
            }
        }
        Comparator<Juego> comparador = "nombre".equals(orden)
                ? Comparator.comparing(Juego::getTitulo)
                : Comparator.comparing((Juego j) -> fechaCompra.getOrDefault(j.getId(), LocalDateTime.MIN)).reversed();
        List<Juego> juegos = usuario.getBiblioteca().stream().sorted(comparador).toList();

        model.addAttribute("juegos", juegos);
        model.addAttribute("fechaCompra", fechaCompra);
        model.addAttribute("orden", orden);
        // Sprint 3: juegos que el Cliente ya reseño (boton "Editar reseña")
        model.addAttribute("resenados", resenaDao.findByUsuarioId(yo.getId(), Sort.unsorted()).stream()
                .map(r -> r.getJuego().getId()).collect(java.util.stream.Collectors.toSet()));
        model.addAttribute("totalGastado", compraDao.totalGastado(yo.getId()));
        return "biblioteca";
    }
}
