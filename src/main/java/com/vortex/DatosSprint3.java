package com.vortex;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.vortex.dao.AuditoriaDao;
import com.vortex.dao.CategoriaDao;
import com.vortex.dao.CompraDao;
import com.vortex.dao.EstudioDao;
import com.vortex.dao.JuegoDao;
import com.vortex.dao.ReembolsoDao;
import com.vortex.dao.ResenaDao;
import com.vortex.dao.RolDao;
import com.vortex.dao.UsuarioDao;
import com.vortex.entity.Auditoria;
import com.vortex.entity.Categoria;
import com.vortex.entity.Compra;
import com.vortex.entity.Estudio;
import com.vortex.entity.Juego;
import com.vortex.entity.Reembolso;
import com.vortex.entity.Resena;
import com.vortex.entity.Rol;
import com.vortex.entity.Usuario;
import com.vortex.service.CompraService;
import com.vortex.service.PasswordService;
import com.vortex.service.ReembolsoService;

/**
 * Datos de prueba del Sprint 3 (entrega final). Se cargan una sola vez (si la tabla resenas esta vacia):
 *  1. Imagenes de portada y banner para los 16 juegos originales (static/img/juegos)
 *  2. Juegos generados hasta completar 300 (prueba de rendimiento REQ-17), cada uno con su propia portada y banner
 *     (static/img/juegos/generados/<titulo>.jpg). 3 quedan PENDIENTES y 1 RECHAZADO para probar la moderacion.
 *  3. 8 clientes nuevos con compras repartidas en los ultimos 60 dias (reporte de ventas)
 *  4. Reseñas de los juegos comprados (una oculta por el Moderador)
 *  5. Reembolsos: uno pendiente, uno aprobado y uno rechazado
 *  6. Registros de auditoria de ejemplo
 * Usa una semilla fija (Random(2026)): siempre genera los mismos datos.
 */
@Component
public class DatosSprint3 {

    private static final Logger log = LoggerFactory.getLogger(DatosSprint3.class);
    public static final int META_JUEGOS = 300;

    private final JuegoDao juegoDao;
    private final EstudioDao estudioDao;
    private final CategoriaDao categoriaDao;
    private final UsuarioDao usuarioDao;
    private final RolDao rolDao;
    private final CompraDao compraDao;
    private final ResenaDao resenaDao;
    private final ReembolsoDao reembolsoDao;
    private final AuditoriaDao auditoriaDao;
    private final CompraService compraService;
    private final ReembolsoService reembolsoService;
    private final PasswordService passwordService;

    private final Random azar = new Random(2026);

    public DatosSprint3(JuegoDao juegoDao, EstudioDao estudioDao, CategoriaDao categoriaDao, UsuarioDao usuarioDao,
                        RolDao rolDao, CompraDao compraDao, ResenaDao resenaDao, ReembolsoDao reembolsoDao,
                        AuditoriaDao auditoriaDao, CompraService compraService, ReembolsoService reembolsoService,
                        PasswordService passwordService) {
        this.juegoDao = juegoDao;
        this.estudioDao = estudioDao;
        this.categoriaDao = categoriaDao;
        this.usuarioDao = usuarioDao;
        this.rolDao = rolDao;
        this.compraDao = compraDao;
        this.resenaDao = resenaDao;
        this.reembolsoDao = reembolsoDao;
        this.auditoriaDao = auditoriaDao;
        this.compraService = compraService;
        this.reembolsoService = reembolsoService;
        this.passwordService = passwordService;
    }

    /** Lo llama DatosIniciales dentro de su transaccion. */
    public void cargar() {
        if (rolDao.count() == 0) {
            return;
        }
        imagenesOriginales();
        juegosHasta300();
        List<Usuario> clientes = clientesConCompras();
        resenas(clientes);
        reembolsos();
        auditoria();
        log.info(">>> Datos del Sprint 3 cargados: {} juegos, {} reseñas, {} reembolsos, {} compras",
                juegoDao.count(), resenaDao.count(), reembolsoDao.count(), compraDao.count());
    }

    // ------------------------------------------------------------------ 1. imagenes

    private static final String[][] ORIGINALES = {
            {"Ecos del Páramo", "ecos-del-paramo"}, {"Neón Runner 2099", "neon-runner-2099"},
            {"Reino de Ceniza", "reino-de-ceniza"}, {"Gol de Oro 26", "gol-de-oro-26"},
            {"Colonia Kepler", "colonia-kepler"}, {"La Casa del Fondo", "la-casa-del-fondo"},
            {"Bloques Cuánticos", "bloques-cuanticos"}, {"Tormenta de Acero", "tormenta-de-acero"},
            {"Rally Cordillera", "rally-cordillera"}, {"Crónicas de Lumen", "cronicas-de-lumen"},
            {"Granja Estelar", "granja-estelar"}, {"Silencio en la Estación", "silencio-en-la-estacion"},
            {"Duelo de Hechiceros", "duelo-de-hechiceros"}, {"Arena Basket Pro", "arena-basket-pro"},
            {"El Último Faro", "el-ultimo-faro"}, {"Imperio Muisca", "imperio-muisca"}};

    /** Juegos que salen en el carrusel de la portada. */
    private static final Set<String> DESTACADOS = Set.of("Ecos del Páramo", "Neón Runner 2099", "Reino de Ceniza",
            "Gol de Oro 26", "Crónicas de Lumen", "Silencio en la Estación");

    private void imagenesOriginales() {
        for (String[] o : ORIGINALES) {
            juegoDao.findByTitulo(o[0]).ifPresent(j -> {
                if (j.getImagenUrl() == null || j.getImagenUrl().isBlank()) {
                    j.setImagenUrl("/img/juegos/" + o[1] + ".jpg");
                }
                if (j.getBannerUrl() == null || j.getBannerUrl().isBlank()) {
                    j.setBannerUrl("/img/juegos/" + o[1] + "-ancha.jpg");
                }
                if (DESTACADOS.contains(o[0])) {
                    j.setDestacado(true);
                }
                if (j.getEstado() == null) {
                    j.setEstado(Juego.APROBADO);
                }
                juegoDao.save(j);
            });
        }
    }

    // ------------------------------------------------------------------ 2. juegos generados

    private static final String[] SUSTANTIVOS = {"Sombras", "Leyendas", "Ruinas", "Guardianes", "Fronteras", "Cazadores",
            "Pilotos", "Héroes", "Bestias", "Espíritus", "Viajeros", "Centinelas", "Mareas", "Relámpagos", "Engranajes",
            "Reliquias", "Forjadores", "Exploradores", "Tambores", "Cometas", "Brujas", "Titanes", "Nómadas", "Señales"};
    private static final String[] COMPLEMENTOS = {"del Volcán", "de Neón", "del Abismo", "de Cristal", "del Norte",
            "de la Selva", "del Desierto", "de Hierro", "de las Estrellas", "de los Andes", "de Medianoche", "del Caribe",
            "de Arena", "del Mañana", "de Obsidiana", "del Trueno", "de la Niebla", "sin Retorno", "en Órbita",
            "del Río Grande", "de Esmeralda", "del Último Sol"};

    private static final Map<String, String[]> DESCRIPCIONES = new LinkedHashMap<>();
    static {
        DESCRIPCIONES.put("accion", new String[]{
                "Combates frenéticos, jefes enormes y un sistema de combos que premia los reflejos.",
                "Acción en tercera persona: esquiva, contraataca y desbloquea armas en cada misión."});
        DESCRIPCIONES.put("aventura", new String[]{
                "Explora un mundo abierto lleno de secretos, resuelve misterios y conoce a sus habitantes.",
                "Una aventura narrativa sobre un viaje inesperado, con decisiones que cambian el final."});
        DESCRIPCIONES.put("rpg", new String[]{
                "Crea tu personaje, forma un grupo de héroes y enfrenta una historia de más de 40 horas.",
                "RPG con combate por turnos, árbol de habilidades y misiones secundarias memorables."});
        DESCRIPCIONES.put("estrategia", new String[]{
                "Construye, administra recursos y planea cada movimiento para dominar el mapa.",
                "Estrategia en tiempo real con facciones únicas y campaña cooperativa."});
        DESCRIPCIONES.put("deportes", new String[]{
                "Partidos rápidos, modo carrera y torneos en línea con equipos ficticios latinoamericanos.",
                "Simulación deportiva con física realista y controles fáciles de aprender."});
        DESCRIPCIONES.put("carreras", new String[]{
                "Pistas imposibles, autos personalizables y modo arcade para pantalla dividida.",
                "Carreras a toda velocidad por montañas, ciudades y desiertos, de día y de noche."});
        DESCRIPCIONES.put("terror", new String[]{
                "Terror psicológico: sobrevive con pocos recursos y descubre qué pasó en el lugar.",
                "Una experiencia de suspenso con sonido envolvente; se recomienda jugar con audífonos."});
        DESCRIPCIONES.put("indie", new String[]{
                "Un pequeño juego independiente con estilo artístico propio y mucho corazón.",
                "Hecho por un equipo de tres personas: mecánicas originales y banda sonora inolvidable."});
        DESCRIPCIONES.put("puzzle", new String[]{
                "Más de 100 acertijos que van de lo sencillo a lo imposible, sin límite de tiempo.",
                "Puzles de lógica y física con un modo de creación para compartir niveles."});
        DESCRIPCIONES.put("simulacion", new String[]{
                "Administra tu propio negocio, mejora tus instalaciones y atiende a cientos de clientes.",
                "Simulación relajante: cultiva, construye y decora a tu propio ritmo."});
    }

    private static final int[] PRECIOS = {0, 9900, 14900, 19900, 24900, 29900, 34900, 39900, 49900, 59900, 69900,
            79900, 89900, 99900, 119900, 139900, 159900, 189900};
    private static final int[] EDADES = {3, 7, 12, 16, 18};

    private void juegosHasta300() {
        long actuales = juegoDao.count();
        if (actuales >= META_JUEGOS) {
            return;
        }
        List<Estudio> estudios = new ArrayList<>(estudioDao.findAll());
        estudios.add(estudio("Colibrí Games", "Colombia", "https://colibrigames.example.com"));
        estudios.add(estudio("Jaguar Lab", "México", null));
        estudios.add(estudio("Pampa Pixel", "Argentina", "https://pampapixel.example.com"));
        estudios.add(estudio("Cóndor Azul Studio", "Ecuador", null));
        List<Categoria> categorias = categoriaDao.findAll();

        Set<String> usados = new HashSet<>();
        juegoDao.findAll().forEach(j -> usados.add(j.getTitulo().toLowerCase()));
        List<String> titulos = new ArrayList<>();
        for (String s : SUSTANTIVOS) {
            for (String c : COMPLEMENTOS) {
                titulos.add(s + " " + c);
            }
        }
        java.util.Collections.shuffle(titulos, azar);

        Estudio nebula = estudioDao.findByNombre("Nébula Forge").orElse(estudios.get(0));
        int faltan = (int) (META_JUEGOS - actuales);
        List<Juego> nuevos = new ArrayList<>();
        LocalDate hoy = LocalDate.now();
        int i = 0;
        for (String titulo : titulos) {
            if (nuevos.size() == faltan) {
                break;
            }
            if (!usados.add(titulo.toLowerCase())) {
                continue;
            }
            Categoria principal = categorias.get(azar.nextInt(categorias.size()));
            List<Categoria> cats = new ArrayList<>(List.of(principal));
            if (azar.nextInt(10) < 4) {
                Categoria otra = categorias.get(azar.nextInt(categorias.size()));
                if (!otra.getId().equals(principal.getId())) {
                    cats.add(otra);
                }
            }
            String slug = slug(principal.getNombre());
            azar.nextInt(4); // se conserva para que la semilla genere siempre los mismos juegos
            String[] textos = DESCRIPCIONES.getOrDefault(slug, DESCRIPCIONES.get("indie"));

            Juego j = new Juego();
            j.setTitulo(titulo);
            j.setEstudio(estudios.get(azar.nextInt(estudios.size())));
            j.setPrecio(azar.nextInt(100) < 8 ? 0 : PRECIOS[1 + azar.nextInt(PRECIOS.length - 1)]);
            j.setFechaLanzamiento(hoy.minusDays(5 + azar.nextInt(1100)));
            j.setEdadMinima("terror".equals(slug) ? (azar.nextBoolean() ? 16 : 18) : EDADES[azar.nextInt(4)]);
            j.setCategorias(cats);
            j.setDescripcion(textos[azar.nextInt(textos.length)] + "\n\n«" + titulo + "» es un juego ficticio generado para la "
                    + "prueba de carga de VORTEX (" + META_JUEGOS + " juegos).");
            j.setImagenUrl(imagenPropia(titulo, ""));
            j.setBannerUrl(imagenPropia(titulo, "-ancha"));
            j.setFechaPublicacion(LocalDateTime.now().minusDays(azar.nextInt(200)).minusMinutes(azar.nextInt(1440)));
            j.setEstado(Juego.APROBADO);
            // Los 4 ultimos son de Nébula Forge (el estudio del publicador de prueba) y esperan moderacion
            int restantes = faltan - nuevos.size();
            if (restantes <= 4) {
                j.setEstudio(nebula);
                j.setFechaPublicacion(LocalDateTime.now().minusHours(restantes * 5L));
                if (restantes == 4) {
                    j.setEstado(Juego.RECHAZADO);
                    j.setMotivoRechazo("La descripción no indica la clasificación de contenido. Agrega el detalle y vuelve a enviarlo.");
                } else {
                    j.setEstado(Juego.PENDIENTE);
                }
            }
            nuevos.add(j);
            i++;
        }
        juegoDao.saveAll(nuevos);
        log.info(">>> {} juegos generados para la prueba de carga ({} en total)", i, juegoDao.count());
    }

    /** Ruta de la imagen unica de un juego generado, o null si no existe el archivo. */
    static String imagenPropia(String titulo, String sufijo) {
        String ruta = "/img/juegos/generados/" + slug(titulo) + sufijo + ".jpg";
        return DatosSprint3.class.getResource("/static" + ruta) != null ? ruta : null;
    }

    /**
     * Se ejecuta en CADA arranque: si la base ya tenia los juegos generados con las imagenes genericas
     * de la version anterior (/img/genericas/...), les pone su imagen propia. Asi ningun juego repite imagen.
     */
    public void actualizarImagenes() {
        List<Juego> cambiar = new ArrayList<>();
        for (Juego j : juegoDao.findAll()) {
            String url = j.getImagenUrl();
            if (url == null || url.isBlank() || url.startsWith("/img/genericas/")) {
                String propia = imagenPropia(j.getTitulo(), "");
                if (propia != null) {
                    j.setImagenUrl(propia);
                    j.setBannerUrl(imagenPropia(j.getTitulo(), "-ancha"));
                    cambiar.add(j);
                } else if (url != null && url.startsWith("/img/genericas/")) {
                    j.setImagenUrl(null);   // la imagen generica ya no existe: se dibuja la portada con el titulo
                    j.setBannerUrl(null);
                    cambiar.add(j);
                }
            }
        }
        if (!cambiar.isEmpty()) {
            juegoDao.saveAll(cambiar);
            log.info(">>> Imagenes propias asignadas a {} juegos", cambiar.size());
        }
    }

    private Estudio estudio(String nombre, String pais, String web) {
        return estudioDao.findByNombre(nombre).orElseGet(() -> estudioDao.save(new Estudio(nombre, pais, web)));
    }

    static String slug(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase().replaceAll("[^a-z0-9]+", "-");
    }

    // ------------------------------------------------------------------ 3. clientes y compras

    private static final String[][] CLIENTES = {
            {"Valentina Rojas", "valentina@vortex.com"}, {"Santiago Pérez", "santiago@vortex.com"},
            {"Camila Herrera", "camila@vortex.com"}, {"Mateo Gómez", "mateo@vortex.com"},
            {"Laura Martínez", "laura@vortex.com"}, {"Andrés Castro", "andres@vortex.com"},
            {"Sofía Ramírez", "sofia@vortex.com"}, {"Daniel Vargas", "daniel@vortex.com"}};
    private static final String[] MEDIOS = {"Tarjeta de crédito", "Tarjeta débito", "PSE", "Nequi"};

    private List<Usuario> clientesConCompras() {
        Rol rolCliente = rolDao.findByCodigo(Rol.CLIENTE).orElseThrow();
        List<Juego> aprobados = juegoDao.findByEstado(Juego.APROBADO, org.springframework.data.domain.Sort.by("id"));
        // Los juegos "famosos" (los 16 originales) se venden mas
        List<Juego> populares = aprobados.stream().filter(j -> j.getImagenUrl() != null && j.getImagenUrl().startsWith("/img/juegos/")).toList();
        List<Usuario> clientes = new ArrayList<>();
        for (String[] c : CLIENTES) {
            if (usuarioDao.existsByCorreoIgnoreCase(c[1])) {
                continue;
            }
            Usuario u = new Usuario();
            u.setNombre(c[0]);
            u.setCorreo(c[1]);
            String sal = passwordService.nuevaSal();
            u.setSal(sal);
            u.setPasswordHash(passwordService.hash(DatosIniciales.CLAVE_PRUEBA, sal));
            u.setRol(rolCliente);
            u.setFechaRegistro(LocalDateTime.now().minusDays(70 + azar.nextInt(60)));
            usuarioDao.save(u);
            clientes.add(u);

            int compras = 2 + azar.nextInt(4);
            for (int k = 0; k < compras; k++) {
                List<Juego> carrito = new ArrayList<>();
                int cantidad = 1 + azar.nextInt(3);
                for (int n = 0; n < cantidad; n++) {
                    List<Juego> fuente = (azar.nextInt(10) < 6 && !populares.isEmpty()) ? populares : aprobados;
                    Juego j = fuente.get(azar.nextInt(fuente.size()));
                    boolean yaLoTiene = u.getBiblioteca().stream().anyMatch(b -> b.getId().equals(j.getId()))
                            || carrito.stream().anyMatch(b -> b.getId().equals(j.getId()));
                    if (!yaLoTiene) {
                        carrito.add(j);
                    }
                }
                if (!carrito.isEmpty()) {
                    LocalDateTime fecha = LocalDateTime.now().minusDays(azar.nextInt(60))
                            .withHour(8 + azar.nextInt(14)).withMinute(azar.nextInt(60));
                    if (fecha.isAfter(LocalDateTime.now())) {
                        fecha = LocalDateTime.now().minusMinutes(30);
                    }
                    compraService.registrar(u, carrito, MEDIOS[azar.nextInt(MEDIOS.length)], fecha);
                }
            }
        }
        // Tambien reseñan los clientes del Sprint 2
        for (String correo : List.of("ana@vortex.com", "diego@vortex.com", "cliente@vortex.com")) {
            usuarioDao.findByCorreoIgnoreCase(correo).ifPresent(clientes::add);
        }
        return clientes;
    }

    // ------------------------------------------------------------------ 4. reseñas

    private static final String[][] COMENTARIOS = {
            {}, // 0 no se usa
            {"No me gustó: se cierra solo cada rato y el control responde tarde.",
             "Muy corto para lo que cuesta. Esperaba mucho más contenido."},
            {"Tiene buenas ideas pero le falta pulir. Esperaré las actualizaciones.",
             "La historia es floja y las misiones se repiten bastante."},
            {"Está bien para pasar el rato; nada que no haya visto antes.",
             "Entretenido, aunque el precio me parece un poco alto."},
            {"Muy bueno. La música y el arte son lo mejor; algunos niveles son difíciles.",
             "Lo jugué con mis amigos y nos encantó. Recomendado.",
             "Gran juego, solo le falta un modo en línea más estable."},
            {"¡Obra maestra! No pude dejar de jugarlo en todo el fin de semana.",
             "De lo mejor que he jugado este año. El final me dejó sin palabras.",
             "Precio justo, mucho contenido y cero errores. 100 % recomendado."}};

    private void resenas(List<Usuario> clientes) {
        for (Usuario u : clientes) {
            for (Juego j : u.getBiblioteca()) {
                // cliente@vortex.com deja sin reseñar "Ecos del Páramo" para probar el formulario en la demo
                if (u.getCorreo().equals("cliente@vortex.com") && j.getTitulo().equals("Ecos del Páramo")) {
                    continue;
                }
                if (azar.nextInt(10) >= 7 || resenaDao.findByUsuarioIdAndJuegoId(u.getId(), j.getId()).isPresent()) {
                    continue;
                }
                int r = azar.nextInt(100);
                int estrellas = r < 40 ? 5 : r < 72 ? 4 : r < 87 ? 3 : r < 95 ? 2 : 1;
                String[] opciones = COMENTARIOS[estrellas];
                Resena resena = new Resena();
                resena.setUsuario(u);
                resena.setJuego(j);
                resena.setCalificacion(estrellas);
                resena.setComentario(opciones[azar.nextInt(opciones.length)]);
                resena.setFecha(LocalDateTime.now().minusDays(azar.nextInt(30)).minusMinutes(azar.nextInt(600)));
                resenaDao.save(resena);
            }
        }
        // Una reseña ofensiva que el Moderador ya oculto (HU-13)
        usuarioDao.findByCorreoIgnoreCase("diego@vortex.com").ifPresent(diego -> diego.getBiblioteca().stream().findFirst()
                .ifPresent(j -> {
                    Resena r = resenaDao.findByUsuarioIdAndJuegoId(diego.getId(), j.getId()).orElse(new Resena());
                    r.setUsuario(diego);
                    r.setJuego(j);
                    r.setCalificacion(1);
                    r.setComentario("Este juego es una basura y quienes lo hicieron son unos inútiles. ¡No lo compren!");
                    r.setFecha(LocalDateTime.now().minusDays(1));
                    r.setVisible(false);
                    r.setMotivoOculta("Lenguaje ofensivo contra el estudio (norma de convivencia 2).");
                    resenaDao.save(r);
                }));
    }

    // ------------------------------------------------------------------ 5. reembolsos

    private void reembolsos() {
        Usuario soporte = usuarioDao.findByCorreoIgnoreCase("soporte@vortex.com").orElse(null);
        // Pendiente: la compra del Sprint 2 de cliente@vortex.com (4 dias, dentro del plazo)
        usuarioDao.findByCorreoIgnoreCase("cliente@vortex.com").ifPresent(c ->
                compraDao.findByUsuarioId(c.getId(), org.springframework.data.domain.Sort.by("fecha").descending()).stream()
                        .filter(compra -> reembolsoService.motivoNoReembolsable(compra) == null).findFirst()
                        .ifPresent(compra -> reembolsoService.solicitar(c.getId(), compra.getId(), Reembolso.MOTIVOS.get(0),
                                "El juego se cierra al cargar la partida guardada en mi computador.")));
        if (soporte == null) {
            return;
        }
        // Aprobado y rechazado: compras recientes de dos clientes generados
        List<String> correos = List.of("valentina@vortex.com", "mateo@vortex.com");
        for (int k = 0; k < correos.size(); k++) {
            final boolean aprobar = k == 0;
            usuarioDao.findByCorreoIgnoreCase(correos.get(k)).ifPresent(u -> {
                Compra compra = compraDao.findByUsuarioId(u.getId(), org.springframework.data.domain.Sort.by("fecha").descending())
                        .stream().filter(c -> reembolsoService.motivoNoReembolsable(c) == null).findFirst().orElse(null);
                if (compra == null) {
                    return;
                }
                Reembolso r = reembolsoService.solicitar(u.getId(), compra.getId(),
                        aprobar ? Reembolso.MOTIVOS.get(1) : Reembolso.MOTIVOS.get(2),
                        aprobar ? "Lo compré por error, quería la edición de otro juego." : "No me gustó tanto como esperaba.");
                reembolsoService.resolver(r.getId(), soporte.getId(), aprobar, aprobar
                        ? "Aprobado. El dinero se verá reflejado en tu medio de pago en 5 días hábiles."
                        : "Rechazado: el juego funciona correctamente y la política no cubre cambios de opinión después de 2 horas de juego.");
            });
        }
    }

    // ------------------------------------------------------------------ 6. auditoria

    private void auditoria() {
        LocalDateTime ahora = LocalDateTime.now();
        Object[][] ejemplos = {
                {3, "admin@vortex.com", Rol.ADMINISTRADOR, "LOGIN", "Inicio de sesión"},
                {3, "admin@vortex.com", Rol.ADMINISTRADOR, "CATEGORIA_EDITADA", "Simulación"},
                {2, "publicador@vortex.com", Rol.PUBLICADOR, "LOGIN", "Inicio de sesión"},
                {2, "publicador@vortex.com", Rol.PUBLICADOR, "JUEGO_CREADO", "Juego nuevo enviado a revisión"},
                {2, "cliente@vortex.com", Rol.CLIENTE, "ACCESO_DENEGADO", "GET /usuarios"},
                {1, "moderador@vortex.com", Rol.MODERADOR, "LOGIN", "Inicio de sesión"},
                {1, "moderador@vortex.com", Rol.MODERADOR, "RESENA_OCULTADA", "Lenguaje ofensivo contra el estudio"},
                {1, "desconocido@correo.com", "VISITANTE", "LOGIN_FALLIDO", "Correo o contraseña incorrectos"},
                {1, "soporte@vortex.com", Rol.SOPORTE, "LOGIN", "Inicio de sesión"},
                {1, "soporte@vortex.com", Rol.SOPORTE, "REEMBOLSO_APROBADO", "Compra de valentina@vortex.com"},
                {1, "soporte@vortex.com", Rol.SOPORTE, "REEMBOLSO_RECHAZADO", "Compra de mateo@vortex.com"}};
        int minuto = 0;
        for (Object[] e : ejemplos) {
            auditoriaDao.save(new Auditoria(ahora.minusDays((Integer) e[0]).withHour(9).plusMinutes(minuto += 17),
                    (String) e[1], (String) e[2], (String) e[3], (String) e[4], "127.0.0.1"));
        }
        auditoriaDao.save(new Auditoria(ahora, "sistema", "SISTEMA", "DATOS_INICIALES",
                "Carga de datos del Sprint 3: " + juegoDao.count() + " juegos", "127.0.0.1"));
    }

    /** Solo para pruebas: cuantas veces aparece cada estado. */
    Map<String, Long> resumenEstados() {
        Map<String, Long> m = new HashMap<>();
        for (String e : List.of(Juego.APROBADO, Juego.PENDIENTE, Juego.RECHAZADO)) {
            m.put(e, juegoDao.countByEstado(e));
        }
        return m;
    }
}
