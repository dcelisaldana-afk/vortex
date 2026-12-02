package com.vortex.dao;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.vortex.entity.Juego;

@Repository
public interface JuegoDao extends JpaRepository<Juego, Long> {

    List<Juego> findByEstudioId(Long estudioId, Sort sort);

    Optional<Juego> findByTitulo(String titulo);

    long countByEstudioId(Long estudioId);

    boolean existsByEstudioId(Long estudioId);

    boolean existsByCategoriasId(Long categoriaId);

    long countByCategoriasId(Long categoriaId);

    long countByPrecio(Integer precio);

    List<Juego> findByDestacadoTrue();

    List<Juego> findTop5ByOrderByFechaPublicacionDesc();

    // ---------------- Sprint 3 ----------------
    List<Juego> findByDestacadoTrueAndEstado(String estado);

    List<Juego> findTop5ByEstadoOrderByFechaPublicacionDesc(String estado);

    List<Juego> findTop10ByEstadoOrderByFechaLanzamientoDesc(String estado);

    List<Juego> findTop10ByEstadoAndPrecioOrderByTituloAsc(String estado, Integer precio);

    List<Juego> findByEstado(String estado, Sort sort);

    long countByEstado(String estado);

    long countByCategoriasIdAndEstado(Long categoriaId, String estado);

    /**
     * Busqueda del catalogo (HU-07). Cada filtro es opcional: si llega null no se aplica.
     *  texto     -> el titulo contiene el texto (sin importar mayusculas)
     *  categoria -> el juego tiene esa categoria
     *  precioMax -> precio menor o igual
     * Sprint 3: solo muestra juegos APROBADOS por el Moderador.
     */
    @Query("select distinct j from Juego j left join j.categorias c "
            + "where j.estado = 'APROBADO' "
            + "and (:texto is null or lower(j.titulo) like lower(concat('%', :texto, '%'))) "
            + "and (:categoria is null or c.id = :categoria) "
            + "and (:precioMax is null or j.precio <= :precioMax)")
    List<Juego> buscar(@Param("texto") String texto,
                       @Param("categoria") Long categoria,
                       @Param("precioMax") Integer precioMax,
                       Sort sort);
}
