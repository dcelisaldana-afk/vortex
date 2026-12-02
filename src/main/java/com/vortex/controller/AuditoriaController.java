package com.vortex.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.vortex.config.SesionUsuario;
import com.vortex.dao.AuditoriaDao;
import com.vortex.dao.JuegoDao;
import com.vortex.service.AuditoriaService;
import com.vortex.service.MetricasService;

/**
 * HU-16: registro de auditoria (solo Administrador) y medicion de rendimiento (REQ-17).
 *  GET  /auditoria                  resumen: acciones de hoy, por tipo, ultimos accesos denegados
 *  GET  /auditoria/lista            registro filtrable por usuario, accion y rango de fechas
 *  GET  /auditoria/rendimiento      tiempo de respuesta por pagina (meta: menos de 300 ms)
 *  POST /auditoria/rendimiento/reiniciar
 */
@Controller
@RequestMapping("/auditoria")
public class AuditoriaController {

    private static final int MAXIMO_FILAS = 500;

    private final AuditoriaDao auditoriaDao;
    private final JuegoDao juegoDao;
    private final MetricasService metricas;
    private final AuditoriaService auditoria;

    public AuditoriaController(AuditoriaDao auditoriaDao, JuegoDao juegoDao, MetricasService metricas,
                               AuditoriaService auditoria) {
        this.auditoriaDao = auditoriaDao;
        this.juegoDao = juegoDao;
        this.metricas = metricas;
        this.auditoria = auditoria;
    }

    @GetMapping
    public String dashboard(Model model) {
        LocalDateTime hoy = LocalDate.now().atStartOfDay();
        model.addAttribute("total", auditoriaDao.count());
        model.addAttribute("hoy", auditoriaDao.countByFechaAfter(hoy));
        model.addAttribute("loginsHoy", auditoriaDao.countByAccionAndFechaAfter("LOGIN", hoy));
        model.addAttribute("denegadosSemana", auditoriaDao.countByAccionAndFechaAfter("ACCESO_DENEGADO", hoy.minusDays(7))
                + auditoriaDao.countByAccionAndFechaAfter("LOGIN_FALLIDO", hoy.minusDays(7)));
        List<Object[]> porAccion = auditoriaDao.conteoPorAccion();
        long mayor = porAccion.isEmpty() ? 1 : ((Number) porAccion.get(0)[1]).longValue();
        model.addAttribute("porAccion", porAccion.stream().limit(10).toList());
        model.addAttribute("mayor", Math.max(1, mayor));
        model.addAttribute("recientes", auditoriaDao.buscar(null, null, null, null, PageRequest.of(0, 8)));
        return "auditoria/dashboard";
    }

    @GetMapping("/lista")
    public String lista(@RequestParam(required = false) String usuario,
                        @RequestParam(required = false) String accion,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                        Model model) {
        String u = (usuario == null || usuario.isBlank()) ? null : usuario.trim();
        String a = (accion == null || accion.isBlank()) ? null : accion;
        model.addAttribute("registros", auditoriaDao.buscar(u, a,
                desde == null ? null : desde.atStartOfDay(),
                hasta == null ? null : hasta.plusDays(1).atStartOfDay(),
                PageRequest.of(0, MAXIMO_FILAS)));
        model.addAttribute("acciones", auditoriaDao.acciones());
        model.addAttribute("usuario", u == null ? "" : u);
        model.addAttribute("accion", a == null ? "" : a);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("maximo", MAXIMO_FILAS);
        model.addAttribute("filtrando", u != null || a != null || desde != null || hasta != null);
        return "auditoria/lista";
    }

    @GetMapping("/rendimiento")
    public String rendimiento(Model model) {
        List<MetricasService.Ruta> rutas = metricas.rutas();
        model.addAttribute("rutas", rutas);
        model.addAttribute("solicitudes", metricas.totalSolicitudes());
        model.addAttribute("porcentaje", metricas.porcentajeGlobal());
        model.addAttribute("limite", MetricasService.LIMITE_MS);
        model.addAttribute("incumplen", rutas.stream().filter(r -> !r.isCumple()).count());
        model.addAttribute("juegos", juegoDao.count());
        return "auditoria/rendimiento";
    }

    @PostMapping("/rendimiento/reiniciar")
    public String reiniciar(@SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, RedirectAttributes flash) {
        metricas.reiniciar();
        auditoria.registrar(yo, "METRICAS_REINICIADAS", "Se reiniciaron las mediciones de rendimiento");
        Mensajes.ok(flash, "Mediciones reiniciadas. Navega por la aplicación y vuelve a esta página.");
        return "redirect:/auditoria/rendimiento";
    }
}
