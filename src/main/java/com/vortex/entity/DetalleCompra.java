package com.vortex.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Una linea de la compra: un juego y el precio que se pago por el.
 * Se guarda el precio del momento, para que el historial no cambie si luego cambia el precio del juego.
 *
 *  DetalleCompra * ---- 1 Juego   @ManyToOne -> columna juego_id
 */
@Entity
@Table(name = "detalles_compra")
public class DetalleCompra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Juego juego;

    @Column(nullable = false)
    private Integer precio;

    public DetalleCompra() {
    }

    public DetalleCompra(Juego juego, Integer precio) {
        this.juego = juego;
        this.precio = precio;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Juego getJuego() { return juego; }
    public void setJuego(Juego juego) { this.juego = juego; }

    public Integer getPrecio() { return precio; }
    public void setPrecio(Integer precio) { this.precio = precio; }
}
