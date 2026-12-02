package com.vortex.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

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
import com.vortex.dao.UsuarioDao;
import com.vortex.entity.Juego;
import com.vortex.service.Carrito;

import jakarta.servlet.http.HttpSession;

/**
 * HU-08: carrito de compras del Cliente.
 *  GET  /carrito                 ver el carrito y el total
 *  POST /carrito/agregar/{id}    agregar un juego (no deja agregar uno que ya compro)
 *  POST /carrito/quitar/{id}     quitar un juego
 *  POST /carrito/vaciar          vaciar el carrito
 */
@Controller
@RequestMapping("/carrito")
public class CarritoController {

    private final JuegoDao juegoDao;
    private final UsuarioDao usuarioDao;

    public CarritoController(JuegoDao juegoDao, UsuarioDao usuarioDao) {
        this.juegoDao = juegoDao;
        this.usuarioDao = usuarioDao;
    }

    @GetMapping
    public String ver(@SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo, HttpSession sesion, Model model) {
        Carrito carrito = Carrito.de(sesion);
        Map<Long, Juego> encontrados = juegoDao.findAllById(carrito.getIds()).stream()
                .collect(Collectors.toMap(Juego::getId, Function.identity()));
        List<Juego> juegos = new ArrayList<>();
        List<String> quitados = new ArrayList<>();
        for (Long id : carrito.getIds()) {
            Juego juego = encontrados.get(id);
            if (juego == null) {
                carrito.quitar(id);                        // el juego se elimino del catalogo
            } else if (usuarioDao.existsByIdAndBibliotecaId(yo.getId(), id)) {
                carrito.quitar(id);                        // ya lo compro (por ejemplo, en otra pestaña)
                quitados.add(juego.getTitulo());
            } else {
                juegos.add(juego);
            }
        }
        model.addAttribute("juegos", juegos);
        model.addAttribute("total", juegos.stream().mapToInt(Juego::getPrecio).sum());
        model.addAttribute("quitados", quitados);
        return "carrito/index";
    }

    @PostMapping("/agregar/{id}")
    public String agregar(@PathVariable Long id, @RequestParam(required = false) String ir,
                          @SessionAttribute(SesionUsuario.ATRIBUTO) SesionUsuario yo,
                          HttpSession sesion, RedirectAttributes flash) {
        Juego juego = juegoDao.findById(id).orElse(null);
        if (juego == null || !juego.isAprobado()) {
            Mensajes.error(flash, "Ese juego no existe o no está disponible en la tienda");
            return "redirect:/catalogo";
        }
        if (usuarioDao.existsByIdAndBibliotecaId(yo.getId(), id)) {
            Mensajes.error(flash, "Ya tienes «" + juego.getTitulo() + "» en tu biblioteca");
        } else if (Carrito.de(sesion).agregar(id)) {
            Mensajes.ok(flash, "«" + juego.getTitulo() + "» se agregó al carrito");
        } else {
            Mensajes.ok(flash, "«" + juego.getTitulo() + "» ya estaba en tu carrito");
        }
        return "carrito".equals(ir) ? "redirect:/carrito" : "redirect:/catalogo/juego/" + id;
    }

    @PostMapping("/quitar/{id}")
    public String quitar(@PathVariable Long id, HttpSession sesion, RedirectAttributes flash) {
        if (Carrito.de(sesion).quitar(id)) {
            Mensajes.ok(flash, "Juego quitado del carrito");
        }
        return "redirect:/carrito";
    }

    @PostMapping("/vaciar")
    public String vaciar(HttpSession sesion, RedirectAttributes flash) {
        Carrito.de(sesion).vaciar();
        Mensajes.ok(flash, "Vaciaste el carrito");
        return "redirect:/carrito";
    }
}
