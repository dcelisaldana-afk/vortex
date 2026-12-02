package com.vortex.dao;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.vortex.entity.Resena;

@Repository
public interface ResenaDao extends JpaRepository<Resena, Long> {

    List<Resena> findByJuegoIdAndVisibleTrue(Long juegoId, Sort sort);

    List<Resena> findByUsuarioId(Long usuarioId, Sort sort);

    Optional<Resena> findByUsuarioIdAndJuegoId(Long usuarioId, Long juegoId);

    boolean existsByJuegoId(Long juegoId);

    long countByVisible(boolean visible);

    long countByUsuarioId(Long usuarioId);

    /** Promedio y cantidad de reseñas visibles por juego. Cada fila: [idJuego, promedio, cantidad]. */
    @Query("select r.juego.id, avg(r.calificacion), count(r) from Resena r where r.visible = true group by r.juego.id")
    List<Object[]> promedios();
}
