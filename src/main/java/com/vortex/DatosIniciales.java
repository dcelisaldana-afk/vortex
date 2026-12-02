package com.vortex;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.vortex.dao.CategoriaDao;
import com.vortex.dao.CompraDao;
import com.vortex.dao.EstudioDao;
import com.vortex.dao.JuegoDao;
import com.vortex.dao.ResenaDao;
import com.vortex.dao.RolDao;
import com.vortex.dao.UsuarioDao;
import com.vortex.entity.Categoria;
import com.vortex.entity.Estudio;
import com.vortex.entity.Juego;
import com.vortex.entity.Rol;
import com.vortex.entity.Usuario;
import com.vortex.service.CompraService;
import com.vortex.service.PasswordService;

/**
 * Datos de prueba (ficticios), en dos partes:
 *  - Sprint 1: roles, usuarios, categorias, estudios y juegos (si la tabla roles esta vacia)
 *  - Sprint 2: dos clientes mas y compras de ejemplo (si la tabla compras esta vacia)
 *  - Sprint 3: imagenes, 300 juegos, reseñas, reembolsos y auditoria (si la tabla resenas esta vacia) -> DatosSprint3
 * Asi, una base creada con el Sprint 1 recibe los datos del Sprint 2 sin borrar nada.
 *
 * Usuarios de prueba (contraseña de todos: Vortex2026):
 *   admin@vortex.com        Administrador
 *   cliente@vortex.com      Cliente
 *   publicador@vortex.com   Publicador (estudio Nébula Forge)
 *   moderador@vortex.com    Moderador
 *   soporte@vortex.com      Soporte
 *   ana@vortex.com          Cliente con compras (Sprint 2)
 *   diego@vortex.com        Cliente con compras (Sprint 2)
 *   valentina@, santiago@, camila@, mateo@, laura@, andres@, sofia@, daniel@vortex.com   Clientes (Sprint 3)
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);
    public static final String CLAVE_PRUEBA = "Vortex2026";

    private final RolDao rolDao;
    private final UsuarioDao usuarioDao;
    private final EstudioDao estudioDao;
    private final CategoriaDao categoriaDao;
    private final JuegoDao juegoDao;
    private final PasswordService passwordService;
    private final CompraDao compraDao;
    private final CompraService compraService;
    private final ResenaDao resenaDao;
    private final DatosSprint3 datosSprint3;

    public DatosIniciales(RolDao rolDao, UsuarioDao usuarioDao, EstudioDao estudioDao, CategoriaDao categoriaDao,
                          JuegoDao juegoDao, PasswordService passwordService, CompraDao compraDao,
                          CompraService compraService, ResenaDao resenaDao, DatosSprint3 datosSprint3) {
        this.resenaDao = resenaDao;
        this.datosSprint3 = datosSprint3;
        this.rolDao = rolDao;
        this.usuarioDao = usuarioDao;
        this.estudioDao = estudioDao;
        this.categoriaDao = categoriaDao;
        this.juegoDao = juegoDao;
        this.passwordService = passwordService;
        this.compraDao = compraDao;
        this.compraService = compraService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (rolDao.count() == 0) {
            cargarSprint1();
        }
        if (compraDao.count() == 0) {
            cargarSprint2();
        }
        if (resenaDao.count() == 0) {
            datosSprint3.cargar();
        }
        datosSprint3.actualizarImagenes();
    }

    private void cargarSprint1() {

        // ---------- 5 roles ----------
        Rol admin = rolDao.save(new Rol(Rol.ADMINISTRADOR, "Administrador", "Gestiona usuarios, roles, categorías y estudios"));
        Rol cliente = rolDao.save(new Rol(Rol.CLIENTE, "Cliente", "Busca, compra y juega"));
        Rol publicador = rolDao.save(new Rol(Rol.PUBLICADOR, "Publicador", "Publica los juegos de su estudio"));
        Rol moderador = rolDao.save(new Rol(Rol.MODERADOR, "Moderador", "Revisa juegos y reseñas"));
        Rol soporte = rolDao.save(new Rol(Rol.SOPORTE, "Soporte", "Atiende a los clientes y los reembolsos"));

        // ---------- Categorias ----------
        Categoria accion = categoriaDao.save(new Categoria("Acción", "Combate y reflejos rápidos"));
        Categoria aventura = categoriaDao.save(new Categoria("Aventura", "Exploración e historia"));
        Categoria rpg = categoriaDao.save(new Categoria("RPG", "Personajes que suben de nivel y toman decisiones"));
        Categoria estrategia = categoriaDao.save(new Categoria("Estrategia", "Planear, construir y administrar recursos"));
        Categoria deportes = categoriaDao.save(new Categoria("Deportes", "Fútbol, baloncesto y otros deportes"));
        Categoria carreras = categoriaDao.save(new Categoria("Carreras", "Velocidad y conducción"));
        Categoria terror = categoriaDao.save(new Categoria("Terror", "Suspenso y supervivencia"));
        Categoria indie = categoriaDao.save(new Categoria("Indie", "Juegos de estudios independientes"));
        Categoria puzzle = categoriaDao.save(new Categoria("Puzzle", "Acertijos y lógica"));
        categoriaDao.save(new Categoria("Simulación", "Simuladores de vida, granjas y vehículos"));

        // ---------- Estudios (ficticios) ----------
        Estudio nebula = estudioDao.save(new Estudio("Nébula Forge", "Colombia", "https://nebulaforge.example.com"));
        Estudio pixel = estudioDao.save(new Estudio("Pixel Cóndor", "Colombia", null));
        Estudio aurora = estudioDao.save(new Estudio("Aurora Bits", "Argentina", "https://aurorabits.example.com"));
        Estudio volcan = estudioDao.save(new Estudio("Volcán Studios", "México", null));
        Estudio fiordo = estudioDao.save(new Estudio("Fiordo Interactive", "Chile", null));
        Estudio andes = estudioDao.save(new Estudio("Andes Arcade", "Perú", "https://andesarcade.example.com"));

        // ---------- Usuarios de prueba ----------
        crearUsuario("Laura Administradora", "admin@vortex.com", admin, null);
        crearUsuario("Carlos Cliente", "cliente@vortex.com", cliente, null);
        crearUsuario("Paula Publicadora", "publicador@vortex.com", publicador, nebula);
        crearUsuario("Mario Moderador", "moderador@vortex.com", moderador, null);
        crearUsuario("Sofía Soporte", "soporte@vortex.com", soporte, null);

        // ---------- Juegos (ficticios) ----------
        juego("Ecos del Páramo", nebula, 89900, "2026-03-14", 12, true, List.of(aventura, indie),
                "Explora un páramo andino lleno de niebla y ruinas antiguas. Resuelve los secretos de los frailejones guardianes y recupera la memoria de tu pueblo.");
        juego("Neón Runner 2099", nebula, 59900, "2025-11-02", 12, true, List.of(accion, carreras),
                "Carreras a toda velocidad por una ciudad futurista. Salta entre azoteas, esquiva drones y compite en línea por el mejor tiempo.");
        juego("Reino de Ceniza", aurora, 159900, "2026-06-20", 16, true, List.of(rpg, aventura),
                "RPG de mundo abierto: forja alianzas, elige tu clase entre seis linajes y decide el destino de un reino consumido por un volcán.");
        juego("Gol de Oro 26", volcan, 199900, "2026-08-30", 3, false, List.of(deportes),
                "Fútbol con 40 ligas, modo carrera y torneos en línea. Arma tu equipo desde las inferiores y llévalo a la final continental.");
        juego("Colonia Kepler", fiordo, 74900, "2025-09-18", 7, false, List.of(estrategia, indie),
                "Construye la primera colonia humana en un planeta helado. Administra oxígeno, energía y la moral de 200 colonos.");
        juego("La Casa del Fondo", pixel, 39900, "2025-10-31", 18, false, List.of(terror, aventura),
                "Una casa abandonada al final de la calle. Una linterna con poca batería. Terror psicológico en primera persona.");
        juego("Bloques Cuánticos", andes, 0, "2024-05-10", 3, false, List.of(puzzle, indie),
                "Más de 300 acertijos donde cada bloque existe en dos lugares a la vez. Gratis para siempre.");
        juego("Tormenta de Acero", volcan, 129900, "2026-02-07", 16, false, List.of(accion),
                "Acción táctica por escuadrones. Controla cuatro soldados con habilidades únicas en 25 misiones de campaña.");
        juego("Rally Cordillera", andes, 99900, "2025-07-22", 3, false, List.of(carreras, deportes),
                "Rally por carreteras de montaña con clima dinámico, daños realistas y más de 60 carros licenciados ficticios.");
        juego("Crónicas de Lumen", aurora, 119900, "2025-12-12", 12, false, List.of(rpg),
                "RPG por turnos con estética de acuarela. Una historia de 40 horas sobre una ciudad donde la luz se puede robar.");
        juego("Granja Estelar", pixel, 45900, "2026-04-04", 3, false, List.of(indie, estrategia),
                "Cultiva plantas alienígenas, cría criaturas espaciales y vende tus cosechas en el mercado galáctico.");
        juego("Silencio en la Estación", fiordo, 54900, "2026-01-15", 16, false, List.of(terror, puzzle),
                "Estás solo en una estación de investigación en la Antártida. Las cámaras muestran algo que tú no ves.");
        juego("Duelo de Hechiceros", nebula, 0, "2025-06-01", 7, false, List.of(estrategia, accion),
                "Juego de cartas en línea: arma tu mazo de hechizos y enfréntate a jugadores de todo el mundo. Gratis.");
        juego("Arena Basket Pro", volcan, 89900, "2025-10-10", 3, false, List.of(deportes),
                "Baloncesto arcade de tres contra tres, con clavadas imposibles y torneos callejeros.");
        juego("El Último Faro", andes, 29900, "2024-11-20", 7, false, List.of(aventura, puzzle, indie),
                "Mantén encendido el último faro de la costa mientras descubres por qué los barcos dejaron de llegar.");
        juego("Imperio Muisca", pixel, 109900, "2026-07-20", 12, false, List.of(estrategia),
                "Estrategia histórica: gobierna una confederación, comercia sal y oro y defiende tu territorio.");

        log.info(">>> Datos de prueba cargados: 5 roles, 5 usuarios (clave {}), {} juegos", CLAVE_PRUEBA, juegoDao.count());
    }

    /** Sprint 2: clientes con compras de ejemplo, en los ultimos dias (para el dashboard de ventas). */
    private void cargarSprint2() {
        Rol cliente = rolDao.findByCodigo(Rol.CLIENTE).orElse(null);
        if (cliente == null) {
            return;
        }
        if (!usuarioDao.existsByCorreoIgnoreCase("ana@vortex.com")) {
            crearUsuario("Ana Compradora", "ana@vortex.com", cliente, null);
        }
        if (!usuarioDao.existsByCorreoIgnoreCase("diego@vortex.com")) {
            crearUsuario("Diego Gamer", "diego@vortex.com", cliente, null);
        }
        LocalDateTime ahora = LocalDateTime.now();
        compraDeEjemplo("cliente@vortex.com", "Tarjeta de crédito", ahora.minusDays(4).withHour(19),
                "Ecos del Páramo", "Bloques Cuánticos");
        compraDeEjemplo("ana@vortex.com", "PSE", ahora.minusDays(3).withHour(10),
                "Reino de Ceniza", "Crónicas de Lumen");
        compraDeEjemplo("ana@vortex.com", "Nequi", ahora.minusDays(1).withHour(21),
                "Ecos del Páramo");
        compraDeEjemplo("diego@vortex.com", "Tarjeta débito", ahora.minusDays(2).withHour(16),
                "Gol de Oro 26", "Arena Basket Pro", "Rally Cordillera");
        compraDeEjemplo("diego@vortex.com", "Nequi", ahora.minusHours(3),
                "Neón Runner 2099");
        log.info(">>> Datos de prueba del Sprint 2 cargados: {} compras", compraDao.count());
    }

    private void compraDeEjemplo(String correo, String metodo, LocalDateTime fecha, String... titulos) {
        Usuario usuario = usuarioDao.findByCorreoIgnoreCase(correo).orElse(null);
        if (usuario == null) {
            return;
        }
        List<Juego> juegos = new ArrayList<>();
        for (String titulo : titulos) {
            juegoDao.findByTitulo(titulo)
                    .filter(j -> usuario.getBiblioteca().stream().noneMatch(b -> Objects.equals(b.getId(), j.getId())))
                    .ifPresent(juegos::add);
        }
        if (!juegos.isEmpty()) {
            compraService.registrar(usuario, juegos, metodo, fecha);
        }
    }

    private void crearUsuario(String nombre, String correo, Rol rol, Estudio estudio) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setCorreo(correo);
        String sal = passwordService.nuevaSal();
        u.setSal(sal);
        u.setPasswordHash(passwordService.hash(CLAVE_PRUEBA, sal));
        u.setRol(rol);
        u.setEstudio(estudio);
        u.setFechaRegistro(LocalDateTime.now());
        usuarioDao.save(u);
    }

    private void juego(String titulo, Estudio estudio, int precio, String lanzamiento, int edad, boolean destacado,
                       List<Categoria> categorias, String descripcion) {
        Juego j = new Juego();
        j.setTitulo(titulo);
        j.setEstudio(estudio);
        j.setPrecio(precio);
        j.setFechaLanzamiento(LocalDate.parse(lanzamiento));
        j.setEdadMinima(edad);
        j.setDestacado(destacado);
        j.setCategorias(new ArrayList<>(categorias));
        j.setDescripcion(descripcion);
        j.setFechaPublicacion(LocalDateTime.now());
        j.setEstado(Juego.APROBADO);   // los juegos del Administrador salen aprobados
        juegoDao.save(j);
    }
}
