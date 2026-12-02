package com.vortex.dao;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.vortex.entity.Reembolso;

@Repository
public interface ReembolsoDao extends JpaRepository<Reembolso, Long> {

    Optional<Reembolso> findByCompraId(Long compraId);

    boolean existsByCompraId(Long compraId);

    List<Reembolso> findByCompraUsuarioId(Long usuarioId, Sort sort);

    List<Reembolso> findByEstado(String estado, Sort sort);

    long countByEstado(String estado);
}
