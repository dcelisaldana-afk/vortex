# VORTEX · Plan técnico (Fase 4 SDD)

**Revisión:** Puerta 2 · Elaborado por el equipo.

## Arquitectura
Cliente-servidor en un solo proyecto Spring Boot (patrón MVC):

```
Navegador ──HTTP──► SesionInterceptor ──► Controller ──► DAO (JpaRepository) ──► MySQL (XAMPP)
   ▲                 (sesión y rol)          │
   └──── HTML (Thymeleaf + Bootstrap) ◄──────┘          CorreoService ──SMTP──► Gmail
```

## Tecnologías
| Capa | Tecnología |
| --- | --- |
| Lenguaje | Java 21 |
| Framework | Spring Boot 4.1 (Spring Web MVC, Tomcat embebido) |
| Persistencia | Spring Data JPA (Hibernate) |
| Base de datos | MySQL / MariaDB de XAMPP, administrada con phpMyAdmin |
| Vistas | Thymeleaf, Bootstrap 5.3, Bootstrap Icons |
| Validación | Jakarta Bean Validation |
| API de correo | Spring Mail (JavaMailSender) + SMTP de Gmail |
| Construcción | Maven · IDE: Spring Tools for Eclipse · Git + GitHub |

## Decisiones de arquitectura (ADR)
- **ADR-01 Inicio de sesión propio.** Sesión HTTP + `HandlerInterceptor`, sin Spring Security, porque no se ha visto en el curso. Contraseña con SHA-256 y sal (`MessageDigest`, `SecureRandom`).
- **ADR-02 Permisos en un solo lugar.** La clase `Permisos` tiene la matriz rol → ruta. La usan el interceptor (bloquear) y el menú (mostrar), para que nunca se contradigan.
- **ADR-03 Correo tolerante a fallos.** Si Gmail no responde, la operación del usuario no se cae: el error se registra en la consola.
- **ADR-05 Carrito en sesión (Sprint 2).** El carrito no va a MySQL porque es temporal; la compra sí se guarda.
- **ADR-06 Compra transaccional (Sprint 2).** `CompraService` usa `@Transactional`: si un juego falla, no se guarda nada. El correo se envía después, para que un fallo de Gmail no anule la compra.
- **ADR-04 No se borran usuarios.** Se desactivan, para conservar el historial de compras de los sprints 2 y 3.

## Modelo de datos (Sprint 1)
| Entidad (tabla) | Relación |
| --- | --- |
| Rol (`roles`) | — |
| Usuario (`usuarios`) | `@ManyToOne` Rol · `@ManyToOne` Estudio (solo Publicador) |
| Estudio (`estudios`) | — |
| Categoria (`categorias`) | — |
| Juego (`juegos`) | `@ManyToOne` Estudio · `@ManyToMany` Categoria (tabla `juegos_categorias`) |
| Compra (`compras`) — Sprint 2 | `@ManyToOne` Usuario · `@OneToMany` DetalleCompra (cascade) |
| DetalleCompra (`detalles_compra`) — Sprint 2 | `@ManyToOne` Juego |
| Usuario → biblioteca — Sprint 2 | `@ManyToMany` Juego (tabla `usuarios_juegos`) |

Tipo de carga: valores por defecto (`@ManyToOne` EAGER, `@ManyToMany` LAZY con `open-in-view=true`).

## Páginas
| Entidad | Dashboard | Formulario | Listado |
| --- | --- | --- | --- |
| Juegos | `/juegos` | `/juegos/nuevo`, `/juegos/editar/{id}` | `/juegos/lista` |
| Categorías | `/categorias` | `/categorias/nuevo` | `/categorias/lista` |
| Estudios | `/estudios` | `/estudios/nuevo` | `/estudios/lista` |
| Usuarios | `/usuarios` | `/usuarios/nuevo` | `/usuarios/lista` |
| Compras (Sprint 2) | `/compras` | `/compras/nuevo` (pago) | `/compras/lista` (+ comprobante `/compras/{id}`) |

Además: `/login`, `/registro`, `/panel`, `/catalogo` (tienda pública), `/catalogo/juego/{id}`, `/carrito` y `/biblioteca`.
