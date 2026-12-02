package com.vortex.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

/**
 * Medicion del criterio de rendimiento REQ-17: "cada pagina carga en menos de 300 ms".
 * SesionInterceptor mide cuanto tarda el servidor en responder cada pagina (controlador + vista)
 * y aqui se acumula por ruta. Se ve en Auditoria -> Rendimiento. Se reinicia al apagar la aplicacion.
 */
@Service
public class MetricasService {

    public static final long LIMITE_MS = 300;

    /** Acumulado de una ruta. synchronized porque varias peticiones llegan al mismo tiempo. */
    public static class Ruta {
        private final String ruta;
        private long solicitudes;
        private double totalMs;
        private double maximoMs;
        private long rapidas;

        Ruta(String ruta) { this.ruta = ruta; }

        synchronized void sumar(double ms) {
            solicitudes++;
            totalMs += ms;
            maximoMs = Math.max(maximoMs, ms);
            if (ms < LIMITE_MS) {
                rapidas++;
            }
        }

        public String getRuta() { return ruta; }
        public synchronized long getSolicitudes() { return solicitudes; }
        public synchronized long getPromedioMs() { return solicitudes == 0 ? 0 : Math.round(totalMs / solicitudes); }
        public synchronized long getMaximoMs() { return Math.round(maximoMs); }
        public synchronized long getPorcentajeRapidas() { return solicitudes == 0 ? 100 : Math.round(rapidas * 100.0 / solicitudes); }
        public boolean isCumple() { return getPromedioMs() < LIMITE_MS; }
    }

    private final Map<String, Ruta> rutas = new ConcurrentHashMap<>();

    public void registrar(String ruta, double ms) {
        rutas.computeIfAbsent(ruta, Ruta::new).sumar(ms);
    }

    public List<Ruta> rutas() {
        List<Ruta> lista = new ArrayList<>(rutas.values());
        lista.sort(Comparator.comparing(Ruta::getRuta));
        return lista;
    }

    public long totalSolicitudes() {
        return rutas.values().stream().mapToLong(Ruta::getSolicitudes).sum();
    }

    /** Porcentaje de TODAS las solicitudes que respondieron en menos de 300 ms. */
    public long porcentajeGlobal() {
        long total = 0;
        long rapidas = 0;
        for (Ruta r : rutas.values()) {
            synchronized (r) {
                total += r.solicitudes;
                rapidas += r.rapidas;
            }
        }
        return total == 0 ? 100 : Math.round(rapidas * 100.0 / total);
    }

    public void reiniciar() {
        rutas.clear();
    }
}
