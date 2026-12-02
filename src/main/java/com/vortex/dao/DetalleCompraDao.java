package com.vortex.dao;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.vortex.entity.DetalleCompra;

@Repository
public interface DetalleCompraDao extends JpaRepository<DetalleCompra, Long> {

    // ¿El juego ya se vendio alguna vez? (para no borrarlo)
    boolean existsByJuegoId(Long juegoId);

    /** Juegos mas vendidos (sin reembolsos): cada fila trae [titulo, unidades, ingresos]. */
    @Query("select d.juego.titulo, count(d), sum(d.precio) from Compra c join c.detalles d "
            + "where c.estado = 'PAGADA' "
            + "group by d.juego.id, d.juego.titulo order by count(d) desc, d.juego.titulo")
    List<Object[]> masVendidos();

    /** Sprint 3: id de los juegos mas vendidos, para la seccion "Lo mas vendido" de la tienda. */
    @Query("select d.juego.id from Compra c join c.detalles d "
            + "where c.estado = 'PAGADA' and d.juego.estado = 'APROBADO' "
            + "group by d.juego.id order by count(d) desc")
    List<Long> idsMasVendidos();
}
