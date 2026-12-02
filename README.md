# VORTEX 1.0 · Tienda de videojuegos digitales — Entrega final

Proyecto de **Programación en Java** (UTS) · Docente: Julián Barney Jaimes Rincón
Equipo: Juan Camilo Campo Velandia · Dylan Celis Aldana · Julián Santiago Lache

Aplicación **cliente-servidor** con Java 21, Spring Boot, Spring Data JPA, MySQL (XAMPP), Thymeleaf y Bootstrap 5.
API de correo: Spring Mail con Gmail.

## Qué incluye la entrega final (Sprint 3, nuevo)
- **Nueva página de inicio** con imágenes: carrusel de destacados, categorías con foto, novedades, más vendidos, mejor valorados y gratis; tarjetas con portada, estrellas y precio
- **Moderación de juegos** (HU-12): lo que sube un Publicador queda *pendiente* hasta que el Moderador lo aprueba; si lo rechaza, escribe el motivo
- **Reseñas** (HU-13): solo de juegos comprados, de 1 a 5 estrellas, con promedio en la ficha; el Moderador oculta las ofensivas
- **Reembolsos** (HU-14): el Cliente los pide hasta 14 días después de la compra; **solo Soporte** aprueba o rechaza y el Cliente recibe la respuesta por correo
- **Reporte de ventas** (HU-15): el Publicador ve las ventas de su estudio por rango de fechas (por juego y por día) y lo puede imprimir
- **Auditoría** (HU-16): registro de acciones filtrable por usuario, acción y fechas, solo para el Administrador
- **Rendimiento**: 300 juegos cargados, catálogo paginado y página que mide el tiempo de cada página (meta: menos de 300 ms)
- Cada módulo nuevo tiene **dashboard, formulario (o filtros) y listado** en el menú lateral

## Qué incluye el Sprint 2
- Carrito de compras: agregar, quitar y vaciar, con el total (HU-08)
- Compra con **pago simulado** (tarjeta de crédito, débito, PSE o Nequi), con comprobante y referencia `VX-XXXXXXXX` (HU-09)
- **Correo de confirmación** con el resumen de la compra (HU-10)
- **Mi biblioteca** con la fecha de compra, e **historial de compras** con búsqueda (HU-11)
- No se puede comprar dos veces el mismo juego
- Compras tiene **dashboard, formulario de pago y listado**. El Administrador y Soporte ven todas las ventas y los juegos más vendidos

## Qué incluye el Sprint 1
- Inicio y cierre de sesión con correo y contraseña, con las contraseñas cifradas (HU-01)
- Registro de clientes con correo de bienvenida (HU-02)
- Gestión de usuarios con los 5 roles, y activar o desactivar cuentas (HU-03)
- Menú lateral desplegable con solo las opciones del rol, y bloqueo 403 si se escribe una URL no permitida (HU-04)
- Registro de juegos; el Publicador solo gestiona los de su estudio (HU-05)
- Gestión de categorías y estudios (HU-06)
- Tienda pública con búsqueda, filtros y orden (HU-07)
- Por cada entidad (Juegos, Categorías, Estudios, Usuarios): **dashboard, formulario y listado**

La especificación SDD está en la carpeta [`docs/`](docs).

## Cómo ejecutarlo
1. **XAMPP:** abre el Control Panel y pulsa **Start** en **MySQL**.
2. **Spring Tools:** File → Import → Maven → *Existing Maven Projects* → elige la carpeta `vortex` (la que tiene `pom.xml`) → Finish.
   Espera a que Maven descargue las dependencias.
3. Clic derecho sobre el proyecto → **Run As → Spring Boot App**.
   La base `vortex` y sus tablas se crean solas. La primera vez se cargan los datos de prueba.
   Si ya tenías la base del Sprint 1 o 2, **no la borres**: se agregan las tablas nuevas (`resenas`, `reembolsos`, `auditoria`), se completan los 300 juegos con sus imágenes y se cargan los datos de ejemplo. El primer arranque tarda unos segundos más.
   Si prefieres empezar de cero: en phpMyAdmin elimina la base `vortex` y vuelve a ejecutar.
4. Abre **http://localhost:8080**.

Si tu MySQL tiene contraseña o usa otro puerto, cámbialo en `src/main/resources/application.properties`.

## Cuentas de prueba
Contraseña de todas: **`Vortex2026`**

| Correo | Rol | Qué ve en el menú |
| --- | --- | --- |
| admin@vortex.com | Administrador | Panel, Tienda, Catálogo, Ventas, Reseñas, Reembolsos (consulta), Moderación, Reporte de ventas, Juegos, Categorías, Estudios, Usuarios, Auditoría |
| cliente@vortex.com | Cliente (tiene una solicitud de reembolso pendiente) | Panel, Tienda, Catálogo, Carrito, Mi biblioteca, Mis compras, Mis reseñas, Reembolsos |
| publicador@vortex.com | Publicador (estudio Nébula Forge, 3 juegos pendientes y 1 rechazado) | Panel, Tienda, Catálogo, Reporte de ventas, Juegos (solo los de su estudio) |
| moderador@vortex.com | Moderador | Panel, Tienda, Catálogo, Reseñas, Moderación, Juegos (consulta) |
| soporte@vortex.com | Soporte | Panel, Tienda, Catálogo, Ventas (consulta), Reembolsos (atiende), Usuarios (listado) |
| ana@vortex.com, diego@vortex.com | Clientes del Sprint 2 con compras y reseñas | igual que Cliente |
| valentina@, santiago@, camila@, mateo@, laura@, andres@, sofia@, daniel@vortex.com | Clientes del Sprint 3 con compras de los últimos 60 días | igual que Cliente |

## Activar el envío real de correos (API de Gmail)
Mientras `vortex.correo.habilitado=false`, los correos (bienvenida, confirmación de compra, solicitud y respuesta de reembolso) **no se envían**: aparece en la consola de Spring Tools como `[CORREO SIMULADO]`.
Para enviarlo de verdad:
1. En la cuenta de Gmail del equipo activa la **verificación en 2 pasos**.
2. Entra a https://myaccount.google.com/apppasswords y crea una **contraseña de aplicación** (16 letras).
3. En `application.properties` llena:
   ```properties
   vortex.correo.habilitado=true
   spring.mail.username=correo.del.equipo@gmail.com
   spring.mail.password=xxxxxxxxxxxxxxxx
   ```
4. Reinicia la aplicación y registra una cuenta nueva con tu correo.

No subas a GitHub la contraseña de aplicación.

## Estructura
```
src/main/java/com/vortex/
├── VortexApplication.java     clase principal
├── DatosIniciales.java        datos de prueba de los Sprints 1 y 2 (solo la primera vez)
├── DatosSprint3.java          300 juegos, imágenes, clientes, reseñas, reembolsos y auditoría de ejemplo
├── entity/    Rol, Usuario, Estudio, Categoria, Juego, Compra, DetalleCompra, Resena, Reembolso, Auditoria
├── dao/       un JpaRepository por entidad
├── controller/ Auth, Panel, Catalogo, Juego, Categoria, Estudio, Usuario, Carrito, Compra, Biblioteca,
│               Resena, Moderacion, Reembolso, Reporte, Auditoria
├── service/   PasswordService (SHA-256 + sal), CorreoService (Spring Mail), CompraService, Carrito,
│              ReembolsoService, AuditoriaService, MetricasService
└── config/    Permisos (matriz rol → ruta y menú), SesionInterceptor (sesión, 403 y tiempos), WebConfig, ModeloGlobal
src/main/resources/
├── templates/  inicio y catálogo, ficha, carrito, compras, biblioteca, reseñas, moderación, reembolsos, reportes,
│               auditoría, juegos, categorías, estudios, usuarios, error
└── static/     css/vortex.css, js/vortex.js, img/juegos (portada y banner de los 16 juegos principales), img/juegos/generados (portada y banner
│               propios de cada uno de los 284 juegos generados), img/categorias (10 imágenes de categoría)
herramientas/   portadas_verticales.png y portadas_originales.png (imágenes de los 16 juegos), recortar_portadas.py,
                generar_unicas.py (dibuja una imagen distinta por juego generado) y generar_portadas.py
docs/           constitución, especificaciones y tareas de los 3 sprints, plan técnico e informe final
```
