package com.vortex.dao;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.vortex.entity.Compra;

@Repository
public interface CompraDao extends JpaRepository<Compra, Long> {

    List<Compra> findByUsuarioId(Long usuarioId, Sort sort);

    long countByUsuarioId(Long usuarioId);

    boolean existsByReferencia(String referencia);

    List<Compra> findByFechaAfter(LocalDateTime desde);

    // Sprint 3: los reembolsos no cuentan como venta
    @Query("select coalesce(sum(c.total), 0) from Compra c where c.estado = 'PAGADA'")
    Long totalVendido();

    /**
     * HU-15 Reporte de ventas por juego entre dos fechas. estudio = null -> todos los estudios.
     * Cada fila: [idJuego, titulo, unidades, ingresos]
     */
    @Query("select d.juego.id, d.juego.titulo, count(d), coalesce(sum(d.precio), 0) "
            + "from Compra c join c.detalles d "
            + "where c.estado = 'PAGADA' and (:estudio is null or d.juego.estudio.id = :estudio) "
            + "and c.fecha >= :desde and c.fecha < :hasta "
            + "group by d.juego.id, d.juego.titulo order by coalesce(sum(d.precio), 0) desc, d.juego.titulo")
    List<Object[]> ventasPorJuego(@Param("estudio") Long estudio,
                                  @Param("desde") LocalDateTime desde,
                                  @Param("hasta") LocalDateTime hasta);

    /** Cada fila: [fecha de la compra, precio de la linea] para armar la grafica por dia. */
    @Query("select c.fecha, d.precio from Compra c join c.detalles d "
            + "where c.estado = 'PAGADA' and (:estudio is null or d.juego.estudio.id = :estudio) "
            + "and c.fecha >= :desde and c.fecha < :hasta")
    List<Object[]> lineasVendidas(@Param("estudio") Long estudio,
                                  @Param("desde") LocalDateTime desde,
                                  @Param("hasta") LocalDateTime hasta);

    @Query("select coalesce(sum(c.total), 0) from Compra c where c.usuario.id = :usuarioId and c.estado = 'PAGADA'")
    Long totalGastado(@Param("usuarioId") Long usuarioId);
}
