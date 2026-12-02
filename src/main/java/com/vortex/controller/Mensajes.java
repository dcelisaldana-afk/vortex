package com.vortex.controller;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Mensaje de exito (verde) o error (rojo) que se muestra una vez despues de redirigir. */
final class Mensajes {

    private Mensajes() {
    }

    static void ok(RedirectAttributes flash, String texto) {
        flash.addFlashAttribute("mensaje", texto);
        flash.addFlashAttribute("tipo", "ok");
    }

    static void error(RedirectAttributes flash, String texto) {
        flash.addFlashAttribute("mensaje", texto);
        flash.addFlashAttribute("tipo", "error");
    }
}
