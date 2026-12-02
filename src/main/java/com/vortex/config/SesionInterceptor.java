package com.vortex.config;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import com.vortex.service.AuditoriaService;
import com.vortex.service.MetricasService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Se ejecuta antes de cada controlador:
 *  1. Si la pagina es publica, deja pasar.
 *  2. Si no hay sesion, manda al login (y recuerda a donde iba).
 *  3. Si el rol no tiene permiso, responde 403 y lo deja en la auditoria (Sprint 3).
 * Sprint 3: mide cuanto tarda cada pagina (REQ-17, menos de 300 ms) y lo acumula en MetricasService.
 */
public class SesionInterceptor implements HandlerInterceptor {

    private static final String INICIO = "vortex.inicio";

    private final MetricasService metricas;
    private final AuditoriaService auditoria;

    public SesionInterceptor(MetricasService metricas, AuditoriaService auditoria) {
        this.metricas = metricas;
        this.auditoria = auditoria;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        request.setAttribute(INICIO, System.nanoTime());
        String ruta = ruta(request);
        if (Permisos.esPublica(ruta)) {
            return true;
        }
        HttpSession sesion = request.getSession(false);
        SesionUsuario usuario = (sesion == null) ? null : (SesionUsuario) sesion.getAttribute(SesionUsuario.ATRIBUTO);
        if (usuario == null) {
            String volver = "GET".equals(request.getMethod()) ? "?volver=" + URLEncoder.encode(ruta, StandardCharsets.UTF_8) : "";
            response.sendRedirect(request.getContextPath() + "/login" + volver);
            return false;
        }
        if (!Permisos.permite(usuario.getRolCodigo(), ruta)) {
            auditoria.registrar(usuario, "ACCESO_DENEGADO", request.getMethod() + " " + ruta);
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        Object inicio = request.getAttribute(INICIO);
        if (inicio instanceof Long nano && "GET".equals(request.getMethod()) && response.getStatus() == 200) {
            double ms = (System.nanoTime() - nano) / 1_000_000.0;
            metricas.registrar(normalizar(ruta(request)), ms);
        }
    }

    private static String ruta(HttpServletRequest request) {
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        return ruta.isEmpty() ? "/" : ruta;
    }

    /** /catalogo/juego/15 y /catalogo/juego/16 cuentan como la misma pagina: /catalogo/juego/{id}. */
    static String normalizar(String ruta) {
        return ruta.replaceAll("/\\d+(?=/|$)", "/{id}");
    }
}
