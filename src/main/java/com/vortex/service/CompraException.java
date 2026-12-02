package com.vortex.service;

/** Error de negocio al comprar (juego repetido, carrito vacio...). Su mensaje se le muestra al cliente. */
public class CompraException extends RuntimeException {

    public CompraException(String mensaje) {
        super(mensaje);
    }
}
