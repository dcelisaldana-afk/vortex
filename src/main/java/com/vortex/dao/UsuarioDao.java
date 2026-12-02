package com.vortex.dao;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.vortex.entity.Usuario;

@Repository
public interface UsuarioDao extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    // Para editar: ¿otro usuario distinto ya usa ese correo?
    boolean existsByCorreoIgnoreCaseAndIdNot(String correo, Long id);

    long countByRolCodigo(String codigo);

    long countByActivo(boolean activo);

    // ¿Algun publicador pertenece a este estudio? (para no borrarlo)
    boolean existsByEstudioId(Long estudioId);

    // Sprint 2: ¿el usuario ya tiene este juego en su biblioteca?
    boolean existsByIdAndBibliotecaId(Long usuarioId, Long juegoId);

    // ¿Algun usuario tiene este juego en su biblioteca? (para no borrar el juego)
    boolean existsByBibliotecaId(Long juegoId);
}
