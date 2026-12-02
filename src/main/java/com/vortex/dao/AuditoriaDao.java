package com.vortex.dao;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.vortex.entity.Auditoria;

@Repository
public interface AuditoriaDao extends JpaRepository<Auditoria, Long> {

    long countByFechaAfter(LocalDateTime desde);

    long countByAccionAndFechaAfter(String accion, LocalDateTime desde);

    /** HU-16: filtros opcionales por usuario (texto), accion y rango de fechas. Mas reciente primero. */
    @Query("select a from Auditoria a "
            + "where (:usuario is null or lower(a.usuario) like lower(concat('%', :usuario, '%'))) "
            + "and (:accion is null or a.accion = :accion) "
            + "and (:desde is null or a.fecha >= :desde) "
            + "and (:hasta is null or a.fecha < :hasta) "
            + "order by a.fecha desc, a.id desc")
    List<Auditoria> buscar(@Param("usuario") String usuario,
                           @Param("accion") String accion,
                           @Param("desde") LocalDateTime desde,
                           @Param("hasta") LocalDateTime hasta,
                           Pageable limite);

    /** Cada fila: [accion, cantidad]. */
    @Query("select a.accion, count(a) from Auditoria a group by a.accion order by count(a) desc")
    List<Object[]> conteoPorAccion();

    @Query("select distinct a.accion from Auditoria a order by a.accion")
    List<String> acciones();
}
