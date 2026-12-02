# VORTEX 1.0 · Informe de cierre (entrega final)

## 1. Qué se entregó en cada sprint
| Sprint | Historias | Resultado ejecutable |
| --- | --- | --- |
| 1 · Base y catálogo | HU-01 a HU-07 | Login propio, registro con correo, 5 roles, menú por rol, gestión de juegos, categorías, estudios y usuarios, tienda pública |
| 2 · Compra y biblioteca | HU-08 a HU-11 | Carrito, pago simulado, comprobante, correo de confirmación, biblioteca e historial, dashboard de ventas |
| 3 · Comunidad, soporte y calidad | HU-12 a HU-16 | Moderación de juegos, reseñas, reembolsos con respuesta por correo, reporte de ventas del Publicador, auditoría, medición de rendimiento, 300 juegos y nueva página de inicio con imágenes |

## 2. Qué hace cada rol en la versión final
| Rol | Puede |
| --- | --- |
| Administrador | Todo lo de gestión (usuarios, juegos, categorías, estudios), ver ventas y reportes de todos los estudios, moderar, **auditoría** y **rendimiento**. Consulta los reembolsos pero no los resuelve. |
| Cliente | Comprar, ver su biblioteca e historial, **reseñar** lo que compró y **pedir reembolso** (14 días). |
| Publicador | Registrar y editar los juegos de su estudio (quedan pendientes de moderación) y ver el **reporte de ventas** de su estudio. |
| Moderador | **Aprobar o rechazar** juegos nuevos y **ocultar reseñas** ofensivas. |
| Soporte | **Aprobar o rechazar reembolsos** (el cliente recibe la respuesta por correo), consultar compras y usuarios. |

## 3. Guion de demostración (10 minutos)
1. **Visitante** — abrir `http://localhost:8080`: carrusel de destacados, categorías con imagen, más vendidos, mejor valorados. Entrar al catálogo (300 juegos, 24 por página) y a una ficha con reseñas.
2. **publicador@vortex.com** — Juegos → Registrar: el juego queda «enviado a revisión». Reporte de ventas → Ventas por fecha → Imprimir.
3. **moderador@vortex.com** — Moderación → Cola de revisión: aprobar el juego recién creado y rechazar otro con motivo. Reseñas → ocultar una con motivo.
4. **cliente@vortex.com** — Mi biblioteca → «Reseñar» Ecos del Páramo. Mis compras → abrir la compra → ya tiene una solicitud de reembolso pendiente (dato de prueba). Intentar `/reportes` → 403.
5. **soporte@vortex.com** — Reembolsos → Atender pendientes → aprobar: mirar en la consola el `[CORREO SIMULADO]` con la respuesta y comprobar que el juego salió de la biblioteca del cliente.
6. **admin@vortex.com** — Auditoría → Registro de acciones: filtrar por `soporte@vortex.com` y por acción `REEMBOLSO_APROBADO`. Auditoría → Rendimiento: ver los tiempos de todo lo que se navegó.

## 4. Prueba de carga y tiempos (REQ-17 y REQ-18)
**Datos:** al arrancar por primera vez la versión final, `DatosSprint3` completa la tabla `juegos` hasta **300 registros**
(16 originales + 284 generados con imágenes por categoría), crea 8 clientes con compras repartidas en 60 días, reseñas, reembolsos y registros de auditoría.

**Cómo se mide:** `SesionInterceptor` toma la hora al llegar cada petición (`preHandle`) y al terminar de generar la página
(`afterCompletion`), es decir: controlador + consultas a MySQL + plantilla Thymeleaf. `MetricasService` acumula por ruta
el número de visitas, el promedio, el máximo y el porcentaje de visitas bajo 300 ms. Se consulta en **Auditoría → Rendimiento**.

**Procedimiento para la sustentación:**
1. Arrancar la aplicación y entrar como `admin@vortex.com`.
2. En Rendimiento pulsar **Reiniciar mediciones** (descarta las primeras cargas, que son más lentas porque Hibernate y Thymeleaf se inicializan).
3. Navegar al menos 3 veces: inicio, catálogo (varias páginas y filtros), 3 fichas de juego, panel, listado de juegos, reseñas, reembolsos, reporte de ventas y auditoría.
4. Volver a Rendimiento y copiar la tabla en este informe.

**Decisiones tomadas para cumplir los 300 ms con 300 juegos:**
- Catálogo paginado (24 por página) y listado de juegos paginado (25 por página); la auditoría muestra máximo 500 filas.
- Los promedios de estrellas se calculan en **una sola consulta** agrupada (`ResenaDao.promedios()`), no una por juego.
- `hibernate.default_batch_fetch_size=50`: las categorías y estudios de las tarjetas se cargan por lotes.
- Caché de plantillas de Thymeleaf activada y las imágenes con `loading="lazy"`.

**Resultados (llenar con la tabla de la página Rendimiento el día de la prueba):**

| Página | Visitas | Promedio (ms) | Máximo (ms) | % bajo 300 ms |
| --- | --- | --- | --- | --- |
| `/` | | | | |
| `/catalogo` | | | | |
| `/catalogo/juego/{id}` | | | | |
| `/juegos/lista` | | | | |
| `/reportes/lista` | | | | |
| `/auditoria/lista` | | | | |

**Formularios en menos de 30 segundos (REQ-18):** cronometrar a una persona que no conoce el sistema en: registro de cuenta,
reseña (elegir estrellas + comentario corto), solicitud de reembolso (elegir compra + motivo) y registro de juego.

| Formulario | Campos obligatorios | Tiempo medido (s) |
| --- | --- | --- |
| Registro de cuenta | 4 | |
| Escribir reseña | 3 | |
| Solicitar reembolso | 2 | |
| Registrar juego | 6 | |

## 5. Pruebas de reglas de negocio
Además de los criterios de aceptación (CA-26 a CA-41), se verificaron con pruebas automáticas en Java las reglas que no
dependen de la base de datos: matriz de permisos de los módulos nuevos (quién puede resolver reembolsos, quién modera,
auditoría solo Administrador), plazo de 14 días, que el rechazo exija respuesta, que la aprobación saque los juegos
de la biblioteca y borre sus reseñas, que una solicitud no se atienda dos veces y el cálculo de las métricas de rendimiento.

## 6. Limitaciones conocidas
- El pago y la devolución del dinero son **simulados** (no se conecta a una pasarela real).
- Los correos se envían de verdad solo si se configura Gmail en `application.properties`; si no, salen en la consola.
- Las mediciones de rendimiento se guardan en memoria y se reinician al apagar la aplicación.
- Las portadas de los 16 juegos principales salen de `herramientas/portadas_verticales.png` y sus banners de `portadas_originales.png`. Cada uno de los 284 juegos generados tiene su propia portada y banner dibujados con código (`generar_unicas.py`): ningún juego repite imagen. Los juegos y estudios son ficticios.
