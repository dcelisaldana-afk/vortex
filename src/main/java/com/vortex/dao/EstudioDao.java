package com.vortex.dao;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.vortex.entity.Estudio;

@Repository
public interface EstudioDao extends JpaRepository<Estudio, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    /** Sprint 3: datos de prueba (estudios nuevos sin repetir). */
    Optional<Estudio> findByNombre(String nombre);
}
