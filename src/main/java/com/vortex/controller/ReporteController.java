package com.vortex.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.vortex.config.SesionUsuario;
import com.vortex.dao.CompraDao;
import com.vortex.dao.EstudioDao;
import com.vortex.dao.JuegoDao;
import com.vortex.entity.Rol;

/**
 * HU-15: reporte de ventas por fecha.
 *  - Publicador: SOLO los juegos de su estudio (el filtro de estudio lo pone el servidor).
 *  - Administrador: todos los estudios o uno en particular.
 *  GET /reportes        resumen de los ultimos 30 dias
 *  GET /reportes/lista  ventas entre dos fechas: por juego y por dia (se puede imprimir)
 * Solo cuenta compras PAGADAS (las reembolsadas se descuentan).
 */
@Controller
@RequestMapping("/reportes")
public class ReporteController {

    /** Fila del reporte por juego. */
    public record FilaJuego(Long id, String titulo, long unidades, long ingresos, long porcentaje) {
        public Long getId() { return id; }
        public String getTitulo() { return titulo; }
        public long getUnidades() { return unidades; }
        public long getIngresos() { return ingresos; }
        public long getPorcentaje() { return porcentaje; }
    }

    /** Fila del reporte por dia; altura = % de la barra respecto al mejor dia. */
    public record FilaDia(LocalDate dia, long unidades, long ingresos, long altura) {
        public LocalDate getDia() { return dia; }
        public long getUnidades() { return unidades; }
        public long getIngresos() { return ingresos; }
        public long getAltura() { return altura; }
    }

    private final CompraDao compraDao;
    private final EstudioDao estudioDao;
    private final JuegoDao juegoDao;

    public ReporteController(CompraDao compraDao, EstudioDao estudioDao, JuegoDao juegoDao) {
        this.compraDao = compraDao;
        this.estudioDao = estudioDao;
        this.juegoDao = juegoDao;
    }

    /** El Publicador no puede ver otro estudio aunque cambie la URL. */
    private Long estudioPermitido(SesionUsuario yo, Long pedido) {
        return yo.es(Rol.PUBLICADOR) ? yo.getEstudioId() : pedido;
    }

    @GetMapping
    public String dashboard(@SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, Model model,
                            RedirectAttributes flash) {
        if (yo.es(Rol.PUBLICADOR) && yo.getEstudioId() == null) {
            Mensajes.error(flash, "Tu usuario no tiene un estudio asignado.");
            return "redirect:/panel";
        }
        Long estudio = estudioPermitido(yo, null);
        LocalDate hasta = LocalDate.now();
        LocalDate desde = hasta.minusDays(29);
        armar(model, estudio, desde, hasta);
        model.addAttribute("estudioNombre", yo.es(Rol.PUBLICADOR) ? yo.getEstudioNombre() : "Todos los estudios");
        model.addAttribute("juegosEstudio", estudio == null ? juegoDao.count() : juegoDao.countByEstudioId(estudio));
        return "reportes/dashboard";
    }

    @GetMapping("/lista")
    public String lista(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                        @RequestParam(required = false) Long estudioId,
                        @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, Model model,
                        RedirectAttributes flash) {
        if (yo.es(Rol.PUBLICADOR) && yo.getEstudioId() == null) {
            Mensajes.error(flash, "Tu usuario no tiene un estudio asignado.");
            return "redirect:/panel";
        }
        LocalDate fin = hasta == null ? LocalDate.now() : hasta;
        LocalDate inicio = desde == null ? fin.minusDays(29) : desde;
        if (inicio.isAfter(fin)) {
            model.addAttribute("error", "La fecha inicial no puede ser mayor que la final. Se intercambiaron.");
            LocalDate t = inicio;
            inicio = fin;
            fin = t;
        }
        if (inicio.plusDays(366).isBefore(fin)) {
            model.addAttribute("error", "El rango máximo es de un año. Se ajustó la fecha inicial.");
            inicio = fin.minusDays(365);
        }
        Long estudio = estudioPermitido(yo, estudioId);
        armar(model, estudio, inicio, fin);
        model.addAttribute("estudios", yo.es(Rol.ADMINISTRADOR) ? estudioDao.findAll(Sort.by("nombre")) : List.of());
        model.addAttribute("estudioSel", estudio);
        model.addAttribute("estudioNombre", yo.es(Rol.PUBLICADOR) ? yo.getEstudioNombre()
                : estudio == null ? "Todos los estudios"
                : estudioDao.findById(estudio).map(e -> e.getNombre()).orElse("Estudio"));
        return "reportes/lista";
    }

    /** Consulta las ventas del rango y deja en el modelo los totales, la tabla por juego y la serie por dia. */
    private void armar(Model model, Long estudio, LocalDate desde, LocalDate hasta) {
        LocalDateTime ini = desde.atStartOfDay();
        LocalDateTime fin = hasta.plusDays(1).atStartOfDay();

        List<Object[]> porJuego = compraDao.ventasPorJuego(estudio, ini, fin);
        long totalIngresos = porJuego.stream().mapToLong(f -> ((Number) f[3]).longValue()).sum();
        long totalUnidades = porJuego.stream().mapToLong(f -> ((Number) f[2]).longValue()).sum();
        List<FilaJuego> juegos = new ArrayList<>();
        for (Object[] f : porJuego) {
            long ingresos = ((Number) f[3]).longValue();
            juegos.add(new FilaJuego((Long) f[0], (String) f[1], ((Number) f[2]).longValue(), ingresos,
                    totalIngresos == 0 ? 0 : Math.round(ingresos * 100.0 / totalIngresos)));
        }

        // Serie diaria: todos los dias del rango, aunque no haya ventas
        Map<LocalDate, long[]> dias = new TreeMap<>();
        for (LocalDate d = desde; !d.isAfter(hasta); d = d.plusDays(1)) {
            dias.put(d, new long[2]);
        }
        for (Object[] f : compraDao.lineasVendidas(estudio, ini, fin)) {
            long[] acum = dias.get(((LocalDateTime) f[0]).toLocalDate());
            if (acum != null) {
                acum[0]++;
                acum[1] += ((Number) f[1]).longValue();
            }
        }
        long mejor = dias.values().stream().mapToLong(v -> v[1]).max().orElse(0);
        List<FilaDia> serie = new ArrayList<>();
        dias.forEach((d, v) -> serie.add(new FilaDia(d, v[0], v[1],
                mejor == 0 ? 0 : Math.max(v[1] > 0 ? 3 : 0, Math.round(v[1] * 100.0 / mejor)))));

        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("filas", juegos);
        model.addAttribute("serie", serie);
        model.addAttribute("diasConVenta", serie.stream().filter(s -> s.unidades() > 0).toList());
        model.addAttribute("totalIngresos", totalIngresos);
        model.addAttribute("totalUnidades", totalUnidades);
        model.addAttribute("promedioDia", serie.isEmpty() ? 0 : Math.round((double) totalIngresos / serie.size()));
    }
}
