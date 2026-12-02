package com.vortex.service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vortex.dao.CompraDao;
import com.vortex.dao.JuegoDao;
import com.vortex.dao.UsuarioDao;
import com.vortex.entity.Compra;
import com.vortex.entity.DetalleCompra;
import com.vortex.entity.Juego;
import com.vortex.entity.Usuario;

/**
 * Logica de la compra (HU-09). Todo pasa en UNA transaccion: si algo falla, no se guarda nada.
 * El pago es simulado: no se piden ni se guardan datos de tarjetas.
 */
@Service
public class CompraService {

    /** Medios de pago simulados que se ofrecen en el formulario. */
    public static final List<String> METODOS_PAGO = List.of(
            "Tarjeta de crédito", "Tarjeta débito", "PSE", "Nequi");

    private final CompraDao compraDao;
    private final JuegoDao juegoDao;
    private final UsuarioDao usuarioDao;
    private final SecureRandom random = new SecureRandom();

    public CompraService(CompraDao compraDao, JuegoDao juegoDao, UsuarioDao usuarioDao) {
        this.compraDao = compraDao;
        this.juegoDao = juegoDao;
        this.usuarioDao = usuarioDao;
    }

    /**
     * Confirma la compra de los juegos del carrito.
     * Reglas: carrito no vacio, medio de pago valido, juegos existentes y ninguno ya comprado.
     */
    @Transactional
    public Compra confirmar(Long usuarioId, Collection<Long> juegoIds, String metodoPago) {
        Usuario usuario = usuarioDao.findById(usuarioId)
                .orElseThrow(() -> new CompraException("Tu sesión no es válida. Vuelve a iniciar sesión."));
        if (!usuario.isActivo()) {
            throw new CompraException("Tu cuenta está desactivada.");
        }
        if (juegoIds == null || juegoIds.isEmpty()) {
            throw new CompraException("Tu carrito está vacío.");
        }
        if (metodoPago == null || !METODOS_PAGO.contains(metodoPago)) {
            throw new CompraException("Elige un medio de pago.");
        }
        Map<Long, Juego> encontrados = juegoDao.findAllById(juegoIds).stream()
                .collect(Collectors.toMap(Juego::getId, Function.identity()));
        if (encontrados.size() != juegoIds.size()) {
            throw new CompraException("Uno de los juegos de tu carrito ya no está disponible. Revisa el carrito.");
        }
        for (Juego juego : encontrados.values()) {
            if (!juego.isAprobado()) {
                throw new CompraException("«" + juego.getTitulo() + "» no está disponible en la tienda. Quítalo del carrito.");
            }
            if (usuarioDao.existsByIdAndBibliotecaId(usuarioId, juego.getId())) {
                throw new CompraException("Ya tienes «" + juego.getTitulo() + "» en tu biblioteca. Quítalo del carrito.");
            }
        }
        // Se respeta el orden del carrito
        List<Juego> juegos = juegoIds.stream().map(encontrados::get).toList();
        return registrar(usuario, juegos, metodoPago, LocalDateTime.now());
    }

    /** Guarda la compra con sus detalles y agrega los juegos a la biblioteca. */
    @Transactional
    public Compra registrar(Usuario usuario, List<Juego> juegos, String metodoPago, LocalDateTime fecha) {
        Compra compra = new Compra();
        compra.setUsuario(usuario);
        compra.setFecha(fecha);
        compra.setMetodoPago(metodoPago);
        compra.setReferencia(nuevaReferencia());
        int total = 0;
        for (Juego juego : juegos) {
            compra.getDetalles().add(new DetalleCompra(juego, juego.getPrecio()));
            total += juego.getPrecio();
            usuario.getBiblioteca().add(juego);
        }
        compra.setTotal(total);
        compraDao.save(compra);      // guarda tambien los detalles (cascade)
        usuarioDao.save(usuario);    // guarda las filas nuevas de usuarios_juegos
        return compra;
    }

    private String nuevaReferencia() {
        String referencia;
        do {
            byte[] bytes = new byte[4];
            random.nextBytes(bytes);
            referencia = "VX-" + HexFormat.of().withUpperCase().formatHex(bytes);
        } while (compraDao.existsByReferencia(referencia));
        return referencia;
    }
}
