package com.vortex.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.vortex.config.SesionUsuario;
import com.vortex.dao.AuditoriaDao;
import com.vortex.entity.Auditoria;

/**
 * HU-16: guarda en la tabla auditoria cada operacion importante.
 * Si guardar el registro falla, la operacion del usuario NO se cae (solo se avisa en la consola).
 */
@Service
public class AuditoriaService {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaService.class);

    private final AuditoriaDao auditoriaDao;

    public AuditoriaService(AuditoriaDao auditoriaDao) {
        this.auditoriaDao = auditoriaDao;
    }

    /** Registra una accion del usuario conectado (o de un visitante si yo es null). */
    public void registrar(SesionUsuario yo, String accion, String detalle) {
        registrar(yo == null ? "visitante" : yo.getCorreo(), yo == null ? "VISITANTE" : yo.getRolCodigo(), accion, detalle);
    }

    public void registrar(String usuario, String rol, String accion, String detalle) {
        try {
            auditoriaDao.save(new Auditoria(usuario, rol, accion, detalle, ipActual()));
        } catch (RuntimeException e) {
            log.warn("No se pudo guardar la auditoria {}: {}", accion, e.getMessage());
        }
    }

    private static String ipActual() {
        RequestAttributes atributos = RequestContextHolder.getRequestAttributes();
        if (atributos instanceof ServletRequestAttributes servlet) {
            return servlet.getRequest().getRemoteAddr();
        }
        return null;
    }
}
