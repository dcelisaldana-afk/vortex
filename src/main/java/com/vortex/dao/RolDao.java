package com.vortex.dao;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.vortex.entity.Rol;

@Repository
public interface RolDao extends JpaRepository<Rol, Long> {

    Optional<Rol> findByCodigo(String codigo);
}
