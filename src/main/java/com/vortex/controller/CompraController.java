package com.vortex.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
import com.vortex.dao.DetalleCompraDao;
import com.vortex.dao.JuegoDao;
import com.vortex.entity.Compra;
import com.vortex.entity.Juego;
import com.vortex.entity.Rol;
import com.vortex.service.Carrito;
import com.vortex.service.CompraException;
import com.vortex.service.CompraService;
import com.vortex.service.AuditoriaService;
import com.vortex.service.CorreoService;
import com.vortex.service.ReembolsoService;
import com.vortex.dao.ReembolsoDao;

import jakarta.servlet.http.HttpSession;

/**
 * HU-09 compra con pago simulado  |  HU-10 correo de confirmacion  |  HU-11 historial.
 *  GET  /compras             dashboard (Cliente: sus compras; Administrador y Soporte: todas las ventas)
 *  GET  /compras/nuevo       formulario de pago (solo Cliente)
 *  POST /compras/confirmar   registra la compra, llena la biblioteca y envia el correo
 *  GET  /compras/lista       historial (Cliente: el suyo; Administrador y Soporte: todos)
 *  GET  /compras/{id}        comprobante de una compra
 */
@Controller
@RequestMapping("/compras")
public class CompraController {

    private final CompraDao compraDao;
    private final DetalleCompraDao detalleCompraDao;
    private final JuegoDao juegoDao;
    private final CompraService compraService;
    private final CorreoService correoService;
    private final AuditoriaService auditoria;
    private final ReembolsoService reembolsoService;
    private final ReembolsoDao reembolsoDao;

    public CompraController(CompraDao compraDao, DetalleCompraDao detalleCompraDao, JuegoDao juegoDao,
                            CompraService compraService, CorreoService correoService, AuditoriaService auditoria,
                            ReembolsoService reembolsoService, ReembolsoDao reembolsoDao) {
        this.auditoria = auditoria;
        this.reembolsoService = reembolsoService;
        this.reembolsoDao = reembolsoDao;
        this.compraDao = compraDao;
        this.detalleCompraDao = detalleCompraDao;
        this.juegoDao = juegoDao;
        this.compraService = compraService;
        this.correoService = correoService;
    }

    private static boolean esCliente(SesionUsuario yo) {
        return yo.es(Rol.CLIENTE);
    }

    /** Compras que puede ver el usuario: el Cliente solo las suyas. */
    private List<Compra> comprasVisibles(SesionUsuario yo) {
        Sort sort = Sort.by("fecha").descending();
        return esCliente(yo) ? compraDao.findByUsuarioId(yo.getId(), sort) : compraDao.findAll(sort);
    }

    @GetMapping
    public String dashboard(@SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, Model model) {
        List<Compra> compras = comprasVisibles(yo);
        long total = compras.stream().mapToLong(Compra::getTotal).sum();
        model.addAttribute("cantidad", compras.size());
        model.addAttribute("total", total);
        model.addAttribute("juegosVendidos", compras.stream().mapToInt(Compra::getCantidadJuegos).sum());
        model.addAttribute("promedio", compras.isEmpty() ? 0 : total / compras.size());
        model.addAttribute("recientes", compras.stream().limit(5).toList());

        // Ventas de los ultimos 7 dias (para la grafica de barras)
        Map<LocalDate, Long> porDia = new LinkedHashMap<>();
        LocalDate hoy = LocalDate.now();
        for (int i = 6; i >= 0; i--) {
            porDia.put(hoy.minusDays(i), 0L);
        }
        for (Compra c : compras) {
            LocalDate dia = c.getFecha().toLocalDate();
            if (porDia.containsKey(dia)) {
                porDia.put(dia, porDia.get(dia) + c.getTotal());
            }
        }
        model.addAttribute("porDia", porDia);
        model.addAttribute("maximoDia", porDia.values().stream().mapToLong(Long::longValue).max().orElse(0));

        // Juegos mas vendidos (solo para Administrador y Soporte)
        if (!esCliente(yo)) {
            model.addAttribute("masVendidos", detalleCompraDao.masVendidos().stream().limit(5).toList());
        }
        return "compras/dashboard";
    }

    @GetMapping("/lista")
    public String lista(@SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                        @RequestParam(required = false) String q, Model model) {
        String texto = (q == null) ? "" : q.trim().toLowerCase();
        List<Compra> compras = comprasVisibles(yo).stream()
                .filter(c -> texto.isEmpty()
                        || c.getReferencia().toLowerCase().contains(texto)
                        || c.getUsuario().getCorreo().contains(texto)
                        || c.getDetalles().stream().anyMatch(d -> d.getJuego().getTitulo().toLowerCase().contains(texto)))
                .toList();
        model.addAttribute("compras", compras);
        model.addAttribute("q", q == null ? "" : q.trim());
        model.addAttribute("vistaCliente", esCliente(yo));
        return "compras/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(HttpSession sesion, Model model, RedirectAttributes flash) {
        Carrito carrito = Carrito.de(sesion);
        if (carrito.estaVacio()) {
            Mensajes.error(flash, "Tu carrito está vacío. Agrega un juego desde la tienda.");
            return "redirect:/carrito";
        }
        cargarFormulario(model, carrito, null);
        return "compras/form";
    }

    @PostMapping("/confirmar")
    public String confirmar(@RequestParam(required = false) String metodoPago,
                            @RequestParam(defaultValue = "false") boolean aceptaTerminos,
                            @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                            HttpSession sesion, Model model, RedirectAttributes flash) {
        Carrito carrito = Carrito.de(sesion);
        if (!aceptaTerminos) {
            cargarFormulario(model, carrito, metodoPago);
            model.addAttribute("errorTerminos", "Debes aceptar los términos para continuar");
            return "compras/form";
        }
        Compra compra;
        try {
            compra = compraService.confirmar(yo.getId(), carrito.getIds(), metodoPago);
        } catch (CompraException e) {
            if (carrito.estaVacio()) {
                Mensajes.error(flash, e.getMessage());
                return "redirect:/carrito";
            }
            cargarFormulario(model, carrito, metodoPago);
            model.addAttribute("error", e.getMessage());
            return "compras/form";
        }
        carrito.vaciar();

        // HU-10: el correo se envia DESPUES de guardar; si falla, la compra igual queda registrada
        boolean enviado = correoService.enviarConfirmacionCompra(compra);
        compra.setCorreoEnviado(enviado);
        compraDao.save(compra);
        auditoria.registrar(yo, "COMPRA", compra.getReferencia() + " · " + compra.getCantidadJuegos() + " juego(s) · $"
                + compra.getTotal());

        Mensajes.ok(flash, enviado
                ? "¡Compra confirmada! Te enviamos el comprobante a " + yo.getCorreo()
                : "¡Compra confirmada! Tus juegos ya están en tu biblioteca.");
        return "redirect:/compras/" + compra.getId();
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                          Model model, RedirectAttributes flash) {
        Compra compra = compraDao.findById(id).orElse(null);
        // Un Cliente solo puede ver sus propias compras
        if (compra == null || (esCliente(yo) && !compra.getUsuario().getId().equals(yo.getId()))) {
            Mensajes.error(flash, "Esa compra no existe");
            return "redirect:/compras/lista";
        }
        model.addAttribute("compra", compra);
        model.addAttribute("vistaCliente", esCliente(yo));
        // Sprint 3 - HU-14: boton "Solicitar reembolso" o estado de la solicitud
        model.addAttribute("reembolso", reembolsoDao.findByCompraId(id).orElse(null));
        model.addAttribute("puedeReembolsar", esCliente(yo) && reembolsoService.motivoNoReembolsable(compra) == null);
        model.addAttribute("motivoNoReembolso", reembolsoService.motivoNoReembolsable(compra));
        return "compras/detalle";
    }

    private void cargarFormulario(Model model, Carrito carrito, String metodoPago) {
        List<Juego> juegos = new ArrayList<>();
        for (Juego j : juegoDao.findAllById(carrito.getIds())) {
            juegos.add(j);
        }
        model.addAttribute("juegos", juegos);
        model.addAttribute("total", juegos.stream().mapToInt(Juego::getPrecio).sum());
        model.addAttribute("metodos", CompraService.METODOS_PAGO);
        model.addAttribute("metodoSeleccionado", metodoPago);
        model.addAttribute("hoy", LocalDateTime.now());
    }
}
