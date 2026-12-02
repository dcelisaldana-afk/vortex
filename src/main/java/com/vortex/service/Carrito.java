package com.vortex.service;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

import jakarta.servlet.http.HttpSession;

/**
 * Carrito de compras del cliente (HU-08). Vive en la sesion HTTP: solo guarda los id de los juegos,
 * en el orden en que se agregaron. No se guarda en MySQL porque es temporal hasta que se paga.
 */
public class Carrito implements Serializable {

    public static final String ATRIBUTO = "carrito";

    private final LinkedHashSet<Long> juegos = new LinkedHashSet<>();

    /** El carrito de la sesion; si no existe, lo crea. */
    public static Carrito de(HttpSession sesion) {
        Carrito carrito = (Carrito) sesion.getAttribute(ATRIBUTO);
        if (carrito == null) {
            carrito = new Carrito();
            sesion.setAttribute(ATRIBUTO, carrito);
        }
        return carrito;
    }

    /** Cuantos juegos hay, sin crear el carrito si no existe. */
    public static int cantidad(HttpSession sesion) {
        Carrito carrito = (Carrito) sesion.getAttribute(ATRIBUTO);
        return carrito == null ? 0 : carrito.getCantidad();
    }

    public boolean agregar(Long juegoId) { return juegos.add(juegoId); }
    public boolean quitar(Long juegoId) { return juegos.remove(juegoId); }
    public boolean contiene(Long juegoId) { return juegos.contains(juegoId); }
    public void vaciar() { juegos.clear(); }
    public boolean estaVacio() { return juegos.isEmpty(); }
    public int getCantidad() { return juegos.size(); }
    public List<Long> getIds() { return new ArrayList<>(juegos); }
}
