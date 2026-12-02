package com.vortex.config;

import java.util.List;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.vortex.service.Carrito;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Agrega a TODAS las paginas:
 *  - "yo": el usuario conectado (o null si es un visitante)
 *  - "menu": las opciones del menu lateral permitidas para su rol
 *  - "carritoCantidad": cuantos juegos hay en el carrito (Sprint 2)
 */
@ControllerAdvice
public class ModeloGlobal {

    @ModelAttribute("yo")
    public SesionUsuario yo(HttpSession sesion) {
        return (SesionUsuario) sesion.getAttribute(SesionUsuario.ATRIBUTO);
    }

    @ModelAttribute("menu")
    public List<Permisos.Grupo> menu(HttpSession sesion, HttpServletRequest request) {
        SesionUsuario yo = (SesionUsuario) sesion.getAttribute(SesionUsuario.ATRIBUTO);
        if (yo == null) {
            return List.of();
        }
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        return Permisos.menu(yo.getRolCodigo(), ruta.isEmpty() ? "/" : ruta);
    }

    /** Ruta de la pagina actual (para marcar la opcion activa del menu del visitante). */
    @ModelAttribute("rutaActual")
    public String rutaActual(HttpServletRequest request) {
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        return ruta.isEmpty() ? "/" : ruta;
    }

    @ModelAttribute("carritoCantidad")
    public int carritoCantidad(HttpSession sesion) {
        return Carrito.cantidad(sesion);
    }
}
