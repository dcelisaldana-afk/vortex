package com.vortex.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vortex.dao.CompraDao;
import com.vortex.dao.ReembolsoDao;
import com.vortex.dao.ResenaDao;
import com.vortex.dao.UsuarioDao;
import com.vortex.entity.Compra;
import com.vortex.entity.DetalleCompra;
import com.vortex.entity.Reembolso;
import com.vortex.entity.Usuario;

/**
 * HU-14: reembolsos. El Cliente solicita; solo Soporte aprueba o rechaza.
 * Al aprobar: la compra pasa a REEMBOLSADA, sus juegos salen de la biblioteca del Cliente
 * y se borran sus reseñas de esos juegos (solo reseña quien tiene el juego).
 */
@Service
public class ReembolsoService {

    private final ReembolsoDao reembolsoDao;
    private final CompraDao compraDao;
    private final UsuarioDao usuarioDao;
    private final ResenaDao resenaDao;

    public ReembolsoService(ReembolsoDao reembolsoDao, CompraDao compraDao, UsuarioDao usuarioDao, ResenaDao resenaDao) {
        this.resenaDao = resenaDao;
        this.reembolsoDao = reembolsoDao;
        this.compraDao = compraDao;
        this.usuarioDao = usuarioDao;
    }

    /** Devuelve el motivo por el que la compra NO se puede reembolsar, o null si si se puede. */
    public String motivoNoReembolsable(Compra compra) {
        if (!compra.isPagada()) {
            return "La compra ya fue reembolsada.";
        }
        if (compra.getTotal() == 0) {
            return "Las compras gratis no tienen reembolso.";
        }
        if (!compra.isDentroPlazoReembolso()) {
            return "Pasaron más de 14 días desde la compra.";
        }
        if (reembolsoDao.existsByCompraId(compra.getId())) {
            return "Ya existe una solicitud de reembolso para esta compra.";
        }
        return null;
    }

    @Transactional
    public Reembolso solicitar(Long usuarioId, Long compraId, String motivo, String detalle) {
        Compra compra = compraDao.findById(compraId).orElse(null);
        if (compra == null || !compra.getUsuario().getId().equals(usuarioId)) {
            throw new CompraException("Esa compra no existe.");
        }
        String noSe = motivoNoReembolsable(compra);
        if (noSe != null) {
            throw new CompraException(noSe);
        }
        if (motivo == null || !Reembolso.MOTIVOS.contains(motivo)) {
            throw new CompraException("Elige el motivo del reembolso.");
        }
        String texto = detalle == null ? "" : detalle.trim();
        if (motivo.equals("Otro motivo") && texto.length() < 10) {
            throw new CompraException("Cuéntanos el motivo (mínimo 10 caracteres).");
        }
        if (texto.length() > 500) {
            throw new CompraException("El detalle tiene máximo 500 caracteres.");
        }
        Reembolso r = new Reembolso();
        r.setCompra(compra);
        r.setMotivo(motivo);
        r.setDetalle(texto);
        r.setFechaSolicitud(LocalDateTime.now());
        return reembolsoDao.save(r);
    }

    @Transactional
    public Reembolso resolver(Long reembolsoId, Long soporteId, boolean aprobar, String respuesta) {
        Reembolso r = reembolsoDao.findById(reembolsoId)
                .orElseThrow(() -> new CompraException("Esa solicitud no existe."));
        if (!r.isPendiente()) {
            throw new CompraException("Esa solicitud ya fue atendida.");
        }
        String texto = respuesta == null ? "" : respuesta.trim();
        if (!aprobar && texto.length() < 10) {
            throw new CompraException("Para rechazar escribe la razón al cliente (mínimo 10 caracteres).");
        }
        if (texto.length() > 500) {
            throw new CompraException("La respuesta tiene máximo 500 caracteres.");
        }
        Usuario soporte = usuarioDao.findById(soporteId).orElseThrow();
        r.setEstado(aprobar ? Reembolso.APROBADO : Reembolso.RECHAZADO);
        r.setRespuesta(texto.isEmpty() ? "Tu reembolso fue aprobado." : texto);
        r.setFechaRespuesta(LocalDateTime.now());
        r.setAtendidoPor(soporte);
        if (aprobar) {
            Compra compra = r.getCompra();
            compra.setEstado(Compra.REEMBOLSADA);
            Usuario cliente = compra.getUsuario();
            for (DetalleCompra d : compra.getDetalles()) {
                cliente.getBiblioteca().removeIf(j -> j.getId().equals(d.getJuego().getId()));
                // RN: solo reseña quien tiene el juego; al devolverlo se borra su reseña
                resenaDao.findByUsuarioIdAndJuegoId(cliente.getId(), d.getJuego().getId()).ifPresent(resenaDao::delete);
            }
            compraDao.save(compra);
            usuarioDao.save(cliente);
        }
        return reembolsoDao.save(r);
    }
}
