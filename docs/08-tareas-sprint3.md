# VORTEX · Tareas del Sprint 3 (entrega final)

Tablero Kanban: **Por hacer → En curso → Revisión (Puerta 2) → Hecho**. Cada tarea cita el requisito que cumple.

| # | Tarea | Requisito | Responsable | Estado |
| --- | --- | --- | --- | --- |
| T-41 | Entidades `Resena`, `Reembolso`, `Auditoria`; estado y banner en `Juego` | Modelo | Juan Camilo | Hecho |
| T-42 | DAOs: `ResenaDao`, `ReembolsoDao`, `AuditoriaDao` y consultas de reportes en `CompraDao` | REQ-38, REQ-40 | Dylan | Hecho |
| T-43 | Estado PENDIENTE/APROBADO/RECHAZADO al guardar juegos; la tienda solo muestra aprobados | REQ-29, REQ-31 | Julián S. | Hecho |
| T-44 | `ModeracionController` + plantillas dashboard y cola de revisión | REQ-30 | Julián S. | Hecho |
| T-45 | `ResenaController` (dashboard, formulario, listado, ocultar/mostrar) | REQ-32 a REQ-34 | Juan Camilo | Hecho |
| T-46 | Reseñas y promedio en la ficha del juego; botón «Reseñar» en la biblioteca | REQ-32 | Juan Camilo | Hecho |
| T-47 | `ReembolsoService` (reglas de 14 días, aprobación transaccional) | REQ-35 a REQ-37 | Dylan | Hecho |
| T-48 | `ReembolsoController` + plantillas; botón en el comprobante de compra | REQ-35, REQ-36 | Dylan | Hecho |
| T-49 | Correos de solicitud y respuesta de reembolso en `CorreoService` | REQ-35, REQ-37 | Dylan | Hecho |
| T-50 | `ReporteController`: ventas por juego y por día, filtro de fechas, impresión | REQ-38 | Dylan | Hecho |
| T-51 | `AuditoriaService` y llamadas en login, registro, compras y módulos de gestión | REQ-39 | Julián S. | Hecho |
| T-52 | Interceptor: auditoría de accesos denegados y medición de tiempos (`MetricasService`) | REQ-39, REQ-41 | Julián S. | Hecho |
| T-53 | `AuditoriaController`: dashboard, registro filtrable y página de rendimiento | REQ-40, REQ-41 | Julián S. | Hecho |
| T-54 | Permisos y menú lateral de los 5 roles con los módulos nuevos | REQ-44 | Juan Camilo | Hecho |
| T-55 | Imágenes de portada y banner (generadas por código, `herramientas/generar_portadas.py`) | REQ-43 | Juan Camilo | Hecho |
| T-56 | Nueva página de inicio: carrusel, categorías, novedades, más vendidos, mejor valorados, gratis | REQ-43 | Juan Camilo | Hecho |
| T-57 | Catálogo y listado de juegos paginados; `default_batch_fetch_size` y caché de Thymeleaf | REQ-42, REQ-17 | Dylan | Hecho |
| T-58 | `DatosSprint3`: 300 juegos, 8 clientes, compras de 60 días, reseñas, reembolsos y auditoría | REQ-42 | Todos | Hecho |
| T-59 | Pruebas de reglas (permisos, plazo de 14 días, aprobación de reembolso, métricas) | RN-17 a RN-25 | Todos | Hecho |
| T-60 | Medición final de tiempos e informe de cierre | REQ-17, REQ-18 | Todos | Hecho |

## Puerta 2 (revisión de código) — lista de chequeo
- [x] Las reglas se validan en el servidor, no solo escondiendo botones (reseñar, resolver reembolsos, reportes de otro estudio).
- [x] Cada ruta nueva está en la matriz `Permisos` y probada con un rol que NO tiene permiso (403).
- [x] Las operaciones de varios pasos son `@Transactional` (aprobar reembolso).
- [x] Si falla el correo o la auditoría, la operación del usuario no se cae.
- [x] Los listados grandes están paginados o limitados (catálogo 24, juegos 25, auditoría 500).
